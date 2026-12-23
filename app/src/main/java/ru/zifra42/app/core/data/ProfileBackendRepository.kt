package ru.zifra42.app.core.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.network.DeliveryModeRequest
import ru.zifra42.app.core.network.DigestDaysRequest
import ru.zifra42.app.core.network.NewsCommentCreateRequest
import ru.zifra42.app.core.network.NewsReactionRequest
import ru.zifra42.app.core.network.TestNotificationRequest
import ru.zifra42.app.core.network.ToggleNotificationRequest
import ru.zifra42.app.core.network.ZifraApi
import ru.zifra42.app.core.model.NotificationDeliveryMode
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class ServerNotificationSettings(
    val notifyMorning: Boolean,
    val notifyWeekly: Boolean = false,
    val notifyChanges: Boolean,
    val notifyBeforePair: Boolean,
    val notifyMarks: Boolean,
    val notifyAssignments: Boolean,
    val digestDays: Set<Int>,
    val groupBotUsers: Int? = null,
    val deliveryMode: NotificationDeliveryMode = NotificationDeliveryMode.TELEGRAM_ONLY,
    val hasAndroidApp: Boolean = false,
) {
    fun enabledCount(includeEios: Boolean): Int {
        val base = listOf(notifyMorning, notifyWeekly, notifyChanges, notifyBeforePair)
        val all = if (includeEios) base + listOf(notifyMarks, notifyAssignments) else base
        return all.count { it }
    }

    fun totalCount(includeEios: Boolean): Int = if (includeEios) 6 else 4
}

data class DigestDayBar(
    val date: String,
    val shortLabel: String,
    val pairs: Int,
    val isToday: Boolean,
    val startTime: String? = null,
    val endTime: String? = null,
)

data class DigestSummaryInfo(
    val todayPairs: Int,
    val todayStart: String?,
    val todayEnd: String?,
    val todayWindows: Int,
    val weekTotal: Int,
    val studyDays: Int,
    val freeDays: Int,
    val busiestDay: String?,
    val busiestCount: Int,
    val days: List<DigestDayBar>,
)

data class NewsCommentItem(
    val id: String,
    val author: String,
    val body: String,
    val publishedLabel: String,
    val mine: Boolean,
    val canDelete: Boolean,
)

data class AcademicCalendarInfo(
    val semester: String,
    val startLabel: String,
    val sessionLabel: String,
    val sessionValue: String,
    val sessionDateLabel: String,
    val sessionCaption: String,
    val vacationLabel: String,
    val vacationValue: String,
    val vacationDateLabel: String,
    val progressPct: Int?,
)

data class NewsReactionItem(
    val emoji: String,
    val count: Int,
    val reacted: Boolean,
)

data class NewsItem(
    val id: String,
    val kind: String,
    val title: String,
    val body: String,
    val publishedLabel: String,
    val version: String? = null,
    val unread: Boolean = false,
    val features: List<String> = emptyList(),
    val fixes: List<String> = emptyList(),
    val knownIssues: List<String> = emptyList(),
    val reactions: List<NewsReactionItem> = emptyList(),
    val htmlUrl: String? = null,
    val isFromGitHubFallback: Boolean = false,
)

sealed interface BackendResult<out T> {
    data class Success<T>(val value: T) : BackendResult<T>
    data object NotAuthenticated : BackendResult<Nothing>
    data class Error(val message: String) : BackendResult<Nothing>
}

sealed interface NewsFeedResult {
    data class Ready(val items: List<NewsItem>, val fromGitHubFallback: Boolean = false) : NewsFeedResult
    data object ServerDisabled : NewsFeedResult
    data class Error(val message: String) : NewsFeedResult
}

private val ruMonthsLong = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)
private val ruMonthsShortCal = listOf(
    "янв.", "фев.", "мар.", "апр.", "мая", "июн.",
    "июл.", "авг.", "сен.", "окт.", "ноя.", "дек.",
)
private val calZone = ZoneId.of("Asia/Novokuznetsk")

private fun JsonObject.strOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

private fun JsonObject.boolFlag(key: String): Boolean {
    val prim = this[key] as? JsonPrimitive ?: return false
    return prim.booleanOrNull ?: (prim.intOrNull == 1) || prim.contentOrNull == "1"
}

