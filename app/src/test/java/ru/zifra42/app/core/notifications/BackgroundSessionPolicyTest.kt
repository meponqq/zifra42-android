package ru.zifra42.app.core.notifications

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.data.EiosSnapshot
import ru.zifra42.app.core.security.AuthMethod
import ru.zifra42.app.core.security.AuthSession
import ru.zifra42.app.mayReadScheduleGroup

class BackgroundSessionPolicyTest {
    @Test fun onlyAllowedCachedGroupCanBeReadWithPersistedSession() {
        // Cold-start persisted real identity can have no in-memory access token.
        val locked = AuthSession(isAuthenticated = true, method = AuthMethod.EIOS,
            group = "ПИ-241", groupLocked = true, accessToken = null)
        assertTrue(locked.mayReadScheduleGroup(" пи-241 "))
        assertFalse(locked.mayReadScheduleGroup("ПИ-242"))
        assertFalse(locked.copy(group = null).mayReadScheduleGroup("ПИ-241"))
        assertFalse(locked.copy(isAuthenticated = false).mayReadScheduleGroup("ПИ-241"))
        assertFalse(locked.copy(method = AuthMethod.DEMO).mayReadScheduleGroup("ПИ-241"))
        assertTrue(locked.copy(isAdmin = true).mayReadScheduleGroup("ПИ-242"))
        assertTrue(locked.copy(groupLocked = false).mayReadScheduleGroup("ПИ-242"))
        assertFalse(locked.copy(groupLocked = false).mayReadScheduleGroup(" "))
    }

    @Test fun notificationBaselineMustNotAdvanceFromPartialOrOfflineSnapshot() {
        val snapshot = EiosSnapshot(linked = true)
        assertTrue(EiosUpdateDetector.canSeedBaseline(snapshot))
        assertFalse(EiosUpdateDetector.canSeedBaseline(snapshot.copy(linked = false)))
        assertFalse(EiosUpdateDetector.canSeedBaseline(snapshot.copy(phoneOffline = true)))
        assertFalse(EiosUpdateDetector.canSeedBaseline(snapshot.copy(tasksAvailable = false)))
        assertFalse(EiosUpdateDetector.canSeedBaseline(snapshot.copy(chatAvailable = false)))
    }
}
