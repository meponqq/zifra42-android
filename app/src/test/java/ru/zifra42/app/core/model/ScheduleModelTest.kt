package ru.zifra42.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

class ScheduleModelTest {
    @Test
    fun `calendar headings use standalone month names without changing dates`() {
        val date = LocalDate.of(2026, 12, 23)
        assertEquals("Декабрь 2026", CollegeTime.monthTitle(YearMonth.from(date)))
        assertEquals("Май 2027", CollegeTime.monthTitle(YearMonth.of(2027, 5)))
        assertEquals("23 декабря", CollegeTime.formatDayMonth(date))
    }

    @Test
    fun `only the selected college day uses the live clock`() {
        val today = LocalDate.of(2026, 12, 23)
        assertEquals(1440, scheduleMinute(today.minusDays(1), today, 600))
        assertEquals(600, scheduleMinute(today, today, 600))
        assertEquals(-1, scheduleMinute(today.plusDays(1), today, 600))
    }

    @Test
    fun `a future date never marks the first lesson as next`() {
        val first = lesson("first", 510, 585)
        assertEquals(LessonState.UPCOMING, timelineFor(first, -1, first.key).state)
        assertEquals(LessonState.CANCELLED, timelineFor(first.copy(isCancelled = true), -1, first.key).state)
    }

    @Test
    fun `smart default date handles weekend and end of classes`() {
        val zone = CollegeTime.zone
        fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): ZonedDateTime =
            ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone)

        assertEquals(LocalDate.of(2026, 12, 23), CollegeTime.smartDefaultDate(at(2026, 12, 23, 10, 0)))
        assertEquals(LocalDate.of(2026, 12, 28), CollegeTime.smartDefaultDate(at(2026, 12, 27, 10, 0)))
        assertEquals(LocalDate.of(2026, 12, 24), CollegeTime.smartDefaultDate(at(2026, 12, 23, 18, 0)))
        assertEquals(LocalDate.of(2026, 12, 28), CollegeTime.smartDefaultDate(at(2026, 12, 26, 18, 0)))
    }

    @Test
    fun `college week runs monday to saturday`() {
        val week = CollegeTime.studyWeek(LocalDate.of(2026, 12, 23))

        assertEquals(6, week.size)
        assertEquals(LocalDate.of(2026, 12, 21), week.first())
        assertEquals(LocalDate.of(2026, 12, 26), week.last())
        assertEquals(7, CollegeTime.calendarWeek(LocalDate.of(2026, 12, 23)).size)
        assertEquals(LocalDate.of(2026, 12, 27), CollegeTime.calendarWeek(LocalDate.of(2026, 12, 23)).last())
        assertEquals("23 декабря, ср", CollegeTime.formatDayMonthWeekday(LocalDate.of(2026, 12, 23)))
    }

    @Test
    fun `clock parsing and formatting are stable`() {
        assertEquals(9 * 60 + 55, parseClock("09:55"))
        assertEquals("09:55", formatClock(9 * 60 + 55))
        assertEquals(0, parseClock("bad"))
        assertEquals("00:00", formatClock(-10))
    }

    @Test
    fun `lesson transitions at exact boundaries`() {
        val lesson = lesson("a", start = 595, end = 670)

        assertEquals(LessonState.NEXT, timelineFor(lesson, 594, "a").state)
        assertEquals(LessonState.CURRENT, timelineFor(lesson, 595, "a").state)
        val midway = timelineFor(lesson, 632, "a")
        assertEquals(LessonState.CURRENT, midway.state)
        assertEquals(0.5f, midway.progress, 0.01f)
        assertEquals(LessonState.PAST, timelineFor(lesson, 670, "a").state)
    }

    @Test
    fun `next lesson skips cancelled and current entries`() {
        val lessons = listOf(
            lesson("first", 600, 675),
            lesson("cancelled", 700, 775, cancelled = true),
            lesson("second", 720, 795),
        )

        assertNull(nextLessonKey(lessons, 800))
        assertEquals("second", nextLessonKey(lessons, 600))
        assertEquals(LessonState.NEXT, timelineFor(lessons[2], 600, "second").state)
        assertEquals(LessonState.CANCELLED, timelineFor(lessons[1], 600, "second").state)
    }

    @Test
    fun `dto maps server field names and pending flags`() {
        val dto = ScheduleDayDto(
            group = "ИС-251",
            date = "2026-12-23",
            subgroup = 1,
            data_available = true,
            eios_required = false,
            is_changed = true,
            cache_time = "10:00",
            items = listOf(
                ScheduleLessonDto(
                    pair = 2,
                    discipline = "Базы данных",
                    resolved_teacher = "Лебедев И.А.",
                    room = "каб. 410",
                    subgroup = 1,
                    is_substitution = true,
                    original_discipline = "Проектирование",
                ),
            ),
        )

        val day = dto.toDomain(LocalDate.of(2026, 12, 23), CollegeBells.official)

        assertEquals(1, day.lessons.size)
        with(day.lessons.single()) {
            assertEquals(2, pairNumber)
            assertEquals("09:55-11:10", timeLabel)
            assertEquals("Лебедев И.А.", teacher)
            assertEquals("каб. 410", room)
            assertTrue(isSubstitution)
            assertEquals("Проектирование", originalDiscipline)
        }
        assertTrue(day.isChanged)
        assertFalse(day.isOffline)
    }

    @Test
    fun `dto keeps an unanswered day pending instead of empty`() {
        val dto = ScheduleDayDto(
            date = "2026-12-23",
            data_available = false,
            pending_confirmation = true,
        )
        val day = dto.toDomain(LocalDate.of(2026, 12, 23), CollegeBells.official)

        assertFalse(day.dataAvailable)
        assertTrue(day.pendingConfirmation)
        assertTrue(day.lessons.isEmpty())
    }

    @Test
    fun `demo data respects subgroup and free sunday`() {
        val wednesday = ru.zifra42.app.core.data.DemoData.day("ИС-251", LocalDate.of(2026, 12, 23), 0)
        val firstGroup = ru.zifra42.app.core.data.DemoData.day("ИС-251", LocalDate.of(2026, 12, 23), 1)
        val sunday = ru.zifra42.app.core.data.DemoData.day("ИС-251", LocalDate.of(2026, 12, 27), 0)

        assertTrue(wednesday.lessons.any { it.subgroup == 2 })
        assertTrue(firstGroup.lessons.none { it.subgroup == 2 })
        assertTrue(firstGroup.lessons.any { it.subgroup == 0 })
        assertTrue(sunday.lessons.isEmpty())
        assertTrue(sunday.dataAvailable)
    }

    @Test
    fun `decodeCollegeRoom parses 4-digit room codes`() {
        assertEquals("1 корпус · 4 этаж · каб. 18", decodeCollegeRoom("каб. 1418"))
        assertEquals("2 корпус · 2 этаж · каб. 4", decodeCollegeRoom("2204"))
        assertNull(decodeCollegeRoom("каб. 312"))
        assertNull(decodeCollegeRoom("Спортзал"))
    }

    private fun lesson(
        key: String,
        start: Int,
        end: Int,
        cancelled: Boolean = false,
    ) = Lesson(
        key = key,
        pairNumber = 1,
        startMinutes = start,
        endMinutes = end,
        timeLabel = "",
        discipline = "Тест",
        teacher = "",
        room = "",
        subgroup = 0,
        isSubstitution = false,
        isSelfStudy = false,
        isOnline = false,
        isCancelled = cancelled,
        originalDiscipline = null,
        originalTeacher = null,
    )
}
