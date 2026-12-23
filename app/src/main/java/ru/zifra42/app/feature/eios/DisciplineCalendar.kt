package ru.zifra42.app.feature.eios

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.zifra42.app.core.data.EiosMarkEntry
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraColorTokens
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraMotion
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraToolbarButton
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.model.CollegeTime
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private val weekdayHeaders = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
private val monthNamesNominative = listOf(
    "январь", "февраль", "март", "апрель", "май", "июнь",
    "июль", "август", "сентябрь", "октябрь", "ноябрь", "декабрь",
)
private val monthNamesGenitive = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)

data class DisciplineCalendarDay(
    val date: LocalDate,
    val entries: List<EiosMarkEntry>,
    val absent: Boolean,
    val bestGrade: Double?,
    val gradeBadge: String,
    val hasTopic: Boolean,
)

data class DisciplineMonthModel(
    val yearMonth: YearMonth,
    val label: String,
    val cells: List<DisciplineCalendarDay?>,
    val gradedCount: Int,
    val absentDays: Int,
    val topicDays: Int,
    val average: Double?,
    val activeDaysDesc: List<DisciplineCalendarDay>,
)

fun buildDisciplineMonth(
    yearMonth: YearMonth,
    marks: List<EiosMarkEntry>,
): DisciplineMonthModel {
    val byDate = marks.mapNotNull { entry ->
        val date = entry.isoDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return@mapNotNull null
        if (date.year == yearMonth.year && date.monthValue == yearMonth.monthValue) date to entry else null
    }.groupBy({ it.first }, { it.second })

    val firstDay = yearMonth.atDay(1)
    val leadingBlanks = firstDay.dayOfWeek.value - 1
    val daysInMonth = yearMonth.lengthOfMonth()
    val cells = mutableListOf<DisciplineCalendarDay?>()
    repeat(leadingBlanks) { cells.add(null) }

    var gradedCount = 0
    var absentDays = 0
    var topicDays = 0
    val numericScores = mutableListOf<Double>()
    val activeDays = mutableListOf<DisciplineCalendarDay>()

    for (dayNum in 1..daysInMonth) {
        val date = yearMonth.atDay(dayNum)
        val entries = byDate[date].orEmpty()
        val absent = entries.any { it.absent }
        val scores = entries.mapNotNull { it.numericGrade }
        val gradeLabels = entries.mapNotNull { e ->
            when (e.grade) {
                "Зачёт" -> "З"
                "Незачёт" -> "НЗ"
                null -> null
                else -> e.grade
            }
        }
        val badge = when {
            gradeLabels.size > 2 -> "${gradeLabels.first()} +${gradeLabels.size - 1}"
            gradeLabels.isNotEmpty() -> gradeLabels.joinToString("·")
            else -> ""
        }
        val hasTopic = entries.any { !it.absent && it.grade == null && it.note.isNotBlank() }
        val cell = DisciplineCalendarDay(
            date = date,
            entries = entries,
            absent = absent,
            bestGrade = scores.maxOrNull(),
            gradeBadge = badge,
            hasTopic = hasTopic,
        )
        cells.add(cell)
        if (entries.isNotEmpty()) {
            activeDays.add(cell)
            gradedCount += gradeLabels.size
            numericScores.addAll(scores)
            if (absent) absentDays += 1
            if (hasTopic) topicDays += 1
        }
    }
    while (cells.size % 7 != 0) cells.add(null)

    val monthLabel = monthNamesNominative[yearMonth.monthValue - 1]
        .replaceFirstChar { it.titlecase(Locale.forLanguageTag("ru")) } + " ${yearMonth.year}"

    return DisciplineMonthModel(
        yearMonth = yearMonth,
        label = monthLabel,
        cells = cells,
        gradedCount = gradedCount,
        absentDays = absentDays,
        topicDays = topicDays,
        average = if (numericScores.isNotEmpty()) numericScores.average() else null,
        activeDaysDesc = activeDays.sortedByDescending { it.date },
    )
}

private fun latestMarksMonth(marks: List<EiosMarkEntry>, fallback: LocalDate): YearMonth {
    val latest = marks.mapNotNull { entry ->
        entry.isoDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }.maxOrNull() ?: fallback
    return YearMonth.from(latest)
}

