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
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.network.EiosAnswerRequest
import ru.zifra42.app.core.network.EiosChatReadRequest
import ru.zifra42.app.core.network.EiosChatSendRequest
import ru.zifra42.app.core.network.EiosCourseProgressRequest
import ru.zifra42.app.core.network.ZifraApi
import java.io.IOException
import java.net.URLEncoder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class EiosTaskBucket {
    ACTIVE,
    SOON,
    OVERDUE,
}

data class EiosAttachment(
    val id: String,
    val name: String,
    val mime: String?,
    val sizeBytes: Long?,
    val url: String,
)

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
    val postId: Long? = null,
    val roomId: Long? = null,
    val description: String = "",
    val files: List<EiosAttachment> = emptyList(),
)

data class EiosCourse(
    val id: String,
    val title: String,
    val meta: String,
    val progress: Float,
    val numericId: Long? = null,
)

data class EiosCourseItem(
    val id: String,
    val numericId: Long?,
    val title: String,
    val kind: String,
    val done: Boolean,
    val files: List<EiosAttachment> = emptyList(),
)

data class EiosCourseSection(
    val title: String,
    val items: List<EiosCourseItem>,
)

data class EiosCourseDetails(
    val courseId: Long,
    val title: String,
    val sections: List<EiosCourseSection>,
)

data class EiosChatThread(
    val id: String,
    val title: String,
    val preview: String,
    val timeLabel: String,
    val unread: Int,
    val initials: String,
    val numericId: Long? = null,
)

