package ru.zifra42.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.formatDayMonth
import java.time.LocalDate
import java.time.YearMonth

/**
 * Полноценный месячный календарь Zifra. Сетка начинается с понедельника,
 * сегодняшняя дата обведена, выбранная залита акцентом. Учитываются только
 * гражданские даты, без времени и часовых поясов.
 */
@Composable
fun ZifraCalendar(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = CollegeTime.now().toLocalDate(),
) {
    val colors = LocalZifraColors.current
    var month by remember(selectedDate) { mutableStateOf(YearMonth.from(selectedDate)) }
    val firstDay = month.atDay(1)
    val leading = firstDay.dayOfWeek.value - 1
    val daysInMonth = month.lengthOfMonth()
    val cells = ((leading + daysInMonth + 6) / 7) * 7
    val weekdayLabels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ZifraIconButton(
                icon = ZifraIcons.ChevronLeft,
                contentDescription = "Предыдущий месяц",
                onClick = { month = month.minusMonths(1) },
            )
            Text(
                text = monthNominativeTitle(month),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            ZifraIconButton(
                icon = ZifraIcons.ChevronRight,
                contentDescription = "Следующий месяц",
                onClick = { month = month.plusMonths(1) },
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayLabels.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(cells / 7) { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    repeat(7) { column ->
                        val index = row * 7 + column
                        val day = index - leading + 1
                        val date = if (day in 1..daysInMonth) month.atDay(day) else null
                        CalendarCell(
                            date = date,
                            selected = date == selectedDate,
                            today = date == today,
                            onClick = { if (date != null) onDateSelected(date) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
            )
            Text(
                text = "Выбрано: ${formatDayMonth(selectedDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun CalendarCell(
    date: LocalDate?,
    selected: Boolean,
    today: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    if (date == null) {
        Spacer(modifier = modifier.aspectRatio(1f))
        return
    }
    val shape = ZifraShapes.control
    val background = if (selected) colors.accent else Color.Transparent
    val textColor = if (selected) colors.onAccent else colors.textPrimary
    val border = if (today && !selected) BorderStroke(1.dp, colors.accent.copy(alpha = 0.7f)) else null
    Box(
        modifier = modifier
            .padding(1.5.dp)
            .aspectRatio(1f)
            .clip(shape)
            .background(background)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = buildString {
                    append(CollegeTime.formatDayMonth(date))
                    if (today) append(", сегодня")
                    if (selected) append(", выбрано")
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected || today) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor,
            textAlign = TextAlign.Center,
        )
    }
}

private val nominativeMonths = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь",
)

private fun monthNominativeTitle(month: YearMonth): String =
    "${nominativeMonths[(month.monthValue - 1).coerceIn(0, 11)]} ${month.year}"
