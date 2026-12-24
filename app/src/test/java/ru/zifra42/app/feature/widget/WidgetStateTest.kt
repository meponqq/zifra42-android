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
import java.time.LocalDate
import ru.zifra42.app.core.notifications.lessonProgress

class WidgetStateTest {
    private val date = LocalDate.of(2026, 12, 21)
    private val seed: ScheduleDay = DemoData.day("ИС-251", date, 0)
    private val first: Lesson = seed.lessons[0].copy(key = "one", startMinutes = 500, endMinutes = 580, isCancelled = false)
    private val second: Lesson = first.copy(key = "two", startMinutes = 600, endMinutes = 680, room = "1418")
    private val day: ScheduleDay = seed.copy(lessons = listOf(second, first))
    private val direct = CachedScheduleDay(day, 100)
    private val week = CachedScheduleWeek(ScheduleWeek(date, day.group, 0, listOf(seed)), 200)

    @Test fun beforeStart() {
        assertEquals("08:20", widgetState(day, null, 499).time)
    }

    @Test fun inclusiveStart() {
        assertEquals(580, widgetState(day, null, 500).boundary)
        assertEquals("09:40", widgetState(day, null, 579).time)
        assertEquals(50, widgetState(day, null, 540).progress)
        assertEquals(-1, widgetState(day, null, 499).progress)
        assertEquals(-1, widgetState(day, null, 680).progress)
    }

    @Test fun exclusiveEndAndRoom() {
        val state = widgetState(day, null, 580)
        assertEquals(second, state.selected)
        assertEquals(600, state.boundary)
        assertTrue(state.footer.contains("4 этаж"))
    }

    @Test fun cancelledNextIsSkipped() {
        val state = widgetState(day.copy(lessons = listOf(first, second.copy(isCancelled = true))), null, 580)
        assertNull(state.selected)
        assertEquals("Пары закончились", state.title)
    }

    @Test fun cancelledIsNotFree() {
        val cancelled = day.copy(lessons = listOf(first.copy(isCancelled = true)))
        assertEquals("Все пары отменены", widgetState(cancelled, null, 420).title)
        assertEquals("Свободный день", widgetState(day.copy(lessons = emptyList()), null, 420).title)
    }

    @Test fun missingIsNotFree() {
        assertEquals("Нет расписания", widgetState(null, null, 0).title)
        assertEquals("Ждём подтверждения", widgetState(day.copy(dataAvailable = false, pendingConfirmation = true), null, 0).title)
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
