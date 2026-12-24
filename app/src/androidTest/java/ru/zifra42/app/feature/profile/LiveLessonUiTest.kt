package ru.zifra42.app.feature.profile

import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.model.UserSettings

class LiveLessonUiTest {
    @get:Rule val rule = createComposeRule()

    @Test fun toggleAndDrag() {
        val settings = mutableStateOf(UserSettings(demoMode = true, onboardingCompleted = true, group = "ИС-251"))
        rule.setContent {
            ZifraTheme(settings = settings.value) {
                ProfileScreen(settings = settings.value, onLiveLessonNotificationChange = {
                    settings.value = settings.value.copy(liveLessonNotification = it)
                })
            }
        }
        rule.onNodeWithText("Уведомления").performScrollTo().performClick()
        val toggle = rule.onNodeWithText("Ход пары в уведомлениях")
        toggle.performScrollTo().assertIsOff().performClick().assertIsOn()
        rule.waitForIdle()
        val image = rule.onRoot().captureToImage().asAndroidBitmap()
        InstrumentationRegistry.getInstrumentation().targetContext.openFileOutput("settings-preview.png", 0).use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        toggle.performTouchInput { swipeLeft(startX = width * 0.88f, endX = width * 0.60f) }.assertIsOff()
    }
}
