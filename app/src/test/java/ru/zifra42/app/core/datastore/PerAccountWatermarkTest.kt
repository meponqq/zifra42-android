package ru.zifra42.app.core.datastore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.security.AuthMethod
import ru.zifra42.app.core.security.AuthSession
import ru.zifra42.app.core.security.accountWatermarkKey

class PerAccountWatermarkTest {
    @Test
    fun accountWatermarkKeyIsStableNonPiiAndNullForGuestOrDemo() {
        assertNull(AuthSession(isAuthenticated = false).accountWatermarkKey())
        assertNull(AuthSession(isAuthenticated = true, method = AuthMethod.DEMO, eiosLogin = "demo").accountWatermarkKey())

        val a1 = AuthSession(isAuthenticated = true, method = AuthMethod.TELEGRAM_BOT, eiosLogin = "Student_A", telegramUsername = "tg_a")
        val a2 = AuthSession(isAuthenticated = true, method = AuthMethod.TELEGRAM_BOT, eiosLogin = " student_a ", telegramUsername = "TG_A")
        val b = AuthSession(isAuthenticated = true, method = AuthMethod.TELEGRAM_BOT, eiosLogin = "student_b", telegramUsername = "tg_b")

        val keyA1 = a1.accountWatermarkKey()!!
        assertEquals(keyA1, a2.accountWatermarkKey())
        assertNotEquals(keyA1, b.accountWatermarkKey())
        assertEquals(16, keyA1.length)
        assertTrue(!keyA1.contains("student", ignoreCase = true))
    }

    @Test
    fun userSettingsIsolatesWatermarksByAccountAndFallsBackToLegacy() {
        val settings = UserSettings(
            lastPushEventId = 42L,
            pushWatermarks = mapOf("acctA" to 100L),
        )
        assertEquals(100L, settings.lastPushEventIdFor("acctA"))
        assertEquals(0L, settings.lastPushEventIdFor("acctB"))
        assertEquals(42L, settings.lastPushEventIdFor(null))
    }

    @Test
    fun parseAndSerializeRoundTripsAndCapsAtEightEntries() {
        val parsed = parsePushWatermarks("a=10;bad;b=0;c=-5;d=20;=30;e=30")
        assertEquals(mapOf("a" to 10L, "d" to 20L, "e" to 30L), parsed)

        val oversized = (1..12).associate { "k$it" to it.toLong() }
        val encoded = serializePushWatermarks(oversized)
        val roundTripped = parsePushWatermarks(encoded)
        assertEquals(MAX_PUSH_WATERMARKS, roundTripped.size)
        assertEquals(12L, roundTripped["k12"])
        assertNull(roundTripped["k1"])
    }
}
