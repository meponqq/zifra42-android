package ru.zifra42.app.feature.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.data.CachedScheduleDay
import ru.zifra42.app.core.data.CachedScheduleWeek
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.data.MAX_CACHE_AGE_MILLIS
import ru.zifra42.app.core.data.freshestDay
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.ScheduleWeek
import ru.zifra42.app.core.notifications.lessonProgress
import java.time.LocalDate

class WidgetStateTest {
    private val date = LocalDate.of(2026, 12, 21)
    private val seed: ScheduleDay = DemoData.day("ИС-251", date, 0)
    private val first: Lesson = seed.lessons[0].copy(key = "one", startMinutes = 500, endMinutes = 580, isCancelled = false)
    private val second: Lesson = first.copy(key = "two", startMinutes = 600, endMinutes = 680, room = "1418")
    private val day: ScheduleDay = seed.copy(lessons = listOf(second, first))
    private val direct = CachedScheduleDay(day, 100)
    private val week = CachedScheduleWeek(ScheduleWeek(date, day.group, 0, listOf(seed)), 200)

    @Test fun beforeStart() {
        val state = widgetState(day, null, 499)
        assertEquals("08:20", state.time)
        assertEquals(WidgetPhase.UPCOMING, state.phase)
        assertEquals(-1, state.progress)
        assertEquals(500, nextWidgetAlarmMinute(state, 499))
    }

    @Test fun inclusiveStart() {
        val startState = widgetState(day, null, 500)
        assertEquals(580, startState.boundary)
        assertEquals(WidgetPhase.ACTIVE, startState.phase)
        assertEquals("09:40", widgetState(day, null, 579).time)
        val midState = widgetState(day, null, 540)
        assertEquals(50, midState.progress)
        assertEquals(545, nextWidgetAlarmMinute(midState, 540))
        assertEquals(580, nextWidgetAlarmMinute(widgetState(day, null, 578), 578))
        assertEquals(-1, widgetState(day, null, 499).progress)
        assertEquals(-1, widgetState(day, null, 680).progress)
    }

    @Test fun exclusiveEndAndRoom() {
        val state = widgetState(day, null, 580)
        assertEquals(second, state.selected)
        assertEquals(600, state.boundary)
        assertEquals(WidgetPhase.BREAK, state.phase)
        assertEquals(600, nextWidgetAlarmMinute(state, 580))
        assertTrue(state.footer.contains("4 этаж"))
    }

    @Test fun cancelledNextIsSkipped() {
        val state = widgetState(day.copy(lessons = listOf(first, second.copy(isCancelled = true))), null, 580)
        assertNull(state.selected)
        assertEquals("Пары закончились", state.title)
        assertEquals(WidgetPhase.FINISHED, state.phase)
    }

    @Test fun cancelledIsNotFree() {
        val cancelled = day.copy(lessons = listOf(first.copy(isCancelled = true)))
        val cancelledState = widgetState(cancelled, null, 420)
        assertEquals("Все пары отменены", cancelledState.title)
        assertEquals(WidgetPhase.FINISHED, cancelledState.phase)

        val emptyState = widgetState(day.copy(lessons = emptyList()), null, 420)
        assertEquals("Свободный день", emptyState.title)
        assertEquals(WidgetPhase.EMPTY, emptyState.phase)
    }

    @Test fun missingAndOfflineStates() {
        val missing = widgetState(null, null, 0)
        assertEquals("Нет расписания", missing.title)
        assertEquals(WidgetPhase.OFFLINE, missing.phase)

        val pending = widgetState(day.copy(dataAvailable = false, pendingConfirmation = true), null, 0)
        assertEquals("Ждём подтверждения", pending.title)
        assertEquals(WidgetPhase.PENDING, pending.phase)

        val offlineCached = widgetState(day.copy(isOffline = true), null, 540)
        assertEquals(WidgetPhase.ACTIVE, offlineCached.phase)
        assertTrue(offlineCached.isOffline)
    }

    @Test fun privacyAndAuthStates() {
        val privacy = WidgetState("Расписание скрыто", "Откройте приложение", phase = WidgetPhase.PRIVACY)
        assertEquals(WidgetPhase.PRIVACY, privacy.phase)
        assertNull(privacy.selected)
        assertEquals(-1, privacy.progress)

        val auth = widgetState(day.copy(eiosRequired = true), null, 540)
        assertEquals(WidgetPhase.AUTH_REQUIRED, auth.phase)
    }

    @Test fun tomorrowOnlyWhenConfirmed() {
        val tomorrow = day.copy(date = date.plusDays(1))
        assertEquals("08:20", widgetState(day, tomorrow, 680).time)
        assertEquals("", widgetState(day, tomorrow.copy(pendingConfirmation = true), 680).time)
    }

    @Test fun newestValidDayWins() {
        assertEquals(seed, freshestDay(date, direct, week, 200)?.day)
        assertEquals(day, freshestDay(date, direct.copy(savedAtMillis = 201), week, 201)?.day)
        assertEquals(seed, freshestDay(date, null, week, 200)?.day)
    }

    @Test fun wrongDateExpiredAndFutureRejected() {
        assertNull(freshestDay(date.plusDays(1), direct, week, 300))
        assertNull(freshestDay(date, direct, week, MAX_CACHE_AGE_MILLIS + 201))
        assertNull(freshestDay(date, direct, week, 99))
    }

    @Test fun notificationStartsEvenWhenOpenedBeforeFirstLesson() {
        assertEquals(500, lessonProgress(day, 480).nextMinute)
        assertEquals(0, lessonProgress(day, 500).percent)
        assertEquals(50, lessonProgress(day, 540).percent)
        assertEquals(580, lessonProgress(day, 579).nextMinute)
        assertNull(lessonProgress(day, 580).lesson)
        assertEquals(600, lessonProgress(day, 580).nextMinute)
        assertEquals(1440, lessonProgress(day, 680).nextMinute)
    }

    @Test fun noProgressForCancelledOrPendingLessons() {
        assertNull(lessonProgress(day.copy(pendingConfirmation = true), 540).lesson)
        assertNull(lessonProgress(day.copy(lessons = listOf(first.copy(isCancelled = true))), 540).lesson)
    }

    @Test fun layouts() {
        assertEquals(WidgetSize.COMPACT, widgetSize(280, 64))
        assertEquals(WidgetSize.SQUARE, widgetSize(130, 130))
        assertEquals(WidgetSize.LIVE, widgetSize(280, 130))
        assertEquals(WidgetSize.DAY, widgetSize(280, 230))
    }
}
