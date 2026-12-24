package ru.zifra42.app.feature.schedule

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.zifra42.app.core.designsystem.LiveBreathingDot
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.LocalZifraPerformanceProfile
import ru.zifra42.app.core.designsystem.PerformanceTier
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.designsystem.rememberZifraHaptics
import ru.zifra42.app.core.designsystem.zifraPressScale
import ru.zifra42.app.core.model.CollegeBells
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleBell
import ru.zifra42.app.core.model.decodeCollegeRoom
import ru.zifra42.app.core.model.formatClock
import ru.zifra42.app.feature.onboarding.rememberDeviceTilt
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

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
 * Compact 3D-tilt live status radar card shown above today's lesson list on Home.
 * Owns its own lifecycle-gated clock ticker so parent schedule lists never recompose every second,
 * and reads hardware tilt solely in the draw/layer phase.
 */
@Composable
fun ScheduleLiveHeroCard(
    lessons: List<Lesson>,
    nowSecondsOverride: Int? = null,
    onOpenBells: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val perfProfile = LocalZifraPerformanceProfile.current
    val inspection = LocalInspectionMode.current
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

    val tiltState = rememberDeviceTilt(enabled = animationsEnabled && perfProfile.allowTiltSensor && !inspection)
    val density = LocalDensity.current.density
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
    val dialCenterText = when (snapshot.phase) {
        ChronographPhase.AFTER_DAY -> "Готово"
        else -> formatCountdownClock(snapshot.remainingSeconds)
    }
    val dialSubText = when (snapshot.phase) {
        ChronographPhase.IN_LESSON -> "осталось"
        ChronographPhase.IN_BREAK, ChronographPhase.BEFORE_DAY -> "до пары"
        ChronographPhase.AFTER_DAY -> "все пары"
    }
    val titleText = when (snapshot.phase) {
        ChronographPhase.AFTER_DAY -> "Отдыхай - пар больше нет"
        else -> focusLesson?.discipline.orEmpty().ifBlank { "Расписание дня" }
    }
    val decodedRoomHint = focusLesson?.takeIf { !it.isOnline && it.room.isNotBlank() }?.let { decodeCollegeRoom(it.room) }

    val cardBg = if (snapshot.phase == ChronographPhase.IN_LESSON) {
        lerp(colors.surfaceElevated, colors.scheduleAccent, if (colors.isLight) 0.06f else 0.08f)
    } else {
        colors.surfaceElevated
    }
    val borderBrush = remember(isLive, colors.scheduleAccent, colors.border, colors.isLight) {
        Brush.verticalGradient(
            colors = if (isLive) {
                listOf(colors.scheduleAccent.copy(alpha = 0.42f), colors.border)
            } else {
                listOf(
                    if (colors.isLight) colors.border else Color.White.copy(alpha = 0.14f),
                    colors.border,
                )
            },
        )
    }

    Surface(
        onClick = {
            haptics.tick()
            onOpenBells()
        },
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                cameraDistance = 14f * density
                if (animationsEnabled) {
                    val tilt = tiltState.value
                    rotationX = (tilt.x * 26f).coerceIn(-4.5f, 4.5f)
                    rotationY = (tilt.y * 26f).coerceIn(-4.5f, 4.5f)
                } else {
                    rotationX = 0f
                    rotationY = 0f
                }
            }
            .zifraPressScale(interactionSource, pressedScale = 0.985f)
            .semantics { contentDescription = "Живой статус расписания" },
        shape = ZifraShapes.card,
        color = cardBg,
        contentColor = colors.textPrimary,
        border = BorderStroke(1.dp, borderBrush),
        shadowElevation = if (colors.isLight) 2.dp else 3.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val sheenBaseX = size.width * 0.25f
                    val sheenBaseY = size.height * 0.10f
                    val sheenColor = if (colors.isLight) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.07f)
                    val sheenBrush = Brush.radialGradient(
                        colors = listOf(sheenColor, Color.Transparent),
                        center = Offset(sheenBaseX, sheenBaseY),
                        radius = size.width * 0.55f,
                    )
                    onDrawBehind {
                        drawRect(brush = sheenBrush)
                    }
                },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LiveOrbitalDial(
                        progress = snapshot.progress,
                        centerText = dialCenterText,
                        subText = dialSubText,
                        isActive = isLive,
                        dialSize = 78.dp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clip(ZifraShapes.full)
                                    .background(
                                        if (isLive) colors.scheduleAccent.copy(alpha = 0.15f)
                                        else colors.surfaceSelected,
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                if (isLive) {
                                    LiveBreathingDot(color = colors.scheduleAccent, size = 5.dp)
                                }
                                Text(
                                    text = phaseLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                    ),
                                    color = if (isLive) colors.scheduleAccent else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Row(
                                modifier = Modifier
                                    .clip(ZifraShapes.full)
                                    .background(colors.surface)
                                    .border(1.dp, colors.border, ZifraShapes.full)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = ZifraIcons.Clock,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = "Звонки",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (snapshot.phase != ChronographPhase.AFTER_DAY && focusLesson != null) {
                                val roomText = focusLesson.room.trim()
                                if (roomText.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(ZifraShapes.tiny)
                                            .background(colors.surface)
                                            .border(1.dp, colors.border.copy(alpha = 0.7f), ZifraShapes.tiny)
                                            .padding(horizontal = 6.dp, vertical = 1.dp),
                                    ) {
                                        Text(
                                            text = if (decodedRoomHint != null) {
                                                "$roomText · ${decodedRoomHint.substringBefore(" · ")}"
                                            } else {
                                                roomText
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                val timeText = when {
                                    snapshot.phase == ChronographPhase.IN_LESSON && focusLesson.startMinutes > 0 ->
                                        "${formatClock(focusLesson.startMinutes)}-${formatClock(focusLesson.endMinutes)}"
                                    snapshot.nextBellMinutes != null ->
                                        "в ${formatClock(snapshot.nextBellMinutes)}"
                                    else -> ""
                                }
                                if (timeText.isNotEmpty()) {
                                    Text(
                                        text = timeText,
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                            fontSize = 11.sp,
                                        ),
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                    )
                                }
                            } else {
                                Text(
                                    text = "${snapshot.completedPairs} / ${snapshot.totalPairs} ${pairWord(snapshot.totalPairs)} позади",
                                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                        fontSize = 11.sp,
                                    ),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                DayTimelineRail(
                    slots = snapshot.slots.filter { it.hasClass },
                    nowSeconds = nowSeconds,
                    dayStartMinutes = snapshot.dayStartMinutes,
                    dayEndMinutes = snapshot.dayEndMinutes,
                )
            }
        }
    }
}

@Composable
private fun LiveOrbitalDial(
    progress: Float,
    centerText: String,
    subText: String,
    isActive: Boolean,
    dialSize: Dp,
) {
    val colors = LocalZifraColors.current
    val safeProgress = progress.coerceIn(0f, 1f)
    val bezelBg = if (colors.isLight) Color(0xFFECEEF2) else Color(0xFF0E0F12)
    val rimLight = if (colors.isLight) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.16f)
    val rimDark = Color.Black.copy(alpha = if (colors.isLight) 0.14f else 0.55f)
    val trackColor = colors.surfaceSelected
    val tickColor = colors.textSecondary.copy(alpha = 0.34f)
    val accent = if (isActive) colors.scheduleAccent else colors.textSecondary
    val accentDim = accent.copy(alpha = 0.45f)

    Box(
        modifier = Modifier.size(dialSize),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = bezelBg,
                radius = radius - 1.dp.toPx(),
                center = center,
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(rimLight, rimDark),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
                radius = radius - 1.dp.toPx(),
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )

            val tickOuter = radius - 3.5.dp.toPx()
            for (i in 0 until 60) {
                val isMajor = i % 5 == 0
                val tickInner = tickOuter - if (isMajor) 3.dp.toPx() else 1.8.dp.toPx()
                val angle = (i * 6.0 - 90.0) * PI / 180.0
                val ca = cos(angle).toFloat()
                val sa = sin(angle).toFloat()
                drawLine(
                    color = if (isMajor) tickColor.copy(alpha = 0.72f) else tickColor.copy(alpha = 0.36f),
                    start = Offset(center.x + ca * tickInner, center.y + sa * tickInner),
                    end = Offset(center.x + ca * tickOuter, center.y + sa * tickOuter),
                    strokeWidth = if (isMajor) 1.2.dp.toPx() else 0.7.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            val ringRadius = radius - 10.5.dp.toPx()
            val arcStroke = 4.2.dp.toPx()
            val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
            val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStroke, cap = StrokeCap.Round),
            )

            if (safeProgress > 0.01f) {
                val sweep = (safeProgress * 360f).coerceIn(4f, 360f)
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(accentDim, accent, accentDim),
                        center = center,
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = arcStroke, cap = StrokeCap.Round),
                )
                val tipAngle = (-90.0 + sweep) * PI / 180.0
                val tipPos = Offset(
                    center.x + cos(tipAngle).toFloat() * ringRadius,
                    center.y + sin(tipAngle).toFloat() * ringRadius,
                )
                drawCircle(
                    color = accent.copy(alpha = 0.35f),
                    radius = 5.5.dp.toPx(),
                    center = tipPos,
                )
                drawCircle(
                    color = accent,
                    radius = 2.6.dp.toPx(),
                    center = tipPos,
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (centerText.length > 5) centerText.replace(" ч ", "ч ").replace(" м", "м") else centerText,
                style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge).copy(
                    fontSize = if (centerText.length > 5) 10.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 13.sp,
                ),
                color = colors.textPrimary,
                maxLines = 1,
            )
            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                ),
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