private fun JsonObject.intOrNull(key: String): Int? =
    (this[key] as? JsonPrimitive)?.intOrNull

private fun JsonObject.objOrNull(key: String): JsonObject? = this[key] as? JsonObject
private fun JsonObject.arrOrNull(key: String): JsonArray? = this[key] as? JsonArray

private fun formatDateRuLong(date: LocalDate): String =
    "${date.dayOfMonth} ${ruMonthsLong[date.monthValue - 1]} ${date.year}"

private fun formatDateRuShort(date: LocalDate): String =
    "${date.dayOfMonth} ${ruMonthsShortCal[date.monthValue - 1]}"

private fun daysRuWord(days: Long): String {
    val n = kotlin.math.abs(days) % 100
    return when {
        n in 11..14 -> "дней"
        n % 10 == 1L -> "день"
        n % 10 in 2L..4L -> "дня"
        else -> "дней"
    }
}

private fun parseIsoInstantToRuDate(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val instant = runCatching { Instant.parse(raw) }.getOrNull() ?: return raw.take(10)
    return formatDateRuLong(instant.atZone(calZone).toLocalDate())
}

fun parseDigestDays(raw: String?): Set<Int> {
    if (raw.isNullOrBlank()) return setOf(1, 2, 3, 4, 5, 6)
    val parsed = raw.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..6 }.toSet()
    return parsed.ifEmpty { setOf(1, 2, 3, 4, 5, 6) }
}

/**
 * Mirrors `notificationPreferences.ts` parsing for `/api/user/profile`.
 */
fun parseServerProfileJson(root: JsonObject): ServerNotificationSettings? {
    if (root.strOrNull("status") != "ok") return null
    val user = root.objOrNull("user") ?: return null
    val groupUsers = root.objOrNull("stats")?.intOrNull("group_users")?.takeIf { it > 0 }
    val rawMode = user.strOrNull("delivery_mode")
    val deliveryMode = NotificationDeliveryMode.entries.firstOrNull { it.wire == rawMode || it.name == rawMode }
        ?: NotificationDeliveryMode.TELEGRAM_ONLY
    return ServerNotificationSettings(
        notifyMorning = user.boolFlag("notify_morning"),
        notifyWeekly = user.boolFlag("notify_weekly"),
        notifyChanges = user.boolFlag("notify_changes"),
        notifyBeforePair = user.boolFlag("notify_before_pair"),
        notifyMarks = user.boolFlag("notify_marks"),
        notifyAssignments = user.boolFlag("notify_assignments"),
        digestDays = parseDigestDays(user.strOrNull("digest_days")),
        groupBotUsers = groupUsers,
        deliveryMode = deliveryMode,
        hasAndroidApp = user.boolFlag("has_android_app"),
    )
}

fun parseDigestSummaryJson(root: JsonObject): DigestSummaryInfo? {
    if (root.strOrNull("status") != "ok") return null
    val today = root.objOrNull("today") ?: return null
    val week = root.objOrNull("week") ?: return null
    val days = week.arrOrNull("days").orEmpty().mapNotNull { elem ->
        val obj = elem as? JsonObject ?: return@mapNotNull null
        DigestDayBar(
            date = obj.strOrNull("date").orEmpty(),
            shortLabel = obj.strOrNull("short_label") ?: return@mapNotNull null,
            pairs = obj.intOrNull("pairs") ?: 0,
            isToday = (obj["is_today"] as? JsonPrimitive)?.booleanOrNull ?: false,
            startTime = obj.strOrNull("start_time"),
            endTime = obj.strOrNull("end_time"),
        )
    }
    return DigestSummaryInfo(
        todayPairs = today.intOrNull("pair_count") ?: 0,
        todayStart = today.strOrNull("start_time"),
        todayEnd = today.strOrNull("end_time"),
        todayWindows = today.intOrNull("windows_count") ?: 0,
        weekTotal = week.intOrNull("total_pairs") ?: 0,
        studyDays = week.intOrNull("study_days") ?: 0,
        freeDays = week.intOrNull("free_days") ?: 0,
        busiestDay = week.strOrNull("busiest_day"),
        busiestCount = week.intOrNull("busiest_count") ?: 0,
        days = days,
    )
}

