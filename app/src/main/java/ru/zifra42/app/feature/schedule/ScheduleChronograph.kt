package ru.zifra42.app.feature.schedule

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import ru.zifra42.app.core.designsystem.LocalZifraPerformanceProfile
import ru.zifra42.app.core.designsystem.PerformanceTier
import ru.zifra42.app.core.model.CollegeBells
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleBell
enum class ChronographPhase {
    IN_LESSON,
    IN_BREAK,
    BEFORE_DAY,
    AFTER_DAY,
}

@Immutable
data class DayOrbitSlot(
    val pair: Int,
    val startMinutes: Int,
    val endMinutes: Int,
    val hasClass: Boolean,
    val discipline: String?,
    val room: String?,
    val isActive: Boolean,
    val isPast: Boolean,
    val progress: Float,
)

@Immutable
data class ChronographSnapshot(
    val phase: ChronographPhase,
    val activeLesson: Lesson?,
    val nextLesson: Lesson?,
    val remainingSeconds: Int,
    val progress: Float,
    val nextBellMinutes: Int?,
    val dayStartMinutes: Int,
    val dayEndMinutes: Int,
    val dayProgress: Float,
    val slots: List<DayOrbitSlot>,
    val completedPairs: Int,
    val totalPairs: Int,
)

/**
 * Pure JVM-testable calculation of the live schedule and college bell chronograph.
 * Clamps [nowSeconds] to `0..86399` and guarantees finite `0f..1f` progress values.
 */
