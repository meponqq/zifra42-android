package ru.zifra42.app.feature.eios

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.data.EiosChatMessage
import ru.zifra42.app.core.data.EiosChatPage

class ChatHistoryTest {
    private fun msg(id: Long, text: String = "Message $id") = EiosChatMessage(id, "QA", text, "", false)
    private fun ChatHistory.ids() = messages.map { it.id }

    @Test
    fun olderPageDoesNotDuplicateOrOverrideLatestPin() {
        val pin = msg(25)
        val initial = ChatHistory().withLatest(EiosChatPage(listOf(msg(21), msg(20)), hasMore = true, pinned = pin))
        val older = initial.withOlder(EiosChatPage(listOf(msg(20, "stale"), msg(19), msg(18), msg(18)), pinned = msg(1)))
        assertEquals(listOf(18L, 19L, 20L, 21L), older.ids())
        assertEquals("Message 20", older.messages.first { it.id == 20L }.text)
        assertEquals(pin, older.pinned)
        assertFalse(older.hasMore)
    }

    @Test
    fun pollingPreservesPriorPagesAndOldestBoundary() {
        val older = ChatHistory()
            .withLatest(EiosChatPage(listOf(msg(20), msg(21)), hasMore = true))
            .withOlder(EiosChatPage(listOf(msg(18), msg(19)), hasMore = false))
        val polled = older.withLatest(EiosChatPage(listOf(msg(21, "edited"), msg(22)), hasMore = true, pinned = msg(19)))
        assertEquals(listOf(18L, 19L, 20L, 21L, 22L), polled.ids())
        assertEquals("edited", polled.messages.first { it.id == 21L }.text)
        assertEquals(18L, polled.before)
        assertEquals(19L, polled.pinned?.id)
        assertFalse(polled.hasMore)
    }

    @Test
    fun duplicateOnlyPageCannotRepeatSameCursor() {
        val initial = ChatHistory().withLatest(EiosChatPage(listOf(msg(20)), hasMore = true))
        val stale = initial.withOlder(EiosChatPage(listOf(msg(20), msg(21)), hasMore = true))
        assertEquals(initial.ids(), stale.ids())
        assertFalse(stale.hasMore)
    }

    @Test
    fun refreshFollowsOnlyInitialOrNewestAtEnd() {
        assertTrue(shouldFollowLatest(null, 21, false))
        assertTrue(shouldFollowLatest(20, 21, true))
        assertFalse(shouldFollowLatest(20, 21, false))
        assertFalse(shouldFollowLatest(20, 20, true))
        assertFalse(shouldFollowLatest(20, null, true))
    }
}