/**
 * Mirrors `profileCalendar.ts` parsing for `/api/academic_calendar`.
 */
fun parseAcademicCalendarJson(root: JsonObject, today: LocalDate): AcademicCalendarInfo? {
    val raw = root.objOrNull("profile_calendar") ?: return null
    val semester = raw.strOrNull("semester") ?: return null
    val start = raw.strOrNull("start")?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
    val session = raw.strOrNull("session")?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val vacation = raw.strOrNull("vacation")?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun milestone(target: LocalDate?, futureText: String, startedText: String): Triple<String, String, String> {
        if (target == null) return Triple("-", "Дата не объявлена", "Не объявлена")
        val left = ChronoUnit.DAYS.between(today, target)
        val value = when {
            left > 0 -> left.toString()
            left == 0L -> "Сегодня"
            else -> formatDateRuShort(target)
        }
        val label = if (left > 0) "${daysRuWord(left)} $futureText" else startedText
        return Triple(value, label, formatDateRuLong(target))
    }

    val (sVal, sLabel, sDate) = milestone(session, "до сессии", "Начало сессии")
    val (vVal, vLabel, vDate) = milestone(vacation, "до каникул", "Начало каникул")
    val sessionCaption = when {
        session == null -> "Дата сессии не объявлена"
        session.isAfter(today) -> "$sVal $sLabel"
        else -> "Начало сессии: $sDate"
    }
    val progressPct = if (vacation != null && vacation.isAfter(start)) {
        val elapsed = ChronoUnit.DAYS.between(start, today).toDouble()
        val total = ChronoUnit.DAYS.between(start, vacation).toDouble()
        ((elapsed / total) * 100.0).toInt().coerceIn(0, 100)
    } else {
        null
    }
    return AcademicCalendarInfo(
        semester = semester,
        startLabel = formatDateRuLong(start),
        sessionLabel = sLabel,
        sessionValue = sVal,
        sessionDateLabel = sDate,
        sessionCaption = sessionCaption,
        vacationLabel = vLabel,
        vacationValue = vVal,
        vacationDateLabel = vDate,
        progressPct = progressPct,
    )
}

fun parseServerNewsFeedJson(root: JsonObject): List<NewsItem> {
    val posts = root.arrOrNull("posts") ?: return emptyList()
    return posts.mapNotNull { elem ->
        val obj = elem as? JsonObject ?: return@mapNotNull null
        val id = (obj["id"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val title = obj.strOrNull("title") ?: return@mapNotNull null
        val kind = obj.strOrNull("kind") ?: "updates"
        val body = obj.strOrNull("body").orEmpty()
        val version = obj.strOrNull("version")
        val unread = (obj["unread"] as? JsonPrimitive)?.booleanOrNull ?: false
        val sections = obj.objOrNull("sections")
        val features = sections?.arrOrNull("features").stringItems()
        val fixes = sections?.arrOrNull("fixes").stringItems()
        val known = sections?.arrOrNull("known_issues").stringItems()
        val reactions = obj.arrOrNull("reactions").orEmpty().mapNotNull { r ->
            val rObj = r as? JsonObject ?: return@mapNotNull null
            val emoji = rObj.strOrNull("emoji") ?: return@mapNotNull null
            val count = rObj.intOrNull("count") ?: 0
            val reacted = (rObj["reacted"] as? JsonPrimitive)?.booleanOrNull ?: false
            NewsReactionItem(emoji = emoji, count = count, reacted = reacted)
        }
        NewsItem(
            id = id,
            kind = kind,
            title = title,
            body = body,
            publishedLabel = parseIsoInstantToRuDate(obj.strOrNull("published_at")),
            version = version,
            unread = unread,
            features = features,
            fixes = fixes,
            knownIssues = known,
            reactions = reactions,
        )
    }
}

private fun JsonArray?.stringItems(): List<String> =
    this.orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty) }

private val markdownLinkRegex = Regex("""\[([^\]]+)\]\([^)]+\)""")
private val markdownBoldRegex = Regex("""\*\*([^*]+)\*\*""")
private val markdownCodeRegex = Regex("""`([^`]+)`""")
private val placeholderBulletSet = setOf("нет", "none", "-", "n/a", "отсутствуют", "нет данных")

