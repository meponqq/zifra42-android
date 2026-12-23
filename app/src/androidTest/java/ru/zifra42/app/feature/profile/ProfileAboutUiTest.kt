package ru.zifra42.app.feature.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.model.BuildIdentity
import ru.zifra42.app.core.model.UserSettings

@RunWith(AndroidJUnit4::class)
class ProfileAboutUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun aboutSectionDisplaysBuildIdentityAndLicense() {
        val identity = BuildIdentity.current()
        composeRule.setContent {
            ZifraTheme(settings = UserSettings(demoMode = true, onboardingCompleted = true)) {
                ProfileScreen(
                    settings = UserSettings(demoMode = true, onboardingCompleted = true),
                )
            }
        }
        composeRule.onNodeWithText("Приложение и безопасность").performScrollTo().performClick()
        composeRule.onNodeWithText("О приложении").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(identity.licenseIdentifier, substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(identity.gitCommitHash, substring = true).performScrollTo().assertIsDisplayed()
    }
}
