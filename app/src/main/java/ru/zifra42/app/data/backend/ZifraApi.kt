package ru.zifra42.app.data.backend

import kotlinx.serialization.Serializable
import retrofit2.http.GET

/**
 * DTO публичного health-check. Он не содержит персональных данных.
 *
 * Поля с значениями по умолчанию нужны, чтобы старый клиент не падал, если
 * сервер временно опустит необязательное поле. Для входа и личных данных
 * используем отдельные DTO с явной проверкой обязательных полей.
 */
@Serializable
data class HealthResponse(
    val status: String,
    val engine: String = "",
    val time: String = "",
)

/** Доменная модель успешного ответа `/api/health`, которую видит UI. */
data class BackendHealth(
    val engine: String,
    val serverTime: String,
)

/**
 * Сетевой контракт публичного API.
 *
 * Личные методы появятся здесь только после готовности app-auth и будут
 * принимать access token из памяти через заголовок Authorization. Никаких
 * bot token, EIOS-сессий и серверных секретов в интерфейсе.
 */
interface ZifraApi {
    /** Проверяет доступность Rust backend. Авторизация не требуется. */
    @GET("api/health")
    suspend fun health(): HealthResponse
}
