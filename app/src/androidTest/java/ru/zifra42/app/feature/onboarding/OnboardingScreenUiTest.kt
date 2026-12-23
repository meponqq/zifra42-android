package ru.zifra42.app.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.model.UserSettings

@RunWith(AndroidJUnit4::class)
class OnboardingScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(
        onGroupSelected: (String) -> Unit = {},
        onPaletteSelected: (ru.zifra42.app.core.model.ZifraPalette) -> Unit = {},
        onFinish: () -> Unit = {},
    ) {
        composeRule.setContent {
            ZifraTheme(settings = UserSettings(demoMode = true, onboardingCompleted = false)) {
                OnboardingScreen(
                    settings = UserSettings(demoMode = true, onboardingCompleted = false),
                    groups = DemoData.groups,
                    onGroupSelected = onGroupSelected,
                    onPaletteSelected = onPaletteSelected,
                    onSkip = onFinish,
                    onFinish = onFinish,
                )
            }
        }
    }

    @Test
    fun allFourStepsAdvanceAndFinish() {
        var selectedGroup: String? = null
        var finished = 0
        show(onGroupSelected = { selectedGroup = it }, onFinish = { finished += 1 })

        composeRule.onNodeWithText("Расписание всегда под рукой").assertIsDisplayed()
        composeRule.onNodeWithText("Далее").performClick()

        composeRule.onNodeWithText("Ваша группа").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Группа ПИ-241").performClick()
        assertEquals("ПИ-241", selectedGroup)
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
        composeRule.onNodeWithText("Пример ЭИОС · Что сдать на этой неделе").assertIsDisplayed()
    }
}
