package ru.zifra42.app.core.network

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.Headers
import retrofit2.Response
import java.io.IOException

internal const val EDGE_CHECK_MESSAGE =
    "Сервис запросил проверку безопасности. Данные не обновлены. Если это повторяется, обратитесь в поддержку Цифры 42."
internal const val EIOS_CHECK_MESSAGE =
    "ЭИОС требует проверки в браузере. Воспользуйтесь официальным сайтом ЭИОС. Менять пароль не нужно."
internal const val PHONE_OFFLINE_HINT =
    "Телефон с ЭИОС не на связи. Откройте на нём Цифру 42 и проверьте подключение к интернету."
internal const val PHONE_RESTRICTED_HINT =
    "IP телефона временно ограничен ЭИОС, а серверный резерв занят. Показаны сохранённые данные."

internal fun Headers.isChallengePage() =
    get("cf-mitigated").equals("challenge", ignoreCase = true)

/** Untrusted response text is never shown or logged. Match stable machine codes only. */
internal data class ApiProblem(val status: Int, val code: String?, val edgeChallenge: Boolean) {
    val checkMessage: String? get() = when {
        edgeChallenge -> EDGE_CHECK_MESSAGE
        code == "eios_captcha_required" -> EIOS_CHECK_MESSAGE
        else -> null
    }

    // This predicate is used only for the refresh endpoint. A genuine HTTP 401 rejects
    // its credential even if an older server omits the JSON error code. A 403 alone
    // does not establish revocation. A positively identified security check takes precedence.
    val invalidatesRefreshSession: Boolean get() = checkMessage == null && when (status) {
        401 -> true
        403 -> code == "banned"
        else -> false
    }
}

internal fun Response<*>.apiProblem(): ApiProblem {
    val edge = headers().isChallengePage()
    val error = errorBody()
    val code = if (edge || error == null) null else try {
        // Retrofit buffers unsuccessful bodies. Inspect only small envelopes, without consuming
        // them, so an intermediary's HTML or an unbounded error cannot become a UI message.
        val source = error.source().peek()
        if (source.request(8193L)) null else {
            val obj = Json.parseToJsonElement(source.readUtf8()) as? JsonObject
            listOf("code", "error", "status").firstNotNullOfOrNull { key ->
                (obj?.get(key) as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
            }
        }
    } catch (_: SerializationException) { null } catch (_: IOException) { null }
    return ApiProblem(code(), code, edge)
}
