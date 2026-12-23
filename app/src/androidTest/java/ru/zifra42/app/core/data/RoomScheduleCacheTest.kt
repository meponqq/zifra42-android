package ru.zifra42.app.core.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.ScheduleWeek
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class RoomScheduleCacheTest {
    private lateinit var database: ZifraCacheDatabase
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val date = LocalDate.of(2026, 12, 23)

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, ZifraCacheDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun dayPayloadIsUpsertedAndReadFromRoom() = runBlocking {
        val dao = database.scheduleCacheDao()
        val key = dayCacheKey("ИС-251", date, 0)
        val day = ScheduleDay(
            date = date,
            group = "ИС-251",
            subgroup = 0,
            lessons = listOf(
                Lesson(
                    key = "2|0|Базы данных|каб. 410|false|0",
                    pairNumber = 2,
                    startMinutes = 9 * 60 + 55,
                    endMinutes = 11 * 60 + 10,
                    timeLabel = "09:55-11:10",
                    discipline = "Базы данных",
                    teacher = "Преподаватель",
                    room = "каб. 410",
                    subgroup = 0,
                    isSubstitution = false,
                    isSelfStudy = false,
                    isOnline = false,
                    isCancelled = false,
                    originalDiscipline = null,
                    originalTeacher = null,
                ),
            ),
            dataAvailable = true,
            eiosRequired = false,
            pendingConfirmation = false,
            isOffline = false,
            cacheTime = null,
            isChanged = false,
            academicStatus = null,
        )
        val entity = ScheduleDayCacheEntity(key, encodeCachedDay(day, json), 1_000L)

        dao.upsertDay(entity)
        val read = dao.getDay(key)
        val decoded = decodeCachedDay(read?.payload.orEmpty(), json)

        assertEquals(1_000L, read?.savedAtMillis)
        assertEquals(day, decoded)
    }

    @Test
    fun weekPayloadIsUpsertedAndClearedInRoom() = runBlocking {
        val dao = database.scheduleCacheDao()
        val monday = LocalDate.of(2026, 12, 21)
        val key = weekCacheKey("ИС-251", monday, 0)
        val week = ScheduleWeek(monday = monday, group = "ИС-251", subgroup = 0, days = emptyList())
        dao.upsertWeek(ScheduleWeekCacheEntity(key, encodeCachedWeek(week, json), 2_000L))

        val read = dao.getWeek(key)
        assertEquals(week, decodeCachedWeek(read?.payload.orEmpty(), json))

        dao.clearWeeks()
        assertEquals(null, dao.getWeek(key))
    }
}
