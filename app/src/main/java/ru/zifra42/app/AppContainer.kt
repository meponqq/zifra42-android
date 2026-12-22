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
 * Manual dependency graph. Keeping it explicit is enough for the first alpha
 * and makes the public client easy to inspect without a DI framework.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settingsStore: SettingsStore = SettingsStore(appContext)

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
                // BASIC shows only method, public URL and status; never bodies
                // or authorization headers. Release has no logging interceptor output.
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

    val homeRepository: HomeRepository = HomeRepository(api)
}

