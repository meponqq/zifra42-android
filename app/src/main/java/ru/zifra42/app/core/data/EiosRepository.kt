package ru.zifra42.app.core.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.network.EiosAnswerRequest
import ru.zifra42.app.core.network.EiosChatOpenRequest
import ru.zifra42.app.core.network.EiosChatReadRequest
import ru.zifra42.app.core.network.EiosChatSendRequest
import ru.zifra42.app.core.network.EiosCourseProgressRequest
import ru.zifra42.app.core.network.ZifraApi
import ru.zifra42.app.core.network.ApiProblem
import ru.zifra42.app.core.network.PHONE_OFFLINE_HINT
import ru.zifra42.app.core.network.PHONE_RESTRICTED_HINT
import ru.zifra42.app.core.network.apiProblem
import java.io.IOException
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class EiosTaskBucket {
    ACTIVE,
    SOON,
    OVERDUE,
}

data class EiosUploadedFile(
    val id: Long,
    val name: String,
)

internal const val MAX_TASK_UPLOAD_BYTES: Int = 20 * 1024 * 1024
internal const val MAX_CHAT_UPLOAD_BYTES: Int = 25 * 1024 * 1024

private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "avif")
private val VIDEO_EXTENSIONS = setOf("mp4", "m4v", "mov", "webm", "mkv", "3gp")

fun decodeAttachmentName(raw: String?): String {
    var value = raw.orEmpty().trim()
    if (value.isEmpty()) return ""
    repeat(2) {
        if (!value.contains('%')) return@repeat
        val decoded = runCatching {
            java.net.URLDecoder.decode(value.replace("+", "%20"), "UTF-8")
        }.getOrNull() ?: return@repeat
        if (decoded == value) return@repeat
        value = decoded
    }
    return value
}

fun attachmentExtension(name: String?): String {
    val clean = decodeAttachmentName(name)
    val dot = clean.lastIndexOf('.')
    if (dot <= 0 || dot == clean.length - 1) return ""
    return clean.substring(dot + 1).lowercase(Locale.US)
}

fun isImageAttachment(file: EiosAttachment): Boolean {
    val mime = file.mime.orEmpty().lowercase(Locale.US)
    if (mime.startsWith("image/")) return true
    if (file.kind.equals("image", ignoreCase = true)) return true
    return attachmentExtension(file.name) in IMAGE_EXTENSIONS
}

fun isVideoAttachment(file: EiosAttachment): Boolean {
    val mime = file.mime.orEmpty().lowercase(Locale.US)
    if (mime.startsWith("video/")) return true
    if (file.kind.equals("video", ignoreCase = true)) return true
    return attachmentExtension(file.name) in VIDEO_EXTENSIONS
}

fun formatAttachmentBytes(sizeBytes: Long?): String {
    val size = sizeBytes ?: return ""
    if (size <= 0L) return ""
    if (size < 1024L) return "$size Б"
    if (size < 1024L * 1024L) return "${(size / 1024.0).toInt().coerceAtLeast(1)} КБ"
    return String.format(Locale.forLanguageTag("ru"), "%.1f МБ", size / (1024.0 * 1024.0))
}

data class EiosAttachment(
    val id: String,
    val name: String,
    val mime: String?,
    val sizeBytes: Long?,
    val url: String,
    val kind: String? = null,
)

data class EiosMarkEntry(
    val dateRaw: String,
    val isoDate: String?,
    val grade: String?,
    val numericGrade: Double?,
    val absent: Boolean,
    val note: String,
    val isFinal: Boolean,
)

data class EiosRecentGrade(
    val subject: String,
    val type: String,
    val grade: String,
    val numericGrade: Double?,
    val dateRaw: String,
    val dateShort: String,
    val dateLabel: String,
    val teacher: String,
    val isNew: Boolean,
)

data class EiosDebt(
    val subject: String,
    val title: String,
    val reason: String,
)

data class EiosGrade(
    val subject: String,
    val teacher: String,
    val average: String,
    val latest: String?,
    val missedHours: Int,
    val history: List<String>,
    val numericAverage: Double? = null,
    val marks: List<EiosMarkEntry> = emptyList(),
    val roomId: Long? = null,
    val hasDebts: Boolean = false,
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
    val peerId: Long? = null,
    val peerRole: String? = null,
    val peerGroup: String? = null,
    val isGroup: Boolean = false,
)

data class EiosChatPeer(
    val id: Long,
    val name: String,
    val group: String? = null,
    val role: String? = null,
    val online: Boolean = false,
) {
    val initials: String get() = initialsFromTitle(name)
    val isTeacher: Boolean
        get() = role.orEmpty().contains("препод", ignoreCase = true) ||
            role.orEmpty().contains("teacher", ignoreCase = true) ||
            role.orEmpty().contains("курат", ignoreCase = true) ||
            role.orEmpty().contains("админ", ignoreCase = true) ||
            (role.isNullOrBlank() && group.isNullOrBlank())
}

