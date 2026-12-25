package ru.zifra42.app.feature.eios

import ru.zifra42.app.core.data.EiosChatMessage
import ru.zifra42.app.core.data.EiosChatPage

/** Volatile history for one open chat. Older pages never update live pin state. */
internal data class ChatHistory(
    val messages: List<EiosChatMessage> = emptyList(),
    val hasMore: Boolean = false,
    val pinned: EiosChatMessage? = null,
) {
    val before: Long? get() = messages.firstOrNull()?.id?.takeIf { it > 0 }

    fun withLatest(page: EiosChatPage): ChatHistory {
        val latest = page.messages.filter { it.id > 0 }.associateBy { it.id }.values.sortedBy { it.id }
        val first = latest.firstOrNull()?.id
        val retained = if (page.hasMore && first != null) messages.filter { it.id < first } else emptyList()
        return ChatHistory(
            messages = retained + latest,
            hasMore = if (retained.isEmpty()) page.hasMore else hasMore,
            pinned = page.pinned,
        )
    }

    fun withOlder(page: EiosChatPage): ChatHistory {
        val cursor = before ?: return this
        val older = page.messages.filter { it.id > 0 && it.id < cursor }
            .associateBy { it.id }.values.sortedBy { it.id }
        // A duplicate-only page cannot advance the cursor. Stop offering the same request.
        return copy(messages = older + messages, hasMore = older.isNotEmpty() && page.hasMore)
    }
}

/** Initial display follows the latest message; polling only follows while at the end. */
internal fun shouldFollowLatest(
    previousNewest: Long?,
    nextNewest: Long?,
    isAtEnd: Boolean,
): Boolean = nextNewest != null &&
    (previousNewest == null || (isAtEnd && nextNewest > previousNewest))
