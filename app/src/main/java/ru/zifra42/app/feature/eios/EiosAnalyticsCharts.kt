package ru.zifra42.app.feature.eios

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.zifra42.app.core.data.EiosGrade
import ru.zifra42.app.core.data.EiosRecentGrade
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraColorTokens
import ru.zifra42.app.core.designsystem.ZifraMotion
import ru.zifra42.app.core.designsystem.ZifraSegmentedControl
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTypography
import java.util.Locale

internal enum class AnalyticsChartTab(val label: String) {
    SUBJECTS("Предметы"),
    TREND("Динамика"),
}

/**
 * Computes how many consecutive `5` marks are needed to raise the arithmetic mean
 * of [marks] to at least [target].
 * Returns `null` when [marks] is empty, `0` when already at or above [target],
 * and caps the result at [maxCount] (returning `null` if more would be required).
 */
fun computeFivesToTarget(
    marks: List<Double>,
    target: Double = 4.5,
    maxCount: Int = 20,
): Int? {
    val valid = marks.filter { it in 1.0..5.0 }
    if (valid.isEmpty()) return null
    val sum = valid.sum()
    val count = valid.size
    if (sum / count >= target - 1e-9) return 0
    if (target >= 5.0) return null
    for (n in 1..maxCount) {
        if ((sum + 5.0 * n) / (count + n) >= target - 1e-9) return n
    }
    return null
}

internal fun numericMarksForGrade(grade: EiosGrade): List<Double> {
    val fromMarks = grade.marks.mapNotNull { it.numericGrade }.filter { it in 1.0..5.0 }
    if (fromMarks.isNotEmpty()) return fromMarks
    return grade.history.mapNotNull { it.replace(',', '.').toDoubleOrNull() }.filter { it in 1.0..5.0 }
}

internal fun formatFivesCountRu(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    val word = when {
        mod100 in 11..14 -> "пятёрок"
        mod10 == 1 -> "пятёрка"
        mod10 in 2..4 -> "пятёрки"
        else -> "пятёрок"
    }
    return "$count $word"
}

private fun gpaTone(avg: Double, colors: ZifraColorTokens): Color = when {
    avg >= 4.5 -> colors.success
    avg >= 3.5 -> colors.scheduleAccent
    avg >= 2.5 -> colors.warning
    else -> colors.error
}

@Composable
internal fun EiosAnalyticsCard(
    grades: List<EiosGrade>,
    recentGrades: List<EiosRecentGrade>,
    selectedSubject: String?,
    onSelectSubject: (String) -> Unit,
) {
    val ratedSubjects = remember(grades) {
        grades
            .filter { (it.numericAverage ?: 0.0) > 0.0 }
            .sortedByDescending { it.numericAverage ?: 0.0 }
    }
    val trendPoints = remember(recentGrades, grades) {
        val recent = recentGrades.mapNotNull { it.numericGrade }.filter { it in 1.0..5.0 }
        if (recent.size >= 3) {
            recent.take(15).reversed()
        } else {
            grades.flatMap { numericMarksForGrade(it) }.takeLast(15)
        }
    }
    val distribution = remember(grades) {
        val all = grades.flatMap { numericMarksForGrade(it) }.map { it.toInt().coerceIn(2, 5) }
        mapOf(
            5 to all.count { it == 5 },
            4 to all.count { it == 4 },
            3 to all.count { it == 3 },
            2 to all.count { it == 2 },
        )
    }
    if (ratedSubjects.isEmpty() && trendPoints.size < 2) return

    var chartTab by rememberSaveable {
        mutableStateOf(if (ratedSubjects.isNotEmpty()) AnalyticsChartTab.SUBJECTS else AnalyticsChartTab.TREND)
    }
    val colors = LocalZifraColors.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
    ) {
        ZifraSegmentedControl(
            options = AnalyticsChartTab.entries,
            selected = chartTab,
            label = { it.label },
            onSelect = { chartTab = it },
            modifier = Modifier.fillMaxWidth(),
        )
        when (chartTab) {
            AnalyticsChartTab.SUBJECTS -> SubjectGpaBarChartBody(
                subjects = ratedSubjects,
                selectedSubject = selectedSubject,
                onSelectSubject = onSelectSubject,
            )
            AnalyticsChartTab.TREND -> GradeTrendSparklineBody(
                points = trendPoints,
                distribution = distribution,
            )
        }
    }
}

