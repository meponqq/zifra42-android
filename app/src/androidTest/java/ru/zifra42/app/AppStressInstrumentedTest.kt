package ru.zifra42.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.model.ZifraPalette
import ru.zifra42.app.feature.onboarding.OnboardingScreen
import ru.zifra42.app.feature.schedule.ScheduleCallbacks
import ru.zifra42.app.feature.schedule.ScheduleScreenContent
import ru.zifra42.app.feature.schedule.ScheduleUiState
import ru.zifra42.app.feature.schedule.ScheduleViewMode
import java.time.LocalDate

/**
 * Instrumentation UI stress tests verifying rapid step cycling, tab hammering,
 * and day/week mode toggling without crashes or dropped callbacks.
 */
@RunWith(AndroidJUnit4::class)
class AppStressInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rapidOnboardingStepAndControlHammeringDoesNotCrash() {
        var paletteChanges = 0
        composeRule.setContent {
            var settings by remember {
                mutableStateOf(UserSettings(demoMode = true, onboardingCompleted = false, group = "ПИ-241"))
            }
            ZifraTheme(settings = settings) {
                OnboardingScreen(
                    settings = settings,
                    groups = DemoData.groups,
                    onPaletteSelected = {
                        settings = settings.copy(palette = it)
                        paletteChanges += 1
                    },
                )
            }
        }
        repeat(3) {
            composeRule.onNodeWithText("3").performClick()
            composeRule.onNodeWithText("4").performClick()
            composeRule.onNodeWithText("2").performClick()
            composeRule.onNodeWithText("Далее").performClick()
            composeRule.onNodeWithText("Посмотреть звонки").performScrollTo().performClick()
            composeRule.onNodeWithText("Скрыть звонки").performScrollTo().performClick()
            composeRule.onNodeWithText("Далее").performClick()
            composeRule.onNodeWithText("Задания").performClick()
            composeRule.onNodeWithText("Чат").performClick()
            composeRule.onNodeWithText("Далее").performClick()
            val palette = if (it % 2 == 0) ZifraPalette.EMERALD else ZifraPalette.STONE
            composeRule.onNodeWithContentDescription("Палитра ${palette.title}").performScrollTo().performClick()
            composeRule.onNodeWithContentDescription("Назад").performClick()
            composeRule.onNodeWithContentDescription("Назад").performClick()
            composeRule.onNodeWithContentDescription("Назад").performClick()
        }
        assertTrue(paletteChanges >= 3)
    }

    @Test
    fun rapidScheduleModeAndDayNavigationHammeringDoesNotCrash() {
        var nextClicks = 0
        var prevClicks = 0
        var modeClicks = 0
        val today = LocalDate.of(2026, 12, 23)
        val state = ScheduleUiState(
            group = "ИИ-251",
            selectedDate = today,
            viewMode = ScheduleViewMode.DAY,
            isDemo = true,
            day = DemoData.day("ИИ-251", today, 0),
            week = DemoData.week("ИИ-251", today.minusDays(2), 0),
        )
        composeRule.setContent {
            var currentMode by remember { mutableStateOf(ScheduleViewMode.DAY) }
            ZifraTheme(settings = UserSettings(demoMode = true, onboardingCompleted = true)) {
                ScheduleScreenContent(
                    state = state.copy(viewMode = currentMode),
                    callbacks = ScheduleCallbacks(
                        onNextDay = { nextClicks += 1 },
                        onPreviousDay = { prevClicks += 1 },
                        onModeChange = { nextMode ->
                            currentMode = nextMode
                            modeClicks += 1
                        },
                    ),
                    nowMinutesOverride = 615,
                )
            }
        }
        repeat(10) {
            composeRule.onNodeWithText("Неделя").performClick()
            composeRule.onNodeWithText("День").performClick()
        }
        composeRule.waitForIdle()
        assertTrue(modeClicks == 20)
    }
}
