package ru.zifra42.app.feature.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ru.zifra42.app.core.designsystem.LocalZifraBackground
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.LiveBreathingDot
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.zifraPressScale
import ru.zifra42.app.core.designsystem.LocalZifraPerformanceProfile
import ru.zifra42.app.core.designsystem.PerformanceTier
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraMotion
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.model.CardDensity
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.LessonState
import ru.zifra42.app.core.model.LessonTimeline
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.formatClock
import ru.zifra42.app.core.model.formatDayMonthWeekday

@Composable
internal fun ScheduleDayPanel(
    heroSlot: LessonSlot?,
    heroTimeline: LessonTimeline?,
    listSlots: List<LessonSlot>,
    pastSlots: List<LessonSlot>,
    pastExpanded: Boolean,
    onTogglePast: () -> Unit,
    notesByKey: Map<String, String>,
    onLessonClick: (Lesson) -> Unit,
    modifier: Modifier = Modifier,
    tomorrowFirst: Lesson? = null,
    isFinishedToday: Boolean = false,
    onTomorrowClick: (() -> Unit)? = null,
    liveProgress: Boolean = true,
    noteKeyProvider: ((Lesson) -> String)? = null,
) {
    val colors = LocalZifraColors.current
    val wallpaper = LocalZifraBackground.current
    val cardAlpha = ru.zifra42.app.core.designsystem.zifraWallpaperCardAlpha(colors, wallpaper.glassCards)
    val cardColor = if (wallpaper.active) colors.surface.copy(alpha = cardAlpha) else colors.surface
    val cardBorder = when {
        wallpaper.active -> BorderStroke(0.75.dp, colors.border.copy(alpha = 0.72f))
        colors.isLight -> BorderStroke(0.75.dp, colors.border)
        else -> BorderStroke(0.5.dp, colors.border)
    }
    val cardElevation = if (colors.isLight && !wallpaper.active) 2.dp else 0.dp
    val listInset = if (wallpaper.active) 14.dp else 4.dp

    Column(
        modifier = modifier.fillMaxWidth().padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (isFinishedToday) {
            val finishedInteraction = remember { MutableInteractionSource() }
            val clickableFinished = tomorrowFirst != null && onTomorrowClick != null
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (clickableFinished) {
                            Modifier
                                .zifraPressScale(finishedInteraction, pressedScale = 0.985f)
                                .clickable(
                                    interactionSource = finishedInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onTomorrowClick,
                                )
                        } else Modifier,
                    ),
                shape = RoundedCornerShape(20.dp),
                color = cardColor,
                border = cardBorder,
                shadowElevation = cardElevation,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            "На сегодня пары закончились",
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        if (tomorrowFirst != null) {
                            Text(
                                "Завтра в ${formatClock(tomorrowFirst.startMinutes)}",
                                color = colors.scheduleAccent,
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium).copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(
                                tomorrowFirst.discipline,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                            )
                            val place = formatRoomLabel(tomorrowFirst.room, tomorrowFirst.isOnline)
                            if (place.isNotBlank()) {
                                Text(place, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            }
                        }
                    }
                    if (clickableFinished) {
                        Icon(
                            imageVector = ZifraIcons.ChevronRight,
                            contentDescription = "Перейти к завтрашнему расписанию",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        if (heroSlot != null && heroTimeline != null) {
            val lesson = heroSlot.primary
            val current = heroTimeline.state == LessonState.CURRENT
            val lastPast = pastSlots.lastOrNull()?.primary
            val gapSincePast = if (!current && lastPast != null && lastPast.endMinutes > 0 && lesson.startMinutes > lastPast.endMinutes) {
                lesson.startMinutes - lastPast.endMinutes
            } else 0
            val status = when {
                current -> "Ещё ${durationLabel(heroTimeline.minutesLeft)}"
                heroTimeline.minutesLeft in 1..360 && lastPast != null -> {
                    val isWin = isWindowGap(gapSincePast, lastPast.pairNumber, lesson.pairNumber)
                    if (isWin) "Окно · ${durationLabel(heroTimeline.minutesLeft)}"
                    else "Перемена · ${durationLabel(heroTimeline.minutesLeft)}"
                }
                heroTimeline.minutesLeft in 1..360 -> "Через ${durationLabel(heroTimeline.minutesLeft)}"
                else -> if (pastSlots.isEmpty()) "" else "Далее"
            }
            val compactTime = if (lesson.startMinutes > 0 && lesson.endMinutes > 0) {
                "${formatClock(lesson.startMinutes)}-${formatClock(lesson.endMinutes)}"
            } else lesson.timeLabel
            val heading = listOfNotNull(
                lesson.pairNumber.takeIf { it > 0 }?.let { "$it-я пара" },
                compactTime.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            val heroInteraction = remember { MutableInteractionSource() }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (heroSlot.isMergedSubgroups) {
                            Modifier
                        } else {
                            Modifier
                                .zifraPressScale(heroInteraction, pressedScale = 0.985f)
                                .semantics { contentDescription = "${lesson.discipline}, $compactTime" }
                                .clickable(
                                    interactionSource = heroInteraction,
                                    indication = null,
                                    role = Role.Button,
                                ) { onLessonClick(lesson) }
                        },
                    ),
                shape = RoundedCornerShape(20.dp),
                color = cardColor,
                border = cardBorder,
                shadowElevation = cardElevation,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            heading,
                            Modifier.padding(end = 8.dp),
                            color = colors.textSecondary,
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge),
                        )
                        if (status.isNotEmpty()) {
                            Text(
                                status,
                                color = colors.scheduleAccent,
                                fontWeight = FontWeight.SemiBold,
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge),
                            )
                        }
                    }
                    Text(
                        lesson.discipline,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                    DayLessonPlaces(heroSlot, notesByKey, noteKeyProvider, onLessonClick)
                    if (current) {
                        LessonProgressBar(lesson, liveProgress, heroTimeline.progress, Modifier.padding(top = 4.dp))
                    }
                }
            }
        }

        if (listSlots.isNotEmpty() || pastSlots.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = if (wallpaper.active) cardColor else Color.Transparent,
                border = if (wallpaper.active) cardBorder else null,
            ) {
                Column(Modifier.fillMaxWidth()) {
                    listSlots.forEachIndexed { index, slot ->
                        val previous = (listSlots.getOrNull(index - 1) ?: heroSlot)?.primary
                        if (previous != null) {
                            val gap = slot.primary.startMinutes - previous.endMinutes
                            if (gap > 0 && previous.endMinutes > 0 && !previous.isCancelled && !slot.primary.isCancelled) {
                                ZifraBreakRow(
                                    gapMinutes = gap, nextPair = slot.primary.pairNumber, prevPair = previous.pairNumber,
                                    nowMinutes = -1, breakEndMinutes = slot.primary.startMinutes,
                                    modifier = Modifier.padding(horizontal = listInset, vertical = 6.dp),
                                    showRange = false,
                                )
                            } else if (index > 0) {
                                HorizontalDivider(Modifier.padding(horizontal = listInset), color = colors.divider)
                            }
                        }
                        DayLessonRow(slot, false, notesByKey, noteKeyProvider, onLessonClick)
                    }

                    if (pastSlots.isNotEmpty()) {
                        val pastCount = pastSlots.map { it.primary.pairNumber }.distinct().size
                        if (listSlots.isNotEmpty()) {
                            HorizontalDivider(
                                color = colors.divider,
                                thickness = 0.8.dp,
                                modifier = Modifier.padding(horizontal = listInset, vertical = 4.dp),
                            )
                        }
                        AnimatedVisibility(visible = pastExpanded) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                pastSlots.forEachIndexed { idx, slot ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = colors.divider.copy(alpha = 0.6f),
                                            thickness = 0.6.dp,
                                            modifier = Modifier.padding(horizontal = listInset),
                                        )
                                    }
                                    DayLessonRow(
                                        slot = slot,
                                        muted = true,
                                        notesByKey = notesByKey,
                                        noteKeyProvider = noteKeyProvider,
                                        onLessonClick = onLessonClick,
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button, onClick = onTogglePast)
                                .heightIn(min = 48.dp)
                                .padding(horizontal = listInset),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (pastExpanded) "Скрыть прошедшие" else "Прошедшие пары · $pastCount",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.textSecondary,
                            )
                            val chevronRot by animateFloatAsState(
                                targetValue = if (pastExpanded) 180f else 0f,
                                animationSpec = if (LocalZifraAnimationsEnabled.current) ZifraMotion.settle() else androidx.compose.animation.core.snap(),
                                label = "panelPastChevron",
                            )
                            Icon(
                                imageVector = ZifraIcons.Expand,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.graphicsLayer { rotationZ = chevronRot },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayLessonRow(
    slot: LessonSlot,
    muted: Boolean,
    notesByKey: Map<String, String>,
    noteKeyProvider: ((Lesson) -> String)?,
    onLessonClick: (Lesson) -> Unit,
) {
    val colors = LocalZifraColors.current
    val lesson = slot.primary
    val tone = if (muted || lesson.isCancelled) colors.textSecondary else colors.textPrimary
    val inset = if (LocalZifraBackground.current.active) 14.dp else 4.dp
    val compactTime = if (lesson.startMinutes > 0 && lesson.endMinutes > 0) {
        "${formatClock(lesson.startMinutes)}-${formatClock(lesson.endMinutes)}"
    } else lesson.timeLabel
    val rowInteraction = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth()
            .then(
                if (slot.isMergedSubgroups) {
                    Modifier
                } else {
                    Modifier
                        .zifraPressScale(rowInteraction, pressedScale = 0.988f)
                        .semantics { contentDescription = "${lesson.discipline}, $compactTime" }
                        .clickable(
                            interactionSource = rowInteraction,
                            indication = null,
                            role = Role.Button,
                        ) { onLessonClick(lesson) }
                },
            )
            .padding(horizontal = inset, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.width(58.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.7f))) {
            Text(
                if (lesson.startMinutes > 0) formatClock(lesson.startMinutes) else "-",
                style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium),
                color = tone, fontWeight = FontWeight.SemiBold,
            )
            if (lesson.endMinutes > 0) {
                Text(formatClock(lesson.endMinutes), style = ZifraTypography.tabular(MaterialTheme.typography.bodySmall),
                    color = colors.textSecondary)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (lesson.isCancelled) {
                Text("Отмена", style = MaterialTheme.typography.labelMedium, color = colors.error)
            }
            Text(
                lesson.discipline, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold, color = tone,
                textDecoration = if (lesson.isCancelled) TextDecoration.LineThrough else null,
            )
            DayLessonPlaces(slot, notesByKey, noteKeyProvider, onLessonClick, compact = true)
        }
    }
}

