package ru.zifra42.app.core.data

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import retrofit2.Response
import ru.zifra42.app.core.network.DeviceTunnelApi
import java.io.IOException

data class DeviceTunnelState(
    val direct: Boolean = false,
    val online: Boolean = false,
    val disabled: Boolean = false,
    val restricted: Boolean = false,
    val preLogin: Boolean = false,
    val lastSeenSeconds: Long? = null,
) {
    /** Server has not registered this phone yet, or a fresh enable is in flight. */
    val pending: Boolean get() = !direct && !disabled
}

sealed interface DeviceTunnelResult {
    data class Success(val state: DeviceTunnelState) : DeviceTunnelResult
    data object NotAuthenticated : DeviceTunnelResult
    data class Error(val message: String) : DeviceTunnelResult
}

internal fun parseDeviceTunnelState(json: JsonObject): DeviceTunnelState = DeviceTunnelState(
    direct = json["direct"]?.jsonPrimitive?.booleanOrNull ?: false,
    online = json["online"]?.jsonPrimitive?.booleanOrNull ?: false,
    disabled = json["disabled"]?.jsonPrimitive?.booleanOrNull ?: false,
    restricted = json["restricted"]?.jsonPrimitive?.booleanOrNull ?: false,
    preLogin = json["pre_login"]?.jsonPrimitive?.booleanOrNull ?: false,
    lastSeenSeconds = json["last_seen_seconds"]?.jsonPrimitive?.longOrNull,
)

internal fun parseDeviceTunnelErrorCode(rawBody: String?): String? = runCatching {
    Json.parseToJsonElement(rawBody.orEmpty()).jsonObject["code"]?.jsonPrimitive?.content
}.getOrNull()

internal fun parseDeviceTunnelErrorMessage(rawBody: String?): String? = runCatching {
    Json.parseToJsonElement(rawBody.orEmpty()).jsonObject["message"]?.jsonPrimitive?.content
}.getOrNull()?.trim()?.takeIf(String::isNotBlank)

/**
 * Profile toggle + status for phone egress. The server is authoritative for
 * `direct`/`online`; local settings only remember the user's choice so the
 * foreground relay is not started after an explicit opt-out.
 */
class DeviceTunnelRepository(
    private val api: DeviceTunnelApi,
    private val tokenProvider: () -> String?,
) {
    suspend fun loadState(): DeviceTunnelResult = call { token -> api.state(token) }

    private suspend fun call(
        request: suspend (String) -> Response<JsonObject>,
    ): DeviceTunnelResult {
        val token = tokenProvider()?.takeIf(String::isNotBlank)
            ?: return DeviceTunnelResult.NotAuthenticated
        return try {
            val response = request(token)
            when {
                response.code() == 401 || response.code() == 403 -> DeviceTunnelResult.NotAuthenticated
                !response.isSuccessful -> {
                    val raw = runCatching { response.errorBody()?.string() }.getOrNull()
                    val message = parseDeviceTunnelErrorMessage(raw)
                        ?: "Сервер не принял настройку связи (код ${response.code()})."
                    DeviceTunnelResult.Error(message)
                }
                else -> {
                    val body = response.body()
                    if (body == null) {
                        DeviceTunnelResult.Error("Сервер вернул пустой ответ.")
                    } else {
                        DeviceTunnelResult.Success(parseDeviceTunnelState(body))
                    }
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            DeviceTunnelResult.Error("Нет соединения с сервером. Проверьте интернет.")
        } catch (_: Throwable) {
            DeviceTunnelResult.Error("Не удалось проверить связь через телефон.")
        }
    }
}
