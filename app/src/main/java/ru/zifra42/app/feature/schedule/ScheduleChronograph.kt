package ru.zifra42.app.feature.schedule

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import ru.zifra42.app.core.designsystem.LiveBreathingDot
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.LocalZifraPerformanceProfile
import ru.zifra42.app.core.designsystem.PerformanceTier
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.designsystem.rememberZifraHaptics
import ru.zifra42.app.core.designsystem.zifraPressScale
import ru.zifra42.app.core.model.CollegeBells
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleBell
import ru.zifra42.app.core.model.decodeCollegeRoom
import ru.zifra42.app.core.model.formatClock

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

/**
 * Minimalist Graphite live schedule status card shown above today's lesson list on Home.
 * Owns its own lifecycle-gated clock ticker so parent schedule lists never recompose every second.
 */
@Composable
fun ScheduleLiveHeroCard(
    lessons: List<Lesson>,
    onOpenBells: () -> Unit,
    modifier: Modifier = Modifier,
    nowSecondsOverride: Int? = null,
) {
    val colors = LocalZifraColors.current
    val haptics = rememberZifraHaptics()
    val fastTickState = remember { mutableStateOf(true) }
    val liveSecondsState = rememberCollegeSeconds(
        enabled = nowSecondsOverride == null,
        fastTick = fastTickState.value,
    )
    val nowSeconds = nowSecondsOverride ?: liveSecondsState.value
    val snapshot = remember(lessons, nowSeconds) {
        computeChronographSnapshot(lessons = lessons, nowSeconds = nowSeconds, isToday = true)
    }
    val nextFastTick = shouldTickFast(snapshot)
    SideEffect {
        if (fastTickState.value != nextFastTick) {
            fastTickState.value = nextFastTick
        }
    }
    if (snapshot.totalPairs == 0) return

    val interactionSource = remember { MutableInteractionSource() }
    val focusLesson = snapshot.activeLesson ?: snapshot.nextLesson
    val isLive = snapshot.phase == ChronographPhase.IN_LESSON || snapshot.phase == ChronographPhase.IN_BREAK
    val phaseLabel = when (snapshot.phase) {
        ChronographPhase.IN_LESSON -> "Идёт ${snapshot.activeLesson?.pairNumber ?: 1}-я пара"
        ChronographPhase.IN_BREAK -> {
            val nextPair = snapshot.nextLesson?.pairNumber
            if (nextPair != null) "Перемена · до $nextPair-й пары" else "Перемена"
        }
        ChronographPhase.BEFORE_DAY -> {
            val firstPair = snapshot.nextLesson?.pairNumber ?: 1
            "До $firstPair-й пары"
        }
        ChronographPhase.AFTER_DAY -> "День завершён"
    }
    val countdownText = when (snapshot.phase) {
        ChronographPhase.AFTER_DAY -> "Готово"
        else -> formatCountdownClock(snapshot.remainingSeconds)
    }
    val titleText = when (snapshot.phase) {
        ChronographPhase.AFTER_DAY -> "Пар больше нет"
        else -> focusLesson?.discipline.orEmpty().ifBlank { "Расписание дня" }
    }
    val decodedRoomHint = focusLesson?.takeIf { !it.isOnline && it.room.isNotBlank() }?.let { decodeCollegeRoom(it.room) }
    val rightMeta = when {
        snapshot.phase == ChronographPhase.AFTER_DAY -> "${snapshot.completedPairs} из ${snapshot.totalPairs} пар"
        focusLesson == null -> ""
        else -> buildList {
            when {
                snapshot.phase == ChronographPhase.IN_LESSON && focusLesson.startMinutes > 0 ->
                    add("${formatClock(focusLesson.startMinutes)}-${formatClock(focusLesson.endMinutes)}")
                snapshot.nextBellMinutes != null ->
                    add(formatClock(snapshot.nextBellMinutes))
            }
            val room = focusLesson.room.trim()
            if (room.isNotBlank()) {
                add(decodedRoomHint?.substringBefore(" · ")?.let { "$room ($it)" } ?: room)
            }
        }.joinToString(" · ")
    }

    val cardBg = if (snapshot.phase == ChronographPhase.IN_LESSON) {
        lerp(colors.surface, colors.scheduleAccent, if (colors.isLight) 0.04f else 0.06f)
    } else {
        colors.surface
    }
    val cardBorder = if (isLive) colors.scheduleAccent.copy(alpha = 0.34f) else colors.border

    Surface(
        onClick = {
            haptics.tick()
            onOpenBells()
        },
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .zifraPressScale(interactionSource, pressedScale = 0.985f)
            .semantics { contentDescription = "Живой статус расписания" },
        shape = ZifraShapes.card,
        color = cardBg,
        contentColor = colors.textPrimary,
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isLive) {
                        LiveBreathingDot(color = colors.scheduleAccent, size = 6.dp)
                    }
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (isLive) colors.scheduleAccent else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = countdownText,
                        style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium).copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = ZifraIcons.ChevronRight,
                        contentDescription = "Расписание звонков",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (rightMeta.isNotBlank()) {
                    Text(
                        text = rightMeta,
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 11.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            DayTimelineRail(
                slots = snapshot.slots.filter { it.hasClass },
                nowSeconds = nowSeconds,
                dayStartMinutes = snapshot.dayStartMinutes,
                dayEndMinutes = snapshot.dayEndMinutes,
                completedPairs = snapshot.completedPairs,
                totalPairs = snapshot.totalPairs,
            )
        }
    }
}