private fun cleanMarkdownLine(raw: String): String {
    var s = raw.trim()
    s = markdownLinkRegex.replace(s, "$1")
    s = markdownBoldRegex.replace(s, "$1")
    s = markdownCodeRegex.replace(s, "$1")
    return s.replace("\u2014", "-").replace("\u2013", "-").trim()
}

private fun releaseBaseVersion(tag: String): String =
    tag.removePrefix("v").substringBefore('-').trim()

/**
 * Parses public GitHub Releases JSON into clean `NewsItem` cards when the server
 * `/api/news` feature flag is disabled (`404`).
 */
fun parseGitHubReleasesAsNews(rawJson: String, json: Json): List<NewsItem> {
    val array = runCatching { json.parseToJsonElement(rawJson) as? JsonArray }.getOrNull() ?: return emptyList()
    val rawEntries = array.mapNotNull { elem ->
        val obj = elem as? JsonObject ?: return@mapNotNull null
        if ((obj["draft"] as? JsonPrimitive)?.booleanOrNull == true) return@mapNotNull null
        val tag = obj.strOrNull("tag_name") ?: return@mapNotNull null
        val isPre = (obj["prerelease"] as? JsonPrimitive)?.booleanOrNull == true
        Triple(obj, tag, isPre)
    }
    val stableBases = rawEntries.filter { !it.third }.map { releaseBaseVersion(it.second) }.toSet()
    val filtered = rawEntries.filter { (_, tag, isPre) ->
        !isPre || releaseBaseVersion(tag) !in stableBases
    }

    return filtered.mapIndexed { idx, (obj, tag, isPre) ->
        val name = obj.strOrNull("name")?.ifBlank { tag } ?: tag
        val rawBody = obj.strOrNull("body").orEmpty()
        val features = mutableListOf<String>()
        val fixes = mutableListOf<String>()
        val known = mutableListOf<String>()
        var currentSection = "features"
        for (line in rawBody.lines()) {
            val t = line.trim()
            if (t.isEmpty() || t.startsWith("|")) continue
            if (t.startsWith("#")) {
                val lower = t.trimStart('#').trim().lowercase()
                currentSection = when {
                    lower.contains("исправ") || lower.contains("fix") -> "fixes"
                    lower.contains("известн") || lower.contains("known") || lower.contains("огранич") -> "known"
                    lower.contains("sha") || lower.contains("контроль") || lower.contains("установ") -> "skip"
                    else -> "features"
                }
                continue
            }
            if (currentSection == "skip") continue
            if (t.startsWith("- ") || t.startsWith("* ")) {
                val cleaned = cleanMarkdownLine(t.drop(2))
                if (cleaned.isEmpty() ||
                    cleaned.lowercase().trimEnd('.') in placeholderBulletSet ||
                    cleaned.contains("sha256", ignoreCase = true) ||
                    cleaned.contains("sha-256", ignoreCase = true)
                ) {
                    continue
                }
                when (currentSection) {
                    "fixes" -> fixes += cleaned
                    "known" -> known += cleaned
                    else -> features += cleaned
                }
            }
        }
        val cleanBody = if (features.isEmpty() && fixes.isEmpty() && known.isEmpty()) {
            rawBody.lines()
                .map { cleanMarkdownLine(it) }
                .filter { it.isNotEmpty() && !it.startsWith("|") && !it.startsWith("#") && !it.contains("sha256", ignoreCase = true) }
                .joinToString("\n")
                .take(800)
        } else {
            ""
        }
        NewsItem(
            id = "gh_${tag}_$idx",
            kind = "updates",
            title = if (isPre) "$name (бета)" else name,
            body = cleanBody,
            publishedLabel = parseIsoInstantToRuDate(obj.strOrNull("published_at")),
            version = tag,
            unread = false,
            features = features.take(8),
            fixes = fixes.take(6),
            knownIssues = known.take(4),
            htmlUrl = obj.strOrNull("html_url"),
            isFromGitHubFallback = true,
        )
    }
}

