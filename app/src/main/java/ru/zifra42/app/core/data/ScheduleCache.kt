package ru.zifra42.app.core.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.zifra42.app.core.model.AcademicStatus
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.ScheduleWeek
import java.time.LocalDate

data class CachedScheduleDay(val day: ScheduleDay, val savedAtMillis: Long)

data class CachedScheduleWeek(val week: ScheduleWeek, val savedAtMillis: Long)

/**
 * Абстракция локального кэша. Room-реализация ниже; JVM-тесты подменяют её
 * in-memory фейком, поэтому сетевой fallback можно проверить без Android.
 */
interface ScheduleCache {
    suspend fun getDay(group: String, date: LocalDate, subgroup: Int): CachedScheduleDay?
    suspend fun putDay(group: String, date: LocalDate, subgroup: Int, day: ScheduleDay, savedAtMillis: Long)
    suspend fun getWeek(group: String, monday: LocalDate, subgroup: Int): CachedScheduleWeek?
    suspend fun putWeek(group: String, monday: LocalDate, subgroup: Int, week: ScheduleWeek, savedAtMillis: Long)
    suspend fun clear()
}

@Entity(tableName = "schedule_day_cache")
internal data class ScheduleDayCacheEntity(
    @PrimaryKey val cacheKey: String,
    val payload: String,
    val savedAtMillis: Long,
)

@Entity(tableName = "schedule_week_cache")
internal data class ScheduleWeekCacheEntity(
    @PrimaryKey val cacheKey: String,
    val payload: String,
    val savedAtMillis: Long,
)

