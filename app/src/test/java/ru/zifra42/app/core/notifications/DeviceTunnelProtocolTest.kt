package ru.zifra42.app.core.notifications

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceTunnelProtocolTest {
    @Test
    fun `parses connect data and close events`() {
        val body = """
            {"events":[
              {"kind":"connect","id":7,"host":"j.zifra42.ru","port":443},
              {"kind":"data","id":7,"data":"SGVsbG8="},
              {"kind":"close","id":7}
            ]}
        """.trimIndent()
        val events = DeviceTunnelProtocol.parseEvents(body)
        assertEquals(3, events.size)
        assertEquals("connect", events[0].kind)
        assertEquals(7L, events[0].id)
        assertEquals("j.zifra42.ru", events[0].host)
        assertEquals(443, events[0].port)
        assertEquals("SGVsbG8=", events[1].data)
        assertEquals("close", events[2].kind)
    }

    @Test
    fun `malformed and empty poll bodies degrade to no events`() {
        assertTrue(DeviceTunnelProtocol.parseEvents("").isEmpty())
        assertTrue(DeviceTunnelProtocol.parseEvents("{not json").isEmpty())
        assertTrue(DeviceTunnelProtocol.parseEvents("{\"events\":[]}").isEmpty())
        assertTrue(DeviceTunnelProtocol.parseEvents("{\"status\":\"error\"}").isEmpty())
    }

    @Test
    fun `binary chunk roundtrips and respects read length`() {
        val buffer = byteArrayOf(0, 1, 2, 3, 4, 5, 6, 7)
        val encoded = DeviceTunnelProtocol.encodeData(buffer, 5)
        assertArrayEquals(byteArrayOf(0, 1, 2, 3, 4), DeviceTunnelProtocol.decodeData(encoded))
    }

    @Test
    fun `invalid base64 is rejected without throwing`() {
        assertNull(DeviceTunnelProtocol.decodeData("!!!not-base64!!!"))
    }

    @Test
    fun `reply batch is capped and preserves order`() {
        var nextId = 2L
        val first = DeviceTunnelProtocol.reply("connected", 1L)
        val raw = DeviceTunnelProtocol.buildReplyBatch(first) {
            if (nextId <= 200L) DeviceTunnelProtocol.reply("data", nextId++) else null
        }
        val replies = Json.parseToJsonElement(raw).jsonObject["replies"]!!.jsonArray
        assertEquals(DeviceTunnelProtocol.MAX_REPLY_BATCH, replies.size)
        assertEquals(1L, replies.first().jsonObject["id"]!!.toString().toLong())
        assertEquals(64L, replies.last().jsonObject["id"]!!.toString().toLong())
    }

    @Test
    fun `server error code is extracted and missing code is null`() {
        assertEquals(
            "phone_egress_disabled",
            DeviceTunnelProtocol.errorCode("{\"status\":\"error\",\"code\":\"phone_egress_disabled\"}"),
        )
        assertNull(DeviceTunnelProtocol.errorCode("{}"))
        assertNull(DeviceTunnelProtocol.errorCode("not json"))
    }
}
