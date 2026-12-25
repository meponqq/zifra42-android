package ru.zifra42.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.security.AuthMethod
import ru.zifra42.app.core.security.AuthSession

class PostAuthSyncTest {
    @Test
    fun realTelegramAdminSessionDisablesDemoAndReplacesSeedGroup() {
        val settings = UserSettings(demoMode = true, group = "ИС-251")
        val session = AuthSession(
            isAuthenticated = true,
            method = AuthMethod.TELEGRAM_BOT,
            group = "ИИ-251",
            isAdmin = true,
            groupLocked = false,
        )
        assertEquals(
            PostAuthSyncAction(disableDemoMode = true, selectGroup = "ИИ-251"),
            resolvePostAuthSync(settings, session),
        )
    }

    @Test
    fun realTelegramSessionEnforcesEiosGroupAndClearsPreviousManualGroup() {
        val settings = UserSettings(demoMode = false, group = "ПИ-241")
        val session = AuthSession(
            isAuthenticated = true,
            method = AuthMethod.TELEGRAM_BOT,
            group = "ИИ-251",
            isAdmin = true,
            groupLocked = false,
        )
        assertEquals(
            PostAuthSyncAction(disableDemoMode = false, selectGroup = "ИИ-251"),
            resolvePostAuthSync(settings, session),
        )
    }

    @Test
    fun realTelegramSessionMatchingGroupIsNoOp() {
        val settings = UserSettings(demoMode = false, group = "ИИ-251")
        val session = AuthSession(
            isAuthenticated = true,
            method = AuthMethod.TELEGRAM_BOT,
            group = "ИИ-251",
            isAdmin = false,
            groupLocked = true,
        )
        assertEquals(
            PostAuthSyncAction(disableDemoMode = false, selectGroup = null),
            resolvePostAuthSync(settings, session),
        )
    }

    @Test
    fun lockedNonAdminEiosSessionEnforcesAccountGroup() {
        val settings = UserSettings(demoMode = false, group = "ИС-251")
        val session = AuthSession(
            isAuthenticated = true,
            method = AuthMethod.EIOS,
            group = "ИИ-251",
            isAdmin = false,
            groupLocked = true,
        )
        assertEquals(
            PostAuthSyncAction(disableDemoMode = false, selectGroup = "ИИ-251"),
            resolvePostAuthSync(settings, session),
        )
    }

    @Test
    fun demoSessionIsNoOp() {
        val settings = UserSettings(demoMode = true, group = "ИС-251")
        val session = AuthSession(
            isAuthenticated = true,
            method = AuthMethod.DEMO,
            group = "ИИ-251",
        )
        assertEquals(PostAuthSyncAction(), resolvePostAuthSync(settings, session))
    }

    @Test
    fun unauthenticatedSessionIsNoOp() {
        val settings = UserSettings(demoMode = true, group = "ИС-251")
        val session = AuthSession(
            isAuthenticated = false,
            method = AuthMethod.TELEGRAM_BOT,
            group = "ИИ-251",
        )
        assertEquals(PostAuthSyncAction(), resolvePostAuthSync(settings, session))
    }
}
