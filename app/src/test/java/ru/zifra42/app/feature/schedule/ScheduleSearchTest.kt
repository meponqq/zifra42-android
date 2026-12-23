package ru.zifra42.app.feature.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleDay
import java.time.LocalDate

class ScheduleSearchTest {
    private val mon = LocalDate.of(2026, 12, 21)
    private val tue = LocalDate.of(2026, 12, 22)

    private fun lesson(
        key: String,
        pair: Int,
        discipline: String,
        teacher: String = "Волкова М.С.",
        room: String = "каб. 312",
        originalDiscipline: String? = null,
    ) = Lesson(
        key = key,
        pairNumber = pair,
        startMinutes = 8 * 60 + 30 + (pair - 1) * 90,
        endMinutes = 9 * 60 + 45 + (pair - 1) * 90,
        timeLabel = "",
        discipline = discipline,
        teacher = teacher,
        room = room,
        subgroup = 0,
        isSubstitution = originalDiscipline != null,
        isSelfStudy = false,
        isOnline = false,
        isCancelled = false,
        originalDiscipline = originalDiscipline,
        originalTeacher = null,
    )

    private fun day(date: LocalDate, lessons: List<Lesson>, available: Boolean = true) = ScheduleDay(
        date = date,
        group = "ИС-251",
        subgroup = 0,
        lessons = lessons,
        dataAvailable = available,
        eiosRequired = false,
        pendingConfirmation = false,
        isOffline = false,
        cacheTime = null,
        isChanged = false,
        academicStatus = null,
    )

    @Test
    fun `blank query returns empty list`() {
        val d = day(mon, listOf(lesson("1", 1, "Алгебра")))
        assertTrue(searchScheduleLessons("   ", d, listOf(d)).isEmpty())
    }

    @Test
    fun `multi-token query matches across discipline teacher and room`() {
        val d1 = day(mon, listOf(lesson("1", 1, "Математический анализ", "Волкова М.С.", "каб. 312")))
        val d2 = day(tue, listOf(lesson("2", 2, "Базы данных", "Петров А.И.", "каб. 410")))

        val hits = searchScheduleLessons("анализ 312 волк", d1, listOf(d1, d2))

        assertEquals(1, hits.size)
        assertEquals(mon, hits.first().date)
        assertEquals("Предмет", hits.first().matchedField)
    }

    @Test
    fun `day overrides empty week entry and matches original discipline`() {
        val weekEmpty = day(mon, emptyList(), available = false)
        val loadedDay = day(mon, listOf(lesson("sub", 2, "Физика", "Иванов И.И.", "каб. 201", originalDiscipline = "История")))

        val hits = searchScheduleLessons("история", loadedDay, listOf(weekEmpty))

        assertEquals(1, hits.size)
        assertEquals("Замена", hits.first().matchedField)
    }

    @Test
    fun `maxResults caps returned hits`() {
        val d = day(mon, (1..6).map { lesson("k$it", it, "Программирование $it") })
        val hits = searchScheduleLessons("программ", d, listOf(d), maxResults = 3)
        assertEquals(3, hits.size)
    }
}