private fun markToneColor(grade: Double?, label: String?, colors: ZifraColorTokens): Color = when {
    label == "Незачёт" -> colors.error
    label == "Зачёт" -> colors.success
    grade == null -> colors.textSecondary
    grade >= 4.5 -> colors.success
    grade >= 3.5 -> colors.scheduleAccent
    grade >= 2.5 -> colors.warning
    else -> colors.error
}

private fun formatRuDayDate(date: LocalDate): String =
    "${date.dayOfMonth} ${monthNamesGenitive[date.monthValue - 1]} ${date.year}"

private fun monthSummaryLine(model: DisciplineMonthModel): String {
    val parts = buildList {
        if (model.gradedCount > 0) add("${model.gradedCount} ${markWord(model.gradedCount)}")
        if (model.absentDays > 0) add("пропуски: ${model.absentDays} дн.")
        if (model.topicDays > 0) add("${model.topicDays} ${topicWord(model.topicDays)}")
    }
    return if (parts.isEmpty()) "Нет записей" else parts.joinToString(" · ")
}

private fun markWord(n: Int): String = when {
    n % 100 in 11..14 -> "оценок"
    n % 10 == 1 -> "оценка"
    n % 10 in 2..4 -> "оценки"
    else -> "оценок"
}

private fun topicWord(n: Int): String = when {
    n % 100 in 11..14 -> "тем"
    n % 10 == 1 -> "тема"
    n % 10 in 2..4 -> "темы"
    else -> "тем"
}

/**
 * Collapsible per-discipline grade and attendance calendar inside an expanded
 * subject card in EIOS Grades. Mirrors `DisciplineCalendar.svelte`.
 */
