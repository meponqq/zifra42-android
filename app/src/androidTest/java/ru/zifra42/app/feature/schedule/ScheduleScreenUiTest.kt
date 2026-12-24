package ru.zifra42.app.feature.schedule

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.designsystem.ZifraAdaptiveScaffold
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraNavItem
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
    fun dayArrowsAreRemovedFromMainSchedule() {
        show(scheduleState = state())

        composeRule.onNodeWithContentDescription("Предыдущий день").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Следующий день").assertDoesNotExist()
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

    @Test
    fun captureCleanHomePreview() {
        val previewDate = LocalDate.now()
        val demoDay = DemoData.day("ИС-251", previewDate, 0)
        val previewState = ScheduleUiState(
            selectedDate = previewDate,
            viewMode = ScheduleViewMode.DAY,
            group = "ИС-251",
            groups = DemoData.groups,
            isDemo = true,
            day = demoDay,
            dayLoading = false,
            dayUpdatedAt = "09:15",
            week = DemoData.week("ИС-251", previewDate, 0),
            weekLoading = false,
            weekUpdatedAt = "09:15",
        )
        val navItems = listOf(
            ZifraNavItem("home", "Главная", ZifraIcons.Home),
            ZifraNavItem("eios", "ЭИОС", ZifraIcons.Eios),
            ZifraNavItem("profile", "Профиль", ZifraIcons.Profile),
        )
        composeRule.setContent {
            ZifraTheme(settings = UserSettings(demoMode = true, onboardingCompleted = true, group = "ИС-251")) {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    ZifraAdaptiveScaffold(
                        items = navItems,
                        selectedKey = "home",
                        onSelect = {},
                    ) { innerPadding ->
                        ScheduleScreenContent(
                            state = previewState,
                            callbacks = ScheduleCallbacks(),
                            modifier = Modifier.fillMaxSize().padding(innerPadding),
                            nowMinutesOverride = 615,
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val image = composeRule.onRoot().captureToImage().asAndroidBitmap()
        InstrumentationRegistry.getInstrumentation().targetContext.openFileOutput("home-preview.png", 0).use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
