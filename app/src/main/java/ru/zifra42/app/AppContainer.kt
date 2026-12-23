package ru.zifra42.app

import android.content.Context
import kotlinx.serialization.json.Json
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
import ru.zifra42.app.core.network.SessionRefreshInterceptor
import ru.zifra42.app.core.network.ZifraApi
import ru.zifra42.app.core.security.DataStoreSessionPersistence
import ru.zifra42.app.core.security.SecureSessionStore
import ru.zifra42.app.core.telemetry.DataStoreTelemetryStorage
import ru.zifra42.app.core.telemetry.TelemetryRepository
import ru.zifra42.app.core.update.AppUpdater
import java.util.concurrent.TimeUnit

/**
 * Ручной граф зависимостей.
 *
 * Связывает SettingsStore, RoomScheduleCache, Keystore-защищённый
 * [SecureSessionStore], [AuthRepository] и Retrofit-клиент. Адрес API задается
 * только через `BuildConfig.API_BASE_URL`.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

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

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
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

    private val api: ZifraApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ZifraApi::class.java)

    val scheduleCache = RoomScheduleCache(appContext)
    val lessonNotesStore = LessonNotesStore(appContext)
    val appUpdater = AppUpdater(appContext, okHttpClient, json)
    val telemetryRepository = TelemetryRepository(
        storage = DataStoreTelemetryStorage(appContext),
        deviceProfileProvider = { settings, tier ->
            TelemetryRepository.collectDeviceProfile(appContext, settings, tier)
        },
        uploader = { payload -> api.sendTelemetry(payload) },
    )

    private val sessionStore = SecureSessionStore(
        persistence = DataStoreSessionPersistence(appContext),
    )

    val authRepository: AuthRepository = AuthRepository(
        api = api,
        sessionStore = sessionStore,
        onClearCache = { scheduleCache.clear() },
    )

    val remoteScheduleRepository: RemoteScheduleRepository = RemoteScheduleRepository(
        api = api,
        tokenProvider = { authRepository.currentAccessToken() },
        cache = scheduleCache,
    )
    val eiosRepository: EiosRepository = EiosRepository(
        api = api,
        tokenProvider = { authRepository.currentAccessToken() },
    )
    val profileBackendRepository: ProfileBackendRepository = ProfileBackendRepository(
        api = api,
        tokenProvider = { authRepository.currentAccessToken() },
        okHttpClient = okHttpClient,
        json = json,
    )
    val demoScheduleRepository: DemoScheduleRepository = DemoScheduleRepository()

    init {
        tokenRefresher = { stale -> authRepository.refreshAccessTokenSingleFlight(stale) }
    }
}
