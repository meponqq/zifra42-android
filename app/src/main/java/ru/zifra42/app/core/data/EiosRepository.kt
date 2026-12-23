package ru.zifra42.app.core.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import ru.zifra42.app.core.network.ZifraApi
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class EiosTaskBucket {
    ACTIVE,
    SOON,
    OVERDUE,
}

data class EiosGrade(
    val subject: String,
    val teacher: String,
    val average: String,
    val latest: String?,
    val missedHours: Int,
    val history: List<String>,
)

data class EiosTask(
    val id: String,
    val title: String,
    val subject: String,
    val dueLabel: String,
    val bucket: EiosTaskBucket,
    val completed: Boolean = false,
)

data class EiosCourse(
    val id: String,
    val title: String,
    val meta: String,
    val progress: Float,
)

data class EiosChatThread(
    val id: String,
    val title: String,
    val preview: String,
    val timeLabel: String,
    val unread: Int,
    val initials: String,
)

data class EiosDataParsed(
    val linked: Boolean,
    val fullName: String?,
    val group: String?,
    val gpa: String,
    val gpaProgress: Float,
    val attendancePct: Int,
    val missedHours: Int,
    val grades: List<EiosGrade>,
)

data class EiosSnapshot(
    val linked: Boolean,
    val fullName: String? = null,
    val group: String? = null,
    val gpa: String = "-",
    val gpaProgress: Float = 0f,
    val attendancePct: Int = 0,
    val missedHours: Int = 0,
    val grades: List<EiosGrade> = emptyList(),
    val tasks: List<EiosTask> = emptyList(),
    val courses: List<EiosCourse> = emptyList(),
    val threads: List<EiosChatThread> = emptyList(),
    val tasksAvailable: Boolean = true,
    val coursesAvailable: Boolean = true,
    val chatAvailable: Boolean = true,
)

sealed interface EiosLoadResult {
    data class Success(val snapshot: EiosSnapshot) : EiosLoadResult
    data object NotAuthenticated : EiosLoadResult
    data class Error(val message: String) : EiosLoadResult
}

private val collegeZone: ZoneId = ZoneId.of("Asia/Novokuznetsk")
private val shortTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("ru"))
private val shortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("ru"))

