package ru.zifra42.app.core.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.zifra42.app.core.model.CollegeBells
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.ScheduleBell
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.ScheduleDayDto
import ru.zifra42.app.core.model.ScheduleWeek
import ru.zifra42.app.core.model.WeekDto
import ru.zifra42.app.core.model.toDomain
import ru.zifra42.app.core.network.ZifraApi
import ru.zifra42.app.core.network.ApiProblem
import ru.zifra42.app.core.network.EDGE_CHECK_MESSAGE
import ru.zifra42.app.core.network.EIOS_CHECK_MESSAGE
import ru.zifra42.app.core.network.PHONE_OFFLINE_HINT
import ru.zifra42.app.core.network.apiProblem
import java.io.IOException
import java.net.SocketTimeoutException
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

enum class LoadFailureKind {
    NOT_AUTHENTICATED,
    EIOS_REQUIRED,
    GROUP_FORBIDDEN,
    ACCESS_DENIED,
    EDGE_CHECK_REQUIRED,
    EIOS_CHECK_REQUIRED,
    PHONE_OFFLINE,
    NETWORK,
    TIMEOUT,
    RATE_LIMITED,
    SERVER,
    INVALID_RESPONSE,
}

sealed interface LoadResult<out T> {
    data class Success<T>(val value: T, val fromCache: Boolean = false) : LoadResult<T>
    data class Failure(
        val kind: LoadFailureKind,
        val cached: ScheduleDay? = null,
        val cachedWeek: ScheduleWeek? = null,
    ) : LoadResult<Nothing>
}

internal const val MAX_CACHE_AGE_MILLIS = 30L * 24 * 60 * 60 * 1000
private val CACHE_FALLBACK_KINDS = setOf(
    LoadFailureKind.PHONE_OFFLINE,
    LoadFailureKind.NETWORK,
    LoadFailureKind.TIMEOUT,
    LoadFailureKind.RATE_LIMITED,
    LoadFailureKind.SERVER,
)
internal val SCHEDULE_ACCESS_FAILURES = setOf(
    LoadFailureKind.NOT_AUTHENTICATED,
    LoadFailureKind.EIOS_REQUIRED,
    LoadFailureKind.GROUP_FORBIDDEN,
    LoadFailureKind.ACCESS_DENIED,
)
private val cacheClockFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm").withZone(CollegeTime.zone)

private fun cacheClock(savedAtMillis: Long): String =
    cacheClockFormatter.format(Instant.ofEpochMilli(savedAtMillis))

fun LoadFailureKind.userMessage(): String = when (this) {
    LoadFailureKind.NOT_AUTHENTICATED ->
        "Войдите в профиль, чтобы загрузить расписание."
    LoadFailureKind.EIOS_REQUIRED ->
        "Чтобы видеть расписание своей группы, войдите в ЭИОС."
    LoadFailureKind.GROUP_FORBIDDEN ->
        "Доступно только расписание вашей группы из ЭИОС."
    LoadFailureKind.ACCESS_DENIED -> "Сервис запретил доступ. Уточните причину у администратора."
    LoadFailureKind.EDGE_CHECK_REQUIRED -> EDGE_CHECK_MESSAGE
    LoadFailureKind.EIOS_CHECK_REQUIRED -> EIOS_CHECK_MESSAGE
    LoadFailureKind.PHONE_OFFLINE -> PHONE_OFFLINE_HINT
    LoadFailureKind.NETWORK ->
        "Нет соединения с сервером. Проверьте интернет и попробуйте снова."
    LoadFailureKind.TIMEOUT ->
        "Сервер не ответил вовремя. Повторите попытку."
    LoadFailureKind.RATE_LIMITED ->
        "Слишком много обновлений подряд. Подождите немного."
    LoadFailureKind.SERVER ->
        "Сервер расписания временно недоступен. Повторите позже."
    LoadFailureKind.INVALID_RESPONSE ->
        "Сервер вернул неожиданный ответ. Повторите попытку."
}

interface ScheduleRepository {
    suspend fun availableGroups(): List<String>
    suspend fun hasSubgroups(group: String): Boolean = false
    suspend fun loadDay(
        group: String,
        date: LocalDate,
        subgroup: Int,
        force: Boolean,
    ): LoadResult<ScheduleDay>

    suspend fun loadWeek(
        group: String,
        date: LocalDate,
        subgroup: Int,
        force: Boolean,
    ): LoadResult<ScheduleWeek>
}