/**
 * Clean proportional horizontal timeline rail visualizing scheduled pairs and live playhead.
 */
@Composable
fun DayTimelineRail(
    slots: List<DayOrbitSlot>,
    nowSeconds: Int,
    dayStartMinutes: Int,
    dayEndMinutes: Int,
    modifier: Modifier = Modifier,
    showEndpoints: Boolean = true,
    completedPairs: Int? = null,
    totalPairs: Int? = null,
) {
    val colors = LocalZifraColors.current
    val spanMinutes = (dayEndMinutes - dayStartMinutes).coerceAtLeast(1)
    val startSec = dayStartMinutes * 60
    val endSec = dayEndMinutes * 60
    val spanSec = (endSec - startSec).coerceAtLeast(1)
    val railBg = colors.surfaceElevated
    val inactiveColor = colors.surfaceSelected
    val classIdleColor = colors.textPrimary.copy(alpha = if (colors.isLight) 0.24f else 0.28f)
    val pastColor = colors.textSecondary.copy(alpha = 0.22f)
    val accent = colors.scheduleAccent
    val playheadColor = if (colors.isLight) Color(0xFF18181B) else Color(0xFFF4F4F7)
    val sortedSlots = remember(slots) { slots.sortedBy { it.startMinutes } }
    val hasAnyPersonalClass = remember(sortedSlots) { sortedSlots.any { it.hasClass } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
        ) {
            val h = size.height
            val trackH = 4.dp.toPx().coerceAtMost(h)
            val trackY = (h - trackH) / 2f
            val trackCorner = CornerRadius(trackH / 2f, trackH / 2f)

            drawRoundRect(
                color = railBg,
                topLeft = Offset(0f, trackY),
                size = Size(size.width, trackH),
                cornerRadius = trackCorner,
            )

            sortedSlots.forEach { slot ->
                val x0 = ((slot.startMinutes - dayStartMinutes).toFloat() / spanMinutes).coerceIn(0f, 1f) * size.width
                val x1 = ((slot.endMinutes - dayStartMinutes).toFloat() / spanMinutes).coerceIn(0f, 1f) * size.width
                val segW = (x1 - x0).coerceAtLeast(4.dp.toPx())
                val segR = CornerRadius(trackH / 2f, trackH / 2f)
                val showAsHighlighted = slot.hasClass || !hasAnyPersonalClass

                val baseColor = when {
                    slot.isPast && showAsHighlighted -> pastColor
                    slot.isPast -> pastColor.copy(alpha = 0.14f)
                    showAsHighlighted -> classIdleColor
                    else -> inactiveColor
                }
                drawRoundRect(
                    color = baseColor,
                    topLeft = Offset(x0, trackY),
                    size = Size(segW, trackH),
                    cornerRadius = segR,
                )
                if (slot.isActive) {
                    val fillW = (segW * slot.progress.coerceIn(0.06f, 1f)).coerceAtLeast(trackH)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(accent.copy(alpha = 0.80f), accent),
                            startX = x0,
                            endX = x0 + fillW,
                        ),
                        topLeft = Offset(x0, trackY),
                        size = Size(fillW, trackH),
                        cornerRadius = segR,
                    )
                }
            }

            if (nowSeconds in startSec..endSec) {
                val px = ((nowSeconds - startSec).toFloat() / spanSec).coerceIn(0f, 1f) * size.width
                drawLine(
                    color = playheadColor,
                    start = Offset(px, 0.dp.toPx()),
                    end = Offset(px, h),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        if (showEndpoints) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatClock(dayStartMinutes),
                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 10.sp),
                    color = colors.textSecondary,
                )
                val rightSummary = if (completedPairs != null && totalPairs != null && totalPairs > 0) {
                    "$completedPairs/$totalPairs ${pairWord(totalPairs)} · до ${formatClock(dayEndMinutes)}"
                } else {
                    formatClock(dayEndMinutes)
                }
                Text(
                    text = rightSummary,
                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 10.sp),
                    color = colors.textSecondary,
                )
            }
        }
    }
}

/**
 * Clean Swiss-style digital clock and aligned 6-pair progress matrix rendered inside BellsSheet.
 */
