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
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.LiveBreathingDot
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.zifraPressScale
import ru.zifra42.app.core.designsystem.LocalZifraPerformanceProfile
import ru.zifra42.app.core.designsystem.PerformanceTier
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraIcons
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

/**
 * Карточка одной пары: время слева, основная информация справа.
 * Состояние (завершена, идёт, следующая) меняет только поверхность, метку и
 * нижнюю строку прогресса; геометрия карточки остаётся стабильной.
 */
@Composable
fun ZifraLessonCard(
    lesson: Lesson,
    timeline: LessonTimeline,
    density: CardDensity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    liveProgress: Boolean = true,
    embedded: Boolean = false,
    note: String? = null,
) {
    val colors = LocalZifraColors.current
    val isCurrent = timeline.state == LessonState.CURRENT
    val isNext = timeline.state == LessonState.NEXT
    val isPast = timeline.state == LessonState.PAST
    val isCancelled = timeline.state == LessonState.CANCELLED
    val container = when {
        isCurrent -> lerp(colors.surfaceElevated, colors.scheduleAccent, if (colors.isLight) 0.09f else 0.11f)
        embedded -> Color.Transparent
        isNext -> colors.surfaceElevated
        else -> colors.surface
    }
    val borderBrush = remember(isCurrent, isCancelled, lesson.isSubstitution, embedded, colors.scheduleAccent, colors.error, colors.warning, colors.border, colors.isLight) {
        when {
            isCurrent -> Brush.verticalGradient(
                colors = listOf(
                    colors.scheduleAccent.copy(alpha = 0.38f),
                    colors.scheduleAccent.copy(alpha = 0.12f),
                ),
            )
            isCancelled && !embedded -> Brush.verticalGradient(
                colors = listOf(colors.error.copy(alpha = 0.36f), colors.error.copy(alpha = 0.18f)),
            )
            lesson.isSubstitution && !embedded -> Brush.verticalGradient(
                colors = listOf(colors.warning.copy(alpha = 0.34f), colors.border),
            )
            !embedded -> Brush.verticalGradient(
                colors = listOf(
                    if (colors.isLight) colors.border else Color.White.copy(alpha = 0.10f),
                    colors.border,
                ),
            )
            else -> null
        }
    }
    val border = colors.border
    val verticalPadding = if (density == CardDensity.COMPACT) ZifraSpacing.sm else ZifraSpacing.md
    val horizontalPadding = if (embedded || density == CardDensity.COMPACT) ZifraSpacing.md else ZifraSpacing.lg
    val startLabel = if (lesson.startMinutes > 0) formatClock(lesson.startMinutes) else lesson.timeLabel
    val endLabel = if (lesson.endMinutes > 0) formatClock(lesson.endMinutes) else ""
    val interactionSource = remember { MutableInteractionSource() }
    val largeText = LocalDensity.current.fontScale >= 1.4f
    val timeWidth = 62.dp
    val railColor = when {
        isCurrent -> colors.scheduleAccent
        lesson.isSubstitution && !isCancelled -> colors.warning.copy(alpha = 0.78f)
        isNext -> colors.scheduleAccent.copy(alpha = 0.45f)
        else -> null
    }
    val railWidth = if (isCurrent) 3.dp else 2.5.dp

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .zifraPressScale(interactionSource, pressedScale = 0.982f)
            .semantics { contentDescription = "${lesson.discipline}, ${lesson.timeLabel}" },
        shape = if (embedded) ZifraShapes.small else ZifraShapes.card,
        color = container,
        contentColor = colors.textPrimary,
        border = when {
            borderBrush != null -> BorderStroke(1.dp, borderBrush)
            embedded -> null
            else -> BorderStroke(1.dp, border)
        },
        tonalElevation = 0.dp,
        shadowElevation = if (embedded) 0.dp else 1.dp,
    ) {
        Column(
            modifier = if (railColor != null) {
                Modifier.drawWithCache {
                    val barW = railWidth.toPx()
                    val barInset = 1.dp.toPx()
                    val vPad = (if (embedded) 14.dp else 16.dp).toPx()
                    val barR = CornerRadius(barW / 2f, barW / 2f)
                    onDrawBehind {
                        val barH = (size.height - vPad * 2f).coerceAtLeast(12f)
                        drawRoundRect(
                            color = railColor,
                            topLeft = Offset(barInset, vPad),
                            size = Size(barW, barH),
                            cornerRadius = barR,
                        )
                    }
                }
            } else {
                Modifier
            },
        ) {
            val dimmed = isPast || isCancelled
            if (largeText) {
                // При системном шрифте 1.6x+ колонка времени сверху: иначе
                // длинные кириллические слова ломаются посреди слова.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = verticalPadding)
                        .alpha(if (dimmed) 0.62f else 1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                    ) {
                        Text(
                            text = "${lesson.pairNumber} пара",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCurrent) colors.scheduleAccent else colors.textSecondary,
                        )
                        Text(
                            text = listOf(startLabel.ifBlank { "-" }, endLabel)
                                .filter(String::isNotBlank).joinToString(" - "),
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium).copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.textPrimary,
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        LessonBody(lesson, timeline.state, Modifier.weight(1f), note = note)
                        trailing?.let {
                            Spacer(Modifier.width(ZifraSpacing.xs))
                            it()
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = verticalPadding)
                        .alpha(if (dimmed) 0.62f else 1f),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.width(timeWidth),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        isCurrent -> colors.scheduleAccent
                                        isNext -> colors.scheduleAccent.copy(alpha = 0.14f)
                                        else -> colors.surfaceSelected
                                    },
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                "${lesson.pairNumber} пара",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isCurrent -> colors.onAccent
                                    isNext -> colors.scheduleAccent
                                    else -> colors.textSecondary
                                },
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = startLabel.ifBlank { "-" },
                            style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium),
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                        if (endLabel.isNotBlank()) {
                            Text(
                                text = endLabel,
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium),
                                color = colors.textSecondary,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .width(1.dp)
                            .height(54.dp)
                            .background(colors.divider),
                    )
                    LessonBody(lesson, timeline.state, Modifier.weight(1f), note = note)
                    trailing?.let {
                        Spacer(Modifier.width(ZifraSpacing.xs))
                        it()
                    }
                }
            }
            if (isCurrent) {
                Column(
                    modifier = Modifier.padding(
                        start = horizontalPadding + if (largeText) 0.dp else (timeWidth + 25.dp),
                        end = horizontalPadding,
                        bottom = if (density == CardDensity.COMPACT) 10.dp else 14.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "осталось ${durationLabel(timeline.minutesLeft)}",
                            modifier = Modifier.weight(1f),
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                            color = colors.textSecondary,
                            maxLines = 3,
                        )
                        Spacer(Modifier.width(ZifraSpacing.sm))
                        Text(
                            text = "${(timeline.progress * 100).toInt()}%",
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                            color = colors.scheduleAccent,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End,
                            maxLines = 3,
                        )
                    }
                    LessonProgressBar(
                        lesson = lesson,
                        live = liveProgress,
                        staticProgress = timeline.progress,
                    )
                }
            } else if (isNext) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = horizontalPadding + if (largeText) 0.dp else (timeWidth + 25.dp),
                            end = horizontalPadding,
                            bottom = if (density == CardDensity.COMPACT) 10.dp else 12.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Начнётся через ${durationLabel(timeline.minutesLeft)}",
                            modifier = Modifier.weight(1f),
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                            color = colors.scheduleAccent,
                            fontWeight = FontWeight.Medium,
                        )
                        if (startLabel.isNotBlank()) {
                            Text(
                                text = "в $startLabel",
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                color = colors.textSecondary,
                            )
                        }
                    }
                    if (timeline.minutesLeft in 1..45) {
                        val waitFraction = ((45f - timeline.minutesLeft) / 45f).coerceIn(0.06f, 0.98f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(ZifraShapes.full)
                                .background(colors.surfaceSelected),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(waitFraction)
                                    .fillMaxHeight()
                                    .clip(ZifraShapes.full)
                                    .background(colors.scheduleAccent.copy(alpha = 0.72f)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonBody(
    lesson: Lesson,
    state: LessonState,
    modifier: Modifier = Modifier,
    note: String? = null,
) {
    val colors = LocalZifraColors.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LessonBadges(lesson, state)
        Text(
            text = lesson.discipline,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            textDecoration = if (state == LessonState.CANCELLED) TextDecoration.LineThrough else null,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        if (lesson.teacher.isNotBlank()) {
            Text(
                text = lesson.teacher,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (lesson.room.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .clip(ZifraShapes.tiny)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border.copy(alpha = 0.7f), ZifraShapes.tiny)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (lesson.isOnline) ZifraIcons.Link else ZifraIcons.Location,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = lesson.room,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (lesson.subgroup > 0) LessonMetaChip("${lesson.subgroup}-я подгруппа")
            if (!note.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .clip(ZifraShapes.tiny)
                        .background(colors.scheduleAccent.copy(alpha = 0.14f))
                        .border(1.dp, colors.scheduleAccent.copy(alpha = 0.28f), ZifraShapes.tiny)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(ZifraIcons.Task, contentDescription = null, tint = colors.scheduleAccent, modifier = Modifier.size(12.dp))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.scheduleAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (lesson.isSubstitution) {
            val old = listOfNotNull(lesson.originalDiscipline, lesson.originalTeacher).joinToString(" · ")
            if (old.isNotBlank()) {
                Text(
                    text = "Было: $old",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.warning,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LessonBadges(lesson: Lesson, state: LessonState) {
    val colors = LocalZifraColors.current
    val badges = buildList {
        when (state) {
            LessonState.CURRENT -> add(Badge("Сейчас", colors.scheduleAccent))
            LessonState.NEXT -> add(Badge("Ближайшая", colors.scheduleAccent))
            LessonState.CANCELLED -> add(Badge("Отменена", colors.error))
            LessonState.PAST, LessonState.UPCOMING -> Unit
        }
        if (lesson.isSubstitution) add(Badge("Замена", colors.warning))
        if (lesson.isSelfStudy) add(Badge("Самостоятельно", colors.textSecondary))
    }
    if (badges.isEmpty()) return
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(ZifraSpacing.xs),
    ) {
        badges.forEach { BadgeView(it) }
    }
}

private data class Badge(val text: String, val color: Color)

@Composable
private fun BadgeView(badge: Badge) {
    val colors = LocalZifraColors.current
    val isLive = badge.text == "Сейчас"
    Row(
        modifier = Modifier
            .clip(ZifraShapes.tiny)
            .background(
                if (badge.color == colors.textPrimary || badge.color == colors.textSecondary) {
                    colors.surfaceSelected
                } else {
                    badge.color.copy(alpha = 0.16f)
                },
            )
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (isLive) {
            LiveBreathingDot(color = badge.color, size = 5.5.dp)
        }
        Text(
            text = badge.text,
            style = MaterialTheme.typography.labelSmall,
            color = badge.color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun LessonMetaChip(text: String) {
    val colors = LocalZifraColors.current
    Box(
        modifier = Modifier
            .clip(ZifraShapes.tiny)
            .background(colors.surfaceSelected)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1)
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
) {
    val colors = LocalZifraColors.current
    val perfProfile = LocalZifraPerformanceProfile.current
    val tickMs = if (perfProfile.tier == PerformanceTier.LOW_POWER) 30_000L else 15_000L
    val progress = remember(lesson.key) {
        mutableFloatStateOf(if (live) currentProgress(lesson.startMinutes, lesson.endMinutes) else staticProgress)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    if (live && !LocalInspectionMode.current) {
        LaunchedEffect(lesson.key, lesson.startMinutes, lesson.endMinutes, tickMs, lifecycleOwner) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    progress.floatValue = currentProgress(lesson.startMinutes, lesson.endMinutes)
                    delay(tickMs)
                }
            }
        }
    }
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.floatValue.coerceIn(0.02f, 1f),
        animationSpec = tween(durationMillis = if (animationsEnabled) 320 else 0, easing = ru.zifra42.app.core.designsystem.ZifraMotion.standardEase),
        label = "lessonProgressSmooth",
    )
    val trackColor = colors.surfaceSelected
    val accentStart = colors.scheduleAccent.copy(alpha = 0.72f)
    val accentEnd = colors.scheduleAccent
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .drawWithCache {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                val fillBrush = Brush.horizontalGradient(colors = listOf(accentStart, accentEnd))
                onDrawBehind {
                    drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
                    val w = size.width * animatedProgress
                    drawRoundRect(brush = fillBrush, size = Size(w, size.height), cornerRadius = radius)
                }
            },
    )
}

private fun currentProgress(start: Int, end: Int): Float {
    val now = CollegeTime.now()
    val minutes = now.hour * 60 + now.minute + now.second / 60f
    return ((minutes - start) / (end - start).coerceAtLeast(1)).coerceIn(0f, 1f)
}

/** Аккуратная капсула перемены с точкой и временем для длинных/активных перемен. */
@Composable
fun ZifraBreakRow(
    gapMinutes: Int,
    nextPair: Int,
    nowMinutes: Int,
    breakEndMinutes: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    val isBig = gapMinutes >= 30
    val active = nowMinutes in 0 until breakEndMinutes && breakEndMinutes - nowMinutes > 0 &&
        nowMinutes >= breakEndMinutes - gapMinutes
    val breakStart = (breakEndMinutes - gapMinutes).coerceAtLeast(0)
    val label = if (active) {
        val remaining = (breakEndMinutes - nowMinutes).coerceAtLeast(0)
        "До $nextPair пары · ${durationLabel(remaining)}"
    } else {
        val title = if (isBig) "Большая перемена" else "Перемена"
        "$title · ${durationLabel(gapMinutes)}"
    }
    val timeRange = if (isBig && breakEndMinutes > breakStart) {
        "${formatClock(breakStart)} - ${formatClock(breakEndMinutes)}"
    } else {
        ""
    }
    val highlight = active || isBig
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = colors.divider)
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (highlight) colors.scheduleAccent.copy(alpha = 0.11f) else colors.surfaceElevated)
                .border(
                    width = 1.dp,
                    color = if (highlight) colors.scheduleAccent.copy(alpha = 0.28f) else colors.border.copy(alpha = 0.75f),
                    shape = CircleShape,
                )
                .padding(horizontal = 11.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (active) {
                LiveBreathingDot(color = colors.scheduleAccent, size = 5.5.dp)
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
                fontWeight = if (highlight) FontWeight.Medium else FontWeight.Normal,
                maxLines = 2,
            )
        }
        HorizontalDivider(modifier = Modifier.weight(1f), color = colors.divider)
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
    val weekTimeWidth = 48.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.8f)
    ZifraCard(
        modifier = modifier,
        color = if (isToday) lerp(colors.surface, colors.accent, 0.04f) else colors.surface,
        borderColor = if (isToday) colors.accent.copy(alpha = 0.32f) else colors.border,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ZifraSpacing.lg, vertical = ZifraSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = CollegeTime.formatDayMonthWeekday(day.date)
                        .replaceFirstChar(Char::titlecase),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                if (isToday) {
                    Text("Сегодня", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                } else if (day.dataAvailable) {
                    // Для другого дня нельзя применять текущее время: в неделе
                    // утренние пары будущих дат ещё не прошли.
                    val active = activePairCount(day.lessons)
                    Text(
                        text = if (active > 0) "${active} ${pairWord(active)}" else "Пар нет",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
            }
            if (!day.dataAvailable) {
                Text(
                    text = if (day.eiosRequired) "Нужен вход в ЭИОС" else "Нет данных на этот день",
                    modifier = Modifier.padding(horizontal = ZifraSpacing.lg).padding(bottom = ZifraSpacing.lg),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            } else if (day.lessons.isEmpty()) {
                Text(
                    text = "Пар нет - свободный день",
                    modifier = Modifier.padding(horizontal = ZifraSpacing.lg).padding(bottom = ZifraSpacing.lg),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            } else {
                day.lessons.forEachIndexed { index, lesson ->
                    if (index > 0) HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onLessonClick(lesson) }
                            .padding(horizontal = ZifraSpacing.lg, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                    ) {
                        Text(
                            text = if (lesson.startMinutes > 0) formatClock(lesson.startMinutes) else "-",
                            modifier = Modifier.width(weekTimeWidth),
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium),
                            color = if (lesson.isCancelled) colors.textSecondary else colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = lesson.discipline,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                textDecoration = if (lesson.isCancelled) TextDecoration.LineThrough else null,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = listOf(
                                    lesson.room,
                                    if (lesson.isSubstitution) "Замена" else "",
                                    if (lesson.isCancelled) "Отменена" else "",
                                ).filter(String::isNotBlank).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    lesson.isCancelled -> colors.error
                                    lesson.isSubstitution -> colors.warning
                                    else -> colors.textSecondary
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(ZifraSpacing.sm))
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