/**
 * Реальный сетевой репозиторий. Пока [tokenProvider] не вернул сессию,
 * приложение честно показывает состояние входа, а не подставляет фиктивные
 * пары. После появления серверного app-auth сюда придёт access token.
 */
class RemoteScheduleRepository(
    private val api: ZifraApi,
    private val cache: ScheduleCache? = null,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val onDayUpdated: ((previous: ScheduleDay?, current: ScheduleDay) -> Unit)? = null,
    private val mayReadGroup: (String) -> Boolean = { true },
    private val tokenProvider: () -> String?,
) : ScheduleRepository {
    private data class RequestScope(val generation: Long, val token: String)

    // Network requests never hold this lock. Account invalidation and all
    // response-side cache reads/writes share it, so late replies cannot
    // repopulate Room after a logout or replacement has completed.
    private val cacheMutex = Mutex()
    private var generation = 0L

    suspend fun clearSessionCache() = cacheMutex.withLock {
        generation += 1
        refreshAfterMillis = 0
        bells = CollegeBells.official
        cache?.clear()
        Unit
    }

    private suspend fun beginScope(): RequestScope? = cacheMutex.withLock {
        tokenProvider()?.let { RequestScope(generation, it) }
    }

    private fun scopeFailureLocked(scope: RequestScope, group: String? = null): LoadFailureKind? = when {
        scope.generation != generation || scope.token != tokenProvider() -> LoadFailureKind.NOT_AUTHENTICATED
        group != null && !mayReadGroup(group) -> LoadFailureKind.GROUP_FORBIDDEN
        else -> null
    }

    private suspend fun scopeFailure(scope: RequestScope, group: String? = null): LoadFailureKind? =
        cacheMutex.withLock { scopeFailureLocked(scope, group) }

    private suspend fun <T> finishScoped(
        scope: RequestScope,
        group: String,
        block: suspend () -> LoadResult<T>,
    ): LoadResult<T> = cacheMutex.withLock {
        scopeFailureLocked(scope, group)?.let { return@withLock LoadResult.Failure(it) }
        val result = block()
        scopeFailureLocked(scope, group)?.let { return@withLock LoadResult.Failure(it) }
        // A confirmed denial is not an ordinary offline/network failure. Also
        // remove previously stored data (including caches used by widgets).
        // Room currently offers a whole-cache clear, not a per-group purge.
        if (result is LoadResult.Failure && result.kind in SCHEDULE_ACCESS_FAILURES) {
            generation += 1
            cache?.clear()
        }
        result
    }

    @Volatile
    private var bells: List<ScheduleBell> = CollegeBells.official

    @Volatile
    internal var refreshAfterMillis: Long = 0
        private set

    private fun recordDelay(seconds: Int?) {
        if (seconds != null && seconds > 0) {
            refreshAfterMillis = maxOf(refreshAfterMillis, nowMillis() + seconds * 1000L)
        }
    }

    override suspend fun availableGroups(): List<String> {
        val scope = beginScope() ?: return emptyList()
        val groups = runCatching { api.groups(scope.token).all_groups }
            .getOrElse { if (it is CancellationException) throw it else emptyList() }
        return cacheMutex.withLock {
            if (scopeFailureLocked(scope) == null) groups.filter(mayReadGroup) else emptyList()
        }
    }

    override suspend fun hasSubgroups(group: String): Boolean {
        val clean = group.trim()
        if (clean.isEmpty()) return false
        val scope = beginScope() ?: return false
        val resp = runCatching { api.groups(scope.token) }
            .getOrElse { if (it is CancellationException) throw it else return false }
        if (scopeFailure(scope) != null) return false
        val meta = resp.group_meta[clean]
            ?: resp.group_meta.entries.firstOrNull { it.key.trim().equals(clean, ignoreCase = true) }?.value
        return meta?.subgroups?.ids?.any { it in 1..2 } == true
    }

    private suspend fun refreshBellsIfPossible(scope: RequestScope) {
        if (bells !== CollegeBells.official) return
        val received = runCatching { api.bells(scope.token).bells.toDomain() }
            .getOrElse { if (it is CancellationException) throw it else emptyList() }
        if (received.isNotEmpty()) cacheMutex.withLock {
            if (scopeFailureLocked(scope) == null) bells = received
        }
    }

    private fun cacheFresh(savedAtMillis: Long): Boolean =
        nowMillis() - savedAtMillis in 0..MAX_CACHE_AGE_MILLIS

    private suspend fun dayFailure(
        kind: LoadFailureKind,
        group: String,
        date: LocalDate,
        subgroup: Int,
    ): LoadResult.Failure {
        if (kind in CACHE_FALLBACK_KINDS && cache != null) {
            cache.getDay(group, date, subgroup)
                ?.takeIf { cacheFresh(it.savedAtMillis) }
                ?.let { stored ->
                    return LoadResult.Failure(
                        kind = kind,
                        cached = stored.day.copy(
                            isOffline = true,
                            cacheTime = cacheClock(stored.savedAtMillis),
                        ),
                    )
                }
        }
        return LoadResult.Failure(kind)
    }

    private suspend fun weekFailure(
        kind: LoadFailureKind,
        group: String,
        monday: LocalDate,
        subgroup: Int,
    ): LoadResult.Failure {
        if (kind in CACHE_FALLBACK_KINDS && cache != null) {
            cache.getWeek(group, monday, subgroup)
                ?.takeIf { cacheFresh(it.savedAtMillis) }
                ?.let { stored ->
                    val offlineDays = stored.week.days.map { day ->
                        day.copy(isOffline = true, cacheTime = cacheClock(stored.savedAtMillis))
                    }
                    return LoadResult.Failure(
                        kind = kind,
                        cachedWeek = stored.week.copy(days = offlineDays),
                    )
                }
        }
        return LoadResult.Failure(kind)
    }

    override suspend fun loadDay(
        group: String,
        date: LocalDate,
        subgroup: Int,
        force: Boolean,
    ): LoadResult<ScheduleDay> {
        val scope = beginScope() ?: return LoadResult.Failure(LoadFailureKind.NOT_AUTHENTICATED)
        return try {
            scopeFailure(scope, group)?.let { return LoadResult.Failure(it) }
            refreshBellsIfPossible(scope)
            scopeFailure(scope, group)?.let { return LoadResult.Failure(it) }
            val response = api.scheduleDay(
                sessionToken = scope.token,
                group = group,
                date = date.toString(),
                subgroup = subgroup,
                force = if (force) "1" else "0",
            )
            finishScoped(scope, group) {
                if (!response.isSuccessful) {
                    val retry = response.headers()["Retry-After"]?.toIntOrNull()
                    recordDelay(retry ?: if (response.code() == 429) 60 else null)
                    val failure = response.apiProblem().toScheduleFailure()
                    return@finishScoped dayFailure(failure, group, date, subgroup)
                }
                val body = response.body() ?: return@finishScoped LoadResult.Failure(LoadFailureKind.INVALID_RESPONSE)
                recordDelay(maxOf(body.retry_after ?: 0, body.cooldown_seconds ?: 0))
                if ((body.rate_limited || body.eios_restricted) && !body.data_available) {
                    return@finishScoped dayFailure(LoadFailureKind.RATE_LIMITED, group, date, subgroup)
                }
                val day = body.toDomain(date, bells)
                when {
                    day.eiosRequired -> LoadResult.Failure(LoadFailureKind.EIOS_REQUIRED)
                    body.phone_offline && !day.dataAvailable -> dayFailure(LoadFailureKind.PHONE_OFFLINE, group, date, subgroup)
                    day.pendingConfirmation && !day.dataAvailable ->
                        LoadResult.Success(day.copy(eiosRequired = false))
                    !day.dataAvailable -> LoadResult.Failure(LoadFailureKind.SERVER)
                    else -> {
                        if (day.dataAvailable) {
                            val previous = cache?.getDay(group, date, subgroup)?.day
                            cache?.putDay(group, date, subgroup, day, nowMillis())
                            if (scopeFailureLocked(scope, group) == null) onDayUpdated?.invoke(previous, day)
                        }
                        LoadResult.Success(day)
                    }
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            finishScoped(scope, group) { dayFailure(error.toFailureKind(), group, date, subgroup) }
        }
    }

    override suspend fun loadWeek(
        group: String,
        date: LocalDate,
        subgroup: Int,
        force: Boolean,
    ): LoadResult<ScheduleWeek> {
        val scope = beginScope() ?: return LoadResult.Failure(LoadFailureKind.NOT_AUTHENTICATED)
        return try {
            scopeFailure(scope, group)?.let { return LoadResult.Failure(it) }
            refreshBellsIfPossible(scope)
            scopeFailure(scope, group)?.let { return LoadResult.Failure(it) }
            val response = api.scheduleWeek(
                sessionToken = scope.token,
                group = group,
                date = date.toString(),
                subgroup = subgroup,
                force = if (force) "1" else "0",
            )
            finishScoped(scope, group) {
                if (!response.isSuccessful) {
                    val retry = response.headers()["Retry-After"]?.toIntOrNull()
                    recordDelay(retry ?: if (response.code() == 429) 60 else null)
                    val failure = response.apiProblem().toScheduleFailure()
                    return@finishScoped weekFailure(failure, group, CollegeTime.weekStart(date), subgroup)
                }
                val body = response.body() ?: return@finishScoped LoadResult.Failure(LoadFailureKind.INVALID_RESPONSE)
                if (body.days.isEmpty()) return@finishScoped LoadResult.Failure(LoadFailureKind.INVALID_RESPONSE)
                if (body.days.all { it.eios_required }) {
                    return@finishScoped LoadResult.Failure(LoadFailureKind.EIOS_REQUIRED)
                }
                if (body.phone_offline && body.days.none { it.data_available }) {
                    return@finishScoped weekFailure(LoadFailureKind.PHONE_OFFLINE, group, CollegeTime.weekStart(date), subgroup)
                }
                val monday = body.monday?.let(::parseDate)
                    ?: body.days.firstNotNullOfOrNull { it.date?.let(::parseDate) }
                    ?: date
                val days = body.days.mapIndexed { index, dto ->
                    val dayDate = dto.date?.let(::parseDate) ?: monday.plusDays(index.toLong())
                    dto.toDomain(dayDate, bells)
                }
                val week = ScheduleWeek(
                    monday = monday,
                    group = body.group.orEmpty().ifBlank { group },
                    subgroup = body.subgroup ?: subgroup,
                    days = days,
                )
                cache?.putWeek(group, CollegeTime.weekStart(date), subgroup, week, nowMillis())
                LoadResult.Success(week)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            finishScoped(scope, group) { weekFailure(error.toFailureKind(), group, CollegeTime.weekStart(date), subgroup) }
        }
    }
}

private fun parseDate(raw: String): LocalDate? = try {
    LocalDate.parse(raw)
} catch (_: DateTimeParseException) {
    null
}

private fun ApiProblem.toScheduleFailure(): LoadFailureKind = when {
    edgeChallenge -> LoadFailureKind.EDGE_CHECK_REQUIRED
    code == "eios_captcha_required" -> LoadFailureKind.EIOS_CHECK_REQUIRED
    status == 401 -> LoadFailureKind.NOT_AUTHENTICATED
    status == 403 && code == "group_forbidden" -> LoadFailureKind.GROUP_FORBIDDEN
    status == 403 && code == "eios_required" -> LoadFailureKind.EIOS_REQUIRED
    status == 403 -> LoadFailureKind.ACCESS_DENIED
    code == "phone_offline" -> LoadFailureKind.PHONE_OFFLINE
    code == "phone_restricted" -> LoadFailureKind.RATE_LIMITED
    status == 429 -> LoadFailureKind.RATE_LIMITED
    status in 500..599 -> LoadFailureKind.SERVER
    else -> LoadFailureKind.INVALID_RESPONSE
}

private fun Throwable.toFailureKind(): LoadFailureKind = when (this) {
    is SocketTimeoutException -> LoadFailureKind.TIMEOUT
    is IOException -> LoadFailureKind.NETWORK
    else -> LoadFailureKind.INVALID_RESPONSE
}

/**
 * Синтетический источник для debug-сборки. Он не маскируется под сервер:
 * интерфейс показывает метку «Демо», а release-сборка не может его включить.
 */
class DemoScheduleRepository : ScheduleRepository {
    override suspend fun availableGroups(): List<String> = DemoData.groups

    override suspend fun hasSubgroups(group: String): Boolean =
        DemoData.week(group, LocalDate.now(), 0).days.any { d -> d.lessons.any { it.subgroup in 1..2 } }

    override suspend fun loadDay(
        group: String,
        date: LocalDate,
        subgroup: Int,
        force: Boolean,
    ): LoadResult<ScheduleDay> {
        delay(320)
        return LoadResult.Success(DemoData.day(group, date, subgroup))
    }

    override suspend fun loadWeek(
        group: String,
        date: LocalDate,
        subgroup: Int,
        force: Boolean,
    ): LoadResult<ScheduleWeek> {
        delay(320)
        return LoadResult.Success(DemoData.week(group, date, subgroup))
    }
}
