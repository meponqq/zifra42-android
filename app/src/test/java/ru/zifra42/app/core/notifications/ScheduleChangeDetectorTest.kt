package ru.zifra42.app.core.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleDay
import java.time.LocalDate

class ScheduleChangeDetectorTest {
    private val date = LocalDate.of(2026, 12, 23)

    private fun lesson(
        pair: Int = 2,
        discipline: String = "Математический анализ",
        room: String = "каб. 312",
        cancelled: Boolean = false,
        substitution: Boolean = false,
    ) = Lesson(
        key = "$pair|0|$discipline",
        pairNumber = pair,
        startMinutes = 595,
        endMinutes = 670,
        timeLabel = "09:55-11:10",
        discipline = discipline,
        teacher = "Волкова М.С.",
        room = room,
        subgroup = 0,
        isSubstitution = substitution,
        isSelfStudy = false,
        isOnline = false,
        isCancelled = cancelled,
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
    fun returnsEmptyWhenNoChanges() {
        val sample = day(listOf(lesson()))
        assertTrue(ScheduleChangeDetector.diff(sample, sample).isEmpty())
    }

    @Test
    fun detectsCancellationSubstitutionAndRoomChange() {
        val prev = day(
            listOf(
                lesson(pair = 1, discipline = "Физика", room = "каб. 101"),
                lesson(pair = 2, discipline = "Математика", room = "каб. 201"),
                lesson(pair = 3, discipline = "История", room = "каб. 301"),
            ),
        )
        val curr = day(
            listOf(
                lesson(pair = 1, discipline = "Физика", room = "каб. 101", cancelled = true),
                lesson(pair = 2, discipline = "Алгоритмы", room = "каб. 201", substitution = true),
                lesson(pair = 3, discipline = "История", room = "каб. 405"),
            ),
        )
        val diff = ScheduleChangeDetector.diff(prev, curr)
        assertEquals(3, diff.size)
        assertTrue(diff.any { it is ScheduleChange.Cancelled && it.pairNumber == 1 })
        assertTrue(diff.any { it is ScheduleChange.Substitution && it.pairNumber == 2 && it.oldDiscipline == "Математика" })
        assertTrue(diff.any { it is ScheduleChange.RoomChanged && it.pairNumber == 3 && it.newRoom == "каб. 405" })
    }

    @Test
    fun ignoresDifferentDatesOrGroups() {
        val prev = day(listOf(lesson()))
        val otherDate = prev.copy(date = date.plusDays(1), lessons = listOf(lesson(cancelled = true)))
        val otherGroup = prev.copy(group = "ПИ-241", lessons = listOf(lesson(cancelled = true)))
        assertTrue(ScheduleChangeDetector.diff(prev, otherDate).isEmpty())
        assertTrue(ScheduleChangeDetector.diff(prev, otherGroup).isEmpty())
    }
}