@Composable
private fun DayLessonPlaces(
    slot: LessonSlot,
    notesByKey: Map<String, String>,
    noteKeyProvider: ((Lesson) -> String)?,
    onLessonClick: (Lesson) -> Unit,
    compact: Boolean = false,
) {
    val colors = LocalZifraColors.current
    slot.lessons.forEachIndexed { index, lesson ->
        if (index > 0) HorizontalDivider(color = colors.divider)
        val room = formatRoomLabel(lesson.room, lesson.isOnline)
        val detail = listOfNotNull(
            lesson.subgroup.takeIf { it > 0 }?.let { "$it-я подгруппа" },
            lesson.teacher.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        val note = noteKeyProvider?.invoke(lesson)?.let { notesByKey[it] }
        val touch = if (slot.isMergedSubgroups) {
            Modifier.clickable(role = Role.Button) { onLessonClick(lesson) }.heightIn(min = 48.dp)
        } else Modifier
        Row(Modifier.fillMaxWidth().then(touch), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (lesson.isSubstitution && !lesson.isCancelled) {
                    Text("Замена", style = MaterialTheme.typography.labelMedium, color = colors.warning)
                }
                if (compact && !slot.isMergedSubgroups) {
                    val meta = listOf(room, detail).filter { it.isNotBlank() }.joinToString(" · ")
                    if (meta.isNotBlank()) Text(meta, color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
                } else {
                    if (room.isNotBlank()) Text(room, style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium),
                        color = if (lesson.isCancelled) colors.textSecondary else colors.textPrimary)
                    if (detail.isNotBlank()) Text(detail, color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
                }
                if (!note.isNullOrBlank()) {
                    Text(note, color = colors.textSecondary, style = MaterialTheme.typography.bodySmall,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (slot.isMergedSubgroups) {
                Icon(ZifraIcons.ChevronRight, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Прогресс текущей пары читает часы в собственном leaf-эффекте. Раз в секунду
 * обновляется только этот индикатор, а не весь экран расписания.
 */
@Composable
private fun LessonProgressBar(
    lesson: Lesson,
    live: Boolean,
    staticProgress: Float,
    modifier: Modifier = Modifier,
    heightDp: Float = 4f,
) {
    val colors = LocalZifraColors.current
    val perfProfile = LocalZifraPerformanceProfile.current
    val tickMs = if (perfProfile.tier == PerformanceTier.LOW_POWER) 30_000L else 15_000L
    val effectiveLive = live && !LocalInspectionMode.current
    val liveFraction = remember(lesson.key, lesson.startMinutes, lesson.endMinutes) {
        mutableFloatStateOf(currentProgress(lesson.startMinutes, lesson.endMinutes))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    if (effectiveLive) {
        LaunchedEffect(lesson.key, lesson.startMinutes, lesson.endMinutes, tickMs, lifecycleOwner) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    liveFraction.floatValue = currentProgress(lesson.startMinutes, lesson.endMinutes)
                    delay(tickMs)
                }
            }
        }
    }
    val targetFraction = if (effectiveLive) liveFraction.floatValue else staticProgress
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction.coerceIn(0.02f, 1f),
        animationSpec = tween(durationMillis = if (animationsEnabled && effectiveLive) 320 else 0, easing = ru.zifra42.app.core.designsystem.ZifraMotion.standardEase),
        label = "lessonProgressSmooth",
    )
    val trackColor = colors.surfaceSelected
    val accentEnd = colors.scheduleAccent
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .drawWithCache {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                onDrawBehind {
                    drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
                    val w = size.width * animatedProgress
                    drawRoundRect(color = accentEnd, size = Size(w, size.height), cornerRadius = radius)
                }
            },
    )
}

private fun currentProgress(start: Int, end: Int): Float {
    val now = CollegeTime.now()
    val minutes = now.hour * 60 + now.minute + now.second / 60f
    return ((minutes - start) / (end - start).coerceAtLeast(1)).coerceIn(0f, 1f)
}

internal fun isWindowGap(gapMinutes: Int, prevPair: Int, nextPair: Int): Boolean =
    gapMinutes >= 60 || (prevPair > 0 && nextPair - prevPair > 1)

/** Аккуратная капсула перемены или «окна» между парами. */
@Composable
fun ZifraBreakRow(
    gapMinutes: Int,
    nextPair: Int,
    nowMinutes: Int,
    breakEndMinutes: Int,
    modifier: Modifier = Modifier,
    prevPair: Int = 0,
    showRange: Boolean = true,
) {
    val colors = LocalZifraColors.current
    val isWindow = isWindowGap(gapMinutes, prevPair, nextPair)
    val isBig = gapMinutes >= 30 && !isWindow
    val active = nowMinutes in 0 until breakEndMinutes && breakEndMinutes - nowMinutes > 0 &&
        nowMinutes >= breakEndMinutes - gapMinutes
    val breakStart = (breakEndMinutes - gapMinutes).coerceAtLeast(0)
    val label = if (active) {
        val remaining = (breakEndMinutes - nowMinutes).coerceAtLeast(0)
        if (isWindow) "Окно до $nextPair пары · ${durationLabel(remaining)}"
        else "До $nextPair пары · ${durationLabel(remaining)}"
    } else {
        val title = when {
            isWindow -> "Окно"
            isBig -> "Большая перемена"
            else -> "Перемена"
        }
        "$title · ${durationLabel(gapMinutes)}"
    }
    val timeRange = if (showRange && (isWindow || isBig) && breakEndMinutes > breakStart) {
        "${formatClock(breakStart)}-${formatClock(breakEndMinutes)}"
    } else {
        ""
    }
    val highlight = active || isBig
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = colors.divider.copy(alpha = 0.6f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (active) {
                LiveBreathingDot(color = colors.scheduleAccent, size = 5.5.dp)
            } else if (isWindow) {
                Icon(
                    imageVector = ZifraIcons.Clock,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(13.dp),
                )
            } else if (isBig) {
                Icon(
                    imageVector = ZifraIcons.Coffee,
                    contentDescription = null,
                    tint = colors.scheduleAccent,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = if (timeRange.isNotEmpty()) "$label · $timeRange" else label,
                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                color = if (highlight) colors.scheduleAccent else colors.textSecondary,
                fontWeight = if (highlight || isWindow) FontWeight.Medium else FontWeight.Normal,
                maxLines = 2,
            )
        }
        HorizontalDivider(modifier = Modifier.weight(1f), color = colors.divider.copy(alpha = 0.6f))
    }
}

/** Компактная безрамочная секция дня для недельного режима. */
@Composable
fun ZifraWeekDayCard(
    day: ScheduleDay,
    isToday: Boolean,
    onLessonClick: (Lesson) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    val weekTimeWidth = 48.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = ZifraSpacing.md),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isToday) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.scheduleAccent),
                )
            }
            Text(
                text = CollegeTime.formatDayMonthWeekday(day.date)
                    .replaceFirstChar(Char::titlecase),
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (isToday) colors.scheduleAccent else colors.textPrimary,
            )
            if (isToday) {
                Text(
                    "Сегодня",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.scheduleAccent,
                )
            } else if (day.dataAvailable) {
                val active = activePairCount(day.lessons)
                Text(
                    text = if (active > 0) "$active ${pairWord(active)}" else "Пар нет",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
        }
        HorizontalDivider(color = if (isToday) colors.scheduleAccent.copy(alpha = 0.28f) else colors.divider, thickness = 0.5.dp)
        if (!day.dataAvailable) {
            Text(
                text = if (day.eiosRequired) "Нужен вход в ЭИОС" else "Нет данных на этот день",
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        } else if (day.lessons.isEmpty()) {
            Text(
                text = "Свободный день",
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        } else {
            val slots = groupSubgroupLessons(day.lessons)
            slots.forEachIndexed { index, slot ->
                if (index > 0) {
                    HorizontalDivider(color = colors.divider.copy(alpha = 0.7f), thickness = 0.5.dp)
                }
                val primary = slot.primary
                val single = slot.lessons.size == 1
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (single) Modifier.clickable(role = Role.Button) { onLessonClick(primary) } else Modifier)
                        .padding(horizontal = 2.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (primary.startMinutes > 0) formatClock(primary.startMinutes) else "-",
                        modifier = Modifier.width(weekTimeWidth),
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium),
                        color = if (primary.isCancelled) colors.textSecondary else colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = primary.discipline,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = if (primary.isCancelled) colors.textSecondary else colors.textPrimary,
                            textDecoration = if (primary.isCancelled) TextDecoration.LineThrough else null,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!single) {
                            slot.lessons.forEach { sub ->
                                val cleanRoom = sub.room.removePrefix("каб.").trim()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable(role = Role.Button) { onLessonClick(sub) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val subMeta = listOfNotNull(
                                        "${sub.subgroup} п/г",
                                        sub.teacher.takeIf(String::isNotBlank),
                                    ).joinToString(" · ")
                                    Text(
                                        text = subMeta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (cleanRoom.isNotBlank()) {
                                        Text(
                                            text = cleanRoom,
                                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontWeight = FontWeight.SemiBold),
                                            color = if (sub.isSubstitution) colors.warning else colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        } else if (primary.subgroup > 0) {
                            val subMeta = listOfNotNull(
                                "${primary.subgroup} п/г",
                                primary.teacher.takeIf(String::isNotBlank),
                            ).joinToString(" · ")
                            Text(
                                text = subMeta,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (single) {
                        val cleanRoom = primary.room.removePrefix("каб.").trim()
                        val rightMeta = when {
                            primary.isCancelled -> "Отмена"
                            primary.isOnline -> "Онлайн"
                            else -> cleanRoom
                        }
                        if (rightMeta.isNotBlank()) {
                            Text(
                                text = rightMeta,
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium).copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = when {
                                    primary.isCancelled -> colors.error
                                    primary.isSubstitution -> colors.warning
                                    else -> colors.textSecondary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Число учебных пар без двойного счёта подгрупп и отменённых занятий. */
internal fun activePairCount(lessons: List<Lesson>): Int =
    lessons
        .filter { !it.isCancelled && it.startMinutes > 0 }
        .map { it.pairNumber }
        .distinct()
        .size

fun durationLabel(minutes: Int): String {
    if (minutes <= 0) return "меньше минуты"
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> "$minutes\u00A0мин"
        rest == 0 -> "$hours\u00A0ч"
        else -> "$hours\u00A0ч $rest\u00A0мин"
    }
}

fun pairWord(count: Int): String {
    val mod10 = count % 10
    val mod100 = count % 100
    return if (mod10 == 1 && mod100 != 11) "пара" else if (mod10 in 2..4 && mod100 !in 12..14) "пары" else "пар"
}