data class EiosChatPeersPage(
    val peers: List<EiosChatPeer>,
    val truncated: Boolean = false,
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

/** A read-only message window from the existing Zifra chat API. */
data class EiosChatPage(
    val messages: List<EiosChatMessage>,
    val hasMore: Boolean = false,
    val pinned: EiosChatMessage? = null,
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
    val recentGrades: List<EiosRecentGrade> = emptyList(),
    val debts: List<EiosDebt> = emptyList(),
    val groupRank: Int? = null,
    val groupTotal: Int? = null,
    val curator: String? = null,
    val course: String? = null,
    val specialty: String? = null,
)

data class EiosRoom(
    val id: Long,
    val subject: String,
    val teachers: String,
    val postsCount: Int,
    val lastPostAt: Long? = null,
)

data class EiosRoomAnswer(
    val id: String,
    val body: String,
    val mark: String?,
    val status: String?,
    val files: List<EiosAttachment> = emptyList(),
)

data class EiosRoomPost(
    val id: Long,
    val roomId: Long,
    val title: String,
    val body: String,
    val author: String,
    val lessonDate: String?,
    val deadlineLabel: String?,
    val deadlineTs: Long?,
    val hasDeadline: Boolean,
    val files: List<EiosAttachment> = emptyList(),
    val answer: EiosRoomAnswer? = null,
) {
    val isGraded: Boolean get() = !answer?.mark.isNullOrBlank()
    val isPendingReview: Boolean get() = answer != null && !isGraded
    val needsSubmission: Boolean get() = answer == null
}

data class EiosSnapshot(
    val linked: Boolean,
    val fullName: String? = null,
    val group: String? = null,
    val gpa: String = "-",
    val gpaProgress: Float = 0f,
    val attendancePct: Int = 0,
    val missedHours: Int = 0,
    val grades: List<EiosGrade> = emptyList(),
    val recentGrades: List<EiosRecentGrade> = emptyList(),
    val debts: List<EiosDebt> = emptyList(),
    val groupRank: Int? = null,
    val groupTotal: Int? = null,
    val curator: String? = null,
    val course: String? = null,
    val specialty: String? = null,
    val tasks: List<EiosTask> = emptyList(),
    val courses: List<EiosCourse> = emptyList(),
    val threads: List<EiosChatThread> = emptyList(),
    val rooms: List<EiosRoom> = emptyList(),
    val tasksAvailable: Boolean = true,
    val coursesAvailable: Boolean = true,
    val chatAvailable: Boolean = true,
    val roomsAvailable: Boolean = true,
    /** Direct account is pinned to an offline phone; shown as a cached-data banner. */
    val phoneOffline: Boolean = false,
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
    val rawName = item.str("name") ?: item.str("filename") ?: "Файл"
    val name = decodeAttachmentName(rawName).ifBlank { "Файл" }
    val mime = item.str("mime") ?: item.str("content_type")
    val kind = item.str("kind") ?: item.str("type")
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
        kind = kind,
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

private val ruMonthsGenitive = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)
private val ruMonthsShort = listOf(
    "янв", "фев", "мар", "апр", "мая", "июн",
    "июл", "авг", "сен", "окт", "ноя", "дек",
)
private val numericMarkRegex = Regex("""^[1-5](?:[.,]\d+)?$""")
private val ruDateRegex = Regex("""^(\d{1,2})\s+([а-яё]+)\s+(\d{4})$""", RegexOption.IGNORE_CASE)
private val isoDateRegex = Regex("""(\d{4})-(\d{1,2})-(\d{1,2})""")
private val dottedDateRegex = Regex("""(\d{1,2})\.(\d{1,2})\.(\d{4})""")
private val creditPassRegex = Regex("""^зач[её]т$""", RegexOption.IGNORE_CASE)
private val creditFailRegex = Regex("""^незач[её]т$""", RegexOption.IGNORE_CASE)

/**
 * Normalizes a raw EIOS grade token to display text and optional numeric value.
 * Zero, empty strings, and placeholders are rejected so missing cells never
 * appear as "0" marks or drag down subject averages.
 */
internal fun normalizeEiosMark(raw: String?): Pair<String, Double?>? {
    val text = raw?.replace('\u00a0', ' ')?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (creditFailRegex.matches(text)) return "Незачёт" to null
    if (creditPassRegex.matches(text)) return "Зачёт" to null
    if (!numericMarkRegex.matches(text)) return null
    val num = text.replace(',', '.').toDoubleOrNull() ?: return null
    if (num !in 1.0..5.0) return null
    val display = if (num == num.toInt().toDouble()) num.toInt().toString() else text
    return display to num
}

/**
 * Parses EIOS date formats (`8 сентября 2026 г.`, `2026-09-08`, `08.09.2026`).
 */
internal fun parseRussianOrLooseIsoDate(raw: String?): LocalDate? {
    val cleaned = raw
        ?.replace('\u00a0', ' ')
        ?.replace(Regex("""\s+"""), " ")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: return null
    isoDateRegex.find(cleaned)?.let { m ->
        val y = m.groupValues[1].toIntOrNull()
        val mo = m.groupValues[2].toIntOrNull()
        val d = m.groupValues[3].toIntOrNull()
        if (y != null && mo != null && d != null && y in 2000..2100) {
            return runCatching { LocalDate.of(y, mo, d) }.getOrNull()
        }
    }
    dottedDateRegex.find(cleaned)?.let { m ->
        val d = m.groupValues[1].toIntOrNull()
        val mo = m.groupValues[2].toIntOrNull()
        val y = m.groupValues[3].toIntOrNull()
        if (y != null && mo != null && d != null && y in 2000..2100) {
            return runCatching { LocalDate.of(y, mo, d) }.getOrNull()
        }
    }
    val withoutG = cleaned.replace(Regex("""\s*г\.?$""", RegexOption.IGNORE_CASE), "")
    ruDateRegex.matchEntire(withoutG)?.let { m ->
        val d = m.groupValues[1].toIntOrNull() ?: return null
        val moIdx = ruMonthsGenitive.indexOf(m.groupValues[2].lowercase(Locale.forLanguageTag("ru")))
        val y = m.groupValues[3].toIntOrNull() ?: return null
        if (moIdx >= 0 && y in 2000..2100) {
            return runCatching { LocalDate.of(y, moIdx + 1, d) }.getOrNull()
        }
    }
    return null
}

private fun JsonElement.rawMarkText(): String? = when (this) {
    is JsonPrimitive -> contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    is JsonObject -> str("grade") ?: str("value")
    else -> null
}

private fun formatDoubleRu(value: Double): String =
    String.format(Locale.forLanguageTag("ru"), "%.2f", value)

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
        val missed = (item.int("missed") ?: item.int("missed_hours") ?: item.int("missed_classes") ?: 0)
            .coerceAtLeast(0)
        val roomId = item.long("room_id") ?: item.long("roomId")
        val hasDebts = item.bool("hasDebts") ?: item.bool("has_debts") ?: false

        val markEntries = item.arr("marks").orEmpty().mapNotNull { markElem ->
            val obj = markElem as? JsonObject ?: return@mapNotNull null
            val dateRaw = obj.str("date").orEmpty()
            val iso = parseRussianOrLooseIsoDate(dateRaw)?.toString()
            val normalized = normalizeEiosMark(obj.str("grade"))
            val attendanceFlag = obj.str("attendance").orEmpty().lowercase(Locale.forLanguageTag("ru"))
            val absent = attendanceFlag == "нб" || attendanceFlag == "н/б"
            val isFinal = obj.bool("isFinal") ?: obj.bool("is_final") ?: false
            val note = obj.str("task") ?: obj.str("note") ?: if (isFinal) "Итоговая отметка" else ""
            if (dateRaw.isEmpty() && normalized == null && !absent && note.isEmpty()) {
                return@mapNotNull null
            }
            EiosMarkEntry(
                dateRaw = dateRaw,
                isoDate = iso,
                grade = normalized?.first,
                numericGrade = normalized?.second,
                absent = absent,
                note = note,
                isFinal = isFinal,
            )
        }

        val cleanHistoryPairs = buildList {
            val rawGrades = item.arr("grades")
            if (rawGrades != null && rawGrades.isNotEmpty()) {
                for (g in rawGrades) {
                    normalizeEiosMark(g.rawMarkText())?.let(::add)
                }
            }
            if (isEmpty()) {
                val gradesStr = item.str("grades_str")
                if (gradesStr != null) {
                    for (token in gradesStr.split(',')) {
                        normalizeEiosMark(token)?.let(::add)
                    }
                }
            }
            if (isEmpty() && markEntries.isNotEmpty()) {
                for (entry in markEntries) {
                    val label = entry.grade ?: continue
                    add(label to entry.numericGrade)
                }
            }
        }

        val rawGpaNum = item.dbl("gpa")?.takeIf { it > 0.0 }
            ?: item.str("gpa")?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it > 0.0 }
            ?: item.dbl("average")?.takeIf { it > 0.0 }
            ?: item.str("average")?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it > 0.0 }
        val numericAvg = rawGpaNum ?: run {
            val nums = cleanHistoryPairs.mapNotNull { it.second }
            if (nums.isNotEmpty()) nums.average() else null
        }
        val avgText = numericAvg?.let(::formatDoubleRu) ?: "-"
        val history = cleanHistoryPairs.map { it.first }

        EiosGrade(
            subject = name,
            teacher = teacher,
            average = avgText,
            latest = history.lastOrNull(),
            missedHours = missed,
            history = history,
            numericAverage = numericAvg,
            marks = markEntries,
            roomId = roomId,
            hasDebts = hasDebts,
        )
    }

    val recentGrades = dataObj.arr("recent_grades").orEmpty().mapNotNull { elem ->
        val obj = elem as? JsonObject ?: return@mapNotNull null
        val subject = obj.str("disc") ?: obj.str("subject") ?: obj.str("discipline") ?: return@mapNotNull null
        val normalized = normalizeEiosMark(obj.str("grade")) ?: return@mapNotNull null
        val rawType = obj.str("type").orEmpty()
        val type = if (rawType.equals("оценка", ignoreCase = true)) "" else rawType
        val dateRaw = obj.str("date").orEmpty()
        val parsedDate = parseRussianOrLooseIsoDate(dateRaw)
        val dateShort = if (parsedDate != null) {
            "${parsedDate.dayOfMonth} ${ruMonthsShort[parsedDate.monthValue - 1]}"
        } else {
            dateRaw.ifEmpty { "Без даты" }
        }
        val dateLabel = if (parsedDate != null) {
            "${parsedDate.dayOfMonth} ${ruMonthsGenitive[parsedDate.monthValue - 1]} ${parsedDate.year}"
        } else {
            dateRaw.ifEmpty { "Без даты" }
        }
        EiosRecentGrade(
            subject = subject,
            type = type,
            grade = normalized.first,
            numericGrade = normalized.second,
            dateRaw = dateRaw,
            dateShort = dateShort,
            dateLabel = dateLabel,
            teacher = obj.str("teacher").orEmpty(),
            isNew = obj.bool("is_new") ?: false,
        )
    }

    val debts = dataObj.arr("debts").orEmpty().mapNotNull { elem ->
        when (elem) {
            is JsonPrimitive -> elem.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.let {
                EiosDebt(subject = it, title = "Академическая задолженность", reason = "")
            }
            is JsonObject -> {
                val subject = elem.str("discipline") ?: elem.str("subject") ?: elem.str("name") ?: return@mapNotNull null
                val title = elem.str("title") ?: elem.str("task") ?: "Задолженность"
                val reason = elem.str("reason") ?: elem.str("status") ?: elem.str("description").orEmpty()
                EiosDebt(subject = subject, title = title, reason = reason)
            }
            else -> null
        }
    }

    val ratingObj = dataObj.obj("rating")
    val groupRank = ratingObj?.int("rank")?.takeIf { it > 0 }
    val groupTotal = ratingObj?.int("total")?.takeIf { it > 0 }

    return EiosDataParsed(
        linked = true,
        fullName = root.str("fullName") ?: dataObj.str("full_name"),
        group = root.str("group") ?: dataObj.str("group"),
        gpa = gpaText,
        gpaProgress = gpaProgress,
        attendancePct = attendance,
        missedHours = missedHours,
        grades = grades,
        recentGrades = recentGrades,
        debts = debts,
        groupRank = groupRank,
        groupTotal = groupTotal,
        curator = root.str("curator") ?: dataObj.str("curator"),
        course = root.str("course") ?: dataObj.str("course"),
        specialty = root.str("spec") ?: root.str("specialty") ?: dataObj.str("spec"),
    )
}