@Composable
fun BellsOrbitalHero(
    lessons: List<Lesson>,
    nowSeconds: Int,
    isToday: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    val snapshot = remember(lessons, nowSeconds, isToday) {
        computeChronographSnapshot(
            lessons = lessons,
            nowSeconds = nowSeconds,
            officialBells = CollegeBells.official,
            isToday = isToday,
        )
    }
    val hasAnyClass = remember(snapshot.slots) { snapshot.slots.any { it.hasClass } }
    val isLive = isToday && (snapshot.phase == ChronographPhase.IN_LESSON || snapshot.phase == ChronographPhase.IN_BREAK)
    val activeSlot = snapshot.slots.firstOrNull { it.isActive }
    val phaseTitle = when {
        !isToday -> "Сетка колледжа"
        snapshot.phase == ChronographPhase.IN_LESSON && activeSlot != null -> "Идёт ${activeSlot.pair}-я пара"
        snapshot.phase == ChronographPhase.IN_BREAK -> {
            val nextPair = snapshot.slots.firstOrNull { !it.isPast && !it.isActive && it.startMinutes * 60 > nowSeconds }
            val prevPair = snapshot.slots.lastOrNull { it.isPast }
            val gap = if (prevPair != null && nextPair != null) nextPair.startMinutes - prevPair.endMinutes else 0
            if (gap >= 30) "Большая перемена" else "Перемена"
        }
        snapshot.phase == ChronographPhase.BEFORE_DAY -> "До начала пар"
        else -> "День завершён"
    }
    val countdownValue = when {
        !isToday -> "6 пар · 75 мин"
        snapshot.phase == ChronographPhase.AFTER_DAY -> "Готово"
        else -> formatCountdownClock(snapshot.remainingSeconds)
    }
    val captionText = buildList {
        if (snapshot.nextBellMinutes != null) add("Звонок в ${formatClock(snapshot.nextBellMinutes)}")
        if (snapshot.totalPairs > 0) add("${snapshot.completedPairs}/${snapshot.totalPairs} ${pairWord(snapshot.totalPairs)}")
    }.joinToString(" · ")

    val officialStart = CollegeBells.official.first().startMinutes
    val officialEnd = CollegeBells.official.last().endMinutes
    val clockHHMM = formatClock((nowSeconds / 60).coerceIn(0, 1439))
    val clockSS = ":%02d".format((nowSeconds % 60).coerceIn(0, 59))
    val heroBorder = if (isLive) colors.scheduleAccent.copy(alpha = 0.35f) else colors.border

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ZifraShapes.card,
        color = colors.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, heroBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = clockHHMM,
                            style = ZifraTypography.tabular(MaterialTheme.typography.displaySmall).copy(
                                fontSize = 34.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1).sp,
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = clockSS,
                            style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium).copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(bottom = 4.dp),
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = "Колледж · UTC+7",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (isLive) {
                            LiveBreathingDot(color = colors.scheduleAccent, size = 5.5.dp)
                        }
                        Text(
                            text = phaseTitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isLive) colors.scheduleAccent else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = countdownValue,
                        style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium).copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                    if (captionText.isNotBlank()) {
                        Text(
                            text = captionText,
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 11.sp),
                            color = colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Aligned 6-pair timeline matrix: every pair number sits directly beneath its own bar.
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    snapshot.slots.forEach { slot ->
                        val emphasized = slot.hasClass || !hasAnyClass
                        val trackBg = when {
                            slot.isActive -> colors.scheduleAccent.copy(alpha = 0.22f)
                            emphasized -> colors.surfaceSelected
                            else -> colors.border.copy(alpha = 0.55f)
                        }
                        val fillColor = when {
                            slot.isActive -> colors.scheduleAccent
                            slot.isPast && emphasized -> colors.textSecondary.copy(alpha = 0.22f)
                            emphasized && !slot.isPast -> colors.textPrimary.copy(alpha = if (colors.isLight) 0.30f else 0.36f)
                            else -> Color.Transparent
                        }
                        val fillFraction = when {
                            slot.isActive -> slot.progress.coerceIn(0.08f, 1f)
                            emphasized -> 1f
                            else -> 0f
                        }
                        val numColor = when {
                            slot.isActive -> colors.scheduleAccent
                            emphasized && !slot.isPast -> colors.textPrimary
                            else -> colors.textSecondary.copy(alpha = 0.5f)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(trackBg),
                            ) {
                                if (fillFraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fillFraction)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(fillColor),
                                    )
                                }
                            }
                            Text(
                                text = "${slot.pair}",
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                    fontSize = 10.sp,
                                    fontWeight = when {
                                        slot.isActive -> FontWeight.Bold
                                        emphasized && !slot.isPast -> FontWeight.SemiBold
                                        else -> FontWeight.Medium
                                    },
                                ),
                                color = numColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formatClock(officialStart),
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 10.sp),
                        color = colors.textSecondary,
                    )
                    Text(
                        text = "Перемены 10-35 мин",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = colors.textSecondary.copy(alpha = 0.72f),
                    )
                    Text(
                        text = formatClock(officialEnd),
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 10.sp),
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}