fun computeChronographSnapshot(
    lessons: List<Lesson>,
    nowSeconds: Int,
    officialBells: List<ScheduleBell> = CollegeBells.official,
    isToday: Boolean = true,
): ChronographSnapshot {
    val safeNow = nowSeconds.coerceIn(0, 86_399)
    val activeLessons = lessons
        .filter { !it.isCancelled && it.pairNumber > 0 && it.startMinutes > 0 && it.endMinutes > it.startMinutes }
        .sortedWith(compareBy<Lesson>({ it.startMinutes }, { it.pairNumber }, { it.subgroup }))
    val grouped = activeLessons.groupBy { it.pairNumber }

    val fallbackStart = officialBells.firstOrNull()?.startMinutes ?: 510
    val fallbackEnd = officialBells.lastOrNull()?.endMinutes ?: 1070
    val dayStartMinutes = if (activeLessons.isNotEmpty()) activeLessons.minOf { it.startMinutes } else fallbackStart
    val dayEndMinutes = if (activeLessons.isNotEmpty()) activeLessons.maxOf { it.endMinutes } else fallbackEnd
    val daySpanSeconds = ((dayEndMinutes - dayStartMinutes) * 60).coerceAtLeast(1)

    val referenceBells = if (officialBells.isNotEmpty()) officialBells else CollegeBells.official
    val slots = referenceBells.map { bell ->
        val pairItems = grouped[bell.pair].orEmpty()
        val slotStart = if (pairItems.isNotEmpty()) pairItems.minOf { it.startMinutes } else bell.startMinutes
        val slotEnd = if (pairItems.isNotEmpty()) pairItems.maxOf { it.endMinutes } else bell.endMinutes
        val startSec = slotStart * 60
        val endSec = slotEnd * 60
        val spanSec = (endSec - startSec).coerceAtLeast(1)
        val isActive = isToday && safeNow in startSec until endSec
        val isPast = isToday && safeNow >= endSec
        val slotProgress = when {
            !isToday -> 0f
            isPast -> 1f
            isActive -> ((safeNow - startSec).toFloat() / spanSec).coerceIn(0f, 1f)
            else -> 0f
        }
        DayOrbitSlot(
            pair = bell.pair,
            startMinutes = slotStart,
            endMinutes = slotEnd,
            hasClass = pairItems.isNotEmpty(),
            discipline = pairItems.firstOrNull()?.discipline,
            room = pairItems.firstOrNull()?.room?.takeIf(String::isNotBlank),
            isActive = isActive,
            isPast = isPast,
            progress = slotProgress,
        )
    }

    val pairWindows = grouped.entries
        .sortedBy { it.value.minOf { item -> item.startMinutes } }
        .map { (_, items) ->
            Triple(
                items.minOf { it.startMinutes } * 60,
                items.maxOf { it.endMinutes } * 60,
                items,
            )
        }
    val totalPairs = pairWindows.size
    val completedPairs = if (isToday) pairWindows.count { (_, endSec, _) -> safeNow >= endSec } else 0

    if (pairWindows.isEmpty()) {
        val activeBell = if (isToday) {
            referenceBells.firstOrNull { safeNow in (it.startMinutes * 60) until (it.endMinutes * 60) }
        } else {
            null
        }
        val nextBell = if (isToday) {
            referenceBells.firstOrNull { it.startMinutes * 60 > safeNow }
        } else {
            referenceBells.firstOrNull()
        }
        val prevBell = if (isToday) {
            referenceBells.lastOrNull { it.endMinutes * 60 <= safeNow }
        } else {
            null
        }
        val phase = when {
            !isToday -> ChronographPhase.BEFORE_DAY
            activeBell != null -> ChronographPhase.IN_LESSON
            safeNow < (referenceBells.firstOrNull()?.startMinutes ?: fallbackStart) * 60 -> ChronographPhase.BEFORE_DAY
            nextBell != null -> ChronographPhase.IN_BREAK
            else -> ChronographPhase.AFTER_DAY
        }
        val remainingSeconds = when {
            !isToday -> 0
            activeBell != null -> (activeBell.endMinutes * 60 - safeNow).coerceAtLeast(0)
            nextBell != null -> (nextBell.startMinutes * 60 - safeNow).coerceAtLeast(0)
            else -> 0
        }
        val progress = when {
            !isToday -> 0f
            activeBell != null -> {
                val span = ((activeBell.endMinutes - activeBell.startMinutes) * 60).coerceAtLeast(1)
                ((safeNow - activeBell.startMinutes * 60).toFloat() / span).coerceIn(0f, 1f)
            }
            phase == ChronographPhase.IN_BREAK && prevBell != null && nextBell != null -> {
                val span = ((nextBell.startMinutes - prevBell.endMinutes) * 60).coerceAtLeast(1)
                ((safeNow - prevBell.endMinutes * 60).toFloat() / span).coerceIn(0f, 1f)
            }
            phase == ChronographPhase.AFTER_DAY -> 1f
            else -> 0f
        }
        val dayProgress = if (!isToday) {
            0f
        } else {
            ((safeNow - dayStartMinutes * 60).toFloat() / daySpanSeconds).coerceIn(0f, 1f)
        }
        val nextBellMinutes = when {
            activeBell != null -> activeBell.endMinutes
            nextBell != null -> nextBell.startMinutes
            else -> null
        }
        return ChronographSnapshot(
            phase = phase,
            activeLesson = null,
            nextLesson = null,
            remainingSeconds = remainingSeconds,
            progress = progress,
            nextBellMinutes = nextBellMinutes,
            dayStartMinutes = dayStartMinutes,
            dayEndMinutes = dayEndMinutes,
            dayProgress = dayProgress,
            slots = slots,
            completedPairs = 0,
            totalPairs = 0,
        )
    }

    val activeWindow = if (isToday) {
        pairWindows.firstOrNull { (startSec, endSec, _) -> safeNow in startSec until endSec }
    } else {
        null
    }
    val nextWindow = if (isToday) {
        pairWindows.firstOrNull { (startSec, _, _) -> startSec > safeNow }
    } else {
        pairWindows.firstOrNull()
    }
    val prevWindow = if (isToday) {
        pairWindows.lastOrNull { (_, endSec, _) -> endSec <= safeNow }
    } else {
        null
    }

    val phase = when {
        !isToday -> ChronographPhase.BEFORE_DAY
        activeWindow != null -> ChronographPhase.IN_LESSON
        safeNow < pairWindows.first().first -> ChronographPhase.BEFORE_DAY
        nextWindow != null -> ChronographPhase.IN_BREAK
        else -> ChronographPhase.AFTER_DAY
    }
    val remainingSeconds = when {
        !isToday -> 0
        activeWindow != null -> (activeWindow.second - safeNow).coerceAtLeast(0)
        nextWindow != null -> (nextWindow.first - safeNow).coerceAtLeast(0)
        else -> 0
    }
    val progress = when {
        !isToday -> 0f
        activeWindow != null -> {
            val span = (activeWindow.second - activeWindow.first).coerceAtLeast(1)
            ((safeNow - activeWindow.first).toFloat() / span).coerceIn(0f, 1f)
        }
        phase == ChronographPhase.IN_BREAK && prevWindow != null && nextWindow != null -> {
            val span = (nextWindow.first - prevWindow.second).coerceAtLeast(1)
            ((safeNow - prevWindow.second).toFloat() / span).coerceIn(0f, 1f)
        }
        phase == ChronographPhase.AFTER_DAY -> 1f
        else -> 0f
    }
    val nextBellMinutes = when {
        !isToday -> pairWindows.firstOrNull()?.third?.firstOrNull()?.startMinutes
        activeWindow != null -> activeWindow.second / 60
        nextWindow != null -> nextWindow.first / 60
        else -> null
    }
    val dayProgress = if (!isToday) {
        0f
    } else {
        ((safeNow - dayStartMinutes * 60).toFloat() / daySpanSeconds).coerceIn(0f, 1f)
    }
    return ChronographSnapshot(
        phase = phase,
        activeLesson = activeWindow?.third?.firstOrNull(),
        nextLesson = nextWindow?.third?.firstOrNull(),
        remainingSeconds = remainingSeconds,
        progress = progress,
        nextBellMinutes = nextBellMinutes,
        dayStartMinutes = dayStartMinutes,
        dayEndMinutes = dayEndMinutes,
        dayProgress = dayProgress,
        slots = slots,
        completedPairs = completedPairs,
        totalPairs = totalPairs,
    )
}

