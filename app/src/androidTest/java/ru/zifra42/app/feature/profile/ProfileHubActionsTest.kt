package ru.zifra42.app.feature.profile

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.zifra42.app.core.data.EiosSnapshot
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.security.AuthMethod
import ru.zifra42.app.core.security.AuthSession

@RunWith(AndroidJUnit4::class)
class ProfileHubActionsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun guestCanEnterLoginAndFindConnectionWithoutAnAccount() {
        var logins = 0
        var inSection = false
        val settings = UserSettings()
        compose.setContent {
            ZifraTheme(settings = settings) {
                ProfileScreen(
                    settings = settings,
                    onOpenAuth = { logins++ },
                    onSubScreenChange = { inSection = it },
                )
            }
        }
        compose.onNodeWithText("Гостевой доступ").assertIsDisplayed()
        compose.onNodeWithText("Войти").performClick()
        compose.onNodeWithText("Связь через телефон").assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals(1, logins)
            assertTrue(inSection)
        }
    }

    @Test
    fun compactScreenKeepsAccountNameAndAccessibleLogoutWhenTextIsLarge() {
        var logouts = 0
        val settings = UserSettings()
        compose.setContent {
            ZifraTheme(settings = settings) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.5f)) {
                    ProfileScreen(
                        modifier = Modifier.width(320.dp),
                        settings = settings,
                        session = AuthSession(isAuthenticated = true, method = AuthMethod.EIOS, displayName = "Студент"),
                        onRequestLogout = { logouts++ },
                    )
                }
            }
        }
        compose.onNodeWithText("Студент").assertIsDisplayed()
        compose.onNodeWithText("Аккаунт ЭИОС не привязан").assertIsDisplayed()
        compose.onNodeWithContentDescription("Выйти из аккаунта").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, logouts) }
    }

    @Test
    fun linkedEiosAndNewsAreVisibleWithoutSearchingSettings() {
        var inSection = false
        val settings = UserSettings()
        compose.setContent {
            ZifraTheme(settings = settings) {
                ProfileScreen(
                    settings = settings,
                    session = AuthSession(
                        isAuthenticated = true,
                        method = AuthMethod.EIOS,
                        displayName = "Студент",
                        eiosLinked = true,
                    ),
                    onSubScreenChange = { inSection = it },
                )
            }
        }
        compose.onNodeWithText("Аккаунт ЭИОС привязан").assertIsDisplayed()
        compose.onNodeWithContentDescription("Новости и обновления").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(inSection) }
    }

    @Test
    fun linkedEiosSnapshotShowsAcademicCardAtCompactLargeFont() {
        val settings = UserSettings()
        compose.setContent {
            ZifraTheme(settings = settings) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.5f)) {
                    ProfileScreen(
                        modifier = Modifier.width(320.dp),
                        settings = settings,
                        session = AuthSession(
                            isAuthenticated = true,
                            method = AuthMethod.EIOS,
                            displayName = "Студент",
                            eiosLinked = true,
                        ),
                        eiosSnapshot = EiosSnapshot(
                            linked = true,
                            course = "2 курс",
                            specialty = "09.02.07 Информационные системы",
                            curator = "Волкова М.С.",
                            groupRank = 3,
                            groupTotal = 24,
                        ),
                    )
                }
            }
        }
        compose.onNodeWithText("Курс").assertIsDisplayed()
        compose.onNodeWithText("2 курс").assertIsDisplayed()
        compose.onNodeWithText("Специальность").assertIsDisplayed()
        compose.onNodeWithText("Куратор").assertIsDisplayed()
        compose.onNodeWithText("Волкова М.С.").assertIsDisplayed()
        compose.onNodeWithText("Место в группе").assertIsDisplayed()
        compose.onNodeWithText("3 из 24").assertIsDisplayed()
    }
}
