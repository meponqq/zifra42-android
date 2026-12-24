package ru.zifra42.app.core.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import ru.zifra42.app.core.model.CollegeBells
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.ScheduleBell
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.ScheduleDayDto
import ru.zifra42.app.core.model.ScheduleWeek
import ru.zifra42.app.core.model.WeekDto
import ru.zifra42.app.core.model.toDomain
import ru.zifra42.app.core.network.ZifraApi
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
    LoadFailureKind.NETWORK,
    LoadFailureKind.TIMEOUT,
    LoadFailureKind.RATE_LIMITED,
    LoadFailureKind.SERVER,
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
    private val tokenProvider: () -> String?,
) : ScheduleRepository {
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
        val token = tokenProvider() ?: return emptyList()
        return runCatching { api.groups(token).all_groups }
            .getOrElse { if (it is CancellationException) throw it else emptyList() }
    }

    private suspend fun refreshBellsIfPossible(token: String) {
        if (bells !== CollegeBells.official) return
        runCatching { api.bells(token).bells.toDomain() }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?.let { bells = it }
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
        val token = tokenProvider() ?: return LoadResult.Failure(LoadFailureKind.NOT_AUTHENTICATED)
        return try {
            refreshBellsIfPossible(token)
            val response = api.scheduleDay(
                sessionToken = token,
                group = group,
                date = date.toString(),
                subgroup = subgroup,
                force = if (force) "1" else "0",
            )
            if (!response.isSuccessful) {
                val retry = response.headers()["Retry-After"]?.toIntOrNull()
                recordDelay(retry ?: if (response.code() == 429) 60 else null)
                val failure = if (response.code() == 403) {
                    val rawErr = runCatching { response.errorBody()?.string().orEmpty() }.getOrDefault("")
                    if (rawErr.contains("group_forbidden")) LoadFailureKind.GROUP_FORBIDDEN else LoadFailureKind.EIOS_REQUIRED
                } else {
                    response.code().toFailureKind()
                }
                return dayFailure(failure, group, date, subgroup)
            }
            val body = response.body() ?: return LoadResult.Failure(LoadFailureKind.INVALID_RESPONSE)
            recordDelay(maxOf(body.retry_after ?: 0, body.cooldown_seconds ?: 0))
            if ((body.rate_limited || body.eios_restricted) && !body.data_available) {
                return dayFailure(LoadFailureKind.RATE_LIMITED, group, date, subgroup)
            }
            val day = body.toDomain(date, bells)
            when {
                day.eiosRequired -> LoadResult.Failure(LoadFailureKind.EIOS_REQUIRED)
                day.pendingConfirmation && !day.dataAvailable ->
                    LoadResult.Success(day.copy(eiosRequired = false))
                !day.dataAvailable -> LoadResult.Failure(LoadFailureKind.SERVER)
                else -> {
                    if (day.dataAvailable) {
                        val previous = cache?.getDay(group, date, subgroup)?.day
                        cache?.putDay(group, date, subgroup, day, nowMillis())
                        onDayUpdated?.invoke(previous, day)
                    }
                    LoadResult.Success(day)
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            dayFailure(error.toFailureKind(), group, date, subgroup)
        }
    }

    override suspend fun loadWeek(
        group: String,
        date: LocalDate,
        subgroup: Int,
        force: Boolean,
    ): LoadResult<ScheduleWeek> {
        val token = tokenProvider() ?: return LoadResult.Failure(LoadFailureKind.NOT_AUTHENTICATED)
        return try {
            refreshBellsIfPossible(token)
            val response = api.scheduleWeek(
                sessionToken = token,
                group = group,
                date = date.toString(),
                subgroup = subgroup,
                force = if (force) "1" else "0",
            )
            if (!response.isSuccessful) {
                val failure = if (response.code() == 403) {
                    val rawErr = runCatching { response.errorBody()?.string().orEmpty() }.getOrDefault("")
                    if (rawErr.contains("group_forbidden")) LoadFailureKind.GROUP_FORBIDDEN else LoadFailureKind.EIOS_REQUIRED
                } else {
                    response.code().toFailureKind()
                }
                return weekFailure(failure, group, CollegeTime.weekStart(date), subgroup)
            }
            val body = response.body() ?: return LoadResult.Failure(LoadFailureKind.INVALID_RESPONSE)
            if (body.days.isEmpty()) return LoadResult.Failure(LoadFailureKind.INVALID_RESPONSE)
            if (body.days.all { it.eios_required }) {
                return LoadResult.Failure(LoadFailureKind.EIOS_REQUIRED)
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
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            weekFailure(error.toFailureKind(), group, CollegeTime.weekStart(date), subgroup)
        }
    }
}

private fun parseDate(raw: String): LocalDate? = try {
    LocalDate.parse(raw)
} catch (_: DateTimeParseException) {
    null
}

private fun Int.toFailureKind(): LoadFailureKind = when (this) {
    401 -> LoadFailureKind.NOT_AUTHENTICATED
    403 -> LoadFailureKind.EIOS_REQUIRED
    429 -> LoadFailureKind.RATE_LIMITED
    in 500..599 -> LoadFailureKind.SERVER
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
