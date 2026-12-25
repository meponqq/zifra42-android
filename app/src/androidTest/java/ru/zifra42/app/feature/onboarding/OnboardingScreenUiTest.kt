package ru.zifra42.app.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.model.UserSettings

@RunWith(AndroidJUnit4::class)
class OnboardingScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(
        onPaletteSelected: (ru.zifra42.app.core.model.ZifraPalette) -> Unit = {},
        onFinish: () -> Unit = {},
    ) {
        composeRule.setContent {
            ZifraTheme(settings = UserSettings(demoMode = true, onboardingCompleted = false)) {
                OnboardingScreen(
                    settings = UserSettings(demoMode = true, onboardingCompleted = false),
                    onPaletteSelected = onPaletteSelected,
                    onSkip = onFinish,
                    onFinish = onFinish,
                )
            }
        }
    }

    @Test
    fun allFourStepsAdvanceAndFinishWithoutGroupPicker() {
        var finished = 0
        show(onFinish = { finished += 1 })

        composeRule.onNodeWithText("Расписание всегда под рукой").assertIsDisplayed()
        composeRule.onNodeWithText("Далее").performClick()

        composeRule.onNodeWithText("Звонки и детали пары").assertIsDisplayed()
        composeRule.onNodeWithText("Поиск группы").assertDoesNotExist()
        composeRule.onNodeWithText("Посмотреть звонки").performClick()
        composeRule.onNodeWithText("Скрыть звонки").assertIsDisplayed()
        composeRule.onNodeWithText("Далее").performClick()

        composeRule.onNodeWithText("Больше чем расписание").assertIsDisplayed()
        composeRule.onNodeWithText("Далее").performClick()

        composeRule.onNodeWithText("Сделаем по-вашему").assertIsDisplayed()
        composeRule.onNodeWithText("Начать").performClick()
        assertEquals(1, finished)
    }

    @Test
    fun skipFinishesWithoutAdvancing() {
        var finished = 0
        show(onFinish = { finished += 1 })

        composeRule.onNodeWithText("Пропустить").performClick()
        composeRule.waitForIdle()

        assertEquals(1, finished)
    }

    @Test
    fun interactivePairAndEiosTabsUpdateDisplayedDetails() {
        show()

        composeRule.onNodeWithText("Математический анализ").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("3-я пара: Базы данных").performClick()
        composeRule.onNodeWithText("Базы данных").assertIsDisplayed()

        composeRule.onNodeWithText("Далее").performClick()
        composeRule.onNodeWithText("Далее").performClick()
        composeRule.onNodeWithText("Задания").performClick()
        composeRule.onNodeWithText("Что сдать на этой неделе").assertIsDisplayed()
    }

    @Test
    fun progressSegmentsNavigateAcrossAllFourSteps() {
        val settings = UserSettings(onboardingCompleted = false)
        composeRule.setContent {
            ZifraTheme(settings = settings) {
                OnboardingScreen(settings = settings)
            }
        }
        composeRule.onNodeWithContentDescription("Шаг 1 из 4").assertIsSelected()
        composeRule.onNodeWithContentDescription("Шаг 2 из 4").performClick().assertIsSelected()
        composeRule.onNodeWithText("Звонки и детали пары").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Шаг 3 из 4").performClick().assertIsSelected()
        composeRule.onNodeWithText("Больше чем расписание").assertIsDisplayed()
    }
}