fun formatCountdownClock(remainingSeconds: Int): String {
    if (remainingSeconds <= 0) return "00:00"
    val hours = remainingSeconds / 3600
    val minutes = (remainingSeconds % 3600) / 60
    val seconds = remainingSeconds % 60
    return when {
        hours > 0 -> "%d ч %02d м".format(hours, minutes)
        minutes > 0 -> "%02d:%02d".format(minutes, seconds)
        else -> "00:%02d".format(seconds)
    }
}

private fun currentCollegeSeconds(): Int {
    val now = CollegeTime.now()
    return (now.hour * 3600 + now.minute * 60 + now.second).coerceIn(0, 86_399)
}

internal fun shouldTickFast(snapshot: ChronographSnapshot): Boolean =
    snapshot.phase != ChronographPhase.AFTER_DAY && snapshot.remainingSeconds in 1 until 3_600

/**
 * Lifecycle-gated college clock ticker returning seconds since midnight.
 * Pauses completely on ON_STOP and adapts cadence on LOW_POWER devices or
 * when seconds are not visibly displayed ([fastTick] = false).
 */
@Composable
fun rememberCollegeSeconds(enabled: Boolean, fastTick: Boolean = true): State<Int> {
    val inspection = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val perfProfile = LocalZifraPerformanceProfile.current
    val latestFastTick by rememberUpdatedState(fastTick)
    val latestPerfProfile by rememberUpdatedState(perfProfile)
    return produceState(
        initialValue = currentCollegeSeconds(),
        key1 = enabled,
        key2 = inspection,
        key3 = lifecycleOwner,
    ) {
        if (!enabled || inspection) return@produceState
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = currentCollegeSeconds()
                val now = CollegeTime.now()
                val tickMs = when {
                    latestPerfProfile.tier == PerformanceTier.LOW_POWER -> if (latestFastTick) 15_000L else 30_000L
                    !latestFastTick -> 30_000L
                    else -> 1_000L
                }
                val delayMs = if (tickMs == 1_000L) {
                    (1_000L - (now.nano / 1_000_000L)).coerceAtLeast(100L)
                } else {
                    tickMs
                }
                delay(delayMs)
            }
        }
    }
}