@Composable
fun DisciplineCalendarSection(
    marks: List<EiosMarkEntry>,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val today = remember { CollegeTime.now().toLocalDate() }
    val initialMonth = remember(marks) { latestMarksMonth(marks, today) }
    var open by rememberSaveable { mutableStateOf(false) }
    var currentMonthKey by rememberSaveable(initialMonth) { mutableStateOf(initialMonth.toString()) }
    var selectedIso by rememberSaveable { mutableStateOf<String?>(null) }

    val activeMonth = remember(currentMonthKey) {
        runCatching { YearMonth.parse(currentMonthKey) }.getOrDefault(initialMonth)
    }
    val model = remember(activeMonth, marks) { buildDisciplineMonth(activeMonth, marks) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = if (animationsEnabled) ZifraMotion.settle() else snap(),
        label = "discCalChevron",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(ZifraShapes.small)
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, ZifraShapes.small),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { open = !open }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
        ) {
            Icon(
                imageVector = ZifraIcons.Calendar,
                contentDescription = null,
                tint = colors.scheduleAccent,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "Календарь предмета",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "${model.label} · ${monthSummaryLine(model)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = ZifraIcons.Expand,
                contentDescription = if (open) "Свернуть календарь" else "Развернуть календарь",
                tint = colors.textSecondary,
                modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
            )
        }

        AnimatedVisibility(
            visible = open,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
            ) {
                HorizontalDivider(color = colors.divider)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = model.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        val avgText = model.average?.let {
                            " · ср. ${String.format(Locale.forLanguageTag("ru"), "%.2f", it)}"
                        }.orEmpty()
                        Text(
                            text = monthSummaryLine(model) + avgText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )
                    }
                    ZifraToolbarButton(
                        icon = ZifraIcons.ChevronLeft,
                        contentDescription = "Предыдущий месяц",
                        onClick = {
                            currentMonthKey = activeMonth.minusMonths(1).toString()
                            selectedIso = null
                        },
                    )
                    ZifraToolbarButton(
                        icon = ZifraIcons.ChevronRight,
                        contentDescription = "Следующий месяц",
                        onClick = {
                            currentMonthKey = activeMonth.plusMonths(1).toString()
                            selectedIso = null
                        },
                    )
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdayHeaders.forEach { dayName ->
                        Text(
                            text = dayName,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    model.cells.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            week.forEach { cell ->
                                if (cell == null) {
                                    Spacer(modifier = Modifier.weight(1f).height(46.dp))
                                } else {
                                    val iso = cell.date.toString()
                                    val isSelected = selectedIso == iso
                                    val isToday = cell.date == today
                                    val hasRecord = cell.entries.isNotEmpty()
                                    val failCredit = cell.entries.any { it.grade == "Незачёт" }
                                    val tone = when {
                                        cell.absent -> colors.error
                                        failCredit -> colors.error
                                        cell.bestGrade != null -> markToneColor(cell.bestGrade, null, colors)
                                        cell.gradeBadge == "З" -> colors.success
                                        else -> colors.textSecondary
                                    }
                                    val bg = when {
                                        isSelected -> tone.copy(alpha = 0.22f)
                                        cell.absent -> colors.error.copy(alpha = 0.12f)
                                        cell.gradeBadge.isNotEmpty() -> tone.copy(alpha = 0.12f)
                                        else -> colors.surface
                                    }
                                    val borderColor = when {
                                        isSelected -> tone
                                        isToday -> colors.scheduleAccent.copy(alpha = 0.7f)
                                        hasRecord -> tone.copy(alpha = 0.35f)
                                        else -> colors.divider
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bg)
                                            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                                            .clickable(enabled = hasRecord) {
                                                selectedIso = if (isSelected) null else iso
                                            }
                                            .padding(vertical = 4.dp, horizontal = 2.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(1.dp),
                                        ) {
                                            Text(
                                                text = cell.date.dayOfMonth.toString(),
                                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                                    fontWeight = if (isToday || hasRecord) FontWeight.SemiBold else FontWeight.Normal,
                                                ),
                                                color = if (hasRecord || isToday) colors.textPrimary else colors.textSecondary,
                                                maxLines = 1,
                                            )
                                            when {
                                                cell.absent -> Text(
                                                    text = "НБ",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.error,
                                                    maxLines = 1,
                                                )
                                                cell.gradeBadge.isNotEmpty() -> Text(
                                                    text = cell.gradeBadge,
                                                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                    color = tone,
                                                    maxLines = 1,
                                                )
                                                cell.hasTopic -> Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.scheduleAccent),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val selectedDay = model.activeDaysDesc.firstOrNull { it.date.toString() == selectedIso }
                if (selectedDay != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = ZifraShapes.small,
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = formatRuDayDate(selectedDay.date),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                            selectedDay.entries.forEach { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                                ) {
                                    Text(
                                        text = entry.note.ifBlank {
                                            when {
                                                entry.isFinal -> "Итоговая отметка"
                                                entry.grade != null -> "Оценка за занятие"
                                                entry.absent -> "Пропуск занятия"
                                                else -> "Запись"
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                    )
                                    if (entry.grade != null) {
                                        val c = markToneColor(entry.numericGrade, entry.grade, colors)
                                        Box(
                                            modifier = Modifier
                                                .clip(ZifraShapes.tiny)
                                                .background(c.copy(alpha = 0.14f))
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = entry.grade,
                                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = c,
                                            )
                                        }
                                    }
                                    if (entry.absent) {
                                        Box(
                                            modifier = Modifier
                                                .clip(ZifraShapes.tiny)
                                                .background(colors.error.copy(alpha = 0.14f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = "НБ",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.error,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (model.activeDaysDesc.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "События месяца",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )
                        model.activeDaysDesc.take(6).forEach { day ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(ZifraShapes.tiny)
                                    .background(colors.surface)
                                    .clickable { selectedIso = day.date.toString() }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                            ) {
                                Text(
                                    text = "${day.date.dayOfMonth} ${monthNamesGenitive[day.date.monthValue - 1]}",
                                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                    color = colors.textSecondary,
                                )
                                Text(
                                    text = day.entries.firstOrNull { it.note.isNotBlank() }?.note
                                        ?: if (day.absent) "Пропуск занятия" else "Оценка",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (day.absent) {
                                    Text("НБ", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.error)
                                }
                                if (day.gradeBadge.isNotEmpty()) {
                                    val c = markToneColor(day.bestGrade, day.gradeBadge, colors)
                                    Text(day.gradeBadge, style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontWeight = FontWeight.Bold), color = c)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