@Dao
internal interface ScheduleCacheDao {
    @Query("SELECT * FROM schedule_day_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun getDay(key: String): ScheduleDayCacheEntity?

    @Upsert
    suspend fun upsertDay(entity: ScheduleDayCacheEntity)

    @Query("SELECT * FROM schedule_week_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun getWeek(key: String): ScheduleWeekCacheEntity?

    @Upsert
    suspend fun upsertWeek(entity: ScheduleWeekCacheEntity)

    @Query("DELETE FROM schedule_day_cache")
    suspend fun clearDays()

    @Query("DELETE FROM schedule_week_cache")
    suspend fun clearWeeks()
}

@Database(
    entities = [ScheduleDayCacheEntity::class, ScheduleWeekCacheEntity::class],
    version = 1,
    exportSchema = false,
)
internal abstract class ZifraCacheDatabase : RoomDatabase() {
    abstract fun scheduleCacheDao(): ScheduleCacheDao
}

/**
 * Room-хранилище последнего успешного расписания. Полезная нагрузка - JSON
 * доменных моделей, поэтому эволюция DTO не требует миграции столбцов;
 * повреждённая запись просто игнорируется и будет заменена сетью.
 */
class RoomScheduleCache(
    context: Context,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    },
    private val onChanged: () -> Unit = {},
) : ScheduleCache {
    private val dao = Room.databaseBuilder(
        context.applicationContext,
        ZifraCacheDatabase::class.java,
        "zifra_schedule_cache.db",
    ).build().scheduleCacheDao()

    override suspend fun getDay(group: String, date: LocalDate, subgroup: Int): CachedScheduleDay? {
        val direct = dao.getDay(dayKey(group, date, subgroup))?.let { stored ->
            decodeCachedDay(stored.payload, json)?.let { CachedScheduleDay(it, stored.savedAtMillis) }
        }
        val week = getWeek(group, ru.zifra42.app.core.model.CollegeTime.weekStart(date), subgroup)
        return freshestDay(date, direct, week, System.currentTimeMillis())
    }

    override suspend fun putDay(
        group: String,
        date: LocalDate,
        subgroup: Int,
        day: ScheduleDay,
        savedAtMillis: Long,
    ) {
        dao.upsertDay(
            ScheduleDayCacheEntity(
                cacheKey = dayKey(group, date, subgroup),
                payload = encodeCachedDay(day, json),
                savedAtMillis = savedAtMillis,
            ),
        )
        onChanged()
    }

    override suspend fun getWeek(group: String, monday: LocalDate, subgroup: Int): CachedScheduleWeek? {
        val stored = dao.getWeek(weekKey(group, monday, subgroup)) ?: return null
        val week = decodeCachedWeek(stored.payload, json) ?: return null
        return CachedScheduleWeek(week, stored.savedAtMillis)
    }

    override suspend fun putWeek(
        group: String,
        monday: LocalDate,
        subgroup: Int,
        week: ScheduleWeek,
        savedAtMillis: Long,
    ) {
        dao.upsertWeek(
            ScheduleWeekCacheEntity(
                cacheKey = weekKey(group, monday, subgroup),
                payload = encodeCachedWeek(week, json),
                savedAtMillis = savedAtMillis,
            ),
        )
        onChanged()
    }

    override suspend fun clear() {
        dao.clearDays()
        dao.clearWeeks()
        onChanged()
    }
}

internal fun freshestDay(
    date: LocalDate,
    direct: CachedScheduleDay?,
    week: CachedScheduleWeek?,
    now: Long,
): CachedScheduleDay? {
    val fromWeek = week?.week?.days?.firstOrNull {
        it.date == date && it.dataAvailable && !it.eiosRequired
    }?.let { CachedScheduleDay(it, week.savedAtMillis) }
    return listOfNotNull(direct, fromWeek)
        .filter { it.day.date == date && now - it.savedAtMillis in 0..MAX_CACHE_AGE_MILLIS }
        .maxByOrNull { it.savedAtMillis }
}

internal fun dayCacheKey(group: String, date: LocalDate, subgroup: Int): String =
    "day|${group.trim()}|$date|$subgroup"

internal fun weekCacheKey(group: String, monday: LocalDate, subgroup: Int): String =
    "week|${group.trim()}|$monday|$subgroup"

private fun dayKey(group: String, date: LocalDate, subgroup: Int) = dayCacheKey(group, date, subgroup)

private fun weekKey(group: String, monday: LocalDate, subgroup: Int) = weekCacheKey(group, monday, subgroup)

@Serializable
private data class CachedAcademicStatusPayload(
    val code: String,
    val title: String,
    val shortTitle: String,
    val description: String,
    val startDate: String?,
    val endDate: String?,
) {
    fun toDomain() = AcademicStatus(
        code = code,
        title = title,
        shortTitle = shortTitle,
        description = description,
        startDate = startDate?.let(::parseLocalDate),
        endDate = endDate?.let(::parseLocalDate),
    )

    companion object {
        fun from(value: AcademicStatus) = CachedAcademicStatusPayload(
            code = value.code,
            title = value.title,
            shortTitle = value.shortTitle,
            description = value.description,
            startDate = value.startDate?.toString(),
            endDate = value.endDate?.toString(),
        )
    }
}

@Serializable
private data class CachedDayPayload(
    val date: String,
    val group: String,
    val subgroup: Int,
    val lessons: List<Lesson>,
    val dataAvailable: Boolean,
    val eiosRequired: Boolean,
    val pendingConfirmation: Boolean,
    val isOffline: Boolean,
    val cacheTime: String?,
    val isChanged: Boolean,
    val academicStatus: CachedAcademicStatusPayload?,
) {
    fun toDomain() = ScheduleDay(
        date = parseLocalDate(date),
        group = group,
        subgroup = subgroup,
        lessons = lessons,
        dataAvailable = dataAvailable,
        eiosRequired = eiosRequired,
        pendingConfirmation = pendingConfirmation,
        isOffline = isOffline,
        cacheTime = cacheTime,
        isChanged = isChanged,
        academicStatus = academicStatus?.toDomain(),
    )

    companion object {
        fun from(value: ScheduleDay) = CachedDayPayload(
            date = value.date.toString(),
            group = value.group,
            subgroup = value.subgroup,
            lessons = value.lessons,
            dataAvailable = value.dataAvailable,
            eiosRequired = value.eiosRequired,
            pendingConfirmation = value.pendingConfirmation,
            isOffline = value.isOffline,
            cacheTime = value.cacheTime,
            isChanged = value.isChanged,
            academicStatus = value.academicStatus?.let(CachedAcademicStatusPayload::from),
        )
    }
}

@Serializable
private data class CachedWeekPayload(
    val monday: String,
    val group: String,
    val subgroup: Int,
    val days: List<CachedDayPayload>,
) {
    fun toDomain() = ScheduleWeek(
        monday = parseLocalDate(monday),
        group = group,
        subgroup = subgroup,
        days = days.map(CachedDayPayload::toDomain),
    )

    companion object {
        fun from(value: ScheduleWeek) = CachedWeekPayload(
            monday = value.monday.toString(),
            group = value.group,
            subgroup = value.subgroup,
            days = value.days.map(CachedDayPayload::from),
        )
    }
}

private fun parseLocalDate(value: String): LocalDate = LocalDate.parse(value)

internal fun encodeCachedDay(day: ScheduleDay, json: Json): String =
    json.encodeToString(CachedDayPayload.from(day))

internal fun decodeCachedDay(raw: String, json: Json): ScheduleDay? =
    runCatching { json.decodeFromString<CachedDayPayload>(raw).toDomain() }.getOrNull()

internal fun encodeCachedWeek(week: ScheduleWeek, json: Json): String =
    json.encodeToString(CachedWeekPayload.from(week))

internal fun decodeCachedWeek(raw: String, json: Json): ScheduleWeek? =
    runCatching { json.decodeFromString<CachedWeekPayload>(raw).toDomain() }.getOrNull()
