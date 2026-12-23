package ru.zifra42.app.feature.schedule

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.model.UserSettings
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class ScheduleScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val date = LocalDate.of(2026, 12, 23)

    private fun state(mode: ScheduleViewMode = ScheduleViewMode.DAY): ScheduleUiState {
        val day = DemoData.day("ИС-251", date, 0)
        return ScheduleUiState(
            selectedDate = date,
            viewMode = mode,
            group = "ИС-251",
            groups = DemoData.groups,
            isDemo = true,
            day = day.takeIf { mode == ScheduleViewMode.DAY },
            dayLoading = false,
            dayUpdatedAt = "10:00",
            week = DemoData.week("ИС-251", date, 0).takeIf { mode == ScheduleViewMode.WEEK },
            weekLoading = false,
            weekUpdatedAt = "10:00",
        )
    }

    private fun show(
        scheduleState: ScheduleUiState,
        callbacks: ScheduleCallbacks = ScheduleCallbacks(),
    ) {
        composeRule.setContent {
            ZifraTheme(settings = UserSettings(demoMode = true)) {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    ScheduleScreenContent(
                        state = scheduleState,
                        callbacks = callbacks,
                        nowMinutesOverride = 600,
                    )
                }
            }
        }
    }

    @Test
    fun dayCardIsVisibleAndClickReportsLessonAndDate() {
        var clickedLesson: String? = null
        var clickedDate: LocalDate? = null
        show(
            scheduleState = state(),
            callbacks = ScheduleCallbacks(
                onLessonClick = { lesson, lessonDate ->
                    clickedLesson = lesson.discipline
                    clickedDate = lessonDate
                },
            ),
        )

        composeRule.onNodeWithContentDescription("Математический анализ, 09:55-11:10").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Математический анализ, 09:55-11:10").performClick()
        composeRule.waitForIdle()

        assertEquals("Математический анализ", clickedLesson)
        assertEquals(date, clickedDate)
    }

    @Test
    fun nextDayArrowReportsNextDate() {
        var chosen: LocalDate? = null
        show(
            scheduleState = state(),
            callbacks = ScheduleCallbacks(onNextDay = { chosen = date.plusDays(1) }),
        )

        composeRule.onNodeWithContentDescription("Следующий день").performClick()
        composeRule.waitForIdle()

        assertEquals(date.plusDays(1), chosen)
    }

    @Test
    fun emptyDayShowsFriendlyEmptyState() {
        val base = state()
        show(base.copy(day = base.day?.copy(lessons = emptyList())))

        composeRule.onNodeWithText("Пар нет - свободный день").assertIsDisplayed()
    }

    @Test
    fun weekShowsRangeAndCountOfLessons() {
        show(state(mode = ScheduleViewMode.WEEK), ScheduleCallbacks())

        composeRule.onNodeWithText("Неделя · 21-26 декабря").assertIsDisplayed()
        composeRule.onNodeWithText("21 декабря, пн").assertIsDisplayed()
        composeRule.onNodeWithText("4 пары").assertIsDisplayed()
    }

    @Test
    fun modeChangeCallbackFiresFromSegmentedControl() {
        var mode: ScheduleViewMode? = null
        show(
            scheduleState = state(),
            callbacks = ScheduleCallbacks(onModeChange = { mode = it }),
        )

        composeRule.onNodeWithText("Неделя").performClick()
        composeRule.waitForIdle()

        assertEquals(ScheduleViewMode.WEEK, mode)
    }
}
