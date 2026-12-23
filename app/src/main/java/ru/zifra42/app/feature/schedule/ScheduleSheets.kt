package ru.zifra42.app.feature.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraBottomSheet
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraButtonStyle
import ru.zifra42.app.core.designsystem.ZifraCalendar
import ru.zifra42.app.core.designsystem.ZifraIconButton
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraListItem
import ru.zifra42.app.core.designsystem.ZifraSegmentedControl
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTextField
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.model.CollegeBells
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.formatClock
import java.time.LocalDate

@Composable
private fun SheetTitle(
    title: String,
    subtitle: String? = null,
    onClose: () -> Unit,
) {
    val colors = LocalZifraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        ZifraIconButton(
            icon = ZifraIcons.Close,
            contentDescription = "Закрыть",
            onClick = onClose,
            tint = colors.textSecondary,
        )
    }
}

@Composable
fun CalendarSheet(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    onExportIcs: (() -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    ZifraBottomSheet(onDismissRequest = onDismiss) {
        SheetTitle(title = "Календарь", subtitle = "День, неделя или любой месяц", onClose = onDismiss)
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(ZifraSpacing.lg))
            ZifraCalendar(selectedDate = selectedDate, onDateSelected = onDateSelected)
            Spacer(Modifier.height(ZifraSpacing.md))
            Text(
                text = "Нажмите на число, чтобы открыть расписание.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            if (onExportIcs != null) {
                Spacer(Modifier.height(ZifraSpacing.lg))
                ZifraButton(
                    text = "Экспортировать в календарь (.ics)",
                    onClick = onExportIcs,
                    modifier = Modifier.fillMaxWidth(),
                    style = ZifraButtonStyle.SECONDARY,
                    leadingIcon = ZifraIcons.Calendar,
                )
                Spacer(Modifier.height(ZifraSpacing.sm))
                Text(
                    text = "Файл .ics откроется в системном календаре или другом приложении.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
fun GroupPickerSheet(
    groups: List<String>,
    selectedGroup: String,
    selectedSubgroup: Int,
    onGroupSelected: (String) -> Unit,
    onSubgroupSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalZifraColors.current
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = groups.filter { it.contains(query.trim(), ignoreCase = true) }

    ZifraBottomSheet(onDismissRequest = onDismiss) {
        SheetTitle(
            title = "Группа и подгруппа",
            subtitle = if (selectedGroup.isBlank()) "Группа ещё не выбрана" else "Сейчас: $selectedGroup",
            onClose = onDismiss,
        )
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            if (groups.isNotEmpty() || selectedGroup.isNotBlank()) {
                item {
                    Spacer(Modifier.height(ZifraSpacing.md))
                    ZifraSegmentedControl(
                        options = (0..2).toList(),
                        selected = selectedSubgroup,
                        label = ::subgroupLabel,
                        onSelect = onSubgroupSelected,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(ZifraSpacing.lg))
                }
            }
            if (groups.isNotEmpty()) {
                item {
                    ZifraTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = "Поиск группы",
                        placeholder = "Например, ИС-251",
                        leadingIcon = ZifraIcons.Search,
                    )
                    Spacer(Modifier.height(ZifraSpacing.sm))
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Text(
                        text = if (groups.isEmpty()) {
                            "Список групп появится после входа в профиль."
                        } else {
                            "Группа не найдена. Проверьте номер."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = ZifraSpacing.lg),
                    )
                }
            } else {
                items(items = filtered, key = { it }) { group ->
                    val selected = group == selectedGroup
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        shape = ZifraShapes.small,
                        color = if (selected) colors.surfaceSelected else Color.Transparent,
                        contentColor = colors.textPrimary,
                    ) {
                        ZifraListItem(
                            title = group,
                            subtitle = if (selected) "Выбранная группа" else null,
                            trailing = if (selected) {
                                { Icon(ZifraIcons.Check, contentDescription = "Выбрана", tint = colors.accent, modifier = Modifier.size(20.dp)) }
                            } else null,
                            onClick = { onGroupSelected(group) },
                        )
                    }
                }
            }
        }
    }
}

/** Lesson details use the same callbacks and eligibility checks as the timetable. */
@Composable
fun LessonDetailSheet(
    lesson: Lesson,
    date: LocalDate,
    onShare: () -> Unit,
    onCopyRoom: () -> Unit,
    onDismiss: () -> Unit,
    onRemind: (() -> Unit)? = null,
    reminderLeadMinutes: Int = 10,
) {
    val colors = LocalZifraColors.current
    val time = if (lesson.startMinutes > 0 && lesson.endMinutes > 0) {
        "${formatClock(lesson.startMinutes)} - ${formatClock(lesson.endMinutes)}"
    } else {
        lesson.timeLabel
    }
    val group = if (lesson.subgroup > 0) "${lesson.subgroup}-я\u00A0подгруппа" else "Вся\u00A0группа"
    ZifraBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ZifraSpacing.xs)) {
                    Text(
                        text = lesson.discipline,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${lesson.pairNumber}-я пара · ${CollegeTime.formatDayMonthWeekday(date)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
                ZifraIconButton(ZifraIcons.Close, "Закрыть", onDismiss, tint = colors.textSecondary)
            }
            if (lesson.isCancelled) {
                LessonStatus("Пара отменена", colors.error)
            }
            if (lesson.isSubstitution) {
                LessonStatus("Замена в расписании", colors.warning)
                val old = listOfNotNull(lesson.originalDiscipline, lesson.originalTeacher).joinToString(" · ")
                if (old.isNotBlank()) {
                    Text("Было: $old", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }

            Spacer(Modifier.height(ZifraSpacing.lg))
            LessonInfo(ZifraIcons.Clock, "Время", listOf(time, group).filter(String::isNotBlank).joinToString(" · "))
            if (lesson.teacher.isNotBlank()) {
                LessonInfo(ZifraIcons.Profile, "Преподаватель", lesson.teacher)
            }
            val selfStudy = "Самостоятельная работа"
            if (lesson.isSelfStudy && !lesson.discipline.trim().equals(selfStudy, ignoreCase = true)) {
                LessonInfo(ZifraIcons.Task, "Формат", selfStudy)
            }
            LessonLocation(lesson, onCopyRoom)
            Spacer(Modifier.height(ZifraSpacing.lg))
            LessonActions(
                onShare = onShare,
                onRemind = onRemind?.takeIf { !lesson.isCancelled && lesson.startMinutes > 0 },
                reminderLeadMinutes = reminderLeadMinutes,
            )
        }
    }
}

@Composable
private fun LessonLocation(lesson: Lesson, onCopyRoom: () -> Unit) {
    val room = lesson.room.trim()
    if (room.isEmpty()) return

    val icon = if (lesson.isOnline) ZifraIcons.Link else ZifraIcons.Location
    val label = if (lesson.isOnline) "Место занятия" else "Кабинет"
    // The schedule also uses the room field for status text.
    when (room.lowercase()) {
        "дистант", "онлайн", "кабинет уточняется" -> LessonInfo(icon, label, room)
        else -> LessonInfo(
            icon = icon,
            label = label,
            value = room,
            modifier = Modifier
                .clip(ZifraShapes.control)
                .clickable(
                    role = Role.Button,
                    onClickLabel = if (lesson.isOnline) "Скопировать место занятия" else "Скопировать кабинет",
                    onClick = onCopyRoom,
                )
                .heightIn(min = ZifraSpacing.touchTarget),
            trailing = {
                Icon(
                    ZifraIcons.Copy,
                    contentDescription = null,
                    tint = LocalZifraColors.current.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
    }
}

@Composable
private fun LessonStatus(text: String, color: Color) {
    Text(
        text = text,
        modifier = Modifier.padding(top = ZifraSpacing.md),
        style = MaterialTheme.typography.labelLarge,
        color = color,
    )
}

@Composable
private fun LessonInfo(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(vertical = ZifraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
    ) {
        Icon(icon, contentDescription = label, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
        Text(
            text = value,
            modifier = Modifier.weight(1f, fill = false),
            style = ZifraTypography.tabular(MaterialTheme.typography.bodyLarge),
            color = colors.textPrimary,
        )
        trailing?.invoke()
    }
}

@Composable
private fun LessonActions(
    onShare: () -> Unit,
    onRemind: (() -> Unit)?,
    reminderLeadMinutes: Int,
) {
    val colors = LocalZifraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            onClick = onRemind ?: onShare,
            modifier = Modifier.weight(1f).heightIn(min = ZifraSpacing.touchTarget),
            shape = ZifraShapes.control,
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
            contentPadding = PaddingValues(horizontal = ZifraSpacing.md, vertical = ZifraSpacing.md),
        ) {
            Icon(
                if (onRemind != null) ZifraIcons.Bell else ZifraIcons.Share,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = if (onRemind != null) "Напомнить за $reminderLeadMinutes\u00A0минут" else "Поделиться занятием",
                modifier = Modifier.padding(start = ZifraSpacing.sm),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
        if (onRemind != null) {
            ZifraIconButton(ZifraIcons.Share, "Поделиться занятием", onShare)
        }
    }
}

/** Шторка расписания звонков с подсветкой текущей пары или перемены. */
@Composable
fun BellsSheet(
    nowMinutes: Int,
    onDismiss: () -> Unit,
) {
    val colors = LocalZifraColors.current
    val bells = CollegeBells.official
    ZifraBottomSheet(onDismissRequest = onDismiss) {
        SheetTitle(
            title = "Расписание звонков",
            subtitle = "Время колледжа (Asia/Novokuznetsk)",
            onClose = onDismiss,
        )
        Spacer(Modifier.height(ZifraSpacing.md))
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.xs),
        ) {
            bells.forEachIndexed { index, bell ->
                val isActive = nowMinutes in bell.startMinutes until bell.endMinutes
                val nextBell = bells.getOrNull(index + 1)
                val gap = if (nextBell != null) nextBell.startMinutes - bell.endMinutes else 0
                val isBreakActive = nextBell != null && nowMinutes in bell.endMinutes until nextBell.startMinutes
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = ZifraShapes.control,
                    color = if (isActive) lerp(colors.surface, colors.scheduleAccent, 0.14f) else colors.surfaceElevated,
                    border = if (isActive) BorderStroke(1.dp, colors.scheduleAccent.copy(alpha = 0.5f)) else null,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = ZifraSpacing.lg, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${bell.pair}-я пара",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (isActive) {
                                Text(
                                    text = "Идёт сейчас · осталось ${durationLabel(bell.endMinutes - nowMinutes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.scheduleAccent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        Text(
                            text = "${formatClock(bell.startMinutes)} - ${formatClock(bell.endMinutes)}",
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge).copy(
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isActive) colors.scheduleAccent else colors.textPrimary,
                        )
                    }
                }
                if (gap > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp, horizontal = ZifraSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = colors.divider)
                        val title = if (gap >= 30) "Большая перемена" else "Перемена"
                        Text(
                            text = if (isBreakActive) {
                                "$title · осталось ${durationLabel(nextBell.startMinutes - nowMinutes)}"
                            } else {
                                "$title · ${durationLabel(gap)}"
                            },
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                            color = if (isBreakActive) colors.scheduleAccent else colors.textSecondary,
                            fontWeight = if (isBreakActive) FontWeight.SemiBold else FontWeight.Normal,
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = colors.divider)
                    }
                }
            }
        }
    }
}
