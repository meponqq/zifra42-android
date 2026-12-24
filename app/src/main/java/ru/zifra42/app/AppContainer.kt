package ru.zifra42.app

import android.content.Context
import kotlinx.coroutines.flow.distinctUntilChanged
import ru.zifra42.app.core.notifications.LessonProgress
import ru.zifra42.app.feature.widget.WidgetUpdates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import okhttp3.ConnectionSpec
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import ru.zifra42.app.core.auth.AuthRepository
import ru.zifra42.app.core.data.DemoScheduleRepository
import ru.zifra42.app.core.data.EiosRepository
import ru.zifra42.app.core.data.ProfileBackendRepository
import ru.zifra42.app.core.data.RemoteScheduleRepository
import ru.zifra42.app.core.data.RoomScheduleCache
import ru.zifra42.app.core.datastore.LessonNotesStore
import ru.zifra42.app.core.datastore.SettingsStore
import ru.zifra42.app.core.network.PushTokenRequest
import ru.zifra42.app.core.network.SessionRefreshInterceptor
import ru.zifra42.app.core.network.ZifraApi
import ru.zifra42.app.core.notifications.PushEventRecord
import ru.zifra42.app.core.notifications.PushNotificationDispatcher
import ru.zifra42.app.core.security.DataStoreSessionPersistence
import ru.zifra42.app.core.security.SecureSessionStore
import ru.zifra42.app.core.telemetry.DataStoreTelemetryStorage
import ru.zifra42.app.core.telemetry.TelemetryRepository
import ru.zifra42.app.core.update.AppUpdater
import java.util.concurrent.TimeUnit

/**
 * Ручной граф зависимостей с ленивой инициализацией.
 *
 * Тяжелые объекты (OkHttp, Retrofit, Room, Keystore) создаются при первом обращении
 * или прогреваются в фоне через [prewarmAsync], не блокируя главный поток при старте.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val startupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // DataStore переживает перезапуск процесса. В debug-сборке стартует
    // синтетический демо-режим; release его не включает.
    val settingsStore: SettingsStore = SettingsStore(appContext, defaultDemoMode = BuildConfig.DEBUG)

    // ignoreUnknownKeys: сервер может добавить поле, старый APK не должен падать.
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    @Volatile
    private var tokenRefresher: (suspend (String?) -> String?)? = null

    val okHttpClient: OkHttpClient by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(SessionRefreshInterceptor { stale -> tokenRefresher?.invoke(stale) })
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    // BASIC пишет только метод, публичный URL и статус. Тела,
                    // токены и заголовки Authorization в лог не попадают.
                    redactHeader("Authorization")
                    redactHeader("Cookie")
                    redactHeader("Set-Cookie")
                    redactHeader("X-Auth-Token")
                    redactHeader("X-Session-Token")
                    level = if (BuildConfig.DEBUG) {
                        HttpLoggingInterceptor.Level.BASIC
                    } else {
                        HttpLoggingInterceptor.Level.NONE
                    }
                },
            )
            .build()
    }

    private val api: ZifraApi by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(ZifraApi::class.java)
    }

    val scheduleCache: RoomScheduleCache by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        RoomScheduleCache(appContext, onChanged = {
            WidgetUpdates.notify(appContext)
            LessonProgress.request(appContext)
        })
    }
    val lessonNotesStore: LessonNotesStore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        LessonNotesStore(appContext)
    }
    val appUpdater: AppUpdater by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AppUpdater(appContext, okHttpClient, json)
    }
    val telemetryRepository: TelemetryRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        TelemetryRepository(
            storage = DataStoreTelemetryStorage(appContext),
            deviceProfileProvider = { settings, tier ->
                TelemetryRepository.collectDeviceProfile(appContext, settings, tier)
            },
            uploader = { payload -> api.sendTelemetry(payload) },
        )
    }

    private val sessionStore: SecureSessionStore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        SecureSessionStore(
            persistence = DataStoreSessionPersistence(appContext),
        )
    }

    val authRepository: AuthRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AuthRepository(
            api = api,
            sessionStore = sessionStore,
            onClearCache = { scheduleCache.clear() },
        ).also { repo ->
            tokenRefresher = { stale -> repo.refreshAccessTokenSingleFlight(stale) }
        }
    }

    val remoteScheduleRepository: RemoteScheduleRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        RemoteScheduleRepository(
            api = api,
            tokenProvider = { authRepository.currentAccessToken() },
            cache = scheduleCache,
        )
    }
    val eiosRepository: EiosRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        EiosRepository(
            api = api,
            tokenProvider = { authRepository.currentAccessToken() },
        )
    }
    val profileBackendRepository: ProfileBackendRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        ProfileBackendRepository(
            api = api,
            tokenProvider = { authRepository.currentAccessToken() },
            okHttpClient = okHttpClient,
            json = json,
        )
    }
    val demoScheduleRepository: DemoScheduleRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DemoScheduleRepository()
    }

    internal suspend fun hasScheduleSession(): Boolean = sessionStore.restore().let {
        it.isAuthenticated && it.method != ru.zifra42.app.core.security.AuthMethod.DEMO
    }

    fun prewarmAsync() {
        startupScope.launch {
            var initial = true
            settingsStore.settings.distinctUntilChanged { old, new ->
                old.group == new.group && old.subgroup == new.subgroup && old.demoMode == new.demoMode &&
                    old.biometricLockEnabled == new.biometricLockEnabled &&
                    old.privacyScreenEnabled == new.privacyScreenEnabled &&
                    old.liveLessonNotification == new.liveLessonNotification && old.deliveryMode == new.deliveryMode
            }.collect { settings ->
                WidgetUpdates.notify(appContext)
                if (!initial || settings.liveLessonNotification) LessonProgress.request(appContext)
                initial = false
            }
        }
        startupScope.launch {
            runCatching { scheduleCache }
            runCatching { authRepository }
            runCatching { okHttpClient }
        }
    }

    suspend fun registerFcmToken(deviceId: String, token: String) {
        val accessToken = authRepository.currentAccessToken()
            ?: authRepository.refreshAccessTokenSingleFlight(null)
            ?: return
        runCatching {
            api.appPushRegisterFcmToken(
                sessionToken = accessToken,
                request = PushTokenRequest(device_id = deviceId, token = token, platform = "android"),
            )
        }
    }

    suspend fun unregisterFcmToken(deviceId: String) {
        val accessToken = authRepository.currentAccessToken() ?: return
        runCatching {
            api.appPushDeleteFcmToken(sessionToken = accessToken, deviceId = deviceId)
        }
    }

    suspend fun fetchPendingPushEvents(afterId: Long): List<PushEventRecord> {
        val accessToken = authRepository.currentAccessToken()
            ?: authRepository.refreshAccessTokenSingleFlight(null)
            ?: return emptyList()
        return runCatching {
            val resp = api.appPushPending(sessionToken = accessToken, after = afterId)
            val arr = resp.body()?.get("events")?.jsonArray ?: return@runCatching emptyList()
            arr.mapNotNull { el ->
                runCatching { PushNotificationDispatcher.parseEventObject(el.jsonObject) }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }
}
