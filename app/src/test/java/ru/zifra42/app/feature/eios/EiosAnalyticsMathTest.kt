package ru.zifra42.app.feature.eios

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.data.filterPeersLocally
import ru.zifra42.app.core.data.parseEiosChatPeersJson
import ru.zifra42.app.core.data.parseEiosChatThreadObject

class EiosAnalyticsMathTest {
    @Test
    fun computeFivesToTargetReturnsZeroWhenAlreadyAboveTarget() {
        assertEquals(0, computeFivesToTarget(listOf(5.0, 4.0, 5.0), target = 4.5))
        assertEquals(0, computeFivesToTarget(listOf(4.5, 4.5), target = 4.5))
    }

    @Test
    fun computeFivesToTargetComputesExactNeededCount() {
        // (4 + 4 + 5n) / (2 + n) >= 4.5 => 8 + 5n >= 9 + 4.5n => 0.5n >= 1 => n = 2
        assertEquals(2, computeFivesToTarget(listOf(4.0, 4.0), target = 4.5))
        // (4 + 5n) / (1 + n) >= 4.5 => 4 + 5n >= 4.5 + 4.5n => 0.5n >= 0.5 => n = 1
        assertEquals(1, computeFivesToTarget(listOf(4.0), target = 4.5))
    }

    @Test
    fun computeFivesToTargetHandlesEmptyAndImpossibleTargets() {
        assertNull(computeFivesToTarget(emptyList(), target = 4.5))
        assertNull(computeFivesToTarget(listOf(3.0), target = 5.0))
        assertNull(computeFivesToTarget(List(20) { 2.0 }, target = 4.5, maxCount = 20))
    }

    @Test
    fun formatFivesCountRuUsesCorrectPluralForms() {
        assertEquals("1 пятёрка", formatFivesCountRu(1))
        assertEquals("2 пятёрки", formatFivesCountRu(2))
        assertEquals("5 пятёрок", formatFivesCountRu(5))
        assertEquals("11 пятёрок", formatFivesCountRu(11))
    }

    @Test
    fun parseEiosChatPeersAndFilterMatchRussianQueries() {
        val raw = """
            {
              "status": "ok",
              "linked": true,
              "data": {
                "truncated": false,
                "peers": [
                  {"id": 101, "name": "Головина Алена Валерьевна", "role": "Преподаватель", "online": true},
                  {"id": 202, "name": "Иванов Сергей", "role": "Студент", "group": "ИИ-251", "online": false}
                ]
              }
            }
        """.trimIndent()
        val parsed = parseEiosChatPeersJson(Json.parseToJsonElement(raw).jsonObject)
        assertFalse(parsed.truncated)
        assertEquals(2, parsed.peers.size)
        assertTrue(parsed.peers[0].isTeacher)
        assertFalse(parsed.peers[1].isTeacher)

        val byTeacher = filterPeersLocally(parsed.peers, "головина")
        assertEquals(1, byTeacher.size)
        assertEquals(101L, byTeacher[0].id)

        val byGroup = filterPeersLocally(parsed.peers, "ии-251")
        assertEquals(1, byGroup.size)
        assertEquals(202L, byGroup[0].id)
    }

    @Test
    fun parseEiosChatThreadObjectExtractsPeerMetadata() {
        val raw = """
            {
              "id": 77,
              "kind": "direct",
              "peerId": 101,
              "peerName": "Головина Алена Валерьевна",
              "peerRole": "Преподаватель",
              "unread": 2,
              "lastMessage": {"body": "Добрый день", "mine": false, "createdAt": 1735000000}
            }
        """.trimIndent()
        val thread = parseEiosChatThreadObject(Json.parseToJsonElement(raw).jsonObject)
        assertEquals(77L, thread?.numericId)
        assertEquals(101L, thread?.peerId)
        assertEquals("Преподаватель", thread?.peerRole)
        assertFalse(thread?.isGroup == true)
        assertEquals(2, thread?.unread)
    }
}
