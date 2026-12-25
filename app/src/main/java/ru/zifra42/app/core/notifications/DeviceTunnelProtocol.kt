package ru.zifra42.app.core.notifications

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.util.Base64

internal data class TunnelEvent(
    val kind: String,
    val id: Long,
    val host: String = "",
    val port: Int = 0,
    val data: String = "",
)

/**
 * Pure wire helpers for the device tunnel. Kept free of Android classes so the
 * framing, base64 chunks and reply batching are covered by JVM unit tests.
 */
internal object DeviceTunnelProtocol {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    const val MAX_REPLY_BATCH = 64
    const val MAX_EVENT_BATCH = 128

    fun parseEvents(body: String): List<TunnelEvent> = runCatching {
        val root = json.parseToJsonElement(body).jsonObject
        val events = root["events"]?.jsonArray ?: JsonArray(emptyList())
        events.mapNotNull { element ->
            runCatching {
                val obj = element.jsonObject
                TunnelEvent(
                    kind = obj["kind"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    id = obj["id"]?.jsonPrimitive?.longOrNull ?: 0L,
                    host = obj["host"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    port = obj["port"]?.jsonPrimitive?.intOrNull ?: 0,
                    data = obj["data"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                )
            }.getOrNull()
        }.take(MAX_EVENT_BATCH)
    }.getOrDefault(emptyList())

    fun errorCode(body: String): String? = runCatching {
        json.parseToJsonElement(body).jsonObject["code"]?.jsonPrimitive?.contentOrNull
    }.getOrNull()?.takeIf(String::isNotBlank)

    fun encodeData(buffer: ByteArray, length: Int): String {
        val size = length.coerceIn(0, buffer.size)
        return Base64.getEncoder().encodeToString(buffer.copyOf(size))
    }

    fun decodeData(encoded: String): ByteArray? = runCatching {
        Base64.getDecoder().decode(encoded)
    }.getOrNull()

    fun reply(kind: String, id: Long, error: String? = null, data: String? = null): JsonObject =
        buildJsonObject {
            put("kind", kind)
            put("id", id)
            if (error != null) put("error", error)
            if (data != null) put("data", data)
        }

    fun buildReplyBatch(first: JsonObject, next: () -> JsonObject?): String {
        val batch = buildJsonArray {
            add(first)
            var count = 1
            while (count < MAX_REPLY_BATCH) {
                val item = next() ?: break
                add(item)
                count++
            }
        }
        return buildJsonObject { put("replies", batch) }.toString()
    }
}
