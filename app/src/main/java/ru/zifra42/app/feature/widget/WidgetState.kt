package ru.zifra42.app.feature.widget

import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.LessonState
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.decodeCollegeRoom
import ru.zifra42.app.core.model.formatClock
import ru.zifra42.app.core.model.nextLessonKey
import ru.zifra42.app.core.model.timelineFor

internal enum class WidgetSize { COMPACT, SQUARE, LIVE, DAY }

internal fun widgetSize(width: Int, height: Int): WidgetSize = when {
    height < 118 -> WidgetSize.COMPACT
    width < 236 -> WidgetSize.SQUARE
    height >= 202 -> WidgetSize.DAY
    else -> WidgetSize.LIVE
}

internal data class WidgetState(
    val title: String,
    val detail: String,
    val time: String = "",
    val footer: String = "",
    val lessons: List<Lesson> = emptyList(),
    val selected: Lesson? = null,
    val boundary: Int = 1440,
    val changed: Boolean = false,
    val next: Lesson? = null,
    val progress: Int = -1,
)

internal fun Lesson.summary(): String =
    listOf(formatClock(startMinutes), discipline)
        .filter(String::isNotBlank).joinToString("   ")

internal fun widgetState(day: ScheduleDay?, tomorrow: ScheduleDay?, minute: Int): WidgetState {
    if (day?.eiosRequired == true) return WidgetState("Нужен вход в ЭИОС", "Откройте приложение")
    if (day?.pendingConfirmation == true) {
        return WidgetState("Ждём подтверждения", "Расписание ещё уточняется")
    }
    if (day == null || !day.dataAvailable) return WidgetState("Нет расписания", "Нажмите для загрузки")
    val rows = day.lessons.sortedBy { it.startMinutes }
    val active = rows.filterNot { it.isCancelled }
    val nextKey = nextLessonKey(active, minute)
    val current = active.firstOrNull { timelineFor(it, minute, nextKey).state == LessonState.CURRENT }
    val picked = current ?: active.firstOrNull { it.key == nextKey }
    if (picked == null) {
        val first = tomorrow?.takeIf {
            it.date == day.date.plusDays(1) && it.dataAvailable && !it.eiosRequired && !it.pendingConfirmation
        }?.lessons?.filterNot { it.isCancelled }?.minByOrNull { it.startMinutes }
        val text = when {
            rows.isEmpty() -> day.academicStatus?.title?.takeIf(String::isNotBlank) ?: "Свободный день"
            active.isEmpty() -> "Все пары отменены"
            else -> "Пары закончились"
        }
        return WidgetState(text, first?.discipline ?: "Сегодня занятий больше нет",
            first?.let { formatClock(it.startMinutes) }.orEmpty(),
            first?.room.orEmpty(), rows)
    }
    val boundary = if (current != null) picked.endMinutes else picked.startMinutes
    val next = active.firstOrNull { it.startMinutes >= picked.endMinutes && it != picked }
    val footer = if (current == null) decodeCollegeRoom(picked.room) else null
    val progress = if (current != null) {
        val span = (picked.endMinutes - picked.startMinutes).coerceAtLeast(1)
        ((minute - picked.startMinutes) * 100 / span).coerceIn(0, 100)
    } else -1
    return WidgetState(
        picked.discipline, picked.room, formatClock(boundary),
        footer ?: next?.let { "Далее   ${it.summary()}" } ?: "Последняя пара",
        rows, picked, boundary, picked.isSubstitution || day.isChanged,
        next, progress,
    )
}
