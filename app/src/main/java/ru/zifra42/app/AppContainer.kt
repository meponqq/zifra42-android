package ru.zifra42.app

import android.content.Context
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import ru.zifra42.app.data.backend.HomeRepository
import ru.zifra42.app.data.backend.ZifraApi
import ru.zifra42.app.data.settings.SettingsStore
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json

/**
 * Ручной граф зависимостей.
 *
 * Hilt для двух зависимостей пока избыточен: так проще понять стартап и
 * проверить, что в публичный клиент не попали секреты. [json] терпим к новым
 * полям сервера, [httpClient] не логирует тела и заголовки авторизации.
 * Адрес API задается только через `BuildConfig.API_BASE_URL`.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    // DataStore переживает перезапуск процесса и хранит только выбор темы.
    val settingsStore: SettingsStore = SettingsStore(appContext)

    // ignoreUnknownKeys: сервер может добавить поле, старый APK не должен падать.
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                // BASIC пишет только метод, публичный URL и статус. Тела,
                // токены и заголовки Authorization в лог не попадают.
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
        .client(httpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ZifraApi::class.java)

    // Репозиторий один на процесс. ViewModel получает его через фабрику.
    val homeRepository: HomeRepository = HomeRepository(api)
}