/**
 * Proportional horizontal timeline rail visualizing scheduled pairs, breaks, and live playhead.
 */
@Composable
fun DayTimelineRail(
    slots: List<DayOrbitSlot>,
    nowSeconds: Int,
    dayStartMinutes: Int,
    dayEndMinutes: Int,
    modifier: Modifier = Modifier,
    showEndpoints: Boolean = true,
) {
    val colors = LocalZifraColors.current
    val spanMinutes = (dayEndMinutes - dayStartMinutes).coerceAtLeast(1)
    val startSec = dayStartMinutes * 60
    val endSec = dayEndMinutes * 60
    val spanSec = (endSec - startSec).coerceAtLeast(1)
    val railBg = if (colors.isLight) Color(0xFFE4E6EC) else Color(0xFF0E0F12)
    val railBorder = if (colors.isLight) colors.border else Color.White.copy(alpha = 0.08f)
    val inactiveColor = if (colors.isLight) Color(0xFFD7DBE4) else Color(0xFF23262E)
    val classIdleColor = if (colors.isLight) Color(0xFFA7AEBC) else Color(0xFF4C5260)
    val pastColor = colors.textSecondary.copy(alpha = 0.30f)
    val accent = colors.scheduleAccent
    val bigBreakColor = colors.warning.copy(alpha = 0.72f)
    val playheadColor = if (colors.isLight) Color(0xFF18181B) else Color(0xFFF4F4F7)
    val sortedSlots = remember(slots) { slots.sortedBy { it.startMinutes } }
    val hasAnyPersonalClass = remember(sortedSlots) { sortedSlots.any { it.hasClass } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp),
        ) {
            val h = size.height
            val trackH = 7.dp.toPx().coerceAtMost(h)
            val trackY = (h - trackH) / 2f
            val trackCorner = CornerRadius(trackH / 2f, trackH / 2f)

            drawRoundRect(
                color = railBg,
                topLeft = Offset(0f, trackY),
                size = Size(size.width, trackH),
                cornerRadius = trackCorner,
            )
            drawRoundRect(
                color = railBorder,
                topLeft = Offset(0f, trackY),
                size = Size(size.width, trackH),
                cornerRadius = trackCorner,
                style = Stroke(width = 0.75.dp.toPx()),
            )

            sortedSlots.forEachIndexed { idx, slot ->
                val x0 = ((slot.startMinutes - dayStartMinutes).toFloat() / spanMinutes).coerceIn(0f, 1f) * size.width
                val x1 = ((slot.endMinutes - dayStartMinutes).toFloat() / spanMinutes).coerceIn(0f, 1f) * size.width
                val segW = (x1 - x0).coerceAtLeast(4.dp.toPx())
                val segR = CornerRadius(trackH / 2f, trackH / 2f)
                val showAsHighlighted = slot.hasClass || !hasAnyPersonalClass

                val baseColor = when {
                    slot.isPast && showAsHighlighted -> pastColor
                    slot.isPast -> pastColor.copy(alpha = 0.16f)
                    showAsHighlighted -> classIdleColor
                    else -> inactiveColor
                }
                drawRoundRect(
                    color = baseColor,
                    topLeft = Offset(x0, trackY),
                    size = Size(segW, trackH),
                    cornerRadius = segR,
                )
                if (showAsHighlighted && !slot.isPast && !slot.isActive) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                            startY = trackY,
                            endY = trackY + trackH,
                        ),
                        topLeft = Offset(x0, trackY),
                        size = Size(segW, trackH),
                        cornerRadius = segR,
                    )
                }
                if (slot.isActive) {
                    val fillW = (segW * slot.progress.coerceIn(0.06f, 1f)).coerceAtLeast(trackH)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(accent.copy(alpha = 0.76f), accent),
                            startX = x0,
                            endX = x0 + fillW,
                        ),
                        topLeft = Offset(x0, trackY),
                        size = Size(fillW, trackH),
                        cornerRadius = segR,
                    )
                }

                val next = sortedSlots.getOrNull(idx + 1)
                if (next != null) {
                    val gapMin = next.startMinutes - slot.endMinutes
                    if (gapMin >= 30) {
                        val gapCenter = ((slot.endMinutes + gapMin / 2f - dayStartMinutes) / spanMinutes) * size.width
                        drawCircle(
                            color = bigBreakColor,
                            radius = 1.8.dp.toPx(),
                            center = Offset(gapCenter, h / 2f),
                        )
                    }
                }
            }

            if (nowSeconds in startSec..endSec) {
                val px = ((nowSeconds - startSec).toFloat() / spanSec).coerceIn(0f, 1f) * size.width
                drawCircle(
                    color = accent.copy(alpha = 0.35f),
                    radius = 5.5.dp.toPx(),
                    center = Offset(px, h / 2f),
                )
                drawLine(
                    color = playheadColor,
                    start = Offset(px, 0.5.dp.toPx()),
                    end = Offset(px, h - 0.5.dp.toPx()),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    sortedSlots.forEach { slot ->
                        val activeTone = when {
                            slot.isActive -> colors.scheduleAccent
                            (slot.hasClass || !hasAnyPersonalClass) && !slot.isPast -> colors.textPrimary.copy(alpha = if (hasAnyPersonalClass) 1f else 0.78f)
                            else -> colors.textSecondary.copy(alpha = 0.55f)
                        }
                        Text(
                            text = "${slot.pair}",
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                fontSize = 9.5.sp,
                                fontWeight = if (slot.isActive) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = activeTone,
                        )
                    }
                }
                Text(
                    text = formatClock(dayEndMinutes),
                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 10.sp),
                    color = colors.textSecondary,
                )
            }
        }
    }
}

