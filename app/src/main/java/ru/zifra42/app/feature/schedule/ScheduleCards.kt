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
    val listInset = 16.dp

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
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            heading,
                            Modifier.padding(end = 8.dp),
                            color = colors.textSecondary,
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge),
                        )
                        if (status.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = colors.scheduleAccent.copy(alpha = if (current) 0.14f else 0.10f),
                                border = BorderStroke(0.6.dp, colors.scheduleAccent.copy(alpha = 0.28f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    if (current) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(colors.scheduleAccent),
                                        )
                                    }
                                    Text(
                                        status,
                                        color = colors.scheduleAccent,
                                        fontWeight = FontWeight.SemiBold,
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium),
                                    )
                                }
                            }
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
                        LessonProgressBar(lesson, liveProgress, heroTimeline.progress, Modifier.padding(top = 4.dp), heightDp = 5f)
                    }
                }
            }
        }

        if (listSlots.isNotEmpty() || pastSlots.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cardColor,
                border = cardBorder,
                shadowElevation = cardElevation,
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
                                thickness = 0.75.dp,
                                modifier = Modifier.padding(horizontal = listInset),
                            )
                        }
                        AnimatedVisibility(
                            visible = pastExpanded,
                            enter = androidx.compose.animation.expandVertically(tween(170, easing = ZifraMotion.standardEase)) +
                                androidx.compose.animation.fadeIn(tween(150)),
                            exit = androidx.compose.animation.shrinkVertically(tween(150, easing = ZifraMotion.standardEase)) +
                                androidx.compose.animation.fadeOut(tween(110)),
                        ) {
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
                                HorizontalDivider(
                                    color = colors.divider.copy(alpha = 0.6f),
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(horizontal = listInset),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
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
    val inset = 16.dp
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
        Column(Modifier.width(54.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.7f))) {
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
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (lesson.isCancelled && slot.isMergedSubgroups) {
                        Text("Отмена", style = MaterialTheme.typography.labelMedium, color = colors.error)
                    }
                    Text(
                        lesson.discipline, style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold, color = tone,
                        textDecoration = if (lesson.isCancelled) TextDecoration.LineThrough else null,
                    )
                }
                if (!slot.isMergedSubgroups) {
                    val badgeLabel = when {
                        lesson.isCancelled -> "Отмена"
                        lesson.isOnline -> "Онлайн"
                        else -> lesson.room.removePrefix("каб.").trim()
                    }
                    if (badgeLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (lesson.isCancelled) colors.error.copy(alpha = 0.14f) else colors.surfaceElevated,
                            border = BorderStroke(
                                0.5.dp,
                                if (lesson.isSubstitution && !lesson.isCancelled) colors.warning.copy(alpha = 0.45f)
                                else colors.border.copy(alpha = 0.6f),
                            ),
                        ) {
                            Text(
                                text = badgeLabel,
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium).copy(fontWeight = FontWeight.SemiBold),
                                color = when {
                                    lesson.isCancelled -> colors.error
                                    lesson.isSubstitution -> colors.warning
                                    else -> tone
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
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
                    if (detail.isNotBlank()) {
                        Text(detail, color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
                    } else if (room.isNotBlank() && lesson.room.removePrefix("каб.").trim().isBlank()) {
                        Text(room, color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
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

/** Компактная карточка дня для недельного режима. */
@Composable
fun ZifraWeekDayCard(
    day: ScheduleDay,
    isToday: Boolean,
    onLessonClick: (Lesson) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    val wallpaper = LocalZifraBackground.current
    val cardAlpha = ru.zifra42.app.core.designsystem.zifraWallpaperCardAlpha(colors, wallpaper.glassCards)
    val cardColor = if (wallpaper.active) colors.surface.copy(alpha = cardAlpha) else colors.surface
    val cardBorder = when {
        isToday -> BorderStroke(1.dp, colors.scheduleAccent.copy(alpha = 0.42f))
        wallpaper.active -> BorderStroke(0.75.dp, colors.border.copy(alpha = 0.72f))
        colors.isLight -> BorderStroke(0.75.dp, colors.border)
        else -> BorderStroke(0.5.dp, colors.border)
    }
    val cardElevation = if (colors.isLight && !wallpaper.active) 2.dp else 0.dp
    val weekTimeWidth = 48.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = cardColor,
        border = cardBorder,
        shadowElevation = cardElevation,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    Surface(
                        shape = CircleShape,
                        color = colors.scheduleAccent.copy(alpha = 0.14f),
                        border = BorderStroke(0.6.dp, colors.scheduleAccent.copy(alpha = 0.28f)),
                    ) {
                        Text(
                            "Сегодня",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.scheduleAccent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                } else if (day.dataAvailable) {
                    val active = activePairCount(day.lessons)
                    Text(
                        text = if (active > 0) "$active ${pairWord(active)}" else "Пар нет",
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                        color = colors.textSecondary,
                    )
                }
            }
            HorizontalDivider(
                color = if (isToday) colors.scheduleAccent.copy(alpha = 0.22f) else colors.divider,
                thickness = 0.5.dp,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (!day.dataAvailable) {
                Text(
                    text = if (day.eiosRequired) "Нужен вход в ЭИОС" else "Нет данных на этот день",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            } else if (day.lessons.isEmpty()) {
                Text(
                    text = "Свободный день",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            } else {
                val slots = groupSubgroupLessons(day.lessons)
                slots.forEachIndexed { index, slot ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = colors.divider.copy(alpha = 0.7f),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    val primary = slot.primary
                    val single = slot.lessons.size == 1
                    val rowInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (single) {
                                    Modifier
                                        .zifraPressScale(rowInteraction, pressedScale = 0.99f)
                                        .clickable(
                                            interactionSource = rowInteraction,
                                            indication = null,
                                            role = Role.Button,
                                        ) { onLessonClick(primary) }
                                } else {
                                    Modifier
                                },
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = if (primary.startMinutes > 0) formatClock(primary.startMinutes) else "-",
                            modifier = Modifier.width(weekTimeWidth).padding(top = 1.dp),
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium),
                            color = if (primary.isCancelled) colors.textSecondary else colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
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
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    slot.lessons.forEach { sub ->
                                        val cleanRoom = sub.room.removePrefix("каб.").trim()
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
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
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = colors.surfaceElevated,
                                                ) {
                                                    Text(
                                                        text = cleanRoom,
                                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                        ),
                                                        color = if (sub.isSubstitution) colors.warning else colors.textSecondary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (primary.subgroup > 0 || primary.teacher.isNotBlank()) {
                                val subMeta = listOfNotNull(
                                    primary.subgroup.takeIf { it > 0 }?.let { "$it п/г" },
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
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = if (primary.isCancelled) colors.error.copy(alpha = 0.14f) else colors.surfaceElevated,
                                ) {
                                    Text(
                                        text = rightMeta,
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = when {
                                            primary.isCancelled -> colors.error
                                            primary.isSubstitution -> colors.warning
                                            else -> colors.textSecondary
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    )
                                }
                            }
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