@Composable
private fun SubjectGpaBarChartBody(
    subjects: List<EiosGrade>,
    selectedSubject: String?,
    onSelectSubject: (String) -> Unit,
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    var showAll by rememberSaveable { mutableStateOf(false) }

    if (subjects.isEmpty()) {
        Text(
            text = "Пока недостаточно оценок для графика по предметам.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
        return
    }

    val visible = if (showAll || subjects.size <= 6) subjects else subjects.take(6)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        visible.forEach { grade ->
            val avg = (grade.numericAverage ?: 0.0).coerceIn(0.0, 5.0)
            val fraction = (avg / 5.0).toFloat()
            val animatedFraction by animateFloatAsState(
                targetValue = fraction,
                animationSpec = if (animationsEnabled) tween(240, easing = ZifraMotion.standardEase) else snap(),
                label = "gpaBar_${grade.subject.hashCode()}",
            )
            val tone = gpaTone(avg, colors)
            val selected = selectedSubject == grade.subject

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ZifraShapes.small)
                    .background(if (selected) colors.surfaceSelected else Color.Transparent)
                    .clickable(role = Role.Button) { onSelectSubject(grade.subject) }
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = grade.subject,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = String.format(Locale.forLanguageTag("ru"), "%.2f", avg),
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium).copy(fontWeight = FontWeight.Bold),
                        color = tone,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val trackColor = colors.textSecondary.copy(alpha = 0.72f)
                    val barFill = if (selected) colors.accent else tone.copy(alpha = 0.88f)
                    val avgText = String.format(Locale.forLanguageTag("ru"), "%.2f", avg)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .semantics {
                                contentDescription = "Средний балл по предмету ${grade.subject}: $avgText из 5,0"
                            },
                    ) {
                        if (size.width <= 0f || size.height <= 0f) return@Canvas
                        val barH = 5.dp.toPx()
                        val barTop = (size.height - barH) / 2f
                        val r = androidx.compose.ui.geometry.CornerRadius(barH / 2f, barH / 2f)
                        drawRoundRect(
                            color = colors.surfaceElevated,
                            topLeft = Offset(0f, barTop),
                            size = Size(size.width, barH),
                            cornerRadius = r,
                        )
                        val barWidth = size.width * animatedFraction.coerceIn(0f, 1f)
                        if (barWidth > 0f) {
                            drawRoundRect(
                                color = barFill,
                                topLeft = Offset(0f, barTop),
                                size = Size(barWidth, barH),
                                cornerRadius = r,
                            )
                        }
                        val targetX = size.width * (4.5f / 5.0f)
                        drawLine(
                            color = trackColor,
                            start = Offset(targetX, 0f),
                            end = Offset(targetX, size.height),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 2.dp.toPx()), 0f),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Пунктир: цель 4,50",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            if (subjects.size > 6) {
                Text(
                    text = if (showAll) "Свернуть" else "Показать все (${subjects.size})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.scheduleAccent,
                    modifier = Modifier
                        .clip(ZifraShapes.tiny)
                        .clickable { showAll = !showAll }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun GradeTrendSparklineBody(
    points: List<Double>,
    distribution: Map<Int, Int>,
) {
    val colors = LocalZifraColors.current
    val totalMarks = distribution.values.sum()

    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
        if (points.size >= 2) {
            val gridColor = colors.divider
            val lineColor = colors.scheduleAccent
            val fillTop = colors.scheduleAccent.copy(alpha = 0.24f)
            val pointColors = remember(points, colors) { points.map { gpaTone(it, colors) } }
            val surfaceColor = colors.surface
            val trendSummary = remember(points) {
                val first = String.format(Locale.forLanguageTag("ru"), "%.1f", points.first())
                val last = String.format(Locale.forLanguageTag("ru"), "%.1f", points.last())
                "Динамика последних ${points.size} оценок: с $first до $last"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.height(116.dp).width(14.dp).padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    listOf("5", "4", "3", "2").forEach { lbl ->
                        Text(
                            text = lbl,
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                            color = colors.textSecondary,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(116.dp)
                        .semantics { contentDescription = trendSummary }
                        .drawWithCache {
                            if (size.width <= 0f || size.height <= 0f) {
                                return@drawWithCache onDrawBehind {}
                            }
                            val padV = 10.dp.toPx()
                            val padH = 6.dp.toPx()
                            val usableW = (size.width - padH * 2).coerceAtLeast(1f)
                            val usableH = (size.height - padV * 2).coerceAtLeast(1f)
                            val gridDash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            val fillBrush = Brush.verticalGradient(
                                colors = listOf(fillTop, Color.Transparent),
                            )
                            val coords = points.mapIndexed { idx, value ->
                                val x = padH + usableW * (idx.toFloat() / (points.size - 1).toFloat())
                                val clamped = value.coerceIn(2.0, 5.0).toFloat()
                                val y = padV + usableH * ((5f - clamped) / 3f)
                                Offset(x, y)
                            }
                            val linePath = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 1 until coords.size) {
                                    val prev = coords[i - 1]
                                    val curr = coords[i]
                                    val cx = (prev.x + curr.x) / 2f
                                    cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                                }
                            }
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(coords.last().x, padV + usableH)
                                lineTo(coords.first().x, padV + usableH)
                                close()
                            }
                            val strokeStyle = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            )
                            val gridStroke = 1.dp.toPx()
                            val outerRadius = 4.5.dp.toPx()
                            val innerRadius = 3.dp.toPx()
                            onDrawBehind {
                                for (g in 2..5) {
                                    val y = padV + usableH * ((5f - g) / 3f)
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(padH, y),
                                        end = Offset(size.width - padH, y),
                                        strokeWidth = gridStroke,
                                        pathEffect = gridDash,
                                    )
                                }
                                drawPath(path = fillPath, brush = fillBrush)
                                drawPath(path = linePath, color = lineColor, style = strokeStyle)
                                coords.forEachIndexed { idx, pt ->
                                    drawCircle(color = surfaceColor, radius = outerRadius, center = pt)
                                    drawCircle(color = pointColors[idx], radius = innerRadius, center = pt)
                                }
                            }
                        },
                )
            }
        } else {
            Text(
                text = "Для графика динамики нужно минимум две числовые оценки.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        if (totalMarks > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Все оценки семестра",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
                Text(
                    text = "Всего: $totalMarks",
                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                    color = colors.textSecondary,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.surfaceElevated),
            ) {
                listOf(
                    5 to colors.success,
                    4 to colors.scheduleAccent,
                    3 to colors.warning,
                    2 to colors.error,
                ).forEach { (grade, tone) ->
                    val count = distribution[grade] ?: 0
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(count.toFloat())
                                .height(4.dp)
                                .background(tone),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    5 to colors.success,
                    4 to colors.scheduleAccent,
                    3 to colors.warning,
                    2 to colors.error,
                ).forEach { (grade, tone) ->
                    val count = distribution[grade] ?: 0
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = ZifraShapes.tiny,
                        color = if (count > 0) tone.copy(alpha = 0.12f) else colors.surfaceElevated,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$grade: $count",
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                    fontWeight = if (count > 0) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (count > 0) tone else colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}