/**
 * Interactive 3D 6-slot orbital college bell chronograph rendered inside BellsSheet.
 * Supports drag-to-tilt with spring settle and ambient device tilt parallax.
 */
@Composable
fun BellsOrbitalHero(
    lessons: List<Lesson>,
    nowSeconds: Int,
    isToday: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val perfProfile = LocalZifraPerformanceProfile.current
    val inspection = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density

    val snapshot = remember(lessons, nowSeconds, isToday) {
        computeChronographSnapshot(
            lessons = lessons,
            nowSeconds = nowSeconds,
            officialBells = CollegeBells.official,
            isToday = isToday,
        )
    }

    val tiltState = rememberDeviceTilt(enabled = animationsEnabled && perfProfile.allowTiltSensor && !inspection)
    val dragRotX = remember { Animatable(0f) }
    val dragRotY = remember { Animatable(0f) }
    val latestAnimationsEnabled by rememberUpdatedState(animationsEnabled)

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
    val countdownLabel = when {
        !isToday -> "6 пар по 75 минут"
        snapshot.phase == ChronographPhase.IN_LESSON -> "осталось ${formatCountdownClock(snapshot.remainingSeconds)}"
        snapshot.phase == ChronographPhase.IN_BREAK || snapshot.phase == ChronographPhase.BEFORE_DAY ->
            "до звонка ${formatCountdownClock(snapshot.remainingSeconds)}"
        else -> "На сегодня пары закончились"
    }

    val officialStart = CollegeBells.official.first().startMinutes
    val officialEnd = CollegeBells.official.last().endMinutes
    val clockHHMM = formatClock((nowSeconds / 60).coerceIn(0, 1439))
    val clockSS = ":%02d".format((nowSeconds % 60).coerceIn(0, 59))

    val heroBorderBrush = remember(isLive, colors.scheduleAccent, colors.border, colors.isLight) {
        Brush.verticalGradient(
            colors = if (isLive) {
                listOf(colors.scheduleAccent.copy(alpha = 0.42f), colors.border)
            } else {
                listOf(
                    if (colors.isLight) colors.border else Color.White.copy(alpha = 0.14f),
                    colors.border,
                )
            },
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ZifraShapes.card,
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, heroBorderBrush),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Precision chronometer 6-segment orbital dial (circular face with specular depth parallax).
                // Tilt and drag values are read solely inside Canvas draw / graphicsLayer phases.
                val parallaxPx = 3f * density
                val hasAnyClass = remember(snapshot.slots) { snapshot.slots.any { it.hasClass } }

                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        if (latestAnimationsEnabled) {
                                            launch { dragRotX.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)) }
                                            launch { dragRotY.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)) }
                                        } else {
                                            dragRotX.snapTo(0f)
                                            dragRotY.snapTo(0f)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        if (latestAnimationsEnabled) {
                                            launch { dragRotX.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)) }
                                            launch { dragRotY.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)) }
                                        } else {
                                            dragRotX.snapTo(0f)
                                            dragRotY.snapTo(0f)
                                        }
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val nextY = (18f * tanh((dragRotY.value + dragAmount.x * 0.22f) / 18f)).coerceIn(-18f, 18f)
                                    val nextX = (18f * tanh((dragRotX.value - dragAmount.y * 0.22f) / 18f)).coerceIn(-18f, 18f)
                                    scope.launch {
                                        dragRotX.snapTo(nextX)
                                        dragRotY.snapTo(nextY)
                                    }
                                },
                            )
                        }
                        .semantics { contentDescription = "3D-хронограф звонков. Потяните, чтобы повернуть." },
                    contentAlignment = Alignment.Center,
                ) {
                    val bezelBg = if (colors.isLight) Color(0xFFECEEF2) else Color(0xFF0D0E11)
                    val rimTop = if (colors.isLight) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.20f)
                    val rimBottom = Color.Black.copy(alpha = if (colors.isLight) 0.16f else 0.58f)
                    val sheenTint = if (colors.isLight) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f)
                    val idleSegColor = if (colors.isLight) Color(0xFFD5D9E2) else Color(0xFF23262E)
                    val classSegColor = if (colors.isLight) Color(0xFFA7AEBC) else Color(0xFF4C5260)
                    val pastSegColor = colors.textSecondary.copy(alpha = 0.26f)
                    val tickColor = colors.textSecondary.copy(alpha = 0.36f)
                    val accent = colors.scheduleAccent
                    val totalSpan = (officialEnd - officialStart).coerceAtLeast(1)
                    val startSweepAngle = 120f
                    val totalSweepAngle = 300f

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val outerR = size.minDimension / 2f
                        val lightBiasX = if (animationsEnabled) ((dragRotY.value / 18f) + tiltState.value.y * 2.2f).coerceIn(-1f, 1f) else 0f
                        val lightBiasY = if (animationsEnabled) ((-dragRotX.value / 18f) + tiltState.value.x * 2.2f).coerceIn(-1f, 1f) else 0f
                        drawCircle(
                            color = bezelBg,
                            radius = outerR - 1.dp.toPx(),
                            center = center,
                        )
                        // Moving internal radial specular spotlight for physical watch-face depth
                        val spotCenter = Offset(
                            center.x + (lightBiasX - 0.28f) * outerR * 0.65f,
                            center.y + (lightBiasY - 0.32f) * outerR * 0.65f,
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(sheenTint, Color.Transparent),
                                center = spotCenter,
                                radius = outerR * 1.15f,
                            ),
                            radius = outerR - 1.dp.toPx(),
                            center = center,
                        )
                        drawCircle(
                            brush = Brush.linearGradient(
                                colors = listOf(rimTop, rimBottom),
                                start = Offset(
                                    size.width * (0.25f - lightBiasX * 0.25f),
                                    size.height * (0.25f - lightBiasY * 0.25f),
                                ),
                                end = Offset(
                                    size.width * (0.75f + lightBiasX * 0.25f),
                                    size.height * (0.75f + lightBiasY * 0.25f),
                                ),
                            ),
                            radius = outerR - 1.dp.toPx(),
                            center = center,
                            style = Stroke(width = 1.4.dp.toPx()),
                        )

                        // 60 precision chronometer tick marks around outer bezel
                        val tickOuter = outerR - 3.5.dp.toPx()
                        for (i in 0 until 60) {
                            val isMajor = i % 5 == 0
                            val tickInner = tickOuter - if (isMajor) 3.dp.toPx() else 1.7.dp.toPx()
                            val angle = (i * 6.0 - 90.0) * PI / 180.0
                            val ca = cos(angle).toFloat()
                            val sa = sin(angle).toFloat()
                            drawLine(
                                color = if (isMajor) tickColor.copy(alpha = 0.72f) else tickColor.copy(alpha = 0.35f),
                                start = Offset(center.x + ca * tickInner, center.y + sa * tickInner),
                                end = Offset(center.x + ca * tickOuter, center.y + sa * tickOuter),
                                strokeWidth = if (isMajor) 1.2.dp.toPx() else 0.7.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }

                        val segR = outerR - 13.dp.toPx()
                        val segStroke = 6.dp.toPx()
                        val segSize = Size(segR * 2f, segR * 2f)
                        val segTopLeft = Offset(center.x - segR, center.y - segR)
                        val capInsetDeg = 3.2f

                        snapshot.slots.forEach { slot ->
                            val segStartFrac = (slot.startMinutes - officialStart).toFloat() / totalSpan
                            val segEndFrac = (slot.endMinutes - officialStart).toFloat() / totalSpan
                            val rawStart = startSweepAngle + segStartFrac * totalSweepAngle
                            val rawSweep = (segEndFrac - segStartFrac) * totalSweepAngle
                            val a0 = rawStart + capInsetDeg
                            val sweep = (rawSweep - capInsetDeg * 2f).coerceAtLeast(4f)
                            val emphasized = slot.hasClass || !hasAnyClass
                            val baseColor = when {
                                slot.isPast && emphasized -> pastSegColor
                                slot.isPast -> pastSegColor.copy(alpha = 0.14f)
                                emphasized -> classSegColor
                                else -> idleSegColor
                            }
                            drawArc(
                                color = baseColor,
                                startAngle = a0,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = segTopLeft,
                                size = segSize,
                                style = Stroke(width = segStroke, cap = StrokeCap.Round),
                            )
                            if (slot.isActive) {
                                val filledSweep = (sweep * slot.progress.coerceIn(0.06f, 1f)).coerceAtLeast(3f)
                                drawArc(
                                    color = accent,
                                    startAngle = a0,
                                    sweepAngle = filledSweep,
                                    useCenter = false,
                                    topLeft = segTopLeft,
                                    size = segSize,
                                    style = Stroke(width = segStroke, cap = StrokeCap.Round),
                                )
                                val tipRad = (a0 + filledSweep) * PI / 180.0
                                val tipPos = Offset(
                                    center.x + cos(tipRad).toFloat() * segR,
                                    center.y + sin(tipRad).toFloat() * segR,
                                )
                                drawCircle(color = accent.copy(alpha = 0.35f), radius = 6.dp.toPx(), center = tipPos)
                                drawCircle(color = accent, radius = 3.dp.toPx(), center = tipPos)
                            }
                        }

                        // Subtle inner recessed hairline ring for depth
                        drawCircle(
                            color = colors.border.copy(alpha = 0.6f),
                            radius = segR - 9.dp.toPx(),
                            center = center,
                            style = Stroke(width = 0.8.dp.toPx()),
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.graphicsLayer {
                            val lightBiasX = if (animationsEnabled) ((dragRotY.value / 18f) + tiltState.value.y * 2.2f).coerceIn(-1f, 1f) else 0f
                            val lightBiasY = if (animationsEnabled) ((-dragRotX.value / 18f) + tiltState.value.x * 2.2f).coerceIn(-1f, 1f) else 0f
                            translationX = lightBiasX * parallaxPx
                            translationY = lightBiasY * parallaxPx
                        },
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = clockHHMM,
                                style = ZifraTypography.tabular(MaterialTheme.typography.titleLarge).copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                            )
                            Text(
                                text = clockSS,
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(bottom = 2.dp),
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = "UTC+7",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .clip(ZifraShapes.full)
                            .background(if (isLive) colors.scheduleAccent.copy(alpha = 0.16f) else colors.surfaceSelected)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (isLive) {
                            LiveBreathingDot(color = colors.scheduleAccent, size = 5.5.dp)
                        }
                        Text(
                            text = phaseTitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (isLive) colors.scheduleAccent else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = countdownLabel,
                        style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium).copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colors.textPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (snapshot.nextBellMinutes != null) {
                            Surface(
                                shape = ZifraShapes.tiny,
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                            ) {
                                Text(
                                    text = "Звонок ${formatClock(snapshot.nextBellMinutes)}",
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (snapshot.totalPairs > 0) {
                            Surface(
                                shape = ZifraShapes.tiny,
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                            ) {
                                Text(
                                    text = "${snapshot.completedPairs}/${snapshot.totalPairs} ${pairWord(snapshot.totalPairs)}",
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (isToday && snapshot.phase == ChronographPhase.IN_LESSON && snapshot.progress > 0f) {
                        val pct = (snapshot.progress * 100).toInt().coerceIn(0, 100)
                        Text(
                            text = "Прогресс пары · $pct%",
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 10.sp),
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            DayTimelineRail(
                slots = snapshot.slots,
                nowSeconds = nowSeconds,
                dayStartMinutes = officialStart,
                dayEndMinutes = officialEnd,
                showEndpoints = true,
            )
        }
    }
}