private fun JsonObject.str(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

private fun JsonObject.bool(key: String): Boolean? =
    (this[key] as? JsonPrimitive)?.booleanOrNull

private fun JsonObject.int(key: String): Int? =
    (this[key] as? JsonPrimitive)?.intOrNull

private fun JsonObject.long(key: String): Long? =
    (this[key] as? JsonPrimitive)?.longOrNull

private fun JsonObject.dbl(key: String): Double? =
    (this[key] as? JsonPrimitive)?.doubleOrNull

private fun JsonObject.obj(key: String): JsonObject? =
    this[key] as? JsonObject

private fun JsonObject.arr(key: String): JsonArray? =
    this[key] as? JsonArray

private fun formatGpa(raw: String?, numeric: Double?): Pair<String, Float> {
    val parsed = numeric ?: raw?.replace(',', '.')?.toDoubleOrNull()
    if (parsed != null && parsed > 0.0) {
        val text = String.format(Locale.forLanguageTag("ru"), "%.2f", parsed)
        val progress = (parsed / 5.0).toFloat().coerceIn(0f, 1f)
        return text to progress
    }
    return (raw?.takeIf { it.isNotBlank() } ?: "-") to 0f
}

private fun initialsFromTitle(title: String): String {
    val words = title.split(' ', '-', '.', ',').map(String::trim).filter(String::isNotEmpty)
    return when {
        words.size >= 2 -> "${words[0].first()}${words[1].first()}".uppercase()
        words.size == 1 -> words[0].take(2).uppercase()
        else -> "ЧТ"
    }
}

private fun formatUnixTime(epochSec: Long?): String {
    if (epochSec == null || epochSec <= 0L) return ""
    val instant = Instant.ofEpochSecond(epochSec).atZone(collegeZone)
    val now = Instant.now().atZone(collegeZone)
    return if (instant.toLocalDate() == now.toLocalDate()) {
        instant.format(shortTimeFormatter)
    } else {
        instant.format(shortDateFormatter)
    }
}

private fun JsonElement.gradeToken(): String? = when (this) {
    is JsonPrimitive -> contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    is JsonObject -> str("grade") ?: str("value")
    else -> null
}

fun parseEiosDataJson(root: JsonObject): EiosDataParsed {
    val linked = root.bool("linked") ?: true
    if (!linked) {
        return EiosDataParsed(
            linked = false,
            fullName = null,
            group = null,
            gpa = "-",
            gpaProgress = 0f,
            attendancePct = 0,
            missedHours = 0,
            grades = emptyList(),
        )
    }
    val dataObj = root.obj("data") ?: root
    val statsObj = dataObj.obj("stats")
    val (gpaText, gpaProgress) = formatGpa(
        raw = statsObj?.str("gpa") ?: dataObj.str("gpa"),
        numeric = statsObj?.dbl("gpa") ?: dataObj.dbl("gpa"),
    )
    val attendance = (statsObj?.int("attendance_pct") ?: dataObj.int("attendance_pct") ?: 0)
        .coerceIn(0, 100)
    val missedHours = (statsObj?.int("missed_hours") ?: dataObj.int("missed_hours") ?: 0)
        .coerceAtLeast(0)

    val grades = dataObj.arr("disciplines").orEmpty().mapNotNull { elem ->
        val item = elem as? JsonObject ?: return@mapNotNull null
        val name = item.str("name") ?: item.str("subject") ?: return@mapNotNull null
        val teacher = item.str("teacher") ?: ""
        val (avgText, _) = formatGpa(raw = item.str("gpa"), numeric = item.dbl("gpa"))
        val missed = (item.int("missed") ?: item.int("missed_hours") ?: 0).coerceAtLeast(0)
        val history = buildList {
            val marks = item.arr("marks")
            if (marks != null && marks.isNotEmpty()) {
                for (mark in marks) {
                    mark.gradeToken()?.let(::add)
                }
            } else {
                for (g in item.arr("grades").orEmpty()) {
                    g.gradeToken()?.let(::add)
                }
            }
        }
        EiosGrade(
            subject = name,
            teacher = teacher,
            average = avgText,
            latest = history.lastOrNull(),
            missedHours = missed,
            history = history,
        )
    }

    return EiosDataParsed(
        linked = true,
        fullName = root.str("fullName") ?: dataObj.str("full_name"),
        group = root.str("group") ?: dataObj.str("group"),
        gpa = gpaText,
        gpaProgress = gpaProgress,
        attendancePct = attendance,
        missedHours = missedHours,
        grades = grades,
    )
}

fun parseEiosDeadlinesJson(root: JsonObject, nowEpochSec: Long = Instant.now().epochSecond): List<EiosTask> {
    if (root.bool("linked") == false) return emptyList()
    val list = root.arr("deadlines") ?: root.obj("data")?.arr("deadlines") ?: return emptyList()
    return list.mapIndexedNotNull { idx, elem ->
        val item = elem as? JsonObject ?: return@mapIndexedNotNull null
        val discipline = item.str("discipline") ?: item.str("subject") ?: "Дисциплина"
        val title = item.str("title")
            ?: item.str("body")?.take(80)
            ?: "Задание"
        val deadlineTs = item.long("deadline_ts") ?: item.long("deadlineAt")
        val dueLabel = item.str("deadline_str")
            ?: formatUnixTime(deadlineTs).ifEmpty { "Без срока" }
        val completed = item.bool("completed") ?: false
        val bucket = when {
            deadlineTs != null && deadlineTs > 0L && deadlineTs < nowEpochSec && !completed ->
                EiosTaskBucket.OVERDUE
            deadlineTs != null && deadlineTs > 0L && (deadlineTs - nowEpochSec) <= 3L * 86_400L ->
                EiosTaskBucket.SOON
            else -> EiosTaskBucket.ACTIVE
        }
        val id = item.str("id") ?: item.str("post_id") ?: "task_$idx"
        EiosTask(
            id = id,
            title = title,
            subject = discipline,
            dueLabel = dueLabel,
            bucket = bucket,
            completed = completed,
        )
    }
}

fun parseEiosCoursesJson(root: JsonObject): List<EiosCourse> {
    if (root.bool("linked") == false) return emptyList()
    val list: JsonArray = when (val data = root["data"]) {
        is JsonArray -> data
        is JsonObject -> data.arr("courses") ?: data.arr("items") ?: root.arr("courses") ?: return emptyList()
        else -> root.arr("courses") ?: return emptyList()
    }
    return list.mapIndexedNotNull { idx, elem ->
        val item = elem as? JsonObject ?: return@mapIndexedNotNull null
        val title = item.str("title") ?: item.str("name") ?: return@mapIndexedNotNull null
        val rawProgress = item.dbl("progress") ?: item.dbl("progress_pct") ?: 0.0
        val progress = (if (rawProgress > 1.0) rawProgress / 100.0 else rawProgress)
            .toFloat()
            .coerceIn(0f, 1f)
        val materialsCount = item.int("materials_count")
            ?: item.int("materialsCount")
            ?: item.int("items_count")
            ?: item.int("lessons_count")
        val sectionsCount = item.int("sections_count") ?: item.int("sectionsCount")
        val meta = buildList {
            if (materialsCount != null) add("$materialsCount матер.")
            if (sectionsCount != null) add("$sectionsCount разд.")
            item.str("teacher")?.let(::add)
        }.joinToString(" · ").ifEmpty { "Онлайн-курс ЭИОС" }
        val id = item.str("id") ?: "course_$idx"
        EiosCourse(
            id = id,
            title = title,
            meta = meta,
            progress = progress,
        )
    }
}

fun parseEiosChatThreadsJson(root: JsonObject): List<EiosChatThread> {
    if (root.bool("linked") == false) return emptyList()
    val list: JsonArray = root.arr("threads")
        ?: root.obj("data")?.arr("threads")
        ?: (root["data"] as? JsonArray)
        ?: return emptyList()
    return list.mapIndexedNotNull { idx, elem ->
        val item = elem as? JsonObject ?: return@mapIndexedNotNull null
        val title = item.str("title")
            ?: item.str("peerName")
            ?: item.str("peer_name")
            ?: "Диалог"
        val last = item.obj("lastMessage") ?: item.obj("last_message")
        val preview = when {
            last == null -> "Нет сообщений"
            last.bool("deleted") == true -> "Сообщение удалено"
            last.bool("mine") == true -> "Вы: ${last.str("body") ?: ""}"
            else -> {
                val author = last.str("authorName") ?: last.str("author_name")
                val body = last.str("body") ?: ""
                if (author != null) "$author: $body" else body
            }
        }.trim().ifEmpty { "Нет сообщений" }
        val ts = last?.long("createdAt") ?: last?.long("created_at") ?: item.long("updatedAt")
        val unread = (item.int("unread") ?: 0).coerceAtLeast(0)
        val id = item.str("id") ?: "thread_$idx"
        EiosChatThread(
            id = id,
            title = title,
            preview = preview,
            timeLabel = formatUnixTime(ts),
            unread = unread,
            initials = initialsFromTitle(title),
        )
    }
}

/**
 * Loads real EIOS data from `/api/eios/data`, `/api/eios/deadlines`,
 * `/api/eios/courses`, and `/api/eios/chat/threads` concurrently.
 * Secondary sections soft-fail independently so grades stay visible even if
 * one upstream EIOS endpoint is temporarily slow or unavailable.
 */
class EiosRepository(
    private val api: ZifraApi,
    private val tokenProvider: () -> String?,
) {
    suspend fun loadSnapshot(force: Boolean = false): EiosLoadResult {
        val token = tokenProvider()?.takeIf(String::isNotBlank)
            ?: return EiosLoadResult.NotAuthenticated
        return try {
            coroutineScope {
                val dataDeferred = async { api.eiosData(token, if (force) "1" else "0") }
                val deadlinesDeferred = async { runCatching { api.eiosDeadlines(token) }.getOrNull() }
                val coursesDeferred = async { runCatching { api.eiosCourses(token) }.getOrNull() }
                val threadsDeferred = async { runCatching { api.eiosChatThreads(token) }.getOrNull() }

                val dataResp = dataDeferred.await()
                if (dataResp.code() == 401 || dataResp.code() == 403) {
                    return@coroutineScope EiosLoadResult.NotAuthenticated
                }
                if (!dataResp.isSuccessful) {
                    return@coroutineScope EiosLoadResult.Error(
                        "Не удалось загрузить журнал ЭИОС (код ${dataResp.code()}).",
                    )
                }
                val dataBody = dataResp.body()
                    ?: return@coroutineScope EiosLoadResult.Error("Сервер вернул пустой ответ журнала.")
                val parsedData = parseEiosDataJson(dataBody)
                if (!parsedData.linked) {
                    return@coroutineScope EiosLoadResult.Success(EiosSnapshot(linked = false))
                }

                val deadlinesResp = deadlinesDeferred.await()
                val coursesResp = coursesDeferred.await()
                val threadsResp = threadsDeferred.await()

                val tasksBody = deadlinesResp?.takeIf { it.isSuccessful }?.body()
                val coursesBody = coursesResp?.takeIf { it.isSuccessful }?.body()
                val threadsBody = threadsResp?.takeIf { it.isSuccessful }?.body()

                val tasksOk = tasksBody != null
                val coursesOk = coursesBody != null
                val chatOk = threadsBody != null

                EiosLoadResult.Success(
                    EiosSnapshot(
                        linked = true,
                        fullName = parsedData.fullName,
                        group = parsedData.group,
                        gpa = parsedData.gpa,
                        gpaProgress = parsedData.gpaProgress,
                        attendancePct = parsedData.attendancePct,
                        missedHours = parsedData.missedHours,
                        grades = parsedData.grades,
                        tasks = if (tasksBody != null) parseEiosDeadlinesJson(tasksBody) else emptyList(),
                        courses = if (coursesBody != null) parseEiosCoursesJson(coursesBody) else emptyList(),
                        threads = if (threadsBody != null) parseEiosChatThreadsJson(threadsBody) else emptyList(),
                        tasksAvailable = tasksOk,
                        coursesAvailable = coursesOk,
                        chatAvailable = chatOk,
                    ),
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            EiosLoadResult.Error("Нет соединения с сервером ЭИОС. Проверьте интернет.")
        } catch (_: Throwable) {
            EiosLoadResult.Error("Не удалось обработать данные ЭИОС.")
        }
    }
}