class ProfileBackendRepository(
    private val api: ZifraApi,
    private val tokenProvider: () -> String?,
    private val okHttpClient: OkHttpClient,
    private val json: Json,
) {
    private fun token(): String? = tokenProvider()?.takeIf(String::isNotBlank)

    suspend fun loadServerNotifications(group: String?): BackendResult<ServerNotificationSettings> {
        val tok = token() ?: return BackendResult.NotAuthenticated
        return try {
            val resp = api.userProfile(tok, group?.takeIf(String::isNotBlank))
            if (resp.code() == 401 || resp.code() == 403) return BackendResult.NotAuthenticated
            if (!resp.isSuccessful) return BackendResult.Error("Не удалось загрузить настройки бота (код ${resp.code()}).")
            val body = resp.body() ?: return BackendResult.Error("Пустой ответ сервера.")
            val parsed = parseServerProfileJson(body)
                ?: return BackendResult.Error("Неожиданный формат настроек уведомлений.")
            BackendResult.Success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            BackendResult.Error("Нет связи с сервером.")
        } catch (_: Throwable) {
            BackendResult.Error("Ошибка чтения настроек уведомлений.")
        }
    }

    suspend fun toggleServerNotification(field: String): BackendResult<Unit> {
        val tok = token() ?: return BackendResult.NotAuthenticated
        return try {
            val resp = api.toggleNotification(tok, ToggleNotificationRequest(field))
            if (resp.code() == 401 || resp.code() == 403) return BackendResult.NotAuthenticated
            if (!resp.isSuccessful) return BackendResult.Error("Сервер отклонил изменение (код ${resp.code()}).")
            BackendResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            BackendResult.Error("Нет связи с сервером.")
        } catch (_: Throwable) {
            BackendResult.Error("Не удалось сохранить настройку.")
        }
    }

    suspend fun updateDigestDays(day: Int? = null, action: String? = null): BackendResult<Set<Int>> {
        val tok = token() ?: return BackendResult.NotAuthenticated
        return try {
            val resp = api.updateDigestDays(tok, DigestDaysRequest(day = day, action = action))
            if (resp.code() == 401 || resp.code() == 403) return BackendResult.NotAuthenticated
            if (!resp.isSuccessful) return BackendResult.Error("Не удалось обновить дни рассылки.")
            val rawDays = resp.body()?.strOrNull("digest_days")
            BackendResult.Success(parseDigestDays(rawDays))
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            BackendResult.Error("Нет связи с сервером.")
        } catch (_: Throwable) {
            BackendResult.Error("Ошибка обновления дней.")
        }
    }

    suspend fun sendServerTestNotification(type: String = "morning"): BackendResult<String> {
        val tok = token() ?: return BackendResult.NotAuthenticated
        return try {
            val resp = api.testNotification(tok, TestNotificationRequest(type))
            if (resp.code() == 401 || resp.code() == 403) return BackendResult.NotAuthenticated
            if (!resp.isSuccessful) return BackendResult.Error("Не удалось отправить тест (код ${resp.code()}).")
            val msg = resp.body()?.strOrNull("message") ?: "Тестовое уведомление отправлено в Telegram."
            BackendResult.Success(msg)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            BackendResult.Error("Нет связи с сервером.")
        } catch (_: Throwable) {
            BackendResult.Error("Ошибка отправки тестового уведомления.")
        }
    }

    suspend fun setDeliveryMode(mode: NotificationDeliveryMode): BackendResult<NotificationDeliveryMode> {
        val tok = token() ?: return BackendResult.NotAuthenticated
        return try {
            val resp = api.appPushPreferences(tok, DeliveryModeRequest(mode.wire))
            if (resp.code() == 401 || resp.code() == 403) return BackendResult.NotAuthenticated
            if (!resp.isSuccessful) return BackendResult.Error("Не удалось сохранить канал доставки (код ${resp.code()}).")
            BackendResult.Success(mode)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            BackendResult.Error("Нет связи с сервером.")
        } catch (_: Throwable) {
            BackendResult.Error("Ошибка сохранения канала доставки.")
        }
    }

    suspend fun sendInstantAppTestPush(): BackendResult<Int> {
        val tok = token() ?: return BackendResult.NotAuthenticated
        return try {
            val resp = api.appPushTest(tok)
            if (resp.code() == 401 || resp.code() == 403) return BackendResult.NotAuthenticated
            if (!resp.isSuccessful) return BackendResult.Error("Сервер отклонил тестовый пуш (код ${resp.code()}).")
            val live = resp.body()?.intOrNull("delivered_live") ?: 0
            BackendResult.Success(live)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            BackendResult.Error("Нет связи с сервером.")
        } catch (_: Throwable) {
            BackendResult.Error("Ошибка отправки тестового пуша.")
        }
    }

    suspend fun loadDigestSummary(group: String, subgroup: Int): BackendResult<DigestSummaryInfo> {
        val tok = token() ?: return BackendResult.NotAuthenticated
        return try {
            val resp = api.digestSummary(tok, group.takeIf(String::isNotBlank), subgroup)
            if (resp.code() == 401 || resp.code() == 403) return BackendResult.NotAuthenticated
            if (!resp.isSuccessful) return BackendResult.Error("Сводка недоступна (код ${resp.code()}).")
            val body = resp.body() ?: return BackendResult.Error("Пустой ответ сводки.")
            val parsed = parseDigestSummaryJson(body) ?: return BackendResult.Error("Неверный формат сводки.")
            BackendResult.Success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            BackendResult.Error("Нет связи с сервером.")
        } catch (_: Throwable) {
            BackendResult.Error("Ошибка загрузки сводки.")
        }
    }

    suspend fun loadNewsComments(postId: String): BackendResult<List<NewsCommentItem>> {
        val tok = token() ?: return BackendResult.NotAuthenticated
        return try {
            val resp = api.newsComments(tok, postId)
            if (resp.code() == 401 || resp.code() == 403) return BackendResult.NotAuthenticated
            if (!resp.isSuccessful) return BackendResult.Error("Не удалось загрузить комментарии.")
            val list = resp.body()?.arrOrNull("comments").orEmpty().mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val cid = (obj["id"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                val body = obj.strOrNull("body") ?: return@mapNotNull null
                val author = obj.strOrNull("author") ?: "Участник"
                NewsCommentItem(
                    id = cid,
                    author = author,
                    body = body,
                    publishedLabel = parseIsoInstantToRuDate(obj.strOrNull("published_at")),
                    mine = (obj["mine"] as? JsonPrimitive)?.booleanOrNull ?: false,
                    canDelete = (obj["can_delete"] as? JsonPrimitive)?.booleanOrNull ?: false,
                )
            }
            BackendResult.Success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            BackendResult.Error("Ошибка загрузки комментариев.")
        }
    }

    suspend fun postNewsComment(postId: String, text: String, requestId: String): BackendResult<NewsCommentItem> {
        val tok = token() ?: return BackendResult.NotAuthenticated
        return try {
            val resp = api.postNewsComment(tok, postId, NewsCommentCreateRequest(text.trim(), requestId))
            if (resp.code() == 401 || resp.code() == 403) return BackendResult.NotAuthenticated
            if (!resp.isSuccessful) return BackendResult.Error("Комментарий отклонён сервером (код ${resp.code()}).")
            val obj = resp.body()?.objOrNull("comment") ?: return BackendResult.Error("Неожиданный ответ сервера.")
            val cid = (obj["id"] as? JsonPrimitive)?.contentOrNull ?: return BackendResult.Error("Нет ID комментария.")
            BackendResult.Success(
                NewsCommentItem(
                    id = cid,
                    author = obj.strOrNull("author") ?: "Вы",
                    body = obj.strOrNull("body") ?: text.trim(),
                    publishedLabel = parseIsoInstantToRuDate(obj.strOrNull("published_at")),
                    mine = true,
                    canDelete = true,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            BackendResult.Error("Ошибка отправки комментария.")
        }
    }

    suspend fun deleteNewsComment(postId: String, commentId: String): BackendResult<Unit> {
        val tok = token() ?: return BackendResult.NotAuthenticated
        return try {
            val resp = api.deleteNewsComment(tok, postId, commentId)
            if (resp.code() == 401 || resp.code() == 403) return BackendResult.NotAuthenticated
            if (!resp.isSuccessful) return BackendResult.Error("Не удалось удалить комментарий.")
            BackendResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            BackendResult.Error("Ошибка удаления комментария.")
        }
    }

    suspend fun loadAcademicCalendar(group: String, today: LocalDate): BackendResult<AcademicCalendarInfo> {
        val tok = token() ?: return BackendResult.NotAuthenticated
        if (group.isBlank()) return BackendResult.Error("Сначала выберите учебную группу.")
        return try {
            val resp = api.academicCalendar(tok, group, today.toString())
            if (resp.code() == 401 || resp.code() == 403) return BackendResult.NotAuthenticated
            if (!resp.isSuccessful) return BackendResult.Error("Учебный календарь недоступен (код ${resp.code()}).")
            val body = resp.body() ?: return BackendResult.Error("Сервер вернул пустой календарь.")
            val parsed = parseAcademicCalendarJson(body, today)
                ?: return BackendResult.Error("Для группы $group пока нет дат семестра.")
            BackendResult.Success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            BackendResult.Error("Нет связи с сервером.")
        } catch (_: Throwable) {
            BackendResult.Error("Не удалось загрузить учебный календарь.")
        }
    }

    suspend fun loadNewsUnreadCount(): Int {
        val tok = token() ?: return 0
        return try {
            val resp = api.newsUnread(tok)
            if (!resp.isSuccessful) return 0
            resp.body()?.intOrNull("unread_count")?.coerceAtLeast(0) ?: 0
        } catch (_: Throwable) {
            0
        }
    }

    suspend fun loadNews(kind: String): NewsFeedResult {
        val tok = token()
        if (tok != null) {
            try {
                val resp = api.newsFeed(tok, kind)
                if (resp.isSuccessful) {
                    val body = resp.body() ?: JsonObject(emptyMap())
                    return NewsFeedResult.Ready(parseServerNewsFeedJson(body), fromGitHubFallback = false)
                }
                if (resp.code() != 404) {
                    return NewsFeedResult.Error("Не удалось загрузить ленту (код ${resp.code()}).")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                if (kind != "updates") return NewsFeedResult.Error("Нет связи с сервером.")
            } catch (_: Throwable) {
                if (kind != "updates") return NewsFeedResult.Error("Ошибка чтения ленты.")
            }
        }
        if (kind == "updates") {
            return loadGitHubReleasesFallback()
        }
        return NewsFeedResult.ServerDisabled
    }

    suspend fun markNewsRead(postId: String) {
        val tok = token() ?: return
        runCatching { api.markNewsRead(tok, postId) }
    }

    suspend fun setNewsReaction(postId: String, emoji: String?): BackendResult<List<NewsReactionItem>> {
        val tok = token() ?: return BackendResult.NotAuthenticated
        return try {
            val resp = api.setNewsReaction(tok, postId, NewsReactionRequest(emoji))
            if (!resp.isSuccessful) return BackendResult.Error("Не удалось сохранить реакцию.")
            val rows = resp.body()?.arrOrNull("reactions").orEmpty().mapNotNull { r ->
                val obj = r as? JsonObject ?: return@mapNotNull null
                val e = obj.strOrNull("emoji") ?: return@mapNotNull null
                NewsReactionItem(
                    emoji = e,
                    count = obj.intOrNull("count") ?: 0,
                    reacted = (obj["reacted"] as? JsonPrimitive)?.booleanOrNull ?: false,
                )
            }
            BackendResult.Success(rows)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            BackendResult.Error("Ошибка отправки реакции.")
        }
    }

    private suspend fun loadGitHubReleasesFallback(): NewsFeedResult = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases?per_page=10")
                .header("Accept", "application/vnd.github+json")
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext NewsFeedResult.Error("Релизы временно недоступны (код ${resp.code}).")
                }
                val raw = resp.body.string()
                val items = parseGitHubReleasesAsNews(raw, json)
                NewsFeedResult.Ready(items, fromGitHubFallback = true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            NewsFeedResult.Error("Нет соединения для загрузки списка обновлений.")
        } catch (_: Throwable) {
            NewsFeedResult.Error("Не удалось обработать список обновлений.")
        }
    }
}
