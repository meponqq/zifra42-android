package ru.zifra42.app.core.telemetry

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.view.Display
import android.view.WindowManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import retrofit2.Response
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.designsystem.PerformanceTier
import ru.zifra42.app.core.model.UserSettings
import java.io.IOException
import java.time.Instant
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

private val Context.telemetryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zifra_telemetry_v1",
)

internal const val TELEMETRY_MAX_EVENTS = 50
private val forbiddenAttributeTokens = listOf(
    "token",
    "pass",
    "pwd",
    "cookie",
    "login",
    "secret",
    "auth",
    "initdata",
    "email",
    "phone",
    "user_id",
    "username",
)

@Serializable
data class DeviceProfile(
    val appVersion: String,
    val appVersionCode: Int,
    val buildType: String,
    val updateChannel: String,
    val androidSdk: Int,
    val androidRelease: String,
    val manufacturer: String,
    val brand: String,
    val model: String,
    val primaryAbi: String,
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val densityDpi: Int,
    val refreshRateHz: Int,
    val performanceTier: String,
    val isLowRamDevice: Boolean,
    val cpuCores: Int,
    val locale: String,
    val timezone: String,
    val themeMode: String,
    val palette: String,
    val font: String,
    val density: String,
)

@Serializable
data class TelemetryEvent(
    val timestampUtc: String,
    val name: String,
    val attributes: Map<String, String> = emptyMap(),
)

@Serializable
data class TelemetryBatchPayload(
    val installId: String,
    val sessionCount: Int,
    val device: DeviceProfile,
    val events: List<TelemetryEvent>,
)

data class TelemetrySnapshot(
    val installId: String,
    val sessionCount: Int,
    val eventCount: Int,
    val recentEvents: List<TelemetryEvent>,
    val device: DeviceProfile,
    val diagnosticJson: String,
)

/** Strips any attribute key that could carry credentials, tokens, or personal identifiers. */
internal fun sanitizeTelemetryAttributes(raw: Map<String, String>): Map<String, String> {
    if (raw.isEmpty()) return emptyMap()
    val clean = linkedMapOf<String, String>()
    for ((key, value) in raw) {
        val k = key.trim().lowercase(Locale.ROOT)
        if (k.isEmpty() || k.length > 48) continue
        if (forbiddenAttributeTokens.any { token -> k.contains(token) }) continue
        clean[k] = value.trim().take(120)
        if (clean.size >= 12) break
    }
    return clean
}

internal fun appendBoundedEvent(
    existing: List<TelemetryEvent>,
    event: TelemetryEvent,
    maxEvents: Int = TELEMETRY_MAX_EVENTS,
): List<TelemetryEvent> {
    if (maxEvents <= 0) return emptyList()
    val combined = existing + event
    return if (combined.size > maxEvents) combined.takeLast(maxEvents) else combined
}

/** Storage abstraction enabling fast deterministic JVM tests. */
interface TelemetryStorage {
    suspend fun readInstallId(): String?
    suspend fun writeInstallId(value: String)
    suspend fun readSessionCount(): Int
    suspend fun writeSessionCount(value: Int)
    suspend fun readEventsJson(): String?
    suspend fun writeEventsJson(value: String)
    suspend fun clearEventsAndSessions()
}

class DataStoreTelemetryStorage(context: Context) : TelemetryStorage {
    private val store = context.applicationContext.telemetryDataStore
    private val installIdKey = stringPreferencesKey("install_id")
    private val sessionCountKey = intPreferencesKey("session_count")
    private val eventsKey = stringPreferencesKey("events_json")

    private suspend fun prefs(): Preferences = try {
        store.data.first()
    } catch (_: IOException) {
        emptyPreferences()
    }

    override suspend fun readInstallId(): String? = prefs()[installIdKey]

    override suspend fun writeInstallId(value: String) {
        store.edit { it[installIdKey] = value }
    }

    override suspend fun readSessionCount(): Int = prefs()[sessionCountKey] ?: 0

    override suspend fun writeSessionCount(value: Int) {
        store.edit { it[sessionCountKey] = value.coerceAtLeast(0) }
    }

    override suspend fun readEventsJson(): String? = prefs()[eventsKey]

    override suspend fun writeEventsJson(value: String) {
        store.edit { it[eventsKey] = value }
    }

    override suspend fun clearEventsAndSessions() {
        store.edit { prefs ->
            prefs.remove(eventsKey)
            prefs[sessionCountKey] = 0
        }
    }
}

/**
 * Privacy-safe client telemetry repository.
 *
 * Uses a random per-install UUID (never Android ID, IMEI, MAC, or account logins),
 * sanitizes all event attributes, caps the local ring buffer at [TELEMETRY_MAX_EVENTS],
 * respects [UserSettings.telemetryEnabled], and flushes at most once per foreground
 * session with zero retries or background wakeups.
 */
