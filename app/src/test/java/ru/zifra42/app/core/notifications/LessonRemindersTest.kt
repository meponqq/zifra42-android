package ru.zifra42.app.core.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.Lesson
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

class LessonRemindersTest {
    private val date = LocalDate.of(2026, 12, 23)
    private val lesson = Lesson(
        key = "reminder-test",
        pairNumber = 2,
        startMinutes = 9 * 60 + 55,
        endMinutes = 11 * 60 + 10,
        timeLabel = "09:55-11:10",
        discipline = "Тестовая дисциплина",
        teacher = "Преподаватель",
        room = "каб. 1",
        subgroup = 0,
        isSubstitution = false,
        isSelfStudy = false,
        isOnline = false,
        isCancelled = false,
        originalDiscipline = null,
        originalTeacher = null,
    )

    private fun collegeTime(hour: Int, minute: Int): Long =
        ZonedDateTime.of(date, LocalTime.of(hour, minute), CollegeTime.zone)
            .toInstant().toEpochMilli()

    @Test
    fun `ten minute reminder uses college timezone`() {
        val now = collegeTime(9, 44)
        assertEquals(60_000L, reminderDelayMillis(lesson, date, now, 10))
    }

    @Test
    fun `custom lead interval is respected`() {
        val now = collegeTime(9, 39)
        assertEquals(60_000L, reminderDelayMillis(lesson, date, now, 15))
    }

    @Test
    fun `already inside lead window schedules immediately`() {
        val now = collegeTime(9, 50)
        assertEquals(0L, reminderDelayMillis(lesson, date, now, 10))
    }

    @Test
    fun `past lesson and invalid lesson do not schedule`() {
        assertNull(reminderDelayMillis(lesson, date, collegeTime(11, 30), 10))
        assertNull(reminderDelayMillis(lesson.copy(startMinutes = 0, endMinutes = 0), date, 0L))
        assertNull(reminderDelayMillis(lesson, date, collegeTime(8, 0), 500))
    }
}
