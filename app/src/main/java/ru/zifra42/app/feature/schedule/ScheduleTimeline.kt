package ru.zifra42.app.feature.schedule

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.zifra42.app.core.datastore.lessonNoteKey
import ru.zifra42.app.core.model.CardDensity
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.nextLessonKey
import ru.zifra42.app.core.model.timelineFor
import java.time.LocalDate

internal data class LessonSlot(val lessons: List<Lesson>) {
    val primary: Lesson get() = lessons.first()
    val isMergedSubgroups: Boolean get() = lessons.size > 1
}

internal fun formatRoomLabel(room: String, isOnline: Boolean): String {
    if (isOnline) return "Онлайн"
    val label = room.trim()
    return when {
        label.startsWith("каб.", ignoreCase = true) -> "Каб. " + label.drop(4).trim()
        label.firstOrNull()?.isDigit() == true -> "Каб. $label"
        else -> label
    }
}

internal fun LessonSlot.hasEnded(minute: Int): Boolean =
    primary.endMinutes in 1..minute

/**
 * Группирует две подгруппы одной пары, одного времени и дисциплины в единый слот.
 * Разные дисциплины, разное время и разные статусы отмены остаются отдельными карточками.
 */
internal fun groupSubgroupLessons(lessons: List<Lesson>): List<LessonSlot> {
    if (lessons.isEmpty()) return emptyList()
    val result = ArrayList<LessonSlot>(lessons.size)
    val used = BooleanArray(lessons.size)
    for (i in lessons.indices) {
        if (used[i]) continue
        val base = lessons[i]
        used[i] = true
        val bucket = mutableListOf(base)
        if (base.pairNumber > 0 && base.subgroup > 0) {
            for (j in i + 1 until lessons.size) {
                if (used[j]) continue
                val other = lessons[j]
                val sameSlot = other.pairNumber == base.pairNumber &&
                    other.startMinutes == base.startMinutes &&
                    other.endMinutes == base.endMinutes &&
                    other.discipline == base.discipline &&
                    other.isCancelled == base.isCancelled &&
                    other.subgroup > 0 &&
                    bucket.none { it.subgroup == other.subgroup }
                if (sameSlot) {
                    bucket.add(other)
                    used[j] = true
                }
            }
        }
        if (bucket.size > 1) {
            bucket.sortBy { it.subgroup }
        }
        result.add(LessonSlot(bucket))
    }
    return result
}

/**
 * Переиспользуемая вертикальная лента пар на базе актуального `ScheduleDayPanel`.
 */
@Composable
fun ScheduleTimeline(
    lessons: List<Lesson>,
    nowMinutes: Int,
    modifier: Modifier = Modifier,
    density: CardDensity = CardDensity.COMFORTABLE,
    embedded: Boolean = false,
    date: LocalDate? = null,
    notesByKey: Map<String, String> = emptyMap(),
    liveProgress: Boolean = true,
    showRemainingInCard: Boolean = true,
    onLessonClick: (Lesson) -> Unit = {},
) {
    val nextKey = if (nowMinutes < 0) null else nextLessonKey(lessons, nowMinutes)
    val slots = groupSubgroupLessons(lessons)
    val (pastSlots, activeAndUpcoming) = slots.partition { nowMinutes >= 0 && it.hasEnded(nowMinutes) }
    val heroSlot = activeAndUpcoming.firstOrNull { !it.primary.isCancelled }
    val listSlots = if (heroSlot != null) activeAndUpcoming.filterNot { it === heroSlot } else activeAndUpcoming
    val heroTimeline = heroSlot?.let { timelineFor(it.primary, nowMinutes, nextKey) }
    ScheduleDayPanel(
        heroSlot = heroSlot,
        heroTimeline = heroTimeline,
        listSlots = listSlots,
        pastSlots = pastSlots,
        pastExpanded = false,
        onTogglePast = {},
        notesByKey = notesByKey,
        onLessonClick = onLessonClick,
        modifier = modifier.fillMaxWidth(),
        isFinishedToday = nowMinutes >= 0 && heroSlot == null && pastSlots.any { !it.primary.isCancelled },
        liveProgress = liveProgress,
        noteKeyProvider = date?.let { d ->
            { item -> lessonNoteKey(d, item.pairNumber, item.discipline) }
        },
    )
}

@Composable
fun BreakIndicator(
    gapMinutes: Int,
    nextPair: Int,
    nowMinutes: Int,
    breakEndMinutes: Int,
    modifier: Modifier = Modifier,
    prevPair: Int = 0,
) {
    ZifraBreakRow(
        gapMinutes = gapMinutes,
        nextPair = nextPair,
        nowMinutes = nowMinutes,
        breakEndMinutes = breakEndMinutes,
        modifier = modifier,
        prevPair = prevPair,
    )
}
