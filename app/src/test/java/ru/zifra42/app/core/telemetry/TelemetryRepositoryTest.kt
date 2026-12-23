package ru.zifra42.app.core.telemetry

import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import ru.zifra42.app.core.designsystem.PerformanceTier
import ru.zifra42.app.core.model.UserSettings
import java.time.Instant

private class FakeTelemetryStorage : TelemetryStorage {
    var installId: String? = null
    var sessions: Int = 0
    var eventsJson: String? = null

    override suspend fun readInstallId(): String? = installId
    override suspend fun writeInstallId(value: String) { installId = value }
    override suspend fun readSessionCount(): Int = sessions
    override suspend fun writeSessionCount(value: Int) { sessions = value }
    override suspend fun readEventsJson(): String? = eventsJson
    override suspend fun writeEventsJson(value: String) { eventsJson = value }
    override suspend fun clearEventsAndSessions() {
        eventsJson = null
        sessions = 0
    }
}

class TelemetryRepositoryTest {
    private fun fakeProfile(settings: UserSettings, tier: PerformanceTier) = DeviceProfile(
        appVersion = "0.1.0",
        appVersionCode = 1,
        buildType = "debug",
        updateChannel = settings.updateChannel.name,
        androidSdk = 35,
        androidRelease = "15",
        manufacturer = "Test",
        brand = "Test",
        model = "Device",
        primaryAbi = "arm64-v8a",
        screenWidthDp = 412,
        screenHeightDp = 915,
        densityDpi = 420,
        refreshRateHz = 120,
        performanceTier = tier.name,
        isLowRamDevice = false,
        cpuCores = 8,
        locale = "ru-RU",
        timezone = "Asia/Novokuznetsk",
        themeMode = settings.themeMode.name,
        palette = settings.palette.name,
        font = settings.font.name,
        density = settings.density.name,
    )

    @Test
    fun sanitizeDropsSecretsAndPersonalKeys() {
        val cleaned = sanitizeTelemetryAttributes(
            mapOf(
                "screen" to "home",
                "access_token" to "abc",
                "password" to "hunter2",
                "Cookie" to "sid=1",
                "eios_login" to "ivanov",
                "initData" to "query_id=123",
                "username" to "mepon",
                "auth_method" to "eios",
                "tier" to "HIGH",
            ),
        )
        assertEquals(mapOf("screen" to "home", "tier" to "HIGH"), cleaned)
    }

    @Test
    fun ringBufferCapsAtMaxEvents() = runTest {
        val storage = FakeTelemetryStorage()
        val repo = TelemetryRepository(
            storage = storage,
            deviceProfileProvider = ::fakeProfile,
            uploader = { Response.success(Unit) },
            clock = { Instant.parse("2026-12-23T07:00:00Z") },
        )
        repeat(65) { i ->
            repo.recordEvent("screen_view", enabled = true, attributes = mapOf("index" to i.toString()))
        }
        val snap = repo.snapshot(UserSettings(telemetryEnabled = true), PerformanceTier.HIGH)
        assertEquals(TELEMETRY_MAX_EVENTS, snap.eventCount)
        assertEquals("64", snap.recentEvents.first().attributes["index"])
        assertEquals(1, snap.sessionCount)
    }

    @Test
    fun disabledTelemetryDropsEventsAndNeverUploads() = runTest {
        val storage = FakeTelemetryStorage()
        var uploadCalls = 0
        val repo = TelemetryRepository(
            storage = storage,
            deviceProfileProvider = ::fakeProfile,
            uploader = {
                uploadCalls += 1
                Response.success(Unit)
            },
        )
        repo.recordEvent("app_open", enabled = false)
        val flushed = repo.flushIfEnabled(UserSettings(telemetryEnabled = false), PerformanceTier.HIGH)
        val snap = repo.snapshot(UserSettings(telemetryEnabled = false), PerformanceTier.HIGH)
        assertFalse(flushed)
        assertEquals(0, uploadCalls)
        assertEquals(0, snap.eventCount)
    }

    @Test
    fun http404StopsFurtherFlushesQuietlyForSession() = runTest {
        val storage = FakeTelemetryStorage()
        var uploadCalls = 0
        val repo = TelemetryRepository(
            storage = storage,
            deviceProfileProvider = ::fakeProfile,
            uploader = {
                uploadCalls += 1
                Response.error(404, "not found".toResponseBody("text/plain".toMediaType()))
            },
        )
        repo.recordEvent("app_open", enabled = true)
        assertFalse(repo.flushIfEnabled(UserSettings(telemetryEnabled = true), PerformanceTier.HIGH))
        assertFalse(repo.flushIfEnabled(UserSettings(telemetryEnabled = true), PerformanceTier.HIGH))
        assertEquals(1, uploadCalls)
        repo.clearLocalData()
        val afterClear = repo.snapshot(UserSettings(telemetryEnabled = true), PerformanceTier.HIGH)
        assertEquals(0, afterClear.eventCount)
        assertEquals(0, afterClear.sessionCount)
        assertTrue(afterClear.installId.isNotBlank())
    }
}