class TelemetryRepository(
    private val storage: TelemetryStorage,
    private val deviceProfileProvider: (UserSettings, PerformanceTier) -> DeviceProfile,
    private val uploader: suspend (TelemetryBatchPayload) -> Response<Unit>,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    },
    private val clock: () -> Instant = { Instant.now() },
) {
    private val mutex = Mutex()
    @Volatile private var flushedThisSession = false
    @Volatile private var endpointUnavailableForSession = false
    @Volatile private var sessionIncremented = false

    private suspend fun ensureInstallId(): String {
        storage.readInstallId()?.takeIf(String::isNotBlank)?.let { return it }
        val generated = UUID.randomUUID().toString()
        storage.writeInstallId(generated)
        return generated
    }

    private suspend fun readEventsLocked(): List<TelemetryEvent> {
        val raw = storage.readEventsJson() ?: return emptyList()
        return runCatching { json.decodeFromString<List<TelemetryEvent>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun recordEvent(
        name: String,
        enabled: Boolean,
        attributes: Map<String, String> = emptyMap(),
    ) = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext
        val cleanName = name.trim().lowercase(Locale.ROOT).take(48)
        if (cleanName.isEmpty()) return@withContext
        mutex.withLock {
            ensureInstallId()
            if (!sessionIncremented) {
                sessionIncremented = true
                storage.writeSessionCount(storage.readSessionCount() + 1)
            }
            val event = TelemetryEvent(
                timestampUtc = clock().toString(),
                name = cleanName,
                attributes = sanitizeTelemetryAttributes(attributes),
            )
            val updated = appendBoundedEvent(readEventsLocked(), event)
            storage.writeEventsJson(json.encodeToString(updated))
        }
    }

    suspend fun flushIfEnabled(
        settings: UserSettings,
        performanceTier: PerformanceTier = PerformanceTier.BALANCED,
    ): Boolean = withContext(Dispatchers.IO) {
        if (!settings.telemetryEnabled || flushedThisSession || endpointUnavailableForSession) {
            return@withContext false
        }
        val payload = mutex.withLock {
            val installId = ensureInstallId()
            val sessions = storage.readSessionCount().coerceAtLeast(1)
            val events = readEventsLocked()
            if (events.isEmpty()) return@withContext false
            TelemetryBatchPayload(
                installId = installId,
                sessionCount = sessions,
                device = deviceProfileProvider(settings, performanceTier),
                events = events,
            )
        }
        try {
            val response = uploader(payload)
            if (response.isSuccessful) {
                flushedThisSession = true
                true
            } else {
                if (response.code() in listOf(404, 405, 501)) {
                    endpointUnavailableForSession = true
                }
                false
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            // Silent stop for this session: zero retries, zero battery drain.
            endpointUnavailableForSession = true
            false
        }
    }

    suspend fun snapshot(
        settings: UserSettings,
        performanceTier: PerformanceTier = PerformanceTier.BALANCED,
    ): TelemetrySnapshot = withContext(Dispatchers.IO) {
        mutex.withLock {
            val installId = ensureInstallId()
            val sessions = storage.readSessionCount()
            val events = readEventsLocked()
            val device = deviceProfileProvider(settings, performanceTier)
            val payload = TelemetryBatchPayload(
                installId = installId,
                sessionCount = sessions,
                device = device,
                events = events,
            )
            TelemetrySnapshot(
                installId = installId,
                sessionCount = sessions,
                eventCount = events.size,
                recentEvents = events.takeLast(8).reversed(),
                device = device,
                diagnosticJson = json.encodeToString(payload),
            )
        }
    }

    suspend fun clearLocalData() = withContext(Dispatchers.IO) {
        mutex.withLock {
            sessionIncremented = false
            storage.clearEventsAndSessions()
        }
    }

    companion object {
        fun collectDeviceProfile(
            context: Context,
            settings: UserSettings,
            performanceTier: PerformanceTier,
        ): DeviceProfile {
            val appCtx = context.applicationContext
            val metrics = appCtx.resources.displayMetrics
            val widthDp = if (metrics.density > 0f) (metrics.widthPixels / metrics.density).toInt() else 0
            val heightDp = if (metrics.density > 0f) (metrics.heightPixels / metrics.density).toInt() else 0
            val refreshRate = readRefreshRateHz(appCtx)
            val isLowRam = runCatching {
                (appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true
            }.getOrDefault(false)
            return DeviceProfile(
                appVersion = BuildConfig.VERSION_NAME,
                appVersionCode = BuildConfig.VERSION_CODE,
                buildType = BuildConfig.BUILD_TYPE,
                updateChannel = settings.updateChannel.name,
                androidSdk = Build.VERSION.SDK_INT,
                androidRelease = Build.VERSION.RELEASE.orEmpty(),
                manufacturer = Build.MANUFACTURER.orEmpty(),
                brand = Build.BRAND.orEmpty(),
                model = Build.MODEL.orEmpty(),
                primaryAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty(),
                screenWidthDp = widthDp,
                screenHeightDp = heightDp,
                densityDpi = metrics.densityDpi,
                refreshRateHz = refreshRate,
                performanceTier = performanceTier.name,
                isLowRamDevice = isLowRam,
                cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
                locale = Locale.getDefault().toLanguageTag(),
                timezone = TimeZone.getDefault().id,
                themeMode = settings.themeMode.name,
                palette = settings.palette.name,
                font = settings.font.name,
                density = settings.density.name,
            )
        }

        private fun readRefreshRateHz(context: Context): Int = runCatching {
            val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display
            } else {
                @Suppress("DEPRECATION")
                (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay
            }
            (display?.refreshRate ?: 60f).toInt().coerceAtLeast(30)
        }.getOrDefault(60)
    }
}
