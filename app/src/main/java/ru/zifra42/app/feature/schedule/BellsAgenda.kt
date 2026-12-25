package ru.zifra42.app.feature.schedule

import ru.zifra42.app.core.model.CollegeBells
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.formatClock

internal data class BellAgendaSlot(
    val pair: Int,
    val startMinutes: Int,
    val endMinutes: Int,
    val subjects: List<Lesson> = emptyList(),
) {
    val start: String get() = formatClock(startMinutes)
    val end: String get() = formatClock(endMinutes)
    fun activeAt(minute: Int): Boolean = minute in startMinutes until endMinutes
}

internal fun personalBellAgenda(lessons: List<Lesson>, subgroup: Int): List<BellAgendaSlot> =
    lessons.asSequence()
        .filter { !it.isCancelled && it.pairNumber > 0 && (subgroup !in 1..2 || it.subgroup == 0 || it.subgroup == subgroup) }
        .mapNotNull { lesson ->
            val start = lesson.startMinutes
            val end = lesson.endMinutes
            if (start in 1..1438 && end in (start + 1)..1439) {
                Triple(lesson.pairNumber, start, end) to lesson
            } else {
                CollegeBells.official.firstOrNull { it.pair == lesson.pairNumber }?.let {
                    Triple(it.pair, it.startMinutes, it.endMinutes) to lesson
                }
            }
        }
        .groupBy({ it.first }, { it.second })
        .map { (key, subjects) -> BellAgendaSlot(key.first, key.second, key.third, subjects) }
        .sortedWith(compareBy(BellAgendaSlot::startMinutes, BellAgendaSlot::pair, BellAgendaSlot::endMinutes))

internal val collegeBellAgenda: List<BellAgendaSlot> =
    CollegeBells.official.map { BellAgendaSlot(it.pair, it.startMinutes, it.endMinutes) }

internal data class BellAgendaGap(
    val startMinutes: Int,
    val endMinutes: Int,
    val title: String,
) {
    val minutes: Int get() = endMinutes - startMinutes
}

private fun bellAgendaGap(previous: BellAgendaSlot, next: BellAgendaSlot): BellAgendaGap? {
    val minutes = next.startMinutes - previous.endMinutes
    if (minutes <= 0) return null
    val title = when {
        next.pair > previous.pair + 1 -> "Окно"
        minutes >= 30 -> "Большая перемена"
        else -> "Перемена"
    }
    return BellAgendaGap(previous.endMinutes, next.startMinutes, title)
}

/** Associate a gap with each row. Overlapping slots must not produce a fictional break. */
internal fun bellAgendaGaps(slots: List<BellAgendaSlot>): List<BellAgendaGap?> {
    if (slots.isEmpty()) return emptyList()
    var latestEnd = slots[0]
    return slots.mapIndexed { index, slot ->
        if (slot.endMinutes > latestEnd.endMinutes) latestEnd = slot
        slots.getOrNull(index + 1)?.let { bellAgendaGap(latestEnd, it) }
    }
}

internal data class BellAgendaStatus(
    val title: String,
    val detail: String = "",
    val progress: Float? = null,
)

internal fun bellAgendaStatus(slots: List<BellAgendaSlot>, nowSeconds: Int): BellAgendaStatus {
    if (slots.isEmpty()) return BellAgendaStatus("Сегодня пар нет")
    val minute = nowSeconds / 60
    fun progress(start: Int, end: Int): Float =
        ((nowSeconds - start * 60).toFloat() / ((end - start) * 60).coerceAtLeast(1)).coerceIn(0f, 1f)

    val active = slots.filter { it.activeAt(minute) }
    if (active.size > 1) return BellAgendaStatus("Параллельные занятия")
    active.firstOrNull()?.let { slot ->
        val left = (slot.endMinutes - minute).coerceAtLeast(1)
        return BellAgendaStatus(
            "Идёт ${slot.pair}-я пара · ещё ${durationLabel(left)}", "до ${slot.end}",
            progress(slot.startMinutes, slot.endMinutes),
        )
    }

    val next = slots.firstOrNull { minute < it.startMinutes }
        ?: return BellAgendaStatus("Пары закончились")
    val previous = slots.filter { it.endMinutes <= minute }.maxByOrNull { it.endMinutes }
        ?: return BellAgendaStatus("До начала · ${durationLabel(next.startMinutes - minute)}", "в ${next.start}")
    val gap = bellAgendaGap(previous, next) ?: return BellAgendaStatus("Следующая пара", "в ${next.start}")
    return BellAgendaStatus(
        "${gap.title} · ещё ${durationLabel(next.startMinutes - minute)}", "до ${next.start}",
        progress(gap.startMinutes, gap.endMinutes),
    )
}
