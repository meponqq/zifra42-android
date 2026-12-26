package ru.zifra42.app

import android.content.Context
import kotlinx.coroutines.flow.distinctUntilChanged
import ru.zifra42.app.core.notifications.LessonProgress
import ru.zifra42.app.core.notifications.EiosUpdateWorker
import ru.zifra42.app.core.notifications.OngoingLessonNotifier
import ru.zifra42.app.feature.materials.clearMediaCaches
import ru.zifra42.app.feature.widget.WidgetUpdates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import okhttp3.ConnectionSpec
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import ru.zifra42.app.core.auth.AuthRepository
import ru.zifra42.app.core.auth.TurnstileSolver
import ru.zifra42.app.core.notifications.DeviceTunnelController
import ru.zifra42.app.core.data.DemoScheduleRepository
import ru.zifra42.app.core.data.DeviceTunnelRepository
import ru.zifra42.app.core.data.EiosRepository
import ru.zifra42.app.core.data.ProfileBackendRepository
import ru.zifra42.app.core.data.RemoteScheduleRepository
import ru.zifra42.app.core.data.RoomScheduleCache
import ru.zifra42.app.core.datastore.LessonNotesStore
import ru.zifra42.app.core.datastore.SettingsStore
import ru.zifra42.app.core.network.PushTokenRequest
import ru.zifra42.app.core.network.DeviceTunnelApi
import ru.zifra42.app.core.network.SessionRefreshInterceptor
import ru.zifra42.app.core.network.ZifraApi
import ru.zifra42.app.core.notifications.PushEventRecord
import ru.zifra42.app.core.notifications.PushNotificationDispatcher
import ru.zifra42.app.core.security.DataStoreSessionPersistence
import ru.zifra42.app.core.security.AuthSession
import ru.zifra42.app.core.security.AuthMethod
import ru.zifra42.app.core.security.SecureSessionStore
import ru.zifra42.app.core.telemetry.DataStoreTelemetryStorage
import ru.zifra42.app.core.telemetry.TelemetryRepository
import ru.zifra42.app.core.update.AppUpdater
import java.util.concurrent.TimeUnit

/** Auth must be dispatchable while ordinary async calls are waiting for a refresh. */
internal fun OkHttpClient.withIndependentAuthDispatcher(): OkHttpClient =
    newBuilder().dispatcher(Dispatcher()).build()

internal fun AuthSession.mayReadScheduleGroup(group: String): Boolean =
    isAuthenticated && method != null && method != AuthMethod.DEMO && group.isNotBlank() &&
        (isAdmin || !groupLocked || group.trim().equals(this.group?.trim(), ignoreCase = true))

/**
 * Ручной граф зависимостей с ленивой инициализацией.
 *
 * Тяжелые объекты (OkHttp, Retrofit, Room, Keystore) создаются при первом обращении
 * или прогреваются в фоне через [prewarmAsync], не блокируя главный поток при старте.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val startupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // DataStore переживает перезапуск процесса. Авторизация обязательна
    // в любой сборке после знакомства.
    val settingsStore: SettingsStore = SettingsStore(appContext, defaultDemoMode = false)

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
            .dispatcher(Dispatcher().apply {
                maxRequests = 64
                maxRequestsPerHost = 16
            })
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

    private val retrofit: Retrofit by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    private val api: ZifraApi by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        retrofit.create(ZifraApi::class.java)
    }

    private val authApi: ZifraApi by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        // newBuilder preserves TLS, redaction, timeouts, pooling and the challenge sanitizer.
        // Only the queue is independent; otherwise concurrent 401s can occupy every host slot.
        retrofit.newBuilder().client(okHttpClient.withIndependentAuthDispatcher()).build()
            .create(ZifraApi::class.java)
    }

    private val tunnelApi: DeviceTunnelApi by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        retrofit.create(DeviceTunnelApi::class.java)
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
            api = authApi,
            sessionStore = sessionStore,
            onClearCache = {
                eiosRepository.clearSessionCache()
                remoteScheduleRepository.clearSessionCache()
                clearMediaCaches(appContext)
                EiosUpdateWorker.clearBaseline(appContext)
                OngoingLessonNotifier.cancel(appContext)
                WidgetUpdates.notify(appContext)
            },
            turnstileProvider = { TurnstileSolver.tryMint(appContext, okHttpClient) },
            preloginTunnelStarter = { DeviceTunnelController.startPreloginTunnel(okHttpClient) },
            onSessionInstalled = { DeviceTunnelController.sync(appContext, enabled = true) },
        ).also { repo ->
            tokenRefresher = { stale -> repo.refreshAccessTokenSingleFlight(stale) }
        }
    }

    val remoteScheduleRepository: RemoteScheduleRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        RemoteScheduleRepository(
            api = api,
            mayReadGroup = { group -> authRepository.session.value.mayReadScheduleGroup(group) },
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
    val deviceTunnelRepository: DeviceTunnelRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DeviceTunnelRepository(
            api = tunnelApi,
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

    /** Local cache reads and publication must not straddle an account replacement. */
    internal suspend fun <T> withCachedSchedule(group: String, action: suspend () -> T): T? =
        authRepository.withStoredSession { session ->
            if (session.mayReadScheduleGroup(group)) action() else null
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