/**
 * Truncates long task bodies on a sentence, line, or word boundary without
 * cutting inside a word (avoids broken titles like "на тр").
 */
fun truncateAtWordBoundary(raw: String, maxChars: Int = 64): String {
    val firstLine = raw.lineSequence()
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() }
        ?: return ""
    if (firstLine.length <= maxChars) return firstLine
    val head = firstLine.take(maxChars)
    val sentenceEnd = listOf(head.lastIndexOf('.'), head.lastIndexOf('!'), head.lastIndexOf('?')).maxOrNull() ?: -1
    if (sentenceEnd >= maxChars / 2) {
        return head.substring(0, sentenceEnd + 1).trim()
    }
    val wordEnd = head.lastIndexOf(' ')
    val clipped = if (wordEnd >= maxChars / 3) head.substring(0, wordEnd).trimEnd(',', ';', ':', '-') else head.trim()
    return "$clipped..."
}

private val bareDateTitleRegex = Regex("""^\d{1,2}[./-]\d{1,2}(?:[./-]\d{2,4})?\.?$""")

fun resolveReadableTaskTitle(title: String, description: String, subject: String): String {
    val cleanTitle = title.trim()
    if (cleanTitle.isNotEmpty() && !bareDateTitleRegex.matches(cleanTitle)) return cleanTitle
    val fromBody = truncateAtWordBoundary(description, maxChars = 64)
    if (fromBody.isNotEmpty() && !bareDateTitleRegex.matches(fromBody)) return fromBody
    return subject.ifBlank { cleanTitle.ifBlank { "Задание ЭИОС" } }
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
        val rawTitle = item.str("title")
        val title = when {
            !rawTitle.isNullOrBlank() -> truncateAtWordBoundary(rawTitle, 96)
            body.isNotBlank() -> truncateAtWordBoundary(body, 64)
            else -> "Задание"
        }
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

fun parseEiosChatThreadObject(item: JsonObject, fallbackIndex: Int = 0): EiosChatThread? {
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
    val id = numericId?.toString() ?: item.str("id") ?: "thread_$fallbackIndex"
    val kind = item.str("kind").orEmpty()
    val peerId = item.long("peerId") ?: item.long("peer_id")
    val peerRole = item.str("peerRole") ?: item.str("peer_role")
    val peerGroup = item.str("peerGroup") ?: item.str("peer_group")
    return EiosChatThread(
        id = id,
        title = title,
        preview = preview,
        timeLabel = formatUnixTime(ts),
        unread = unread,
        initials = initialsFromTitle(title),
        numericId = numericId,
        peerId = peerId,
        peerRole = peerRole,
        peerGroup = peerGroup,
        isGroup = kind.equals("group", ignoreCase = true),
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
        parseEiosChatThreadObject(item, idx)
    }
}

fun parseEiosChatPeersJson(root: JsonObject): EiosChatPeersPage {
    if (root.bool("linked") == false) return EiosChatPeersPage(emptyList(), false)
    val dataObj = root.obj("data") ?: root
    val list: JsonArray = dataObj.arr("peers")
        ?: root.arr("peers")
        ?: (root["data"] as? JsonArray)
        ?: return EiosChatPeersPage(emptyList(), false)
    val truncated = dataObj.bool("truncated") ?: root.bool("truncated") ?: false
    val peers = list.mapNotNull { elem ->
        val item = elem as? JsonObject ?: return@mapNotNull null
        val id = item.long("id") ?: return@mapNotNull null
        val name = item.str("name") ?: item.str("fullName") ?: item.str("title") ?: return@mapNotNull null
        val group = item.str("group") ?: item.str("groupName")
        val role = item.str("role")
        val online = item.bool("online") ?: false
        EiosChatPeer(
            id = id,
            name = name,
            group = group,
            role = role,
            online = online,
        )
    }
    return EiosChatPeersPage(peers = peers, truncated = truncated)
}

fun filterPeersLocally(peers: List<EiosChatPeer>, query: String): List<EiosChatPeer> {
    val clean = query.trim()
    if (clean.isEmpty()) return peers
    return peers.filter { peer ->
        peer.name.contains(clean, ignoreCase = true) ||
            peer.group.orEmpty().contains(clean, ignoreCase = true) ||
            peer.role.orEmpty().contains(clean, ignoreCase = true)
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
        parseChatMessage(item, id, apiBaseUrl)
    }
}

private fun parseChatMessage(item: JsonObject, id: Long, apiBaseUrl: String): EiosChatMessage {
    val deleted = item.bool("deleted") ?: false
    val isMine = item.bool("mine") ?: item.bool("isMine") ?: false
    return EiosChatMessage(
        id = id,
        senderName = if (isMine) "Вы" else item.str("senderName") ?: item.str("authorName") ?: "Собеседник",
        text = if (deleted) "Сообщение удалено" else item.str("body").orEmpty(),
        timeLabel = formatUnixTime(item.long("createdAt") ?: item.long("created_at")),
        isMine = isMine,
        deleted = deleted,
        files = if (deleted) emptyList() else parseAttachmentList(
            array = item.arr("files"),
            baseUrl = apiBaseUrl,
            endpoint = "api/eios/chat/file",
            idParam = "fileId",
        ),
    )
}

/** Do not use generated positional IDs as pagination cursors or invent metadata. */
fun parseEiosChatPageJson(
    root: JsonObject,
    apiBaseUrl: String = BuildConfig.API_BASE_URL,
): EiosChatPage? {
    if (root.bool("linked") == false || root.str("status")?.let { it != "ok" } == true) return null
    val payload = root.obj("data") ?: root
    val list = payload.arr("messages") ?: root.arr("messages") ?: (root["data"] as? JsonArray) ?: return null
    val messages = list.mapNotNull { element ->
        val item = element as? JsonObject ?: return@mapNotNull null
        val id = item.long("id")?.takeIf { it > 0 } ?: return@mapNotNull null
        parseChatMessage(item, id, apiBaseUrl)
    }.associateBy { it.id }.values.sortedBy { it.id }
    val pinned = payload.obj("pinned")?.let { item ->
        item.long("id")?.takeIf { it > 0 }?.let { parseChatMessage(item, it, apiBaseUrl) }
    }?.takeUnless { it.deleted }
    return EiosChatPage(messages = messages, hasMore = payload.bool("hasMore") == true, pinned = pinned)
}

/**
 * Loads and mutates real EIOS data through `/api/eios/...`.
 * Secondary sections soft-fail independently so grades stay visible even if
 * one upstream EIOS endpoint is temporarily slow or unavailable.
 */
fun parseEiosRoomsJson(root: JsonObject): List<EiosRoom> {
    if (root.bool("linked") == false) return emptyList()
    val list = root.arr("rooms") ?: root.obj("data")?.arr("rooms") ?: return emptyList()
    return list.mapNotNull { elem ->
        val item = elem as? JsonObject ?: return@mapNotNull null
        val id = item.long("id") ?: return@mapNotNull null
        val subject = item.str("subject") ?: item.str("title") ?: "Предмет"
        val teachers = item.str("teachers") ?: item.str("teacher").orEmpty()
        val postsCount = item.int("postsCount") ?: item.int("posts_count") ?: 0
        val lastPostAt = item.long("lastPostAt") ?: item.long("last_post_at")
        EiosRoom(
            id = id,
            subject = subject,
            teachers = teachers,
            postsCount = postsCount,
            lastPostAt = lastPostAt,
        )
    }.sortedWith(compareByDescending<EiosRoom> { it.lastPostAt ?: 0L }.thenBy { it.subject.lowercase() })
}

fun parseEiosRoomPostsJson(
    root: JsonObject,
    roomId: Long,
    apiBaseUrl: String = BuildConfig.API_BASE_URL,
): List<EiosRoomPost> {
    val list = root.arr("posts") ?: root.obj("data")?.arr("posts") ?: return emptyList()
    return list.mapNotNull { elem ->
        val item = elem as? JsonObject ?: return@mapNotNull null
        val id = item.long("id") ?: return@mapNotNull null
        val body = item.str("body") ?: item.str("text").orEmpty()
        val rawTitle = item.str("title")
        val title = when {
            !rawTitle.isNullOrBlank() -> rawTitle
            body.isNotBlank() -> truncateAtWordBoundary(body, 72)
            else -> "Публикация #$id"
        }
        val author = item.str("authorName") ?: item.str("author").orEmpty()
        val lessonDate = item.str("lessonDate") ?: item.str("lesson_date")
        val deadlineTs = item.long("deadlineAt") ?: item.long("deadline_ts")
        val deadlineLabel = item.str("deadlineStr") ?: formatUnixTime(deadlineTs).ifEmpty { null }
        val files = parseAttachmentList(
            array = item.arr("files"),
            baseUrl = apiBaseUrl,
            endpoint = "api/eios/download",
            idParam = "file_id",
        )
        val answerObj = item.obj("answer") ?: item.obj("studentAnswer")
        val answer = answerObj?.let { ans ->
            val ansFiles = parseAttachmentList(
                array = ans.arr("files"),
                baseUrl = apiBaseUrl,
                endpoint = "api/eios/download",
                idParam = "file_id",
            )
            EiosRoomAnswer(
                id = ans.str("id") ?: "ans_$id",
                body = ans.str("body") ?: ans.str("text").orEmpty(),
                mark = ans.str("mark")?.let { normalizeEiosMark(it)?.first }
                    ?: ans.str("grade")?.let { normalizeEiosMark(it)?.first },
                status = ans.str("status"),
                files = ansFiles,
            )
        }
        EiosRoomPost(
            id = id,
            roomId = roomId,
            title = title,
            body = body,
            author = author,
            lessonDate = lessonDate,
            deadlineLabel = deadlineLabel,
            deadlineTs = deadlineTs,
            hasDeadline = deadlineTs != null && deadlineTs > 0L || !deadlineLabel.isNullOrBlank(),
            files = files,
            answer = answer,
        )
    }
}

class EiosRepository(
    private val api: ZifraApi,
    private val tokenProvider: () -> String?,
    private val apiBaseUrl: String = BuildConfig.API_BASE_URL,
) {
    private val sessionCacheLock = Any()
    private var cacheToken: String? = null
    private var cacheGeneration = 0L
    private data class SessionStamp(val token: String, val generation: Long)
    private val roomPostsCache = mutableMapOf<Long, List<EiosRoomPost>>()
    private var cachedSnapshot: EiosSnapshot? = null
    private val _snapshotFlow = MutableStateFlow<EiosSnapshot?>(null)
    val snapshotFlow: StateFlow<EiosSnapshot?> = _snapshotFlow.asStateFlow()
    private var cachedPeersPage: EiosChatPeersPage? = null
    private var cachedPeersAtMs: Long = 0L

    fun currentAccessToken(): String? = tokenProvider()?.takeIf(String::isNotBlank)

    /** All session-tagged caches and their identity are read/written under the same lock. */
    private fun resetCacheLocked(token: String? = null) {
        cachedSnapshot = null
        _snapshotFlow.value = null
        cachedPeersPage = null
        cachedPeersAtMs = 0L
        roomPostsCache.clear()
        cacheToken = token
        cacheGeneration++
    }

    private fun activeSessionLocked(): SessionStamp? {
        val token = currentAccessToken()
        if (cacheToken != token) resetCacheLocked(token)
        return token?.let { SessionStamp(it, cacheGeneration) }
    }

    private fun captureSession(): SessionStamp? = synchronized(sessionCacheLock) {
        activeSessionLocked()
    }

    private fun isCurrentSession(session: SessionStamp): Boolean = synchronized(sessionCacheLock) {
        activeSessionLocked() == session
    }

    /** Never expose or repopulate cached private data from an obsolete request. */
    private fun <T> withCurrentSession(session: SessionStamp, action: () -> T): T? = synchronized(sessionCacheLock) {
        if (activeSessionLocked() != session) null else action()
    }

    fun cachedSnapshotOrNull(): EiosSnapshot? = synchronized(sessionCacheLock) {
        if (activeSessionLocked() == null) null else cachedSnapshot
    }

    fun clearSessionCache() {
        synchronized(sessionCacheLock) { resetCacheLocked() }
    }

    private fun obsoleteJournal(): EiosLoadResult.Error = EiosLoadResult.Error("Сессия изменилась. Откройте ЭИОС заново.")

    private fun obsoleteAction(): EiosActionResult.Error = EiosActionResult.Error("Сессия изменилась. Откройте раздел заново.")

    /** Fast first stage: fetches only `/api/eios/data` so Grades & charts render immediately. */
    suspend fun loadGradesStage(force: Boolean = false): EiosLoadResult {
        val session = captureSession() ?: return EiosLoadResult.NotAuthenticated
        val token = session.token
        return try {
            val dataResp = api.eiosData(token, if (force) "1" else "0")
            if (!isCurrentSession(session)) return obsoleteJournal()
            if (!dataResp.isSuccessful) {
                return dataResp.apiProblem().toJournalFailure()
            }
            val dataBody = dataResp.body()
                ?: return EiosLoadResult.Error("Сервер вернул пустой ответ журнала.")
            val phoneOffline = dataBody.bool("phone_offline") ?: false
            val parsedData = parseEiosDataJson(dataBody)
            if (!parsedData.linked) {
                val unlinked = EiosSnapshot(linked = false)
                return withCurrentSession(session) {
                    cachedSnapshot = unlinked
                    _snapshotFlow.value = unlinked
                    EiosLoadResult.Success(unlinked)
                } ?: obsoleteJournal()
            }
            val merged = withCurrentSession(session) {
                val existing = cachedSnapshot?.takeIf { it.linked }
                (existing ?: EiosSnapshot(linked = true)).copy(
                    linked = true,
                    fullName = parsedData.fullName,
                    group = parsedData.group,
                    gpa = parsedData.gpa,
                    gpaProgress = parsedData.gpaProgress,
                    attendancePct = parsedData.attendancePct,
                    missedHours = parsedData.missedHours,
                    grades = parsedData.grades,
                    recentGrades = parsedData.recentGrades,
                    debts = parsedData.debts,
                    groupRank = parsedData.groupRank,
                    groupTotal = parsedData.groupTotal,
                    curator = parsedData.curator,
                    course = parsedData.course,
                    specialty = parsedData.specialty,
                    phoneOffline = phoneOffline,
                ).also {
                    cachedSnapshot = it
                    _snapshotFlow.value = it
                }
            } ?: return obsoleteJournal()
            EiosLoadResult.Success(merged)
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            EiosLoadResult.Error("Нет соединения с сервером ЭИОС. Проверьте интернет.")
        } catch (_: Throwable) {
            EiosLoadResult.Error("Не удалось обработать данные ЭИОС.")
        }
    }

    suspend fun loadDeadlinesStage(): EiosSnapshot? {
        val session = captureSession() ?: return null
        val token = session.token
        return runCatching {
            val tasksBody = api.eiosDeadlines(token).takeIf { it.isSuccessful }?.body()
            val tasks = tasksBody?.let { parseEiosDeadlinesJson(it, apiBaseUrl = apiBaseUrl) }
            withCurrentSession(session) {
                val current = cachedSnapshot ?: return@withCurrentSession null
                current.copy(
                    tasks = tasks ?: current.tasks,
                    tasksAvailable = tasks != null || current.tasks.isNotEmpty(),
                ).also {
                    cachedSnapshot = it
                    _snapshotFlow.value = it
                }
            }
        }.getOrElse { if (it is CancellationException) throw it else null }
    }

    suspend fun loadRoomsStage(): EiosSnapshot? {
        val session = captureSession() ?: return null
        val token = session.token
        return runCatching {
            val roomsBody = api.eiosRooms(token).takeIf { it.isSuccessful }?.body()
            val rooms = roomsBody?.let(::parseEiosRoomsJson)
            withCurrentSession(session) {
                val current = cachedSnapshot ?: return@withCurrentSession null
                current.copy(
                    rooms = rooms ?: current.rooms,
                    roomsAvailable = rooms != null || current.rooms.isNotEmpty(),
                ).also {
                    cachedSnapshot = it
                    _snapshotFlow.value = it
                }
            }
        }.getOrElse { if (it is CancellationException) throw it else null }
    }

    suspend fun loadTasksAndRoomsStage(): EiosSnapshot? {
        val session = captureSession() ?: return null
        val token = session.token
        return runCatching {
            coroutineScope {
                val deadlinesDeferred = async { runCatching { api.eiosDeadlines(token) }.getOrNull() }
                val roomsDeferred = async { runCatching { api.eiosRooms(token) }.getOrNull() }
                val tasksBody = deadlinesDeferred.await()?.takeIf { it.isSuccessful }?.body()
                val roomsBody = roomsDeferred.await()?.takeIf { it.isSuccessful }?.body()
                val tasks = tasksBody?.let { parseEiosDeadlinesJson(it, apiBaseUrl = apiBaseUrl) }
                val rooms = roomsBody?.let(::parseEiosRoomsJson)
                withCurrentSession(session) {
                    val current = cachedSnapshot ?: return@withCurrentSession null
                    current.copy(
                        tasks = tasks ?: current.tasks,
                        rooms = rooms ?: current.rooms,
                        tasksAvailable = tasks != null || current.tasks.isNotEmpty(),
                        roomsAvailable = rooms != null || current.rooms.isNotEmpty(),
                    ).also {
                        cachedSnapshot = it
                        _snapshotFlow.value = it
                    }
                }
            }
        }.getOrElse { if (it is CancellationException) throw it else null }
    }

    suspend fun loadCoursesStage(): EiosSnapshot? {
        val session = captureSession() ?: return null
        val token = session.token
        return runCatching {
            val coursesBody = api.eiosCourses(token).takeIf { it.isSuccessful }?.body()
            val courses = coursesBody?.let(::parseEiosCoursesJson)
            withCurrentSession(session) {
                val current = cachedSnapshot ?: return@withCurrentSession null
                current.copy(
                    courses = courses ?: current.courses,
                    coursesAvailable = courses != null || current.courses.isNotEmpty(),
                ).also {
                    cachedSnapshot = it
                    _snapshotFlow.value = it
                }
            }
        }.getOrElse { if (it is CancellationException) throw it else null }
    }

    suspend fun loadChatThreadsStage(sync: Boolean = false): EiosSnapshot? {
        val session = captureSession() ?: return null
        val token = session.token
        return runCatching {
            val threadsResp = api.eiosChatThreads(token, if (sync) "1" else null)
            val threadsBody = threadsResp.takeIf { it.isSuccessful }?.body()
            val threads = threadsBody?.let(::parseEiosChatThreadsJson)
            withCurrentSession(session) {
                val current = cachedSnapshot ?: return@withCurrentSession null
                current.copy(
                    threads = threads ?: current.threads,
                    chatAvailable = threads != null || current.threads.isNotEmpty(),
                ).also {
                    cachedSnapshot = it
                    _snapshotFlow.value = it
                }
            }
        }.getOrElse { if (it is CancellationException) throw it else null }
    }

    suspend fun loadChatPeers(query: String = "", force: Boolean = false): EiosActionResult<EiosChatPeersPage> {
        val session = captureSession() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        val token = session.token
        val cleanQuery = query.trim()
        val nowMs = System.currentTimeMillis()
        val cached = withCurrentSession(session) {
            cachedPeersPage?.takeIf { !force && (nowMs - cachedPeersAtMs) in 0L until 120_000L }
        }
        if (cached != null) {
            if (cleanQuery.isEmpty()) {
                return EiosActionResult.Success(cached)
            }
            if (!cached.truncated) {
                return EiosActionResult.Success(
                    EiosChatPeersPage(
                        peers = filterPeersLocally(cached.peers, cleanQuery),
                        truncated = false,
                    ),
                )
            }
        }
        return try {
            if (!isCurrentSession(session)) return obsoleteAction()
            val resp = api.eiosChatPeers(token, cleanQuery.ifEmpty { null })
            if (!isCurrentSession(session)) return obsoleteAction()
            val body = resp.body()
            if (!resp.isSuccessful || body == null) {
                EiosActionResult.Error(apiError(resp, "Не удалось загрузить собеседников (код ${resp.code()})."))
            } else {
                val parsed = parseEiosChatPeersJson(body)
                withCurrentSession(session) {
                    if (cleanQuery.isEmpty()) {
                        cachedPeersPage = parsed
                        cachedPeersAtMs = nowMs
                    }
                    EiosActionResult.Success(parsed)
                } ?: obsoleteAction()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            EiosActionResult.Error("Нет соединения с сервером.")
        } catch (_: Throwable) {
            EiosActionResult.Error("Не удалось загрузить список собеседников.")
        }
    }

    suspend fun openChatWithPeer(peerId: Long): EiosActionResult<EiosChatThread> {
        if (peerId <= 0L) return EiosActionResult.Error("Некорректный ID собеседника.")
        val session = captureSession() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        return openChatWithPeer(peerId, session)
    }

    private suspend fun openChatWithPeer(peerId: Long, session: SessionStamp): EiosActionResult<EiosChatThread> {
        if (peerId <= 0L) return EiosActionResult.Error("Некорректный ID собеседника.")
        val token = session.token
        val existing = withCurrentSession(session) {
            cachedSnapshot?.threads?.firstOrNull { it.peerId == peerId }
        }
        if (existing != null) {
            return EiosActionResult.Success(existing)
        }
        return try {
            if (!isCurrentSession(session)) return obsoleteAction()
            val resp = api.eiosChatOpen(token, EiosChatOpenRequest(peerId = peerId))
            if (!isCurrentSession(session)) return obsoleteAction()
            val body = resp.body()
            if (!resp.isSuccessful || body == null) {
                return EiosActionResult.Error(apiError(resp, "Не удалось открыть чат (код ${resp.code()})."))
            }
            val dataObj = body.obj("data") ?: body
            val threadObj = dataObj.obj("thread") ?: dataObj
            val parsed = parseEiosChatThreadObject(threadObj)
                ?: return EiosActionResult.Error("Сервер не вернул данные диалога.")
            withCurrentSession(session) {
                cachedSnapshot?.let { snap ->
                    val mergedThreads = listOf(parsed) + snap.threads.filterNot { it.id == parsed.id }
                    cachedSnapshot = snap.copy(threads = mergedThreads, chatAvailable = true)
                    _snapshotFlow.value = cachedSnapshot
                }
                EiosActionResult.Success(parsed)
            } ?: obsoleteAction()
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            EiosActionResult.Error("Нет соединения с сервером.")
        } catch (_: Throwable) {
            EiosActionResult.Error("Не удалось открыть диалог.")
        }
    }

    suspend fun openChatByTeacherName(name: String): EiosActionResult<EiosChatThread> {
        val clean = name.trim()
        if (clean.length < 2) return EiosActionResult.Error("Имя преподавателя не указано.")
        val session = captureSession() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        return when (val peersRes = loadChatPeers(clean)) {
            is EiosActionResult.Error -> peersRes
            is EiosActionResult.Success -> {
                val exact = peersRes.value.peers.filter {
                    it.name.trim().equals(clean, ignoreCase = true)
                }
                val candidate = when {
                    exact.size == 1 -> exact.first()
                    peersRes.value.peers.size == 1 -> peersRes.value.peers.first()
                    else -> return EiosActionResult.Error("Выберите преподавателя в списке «Кому можно написать».")
                }
                openChatWithPeer(candidate.id, session)
            }
        }
    }

    suspend fun loadSnapshot(force: Boolean = false): EiosLoadResult {
        val session = captureSession() ?: return EiosLoadResult.NotAuthenticated
        val token = session.token
        return try {
            coroutineScope {
                val dataResp = api.eiosData(token, if (force) "1" else "0")
                if (!isCurrentSession(session)) return@coroutineScope obsoleteJournal()
                if (!dataResp.isSuccessful) {
                    return@coroutineScope dataResp.apiProblem().toJournalFailure()
                }
                val dataBody = dataResp.body()
                    ?: return@coroutineScope EiosLoadResult.Error("Сервер вернул пустой ответ журнала.")
                val phoneOffline = dataBody.bool("phone_offline") ?: false
                val parsedData = parseEiosDataJson(dataBody)
                if (!parsedData.linked) {
                    return@coroutineScope withCurrentSession(session) {
                        EiosLoadResult.Success(EiosSnapshot(linked = false))
                    } ?: obsoleteJournal()
                }

                if (!isCurrentSession(session)) return@coroutineScope obsoleteJournal()
                // A failed or unlinked primary request must not fan out into four more requests.
                val deadlinesDeferred = async { runCatching { api.eiosDeadlines(token) }.getOrNull() }
                val coursesDeferred = async { runCatching { api.eiosCourses(token) }.getOrNull() }
                val threadsDeferred = async { runCatching { api.eiosChatThreads(token) }.getOrNull() }
                val roomsDeferred = async { runCatching { api.eiosRooms(token) }.getOrNull() }
                val deadlinesResp = deadlinesDeferred.await()
                val coursesResp = coursesDeferred.await()
                val threadsResp = threadsDeferred.await()
                val roomsResp = roomsDeferred.await()
                if (!isCurrentSession(session)) return@coroutineScope obsoleteJournal()

                val tasksBody = deadlinesResp?.takeIf { it.isSuccessful }?.body()
                val coursesBody = coursesResp?.takeIf { it.isSuccessful }?.body()
                val threadsBody = threadsResp?.takeIf { it.isSuccessful }?.body()
                val roomsBody = roomsResp?.takeIf { it.isSuccessful }?.body()

                val snapshot = EiosSnapshot(
                    linked = true,
                    fullName = parsedData.fullName,
                    group = parsedData.group,
                    gpa = parsedData.gpa,
                    gpaProgress = parsedData.gpaProgress,
                    attendancePct = parsedData.attendancePct,
                    missedHours = parsedData.missedHours,
                    grades = parsedData.grades,
                    recentGrades = parsedData.recentGrades,
                    debts = parsedData.debts,
                    groupRank = parsedData.groupRank,
                    groupTotal = parsedData.groupTotal,
                    curator = parsedData.curator,
                    course = parsedData.course,
                    specialty = parsedData.specialty,
                    phoneOffline = phoneOffline,
                    tasks = if (tasksBody != null) {
                        parseEiosDeadlinesJson(tasksBody, apiBaseUrl = apiBaseUrl)
                    } else {
                        emptyList()
                    },
                    courses = if (coursesBody != null) parseEiosCoursesJson(coursesBody) else emptyList(),
                    threads = if (threadsBody != null) parseEiosChatThreadsJson(threadsBody) else emptyList(),
                    rooms = if (roomsBody != null) parseEiosRoomsJson(roomsBody) else emptyList(),
                    tasksAvailable = tasksBody != null,
                    coursesAvailable = coursesBody != null,
                    chatAvailable = threadsBody != null,
                    roomsAvailable = roomsBody != null,
                )
                withCurrentSession(session) { EiosLoadResult.Success(snapshot) } ?: obsoleteJournal()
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
                EiosActionResult.Error(apiError(resp, "Не удалось загрузить сообщения (код ${resp.code()})."))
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

    suspend fun loadChatPage(threadId: Long, before: Long? = null): EiosActionResult<EiosChatPage> {
        if (threadId <= 0 || (before != null && before <= 0)) {
            return EiosActionResult.Error("Некорректный идентификатор чата или сообщения.")
        }
        val session = captureSession() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        return try {
            val resp = api.eiosChatMessages(session.token, threadId, before = before)
            if (!isCurrentSession(session)) return obsoleteAction()
            val body = resp.body()
            if (!resp.isSuccessful || body == null) {
                EiosActionResult.Error(apiError(resp, "Не удалось загрузить сообщения (код ${resp.code()})."))
            } else {
                val page = parseEiosChatPageJson(body, apiBaseUrl)
                withCurrentSession(session) {
                    if (page == null) EiosActionResult.Error("Не удалось обработать сообщения.")
                    else EiosActionResult.Success(page)
                } ?: obsoleteAction()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            if (isCurrentSession(session)) EiosActionResult.Error("Нет соединения с сервером.") else obsoleteAction()
        } catch (_: Throwable) {
            if (isCurrentSession(session)) EiosActionResult.Error("Не удалось загрузить сообщения.") else obsoleteAction()
        }
    }

    suspend fun sendChatMessage(
        threadId: Long,
        bodyText: String,
        fileIds: List<Long> = emptyList(),
    ): EiosActionResult<Unit> {
        val clean = bodyText.trim()
        val cleanFiles = fileIds.filter { it > 0L }.distinct()
        if (clean.isEmpty() && cleanFiles.isEmpty()) {
            return EiosActionResult.Error("Сообщение не может быть пустым.")
        }
        val token = currentAccessToken() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        return try {
            val resp = api.eiosChatSend(
                token,
                EiosChatSendRequest(threadId = threadId, body = clean, fileIds = cleanFiles),
            )
            if (resp.isSuccessful) {
                EiosActionResult.Success(Unit)
            } else {
                EiosActionResult.Error(apiError(resp, "Не удалось отправить сообщение (код ${resp.code()})."))
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            EiosActionResult.Error("Нет соединения с сервером.")
        } catch (_: Throwable) {
            EiosActionResult.Error("Ошибка отправки сообщения.")
        }
    }

    suspend fun uploadChatFile(
        threadId: Long,
        fileName: String,
        bytes: ByteArray,
        mimeType: String = "application/octet-stream",
    ): EiosActionResult<EiosUploadedFile> {
        if (threadId <= 0L) return EiosActionResult.Error("Некорректный ID чата.")
        if (bytes.isEmpty()) return EiosActionResult.Error("Выбранный файл пустой.")
        if (bytes.size > MAX_CHAT_UPLOAD_BYTES) {
            return EiosActionResult.Error("Файл превышает лимит 25 МБ.")
        }
        val token = currentAccessToken() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        val cleanName = fileName.trim().substringAfterLast('/').substringAfterLast('\\').ifBlank { "file.bin" }
        val safeMime = mimeType.trim().toMediaTypeOrNull() ?: "application/octet-stream".toMediaType()
        return try {
            val threadBody = threadId.toString().toRequestBody("text/plain".toMediaType())
            val filePart = MultipartBody.Part.createFormData("file", cleanName, bytes.toRequestBody(safeMime))
            val resp = api.eiosChatUploadFile(token, threadBody, filePart)
            val body = resp.body()
            if (!resp.isSuccessful || body == null) {
                return EiosActionResult.Error(apiError(resp, "Не удалось загрузить файл (код ${resp.code()})."))
            }
            val fileObj = (body["file"] as? JsonObject) ?: body
            val id = fileObj["id"]?.jsonPrimitive?.longOrNull
                ?: fileObj["file_id"]?.jsonPrimitive?.longOrNull
                ?: return EiosActionResult.Error(
                    body["message"]?.jsonPrimitive?.contentOrNull ?: "Сервер не вернул ID загруженного файла.",
                )
            val serverName = decodeAttachmentName(fileObj["name"]?.jsonPrimitive?.contentOrNull)
                .takeIf(String::isNotBlank) ?: cleanName
            EiosActionResult.Success(EiosUploadedFile(id = id, name = serverName))
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            EiosActionResult.Error("Нет соединения с сервером.")
        } catch (_: Throwable) {
            EiosActionResult.Error("Ошибка загрузки файла.")
        }
    }

    suspend fun markChatRead(threadId: Long) {
        val token = currentAccessToken() ?: return
        runCatching { api.eiosChatRead(token, EiosChatReadRequest(threadId = threadId)) }
    }

    suspend fun uploadTaskFile(
        roomId: Long,
        fileName: String,
        bytes: ByteArray,
        mimeType: String = "application/octet-stream",
    ): EiosActionResult<EiosUploadedFile> {
        if (roomId <= 0L) return EiosActionResult.Error("Некорректный ID комнаты.")
        if (bytes.isEmpty()) return EiosActionResult.Error("Выбранный файл пустой.")
        if (bytes.size > MAX_TASK_UPLOAD_BYTES) {
            return EiosActionResult.Error("Файл превышает лимит 20 МБ.")
        }
        val token = currentAccessToken() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        val cleanName = fileName.trim().substringAfterLast('/').substringAfterLast('\\').ifBlank { "file.bin" }
        val safeMime = mimeType.trim().toMediaTypeOrNull() ?: "application/octet-stream".toMediaType()
        return try {
            val roomBody = roomId.toString().toRequestBody("text/plain".toMediaType())
            val filePart = MultipartBody.Part.createFormData("file", cleanName, bytes.toRequestBody(safeMime))
            val resp = api.eiosUploadFile(token, roomBody, filePart)
            val body = resp.body()
            if (!resp.isSuccessful || body == null) {
                return EiosActionResult.Error(apiError(resp, "Не удалось загрузить файл (код ${resp.code()})."))
            }
            val fileObj = (body["file"] as? JsonObject) ?: body
            val id = fileObj["id"]?.jsonPrimitive?.longOrNull
                ?: fileObj["file_id"]?.jsonPrimitive?.longOrNull
                ?: return EiosActionResult.Error(
                    body["message"]?.jsonPrimitive?.contentOrNull ?: "Сервер не вернул ID загруженного файла.",
                )
            val serverName = fileObj["name"]?.jsonPrimitive?.contentOrNull?.takeIf(String::isNotBlank) ?: cleanName
            EiosActionResult.Success(EiosUploadedFile(id = id, name = serverName))
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            EiosActionResult.Error("Нет соединения с сервером.")
        } catch (_: Throwable) {
            EiosActionResult.Error("Ошибка загрузки файла.")
        }
    }

    suspend fun submitTaskAnswer(
        postId: Long,
        bodyText: String,
        fileIds: List<Long> = emptyList(),
    ): EiosActionResult<Unit> {
        val clean = bodyText.trim()
        val cleanFiles = fileIds.filter { it > 0L }.distinct()
        if (clean.isEmpty() && cleanFiles.isEmpty()) {
            return EiosActionResult.Error("Введите текст ответа или прикрепите файл.")
        }
        val token = currentAccessToken() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        return try {
            val resp = api.eiosSubmitAnswer(
                token,
                EiosAnswerRequest(postId = postId, body = clean, fileIds = cleanFiles),
            )
            if (resp.isSuccessful) {
                EiosActionResult.Success(Unit)
            } else {
                EiosActionResult.Error(apiError(resp, "Не удалось отправить ответ (код ${resp.code()})."))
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
                EiosActionResult.Error(apiError(resp, "Не удалось загрузить материалы курса (код ${resp.code()})."))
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

    suspend fun loadRoomPosts(roomId: Long, force: Boolean = false): EiosActionResult<List<EiosRoomPost>> {
        val session = captureSession() ?: return EiosActionResult.Error("Требуется вход в аккаунт.")
        val token = session.token
        if (!force) {
            withCurrentSession(session) { roomPostsCache[roomId] }?.let { return EiosActionResult.Success(it) }
        }
        return try {
            if (!isCurrentSession(session)) return obsoleteAction()
            val resp = api.eiosRoomPosts(token, roomId)
            if (!isCurrentSession(session)) return obsoleteAction()
            val body = resp.body()
            if (!resp.isSuccessful || body == null) {
                EiosActionResult.Error(apiError(resp, "Не удалось загрузить публикации комнаты (код ${resp.code()})."))
            } else {
                val parsed = parseEiosRoomPostsJson(body, roomId, apiBaseUrl = apiBaseUrl)
                withCurrentSession(session) {
                    roomPostsCache[roomId] = parsed
                    EiosActionResult.Success(parsed)
                } ?: obsoleteAction()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            EiosActionResult.Error("Нет соединения с сервером.")
        } catch (_: Throwable) {
            EiosActionResult.Error("Не удалось загрузить публикации комнаты.")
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
                EiosActionResult.Error(apiError(resp, "Не удалось обновить прогресс (код ${resp.code()})."))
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

private fun ApiProblem.safeMessage(fallback: String) = checkMessage ?: when {
    code == "phone_offline" -> PHONE_OFFLINE_HINT
    code == "phone_restricted" -> PHONE_RESTRICTED_HINT
    status == 403 -> "Сервис запретил доступ. Уточните причину у администратора."
    else -> fallback
}

private fun ApiProblem.toJournalFailure(): EiosLoadResult =
    if (status == 401 && checkMessage == null) EiosLoadResult.NotAuthenticated
    else EiosLoadResult.Error(safeMessage("Не удалось загрузить журнал ЭИОС (код $status)."))

private fun apiError(resp: Response<*>, fallback: String) = resp.apiProblem().safeMessage(fallback)
