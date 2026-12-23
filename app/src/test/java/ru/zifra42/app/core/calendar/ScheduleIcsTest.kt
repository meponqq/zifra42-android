package ru.zifra42.app.core.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleDay
import java.time.Instant
import java.time.LocalDate

class ScheduleIcsTest {
    private val date = LocalDate.of(2026, 12, 23)
    private fun lesson(
        key: String = "lesson-1",
        discipline: String = "Математический анализ",
    ) = Lesson(
        key = key,
        pairNumber = 2,
        startMinutes = 9 * 60 + 55,
        endMinutes = 11 * 60 + 10,
        timeLabel = "09:55-11:10",
        discipline = discipline,
        teacher = "Волкова М.С.",
        room = "каб. 312",
        subgroup = 0,
        isSubstitution = false,
        isSelfStudy = false,
        isOnline = false,
        isCancelled = false,
        originalDiscipline = null,
        originalTeacher = null,
    )

    private fun day(lessons: List<Lesson>) = ScheduleDay(
        date = date,
        group = "ИС-251",
        subgroup = 0,
        lessons = lessons,
        dataAvailable = true,
        eiosRequired = false,
        pendingConfirmation = false,
        isOffline = false,
        cacheTime = null,
        isChanged = false,
        academicStatus = null,
    )

    @Test
    fun `event uses utc start and end and includes location`() {
        val ics = ScheduleIcs.build(listOf(day(listOf(lesson()))), Instant.parse("2026-12-22T00:00:00Z"))

        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"))
        assertTrue(ics.contains("DTSTART:20261223T025500Z"))
        assertTrue(ics.contains("DTEND:20261223T041000Z"))
        assertTrue(ics.contains("SUMMARY:Математический анализ"))
        assertTrue(ics.contains("LOCATION:каб. 312"))
        assertTrue(ics.contains("DESCRIPTION:Пара 2\\; Волкова М.С."))
        assertTrue(ics.contains("DTSTAMP:20261222T000000Z"))
    }

    @Test
    fun `cancelled lessons and unavailable days are skipped`() {
        val cancelled = lesson(key = "cancelled").copy(isCancelled = true)
        val unavailable = day(listOf(lesson(key = "hidden"))).copy(dataAvailable = false)

        val ics = ScheduleIcs.build(listOf(day(listOf(cancelled)), unavailable))

        assertFalse(ics.contains("BEGIN:VEVENT"))
        assertEquals(1, ics.windowed("BEGIN:VCALENDAR".length).count { it == "BEGIN:VCALENDAR" })
    }

    @Test
    fun `text special characters are escaped`() {
        val ics = ScheduleIcs.build(
            listOf(day(listOf(lesson(discipline = "Анализ, часть; 1\\2")))),
            Instant.parse("2026-12-22T00:00:00Z"),
        )

        assertTrue(ics.contains("SUMMARY:Анализ\\, часть\\; 1\\\\2"))
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
    }

    @Test
    fun `lessonEpochRangeMillis converts Novokuznetsk time accurately and rejects invalid ranges`() {
        val range = lessonEpochRangeMillis(date, 9 * 60 + 55, 11 * 60 + 10)
        assertEquals(Instant.parse("2026-12-23T02:55:00Z").toEpochMilli(), range?.first)
        assertEquals(Instant.parse("2026-12-23T04:10:00Z").toEpochMilli(), range?.second)
        assertEquals(null, lessonEpochRangeMillis(date, 0, 600))
        assertEquals(null, lessonEpochRangeMillis(date, 600, 600))
        assertEquals(null, lessonEpochRangeMillis(date, 650, 600))
    }
}
