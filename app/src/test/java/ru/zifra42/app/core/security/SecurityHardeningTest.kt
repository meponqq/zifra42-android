package ru.zifra42.app.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.ALLOWED_LAUNCH_TARGETS
import ru.zifra42.app.core.update.MAX_APK_DOWNLOAD_BYTES
import ru.zifra42.app.feature.profile.isSafeExternalUrl

class SecurityHardeningTest {

    @Test
    fun isSafeExternalUrlAllowsOnlyCredentialFreeHttps() {
        assertTrue(isSafeExternalUrl("https://github.com/meponqq/zifra42-android"))
        assertTrue(isSafeExternalUrl("https://github.com/meponqq/zifra42-android/releases"))
        assertFalse(isSafeExternalUrl("http://github.com/meponqq/zifra42-android"))
        assertFalse(isSafeExternalUrl("intent://scan/#Intent;scheme=zxing;end"))
        assertFalse(isSafeExternalUrl("javascript:alert(1)"))
        assertFalse(isSafeExternalUrl("file:///etc/passwd"))
        assertFalse(isSafeExternalUrl("content://settings/system"))
        assertFalse(isSafeExternalUrl("https://user:pass@github.com/meponqq/zifra42-android"))
        assertFalse(isSafeExternalUrl(""))
    }

    @Test
    fun allowedLaunchTargetsRejectUnexpectedValues() {
        assertTrue("today" in ALLOWED_LAUNCH_TARGETS)
        assertTrue("week" in ALLOWED_LAUNCH_TARGETS)
        assertTrue("bells" in ALLOWED_LAUNCH_TARGETS)
        assertTrue("eios" in ALLOWED_LAUNCH_TARGETS)
        assertTrue("profile" in ALLOWED_LAUNCH_TARGETS)
        assertFalse("../admin" in ALLOWED_LAUNCH_TARGETS)
        assertFalse("javascript:alert(1)" in ALLOWED_LAUNCH_TARGETS)
    }

    @Test
    fun maxApkDownloadLimitIsBounded() {
        assertEquals(120L * 1024L * 1024L, MAX_APK_DOWNLOAD_BYTES)
    }
}
