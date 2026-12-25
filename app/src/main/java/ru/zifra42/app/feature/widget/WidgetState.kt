package ru.zifra42.app.feature.widget

import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.LessonState
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.decodeCollegeRoom
import ru.zifra42.app.core.model.formatClock
import ru.zifra42.app.core.model.nextLessonKey
import ru.zifra42.app.core.model.timelineFor

internal enum class WidgetSize { COMPACT, SQUARE, LIVE, DAY }

internal enum class WidgetTheme(val title: String) {
    APP("Как в приложении"),
    SYSTEM("Система"),
    DARK("Тёмная"),
    LIGHT("Светлая"),
    MONO("Моно"),
    TRANSPARENT("Прозрачная"),
}

internal enum class WidgetPhase {
    ACTIVE,
    BREAK,
    UPCOMING,
    FINISHED,
    EMPTY,
    OFFLINE,
    PRIVACY,
    AUTH_REQUIRED,
    PENDING,
}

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
    val remainingMinutes: Int = -1,
    val phase: WidgetPhase = WidgetPhase.EMPTY,
    val isOffline: Boolean = false,
)

internal fun Lesson.summary(): String =
    listOf(formatClock(startMinutes), discipline)
        .filter(String::isNotBlank).joinToString("  ")

internal fun nextWidgetAlarmMinute(state: WidgetState, minute: Int): Int {
    if (state.phase == WidgetPhase.ACTIVE && state.boundary > minute) {
        return minOf(state.boundary, minute + 5)
    }
    return state.boundary
}

internal fun widgetState(day: ScheduleDay?, tomorrow: ScheduleDay?, minute: Int): WidgetState {
    if (day?.eiosRequired == true) {
        return WidgetState(
            title = "Нужен вход в ЭИОС",
            detail = "Откройте приложение",
            phase = WidgetPhase.AUTH_REQUIRED,
            isOffline = day.isOffline,
        )
    }
    if (day?.pendingConfirmation == true) {
        return WidgetState(
            title = "Ждём подтверждения",
            detail = "Расписание ещё уточняется",
            phase = WidgetPhase.PENDING,
            isOffline = day.isOffline,
        )
    }
    if (day == null || !day.dataAvailable) {
        return WidgetState(
            title = "Нет расписания",
            detail = "Нажмите для загрузки",
            phase = WidgetPhase.OFFLINE,
            isOffline = day?.isOffline == true,
        )
    }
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
        return WidgetState(
            title = text,
            detail = first?.discipline ?: "Сегодня занятий больше нет",
            time = first?.let { formatClock(it.startMinutes) }.orEmpty(),
            footer = first?.room.orEmpty(),
            lessons = rows,
            phase = if (rows.isEmpty()) WidgetPhase.EMPTY else WidgetPhase.FINISHED,
            isOffline = day.isOffline,
        )
    }
    val boundary = if (current != null) picked.endMinutes else picked.startMinutes
    val next = active.firstOrNull { it.startMinutes >= picked.endMinutes && it != picked }
    val footer = if (current == null) decodeCollegeRoom(picked.room) else null
    val progress = if (current != null) {
        val span = (picked.endMinutes - picked.startMinutes).coerceAtLeast(1)
        ((minute - picked.startMinutes) * 100 / span).coerceIn(0, 100)
    } else -1
    val remainingMinutes = if (current != null) {
        (picked.endMinutes - minute).coerceAtLeast(1)
    } else if (picked.startMinutes > minute) {
        (picked.startMinutes - minute).coerceAtLeast(1)
    } else -1
    val phase = when {
        current != null -> WidgetPhase.ACTIVE
        active.any { it.endMinutes <= minute } -> WidgetPhase.BREAK
        else -> WidgetPhase.UPCOMING
    }
    return WidgetState(
        title = picked.discipline,
        detail = picked.room,
        time = formatClock(boundary),
        footer = footer ?: next?.let { "Далее  ${it.summary()}" } ?: "Последняя пара",
        lessons = rows,
        selected = picked,
        boundary = boundary,
        changed = picked.isSubstitution || day.isChanged,
        next = next,
        progress = progress,
        remainingMinutes = remainingMinutes,
        phase = phase,
        isOffline = day.isOffline,
    )
}
