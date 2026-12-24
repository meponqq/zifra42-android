package ru.zifra42.app.feature.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.model.CollegeBells
import ru.zifra42.app.core.model.Lesson

class ScheduleChronographTest {

    private fun sampleLesson(
        pair: Int,
        discipline: String,
        subgroup: Int = 0,
        cancelled: Boolean = false,
    ): Lesson {
        val bell = CollegeBells.official.first { it.pair == pair }
        return Lesson(
            key = "$pair-$subgroup-$discipline",
            pairNumber = pair,
            startMinutes = bell.startMinutes,
            endMinutes = bell.endMinutes,
            timeLabel = bell.timeRange,
            discipline = discipline,
            teacher = "Преподаватель",
            room = "каб. 1418",
            subgroup = subgroup,
            isSubstitution = false,
            isSelfStudy = false,
            isOnline = false,
            isCancelled = cancelled,
            originalDiscipline = null,
            originalTeacher = null,
        )
    }

    @Test
    fun inLessonComputesMidpointProgressAndRemainingSeconds() {
        val lessons = listOf(
            sampleLesson(1, "Компьютерные сети"),
            sampleLesson(2, "Математический анализ"),
        )
        // Pair 1: 08:30 (510 min) - 09:45 (585 min), midpoint = 547m30s = 32850s
        val midSec = 510 * 60 + 37 * 60 + 30
        val snap = computeChronographSnapshot(lessons = lessons, nowSeconds = midSec, isToday = true)

        assertEquals(ChronographPhase.IN_LESSON, snap.phase)
        assertEquals("Компьютерные сети", snap.activeLesson?.discipline)
        assertEquals("Математический анализ", snap.nextLesson?.discipline)
        assertEquals(0.5f, snap.progress, 0.001f)
        assertEquals(37 * 60 + 30, snap.remainingSeconds)
        assertEquals(585, snap.nextBellMinutes)
        assertEquals(0, snap.completedPairs)
        assertEquals(2, snap.totalPairs)
    }

    @Test
    fun inBreakReportsNextLessonAndBreakProgress() {
        val lessons = listOf(
            sampleLesson(1, "Компьютерные сети"),
            sampleLesson(2, "Математический анализ"),
        )
        // Break between pair 1 (ends 09:45 = 585m) and pair 2 (starts 09:55 = 595m)
        val breakMid = 590 * 60
        val snap = computeChronographSnapshot(lessons = lessons, nowSeconds = breakMid, isToday = true)

        assertEquals(ChronographPhase.IN_BREAK, snap.phase)
        assertNull(snap.activeLesson)
        assertEquals("Математический анализ", snap.nextLesson?.discipline)
        assertEquals(0.5f, snap.progress, 0.001f)
        assertEquals(300, snap.remainingSeconds)
        assertEquals(595, snap.nextBellMinutes)
        assertEquals(1, snap.completedPairs)
        assertEquals(2, snap.totalPairs)
    }

    @Test
    fun beforeDayAndAfterDayPhasesWork() {
        val lessons = listOf(
            sampleLesson(2, "Математический анализ"),
            sampleLesson(3, "Базы данных"),
        )
        // Before pair 2 (starts 09:55 = 595m)
        val before = computeChronographSnapshot(lessons = lessons, nowSeconds = 9 * 3600 + 30 * 60, isToday = true)
        assertEquals(ChronographPhase.BEFORE_DAY, before.phase)
        assertNull(before.activeLesson)
        assertEquals("Математический анализ", before.nextLesson?.discipline)
        assertEquals(25 * 60, before.remainingSeconds)
        assertEquals(0f, before.progress, 0.001f)
        assertEquals(595, before.nextBellMinutes)

        // After pair 3 (ends 13:05 = 785m)
        val after = computeChronographSnapshot(lessons = lessons, nowSeconds = 14 * 3600, isToday = true)
        assertEquals(ChronographPhase.AFTER_DAY, after.phase)
        assertNull(after.activeLesson)
        assertNull(after.nextLesson)
        assertEquals(0, after.remainingSeconds)
        assertEquals(1f, after.progress, 0.001f)
        assertEquals(1f, after.dayProgress, 0.001f)
        assertNull(after.nextBellMinutes)
        assertEquals(2, after.completedPairs)
    }

    @Test
    fun cancelledLessonsAreSkippedAndSubgroupsDeduplicated() {
        val lessons = listOf(
            sampleLesson(1, "История", cancelled = true),
            sampleLesson(2, "Иностранный язык", subgroup = 1),
            sampleLesson(2, "Иностранный язык", subgroup = 2),
            sampleLesson(4, "Сети"),
        )
        val snap = computeChronographSnapshot(lessons = lessons, nowSeconds = 10 * 3600, isToday = true)

        assertEquals(2, snap.totalPairs)
        assertEquals(6, snap.slots.size)
        assertTrue(snap.slots.first { it.pair == 1 }.hasClass.not())
        assertTrue(snap.slots.first { it.pair == 2 }.hasClass)
        assertTrue(snap.slots.first { it.pair == 4 }.hasClass)
        assertNotNull(snap.activeLesson)
        assertEquals(2, snap.activeLesson?.pairNumber)
    }

    @Test
    fun formatCountdownClockFormatsHoursMinutesSecondsAndZero() {
        assertEquals("00:00", formatCountdownClock(0))
        assertEquals("00:00", formatCountdownClock(-12))
        assertEquals("00:45", formatCountdownClock(45))
        assertEquals("05:09", formatCountdownClock(5 * 60 + 9))
        assertEquals("59:59", formatCountdownClock(3_599))
        assertEquals("1 ч 00 м", formatCountdownClock(3_600))
        assertEquals("1 ч 05 м", formatCountdownClock(3600 + 5 * 60 + 12))
        assertEquals("2 ч 00 м", formatCountdownClock(7200))
    }

    @Test
    fun shouldTickFastMatchesVisibleSecondsThreshold() {
        val lessons = listOf(sampleLesson(2, "Математический анализ"))
        // Pair 2 starts at 09:55 (35700s). 3600s before = 32100s -> no seconds shown (slow tick).
        val oneHourBefore = computeChronographSnapshot(lessons, nowSeconds = 35_700 - 3_600, isToday = true)
        assertEquals(3_600, oneHourBefore.remainingSeconds)
        assertEquals(false, shouldTickFast(oneHourBefore))

        // 3599s before -> MM:SS shown (fast 1s tick).
        val underOneHour = computeChronographSnapshot(lessons, nowSeconds = 35_700 - 3_599, isToday = true)
        assertEquals(3_599, underOneHour.remainingSeconds)
        assertEquals(true, shouldTickFast(underOneHour))

        // After day ends -> no countdown ticking needed.
        val afterDay = computeChronographSnapshot(lessons, nowSeconds = 20 * 3_600, isToday = true)
        assertEquals(ChronographPhase.AFTER_DAY, afterDay.phase)
        assertEquals(false, shouldTickFast(afterDay))
    }
}