data class EiosChatMessage(
    val id: Long,
    val senderName: String,
    val text: String,
    val timeLabel: String,
    val isMine: Boolean,
    val deleted: Boolean = false,
    val files: List<EiosAttachment> = emptyList(),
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

sealed interface EiosActionResult<out T> {
    data class Success<T>(val value: T) : EiosActionResult<T>
    data class Error(val message: String) : EiosActionResult<Nothing>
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
        ?: (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.toLongOrNull()

private fun JsonObject.dbl(key: String): Double? =
    (this[key] as? JsonPrimitive)?.doubleOrNull

private fun JsonObject.obj(key: String): JsonObject? =
    this[key] as? JsonObject

private fun JsonObject.arr(key: String): JsonArray? =
    this[key] as? JsonArray

private fun encodeParam(value: String): String = URLEncoder.encode(value, "UTF-8")

private fun apiBaseNormalized(baseUrl: String): String =
    if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"

private fun buildAttachmentUrl(
    baseUrl: String,
    endpoint: String,
    id: String,
    name: String,
    idParam: String = "file_id",
    extraParams: Map<String, String> = emptyMap(),
): String {
    val root = apiBaseNormalized(baseUrl)
    val query = buildList {
        add("$idParam=${encodeParam(id)}")
        add("name=${encodeParam(name)}")
        for ((k, v) in extraParams) {
            if (v.isNotBlank()) add("${encodeParam(k)}=${encodeParam(v)}")
        }
    }.joinToString("&")
    return "$root$endpoint?$query"
}

private fun parseAttachmentList(
    array: JsonArray?,
    baseUrl: String,
    endpoint: String,
    idParam: String = "file_id",
    extraParams: Map<String, String> = emptyMap(),
): List<EiosAttachment> = array.orEmpty().mapIndexedNotNull { idx, elem ->
    val item = elem as? JsonObject ?: return@mapIndexedNotNull null
    val id = item.str("id") ?: item.str("file_id") ?: item.str("fileId") ?: "file_$idx"
    val name = item.str("name") ?: item.str("filename") ?: "Файл"
    val mime = item.str("mime") ?: item.str("content_type")
    val size = item.long("size") ?: item.long("size_bytes")
    val rawUrl = item.str("url")
    val resolvedUrl = when {
        rawUrl != null && rawUrl.startsWith("https://") -> rawUrl
        rawUrl != null && rawUrl.startsWith("/") -> apiBaseNormalized(baseUrl) + rawUrl.removePrefix("/")
        else -> buildAttachmentUrl(baseUrl, endpoint, id, name, idParam, extraParams)
    }
    EiosAttachment(
        id = id,
        name = name,
        mime = mime,
        sizeBytes = size,
        url = resolvedUrl,
    )
}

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
        words.size >= 2 && words[1].first().isLetter() ->
            "${words[0].first()}${words[1].first()}".uppercase()
        words.isNotEmpty() -> words[0].take(2).uppercase()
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

fun parseEiosDeadlinesJson(
    root: JsonObject,
    nowEpochSec: Long = Instant.now().epochSecond,
    apiBaseUrl: String = BuildConfig.API_BASE_URL,
): List<EiosTask> {
    if (root.bool("linked") == false) return emptyList()
    val list = root.arr("deadlines") ?: root.obj("data")?.arr("deadlines") ?: return emptyList()
    return list.mapIndexedNotNull { idx, elem ->
        val item = elem as? JsonObject ?: return@mapIndexedNotNull null
        val discipline = item.str("discipline") ?: item.str("subject") ?: "Дисциплина"
        val body = item.str("body").orEmpty()
        val title = item.str("title")
            ?: body.takeIf { it.isNotBlank() }?.take(80)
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
        val postId = item.long("post_id") ?: item.long("postId")
        val roomId = item.long("room_id") ?: item.long("roomId")
        val id = item.str("id") ?: postId?.toString() ?: "task_$idx"
        val files = parseAttachmentList(
            array = item.arr("files"),
            baseUrl = apiBaseUrl,
            endpoint = "api/eios/download",
            idParam = "file_id",
        )
        EiosTask(
            id = id,
            title = title,
            subject = discipline,
            dueLabel = dueLabel,
            bucket = bucket,
            completed = completed,
            postId = postId,
            roomId = roomId,
            description = body,
            files = files,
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
        val itemsTotal = item.int("items_total") ?: item.int("itemsTotal")
            ?: item.int("materials_count") ?: item.int("materialsCount")
            ?: item.int("items_count") ?: item.int("lessons_count") ?: 0
        val progressCount = item.int("progress_count") ?: item.int("progressCount") ?: 0
        val rawProgress = item.dbl("progress_pct") ?: item.dbl("progress") ?: run {
            if (itemsTotal > 0) (progressCount.toDouble() / itemsTotal.toDouble()) else 0.0
        }
        val progress = (if (rawProgress > 1.0) rawProgress / 100.0 else rawProgress)
            .toFloat()
            .coerceIn(0f, 1f)
        val testsCount = item.arr("tests")?.size ?: 0
        val sectionsCount = item.int("sections_count") ?: item.int("sectionsCount")
        val meta = buildList {
            if (itemsTotal > 0) {
                add(if (progressCount > 0) "$progressCount из $itemsTotal матер." else "$itemsTotal матер.")
            }
            if (testsCount > 0) {
                add("$testsCount ${if (testsCount == 1) "тест" else if (testsCount in 2..4) "теста" else "тестов"}")
            }
            if (sectionsCount != null && sectionsCount > 0) add("$sectionsCount разд.")
            item.str("teacher")?.let(::add)
        }.joinToString(" · ").ifEmpty { "Онлайн-курс" }
        val numericId = item.long("id") ?: item.long("course_id")
        val id = numericId?.toString() ?: item.str("id") ?: "course_$idx"
        EiosCourse(
            id = id,
            title = title,
            meta = meta,
            progress = progress,
            numericId = numericId,
        )
    }
}

fun parseEiosCourseDetailsJson(
    root: JsonObject,
    courseId: Long,
    apiBaseUrl: String = BuildConfig.API_BASE_URL,
): EiosCourseDetails {
    val dataObj = root.obj("data")?.obj("course")
        ?: root.obj("data")
        ?: root.obj("course")
        ?: root
    val title = dataObj.str("title") ?: dataObj.str("name") ?: "Курс"
    val progressItems = dataObj.obj("progress_items") ?: root.obj("data")?.obj("progress_items")
    val rawSections = dataObj.arr("sections") ?: dataObj.arr("modules")
    val sections = buildList {
        if (rawSections != null && rawSections.isNotEmpty()) {
            rawSections.forEachIndexed { sIdx, sElem ->
                val sObj = sElem as? JsonObject ?: return@forEachIndexed
                val sTitle = sObj.str("title") ?: sObj.str("name") ?: "Раздел ${sIdx + 1}"
                val itemsArr = sObj.arr("items") ?: sObj.arr("lessons") ?: sObj.arr("materials")
                val items = parseCourseItems(itemsArr, courseId, apiBaseUrl, progressItems)
                if (items.isNotEmpty()) add(EiosCourseSection(title = sTitle, items = items))
            }
        } else {
            val flatItems = parseCourseItems(
                dataObj.arr("items") ?: dataObj.arr("materials") ?: dataObj.arr("lessons"),
                courseId,
                apiBaseUrl,
                progressItems,
            )
            if (flatItems.isNotEmpty()) add(EiosCourseSection("Материалы", flatItems))
        }
        val tests = dataObj.arr("tests").orEmpty().mapIndexedNotNull { tIdx, tElem ->
            val tObj = tElem as? JsonObject ?: return@mapIndexedNotNull null
            val tId = tObj.long("id")
            val tTitle = tObj.str("title") ?: tObj.str("name") ?: "Тест ${tIdx + 1}"
            val grade = tObj.str("grade")
            val done = (tObj.bool("completed") ?: false) || grade != null
            EiosCourseItem(
                id = "test_${tId ?: tIdx}",
                numericId = null,
                title = if (grade != null) "$tTitle ($grade)" else tTitle,
                kind = "test",
                done = done,
            )
        }
        if (tests.isNotEmpty()) add(EiosCourseSection("Тесты курса", tests))
    }
    return EiosCourseDetails(courseId = courseId, title = title, sections = sections)
}

private fun parseCourseItems(
    array: JsonArray?,
    courseId: Long,
    apiBaseUrl: String,
    progressItems: JsonObject? = null,
): List<EiosCourseItem> = array.orEmpty().mapIndexedNotNull { idx, elem ->
    val item = elem as? JsonObject ?: return@mapIndexedNotNull null
    val numericId = item.long("id") ?: item.long("item_id")
    val id = numericId?.toString() ?: "item_$idx"
    val title = item.str("title") ?: item.str("name") ?: "Материал ${idx + 1}"
    val kind = item.str("kind") ?: item.str("type") ?: "lesson"
    val markedInMap = numericId != null && progressItems?.containsKey(numericId.toString()) == true
    val done = markedInMap || (item.bool("done") ?: item.bool("completed") ?: (item.int("done") == 1))
    val files = parseAttachmentList(
        array = item.arr("files"),
        baseUrl = apiBaseUrl,
        endpoint = "api/eios/course_file",
        idParam = "file_id",
        extraParams = mapOf("course_id" to courseId.toString()),
    )
    EiosCourseItem(
        id = id,
        numericId = numericId,
        title = title,
        kind = kind,
        done = done,
        files = files,
    )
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
            last.bool("mine") == true -> {
                val body = last.str("body")
                if (body != null) "Вы: $body" else "Вы: Вложение"
            }
            else -> {
                val author = last.str("authorName") ?: last.str("author_name")
                val body = last.str("body")
                when {
                    author != null && body != null -> "$author: $body"
                    author != null -> "$author: Вложение"
                    body != null -> body
                    else -> "Вложение"
                }
            }
        }.trim().ifEmpty { "Нет сообщений" }
        val ts = last?.long("createdAt") ?: last?.long("created_at") ?: item.long("updatedAt")
        val unread = (item.int("unread") ?: 0).coerceAtLeast(0)
        val numericId = item.long("id") ?: item.long("threadId")
        val id = numericId?.toString() ?: item.str("id") ?: "thread_$idx"
        EiosChatThread(
            id = id,
            title = title,
            preview = preview,
            timeLabel = formatUnixTime(ts),
            unread = unread,
            initials = initialsFromTitle(title),
            numericId = numericId,
        )
    }
}

fun parseEiosChatMessagesJson(
    root: JsonObject,
    apiBaseUrl: String = BuildConfig.API_BASE_URL,
): List<EiosChatMessage> {
    val list: JsonArray = root.arr("messages")
        ?: root.obj("data")?.arr("messages")
        ?: (root["data"] as? JsonArray)
        ?: return emptyList()
    return list.mapIndexedNotNull { idx, elem ->
        val item = elem as? JsonObject ?: return@mapIndexedNotNull null
        val id = item.long("id") ?: idx.toLong()
        val deleted = item.bool("deleted") ?: false
        val body = if (deleted) "Сообщение удалено" else item.str("body").orEmpty()
        val isMine = item.bool("mine") ?: item.bool("isMine") ?: false
        val sender = if (isMine) "Вы" else item.str("senderName") ?: item.str("authorName") ?: "Собеседник"
        val ts = item.long("createdAt") ?: item.long("created_at")
        val files = parseAttachmentList(
            array = item.arr("files"),
            baseUrl = apiBaseUrl,
            endpoint = "api/eios/chat/file",
            idParam = "fileId",
        )
        EiosChatMessage(
            id = id,
            senderName = sender,
            text = body,
            timeLabel = formatUnixTime(ts),
            isMine = isMine,
            deleted = deleted,
            files = files,
        )
    }
}

/**
 * Loads and mutates real EIOS data through `/api/eios/...`.
 * Secondary sections soft-fail independently so grades stay visible even if
 * one upstream EIOS endpoint is temporarily slow or unavailable.
 */
class EiosRepository(
    private val api: ZifraApi,
    private val tokenProvider: () -> String?,
    private val apiBaseUrl: String = BuildConfig.API_BASE_URL,
) {
    fun currentAccessToken(): String? = tokenProvider()?.takeIf(String::isNotBlank)

    suspend fun loadSnapshot(force: Boolean = false): EiosLoadResult {
        val token = currentAccessToken()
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
                        tasks = if (tasksBody != null) {
                            parseEiosDeadlinesJson(tasksBody, apiBaseUrl = apiBaseUrl)
                        } else {
                            emptyList()
                        },
                        courses = if (coursesBody != null) parseEiosCoursesJson(coursesBody) else emptyList(),
                        threads = if (threadsBody != null) parseEiosChatThreadsJson(threadsBody) else emptyList(),
                        tasksAvailable = tasksBody != null,
                        coursesAvailable = coursesBody != null,
                        chatAvailable = threadsBody != null,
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

    suspend fun loadChatMessages(threadId: Long, after: Long? = null): EiosActionResult<List<EiosChatMessage>> {
        val token = currentAccessToken() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        return try {
            val resp = api.eiosChatMessages(token, threadId, after)
            val body = resp.body()
            if (!resp.isSuccessful || body == null) {
                EiosActionResult.Error("Не удалось загрузить сообщения (код ${resp.code()}).")
            } else {
                EiosActionResult.Success(parseEiosChatMessagesJson(body, apiBaseUrl = apiBaseUrl))
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            EiosActionResult.Error("Нет соединения с сервером.")
        } catch (_: Throwable) {
            EiosActionResult.Error("Не удалось загрузить сообщения.")
        }
    }

    suspend fun sendChatMessage(threadId: Long, bodyText: String): EiosActionResult<Unit> {
        val clean = bodyText.trim()
        if (clean.isEmpty()) return EiosActionResult.Error("Сообщение не может быть пустым.")
        val token = currentAccessToken() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        return try {
            val resp = api.eiosChatSend(token, EiosChatSendRequest(threadId = threadId, body = clean))
            if (resp.isSuccessful) {
                EiosActionResult.Success(Unit)
            } else {
                EiosActionResult.Error("Не удалось отправить сообщение (код ${resp.code()}).")
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            EiosActionResult.Error("Нет соединения с сервером.")
        } catch (_: Throwable) {
            EiosActionResult.Error("Ошибка отправки сообщения.")
        }
    }

    suspend fun markChatRead(threadId: Long) {
        val token = currentAccessToken() ?: return
        runCatching { api.eiosChatRead(token, EiosChatReadRequest(threadId = threadId)) }
    }

    suspend fun submitTaskAnswer(postId: Long, bodyText: String): EiosActionResult<Unit> {
        val clean = bodyText.trim()
        if (clean.isEmpty()) return EiosActionResult.Error("Введите текст ответа.")
        val token = currentAccessToken() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        return try {
            val resp = api.eiosSubmitAnswer(token, EiosAnswerRequest(postId = postId, body = clean))
            if (resp.isSuccessful) {
                EiosActionResult.Success(Unit)
            } else {
                EiosActionResult.Error("Не удалось отправить ответ (код ${resp.code()}).")
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            EiosActionResult.Error("Нет соединения с сервером.")
        } catch (_: Throwable) {
            EiosActionResult.Error("Ошибка отправки ответа.")
        }
    }

    suspend fun loadCourseDetails(courseId: Long, force: Boolean = false): EiosActionResult<EiosCourseDetails> {
        val token = currentAccessToken() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        return try {
            val resp = api.eiosCourseDetails(token, courseId, if (force) "1" else "0")
            val body = resp.body()
            if (!resp.isSuccessful || body == null) {
                EiosActionResult.Error("Не удалось загрузить материалы курса (код ${resp.code()}).")
            } else {
                EiosActionResult.Success(parseEiosCourseDetailsJson(body, courseId, apiBaseUrl = apiBaseUrl))
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            EiosActionResult.Error("Нет соединения с сервером.")
        } catch (_: Throwable) {
            EiosActionResult.Error("Не удалось загрузить материалы курса.")
        }
    }

    suspend fun setCourseItemDone(courseId: Long, itemId: Long, done: Boolean): EiosActionResult<Unit> {
        val token = currentAccessToken() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        return try {
            val resp = api.eiosCourseProgress(
                token,
                EiosCourseProgressRequest(courseId = courseId, itemId = itemId, done = done),
            )
            if (resp.isSuccessful) {
                EiosActionResult.Success(Unit)
            } else {
                EiosActionResult.Error("Не удалось обновить прогресс (код ${resp.code()}).")
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            EiosActionResult.Error("Нет соединения с сервером.")
        } catch (_: Throwable) {
            EiosActionResult.Error("Ошибка сохранения прогресса.")
        }
    }
}
