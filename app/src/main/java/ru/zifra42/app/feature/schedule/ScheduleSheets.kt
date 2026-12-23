package ru.zifra42.app.feature.schedule

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.zifra42.app.core.designsystem.LiveBreathingDot
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraBottomSheet
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraButtonStyle
import ru.zifra42.app.core.designsystem.ZifraCalendar
import ru.zifra42.app.core.designsystem.ZifraIconButton
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraListItem
import ru.zifra42.app.core.designsystem.ZifraMotion
import ru.zifra42.app.core.designsystem.ZifraSegmentedControl
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTextField
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.designsystem.rememberZifraHaptics
import ru.zifra42.app.core.designsystem.zifraPressScale
import ru.zifra42.app.core.model.CollegeBells
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleDay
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
            val today = CollegeTime.now().toLocalDate()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.xs),
            ) {
                Surface(
                    onClick = { onDateSelected(today) },
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                    shape = ZifraShapes.control,
                    color = if (selectedDate == today) colors.scheduleAccent.copy(alpha = 0.14f) else colors.surfaceElevated,
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            "Сегодня",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selectedDate == today) colors.scheduleAccent else colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Surface(
                    onClick = { onDateSelected(today.plusDays(1)) },
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                    shape = ZifraShapes.control,
                    color = if (selectedDate == today.plusDays(1)) colors.scheduleAccent.copy(alpha = 0.14f) else colors.surfaceElevated,
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            "Завтра",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selectedDate == today.plusDays(1)) colors.scheduleAccent else colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Spacer(Modifier.height(ZifraSpacing.sm))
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
    favoriteGroups: List<String> = emptyList(),
    onToggleFavorite: ((String) -> Unit)? = null,
    allowGroupSelection: Boolean = true,
) {
    val colors = LocalZifraColors.current
    val haptics = rememberZifraHaptics()
    var query by rememberSaveable { mutableStateOf("") }
    val trimmed = query.trim()
    val filtered = groups.filter { it.contains(trimmed, ignoreCase = true) }
    val favoriteSet = favoriteGroups.toSet()
    val showSections = trimmed.isEmpty() && filtered.any { it in favoriteSet }
    val favRows = if (showSections) filtered.filter { it in favoriteSet } else emptyList()
    val otherRows = if (showSections) filtered.filterNot { it in favoriteSet } else filtered

    ZifraBottomSheet(onDismissRequest = onDismiss) {
        SheetTitle(
            title = if (allowGroupSelection) "Группа и подгруппа" else "Ваша группа",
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
            if (!allowGroupSelection) {
                item(key = "locked-group-info") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = ZifraShapes.card,
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (selectedGroup.isBlank()) "Группа из ЭИОС не определена" else "Группа из ЭИОС · $selectedGroup",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Расписание привязано к вашей группе в аккаунте ЭИОС. Вы можете выбрать подгруппу выше.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(ZifraSpacing.md))
                }
            } else {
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
                if (showSections) {
                    item(key = "section-fav") {
                        Text(
                            text = "Избранные",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = ZifraSpacing.sm, bottom = ZifraSpacing.xs, start = ZifraSpacing.xs),
                        )
                    }
                    items(items = favRows, key = { "fav-$it" }) { group ->
                        GroupPickerRow(
                            group = group,
                            selected = group == selectedGroup,
                            isFavorite = true,
                            onSelect = { onGroupSelected(group) },
                            onToggleFavorite = onToggleFavorite?.let { toggle ->
                                {
                                    haptics.tick()
                                    toggle(group)
                                }
                            },
                        )
                    }
                    if (otherRows.isNotEmpty()) {
                        item(key = "section-all") {
                            Text(
                                text = "Все группы",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(top = ZifraSpacing.md, bottom = ZifraSpacing.xs, start = ZifraSpacing.xs),
                            )
                        }
                    }
                }
                items(items = otherRows, key = { it }) { group ->
                    GroupPickerRow(
                        group = group,
                        selected = group == selectedGroup,
                        isFavorite = group in favoriteSet,
                        onSelect = { onGroupSelected(group) },
                        onToggleFavorite = onToggleFavorite?.let { toggle ->
                            {
                                haptics.tick()
                                toggle(group)
                            }
                        },
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun GroupPickerRow(
    group: String,
    selected: Boolean,
    isFavorite: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: (() -> Unit)?,
) {
    val colors = LocalZifraColors.current
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        shape = ZifraShapes.small,
        color = if (selected) colors.surfaceSelected else Color.Transparent,
        contentColor = colors.textPrimary,
    ) {
        ZifraListItem(
            title = group,
            subtitle = if (selected) "Выбранная группа" else null,
            trailing = if (selected || onToggleFavorite != null) {
                {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selected) {
                            Icon(
                                ZifraIcons.Check,
                                contentDescription = "Выбрана",
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (onToggleFavorite != null) {
                            ZifraIconButton(
                                icon = if (isFavorite) ZifraIcons.StarFilled else ZifraIcons.Star,
                                contentDescription = if (isFavorite) "Убрать из избранного" else "Добавить в избранное",
                                onClick = onToggleFavorite,
                                tint = if (isFavorite) colors.scheduleAccent else colors.textSecondary,
                            )
                        }
                    }
                }
            } else null,
            onClick = onSelect,
        )
    }
}

@Composable
fun ScheduleSearchSheet(
    day: ScheduleDay?,
    weekDays: List<ScheduleDay>,
    weekLoading: Boolean,
    onHitClick: (LocalDate, Lesson) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalZifraColors.current
    var query by rememberSaveable { mutableStateOf("") }
    val hits = remember(query, day, weekDays) {
        searchScheduleLessons(query = query, day = day, weekDays = weekDays)
    }
    ZifraBottomSheet(onDismissRequest = onDismiss) {
        SheetTitle(
            title = "Поиск по расписанию",
            subtitle = "Предмет, преподаватель или кабинет",
            onClose = onDismiss,
        )
        Spacer(Modifier.height(ZifraSpacing.md))
        ZifraTextField(
            value = query,
            onValueChange = { query = it },
            label = "Запрос",
            placeholder = "Например, анализ, 312 или Волкова",
            leadingIcon = ZifraIcons.Search,
        )
        if (weekLoading) {
            Spacer(Modifier.height(ZifraSpacing.xs))
            Text(
                text = "Догружаем неделю для полного поиска...",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
        }
        Spacer(Modifier.height(ZifraSpacing.md))
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.xs),
        ) {
            when {
                query.isBlank() -> {
                    item {
                        Text(
                            text = "Введите название пары, фамилию преподавателя или номер кабинета.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(vertical = ZifraSpacing.lg),
                        )
                    }
                }
                hits.isEmpty() -> {
                    item {
                        Text(
                            text = "Ничего не найдено среди загруженных дней.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(vertical = ZifraSpacing.lg),
                        )
                    }
                }
                else -> {
                    items(
                        items = hits,
                        key = { "${it.date}-${it.lesson.key}-${it.lesson.pairNumber}" },
                    ) { hit ->
                        val time = if (hit.lesson.startMinutes > 0 && hit.lesson.endMinutes > hit.lesson.startMinutes) {
                            "${formatClock(hit.lesson.startMinutes)}-${formatClock(hit.lesson.endMinutes)}"
                        } else {
                            hit.lesson.timeLabel
                        }
                        val meta = listOfNotNull(
                            CollegeTime.formatDayMonthWeekday(hit.date).replaceFirstChar(Char::titlecase),
                            hit.lesson.pairNumber.takeIf { it > 0 }?.let { "$it пара" },
                            time.takeIf(String::isNotBlank),
                        ).joinToString(" · ")
                        val detail = listOfNotNull(
                            hit.lesson.teacher.takeIf(String::isNotBlank),
                            hit.lesson.room.takeIf(String::isNotBlank),
                        ).joinToString(" · ")
                        val interactionSource = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { onHitClick(hit.date, hit.lesson) },
                            modifier = Modifier.fillMaxWidth().zifraPressScale(interactionSource, pressedScale = 0.985f),
                            shape = ZifraShapes.control,
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.border),
                            interactionSource = interactionSource,
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = ZifraSpacing.md, vertical = ZifraSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = meta,
                                        modifier = Modifier.weight(1f),
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                        color = colors.scheduleAccent,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(ZifraShapes.tiny)
                                            .background(colors.surfaceSelected)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = hit.matchedField,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                                Text(
                                    text = hit.lesson.discipline,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                )
                                if (detail.isNotBlank()) {
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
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

/** Lesson details use the same callbacks and eligibility checks as the timetable. */
@Composable
fun LessonDetailSheet(
    lesson: Lesson,
    date: LocalDate,
    onShare: () -> Unit,
    onCopyRoom: () -> Unit,
    onDismiss: () -> Unit,
    onRemind: (() -> Unit)? = null,
    onAddToCalendar: (() -> Unit)? = null,
    reminderLeadMinutes: Int = 10,
    note: String = "",
    onSaveNote: ((String) -> Unit)? = null,
) {
    ZifraBottomSheet(onDismissRequest = onDismiss) {
        LessonDetailContent(
            lesson = lesson,
            date = date,
            onShare = onShare,
            onCopyRoom = onCopyRoom,
            onDismiss = onDismiss,
            onRemind = onRemind,
            onAddToCalendar = onAddToCalendar,
            reminderLeadMinutes = reminderLeadMinutes,
            note = note,
            onSaveNote = onSaveNote,
        )
    }
}

@Composable
fun LessonDetailContent(
    lesson: Lesson,
    date: LocalDate,
    onShare: () -> Unit,
    onCopyRoom: () -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    onRemind: (() -> Unit)? = null,
    onAddToCalendar: (() -> Unit)? = null,
    reminderLeadMinutes: Int = 10,
    note: String = "",
    onSaveNote: ((String) -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    val haptics = rememberZifraHaptics()
    var editingNote by rememberSaveable(lesson.key, date.toString()) { mutableStateOf(false) }
    var draftNote by rememberSaveable(lesson.key, date.toString(), note) { mutableStateOf(note) }
    val time = if (lesson.startMinutes > 0 && lesson.endMinutes > 0) {
        "${formatClock(lesson.startMinutes)} - ${formatClock(lesson.endMinutes)}"
    } else {
        lesson.timeLabel
    }
    val group = if (lesson.subgroup > 0) "${lesson.subgroup}-я\u00A0подгруппа" else "Вся\u00A0группа"
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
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
            if (onDismiss != null) {
                ZifraIconButton(ZifraIcons.Close, "Закрыть", onDismiss, tint = colors.textSecondary)
            }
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
        if (onSaveNote != null) {
            Spacer(Modifier.height(ZifraSpacing.sm))
            if (editingNote) {
                Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.xs)) {
                    ZifraTextField(
                        value = draftNote,
                        onValueChange = { draftNote = it.take(500) },
                        label = "Личная заметка",
                        placeholder = "Что задали или взять на пару",
                        singleLine = false,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm, Alignment.End),
                    ) {
                        if (note.isNotBlank()) {
                            TextButton(onClick = {
                                onSaveNote("")
                                draftNote = ""
                                editingNote = false
                                haptics.tick()
                            }) {
                                Text("Удалить", color = colors.error)
                            }
                        }
                        TextButton(onClick = {
                            draftNote = note
                            editingNote = false
                        }) {
                            Text("Отмена", color = colors.textSecondary)
                        }
                        ZifraButton(
                            text = "Сохранить",
                            onClick = {
                                onSaveNote(draftNote)
                                editingNote = false
                                haptics.confirm()
                            },
                        )
                    }
                }
            } else {
                LessonInfo(
                    icon = ZifraIcons.Task,
                    label = "Личная заметка",
                    value = note.ifBlank { "Добавить заметку к паре" },
                    modifier = Modifier
                        .clip(ZifraShapes.control)
                        .clickable(role = Role.Button) { editingNote = true }
                        .heightIn(min = ZifraSpacing.touchTarget),
                    trailing = {
                        Icon(
                            ZifraIcons.ChevronRight,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }
        }
        Spacer(Modifier.height(ZifraSpacing.lg))
        LessonActions(
            onShare = onShare,
            onRemind = onRemind?.takeIf { !lesson.isCancelled && lesson.startMinutes > 0 },
            onAddToCalendar = onAddToCalendar?.takeIf {
                !lesson.isCancelled && lesson.startMinutes > 0 && lesson.endMinutes > lesson.startMinutes
            },
            reminderLeadMinutes = reminderLeadMinutes,
        )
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
    onAddToCalendar: (() -> Unit)?,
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
        if (onAddToCalendar != null) {
            ZifraIconButton(ZifraIcons.EventAvailable, "Добавить в календарь", onAddToCalendar)
        }
        if (onRemind != null) {
            ZifraIconButton(ZifraIcons.Share, "Поделиться занятием", onShare)
        }
    }
}

private data class BellAgendaRow(
    val pair: Int,
    val startMinutes: Int,
    val endMinutes: Int,
    val subjects: List<Lesson>,
)

/** Шторка расписания звонков в чистом безрамочном стиле Mini App: мои пары или все 6 звонков. */
@Composable
fun BellsSheet(
    nowMinutes: Int,
    onDismiss: () -> Unit,
    lessons: List<Lesson> = emptyList(),
    group: String = "",
    subgroup: Int = 0,
    isToday: Boolean = true,
) {
    val colors = LocalZifraColors.current
    val haptics = rememberZifraHaptics()
    val officialBells = CollegeBells.official
    var expanded by rememberSaveable { mutableStateOf(false) }

    val agenda = remember(lessons, isToday) {
        if (!isToday) {
            emptyList()
        } else {
            lessons
                .filter { !it.isCancelled && it.pairNumber > 0 && it.startMinutes > 0 && it.endMinutes > 0 }
                .groupBy { it.pairNumber }
                .entries
                .sortedBy { it.key }
                .map { (pair, items) ->
                    BellAgendaRow(
                        pair = pair,
                        startMinutes = items.minOf { it.startMinutes },
                        endMinutes = items.maxOf { it.endMinutes },
                        subjects = items,
                    )
                }
        }
    }
    val personal = agenda.isNotEmpty() && !expanded
    val rows = remember(personal, agenda, officialBells) {
        if (personal) {
            agenda
        } else {
            officialBells.map { BellAgendaRow(it.pair, it.startMinutes, it.endMinutes, emptyList()) }
        }
    }

    val description = when {
        personal -> buildList {
            add("Сегодня")
            if (group.isNotBlank()) add(group)
            add(if (subgroup in 1..2) "$subgroup-я подгруппа" else "вся группа")
        }.joinToString(" · ")
        else -> "Общая сетка колледжа · 6 пар по 75 минут"
    }

    val activeRow = rows.firstOrNull { nowMinutes in it.startMinutes until it.endMinutes }
    val activeBreak = rows.zipWithNext().firstOrNull { (a, b) -> nowMinutes in a.endMinutes until b.startMinutes }
    val statusText = when {
        !isToday -> "С ${formatClock(officialBells.first().startMinutes)} до ${formatClock(officialBells.last().endMinutes)}"
        activeRow != null -> "Идёт ${activeRow.pair}-я пара · осталось ${durationLabel(activeRow.endMinutes - nowMinutes)}"
        activeBreak != null -> {
            val gap = activeBreak.second.startMinutes - activeBreak.first.endMinutes
            val label = if (gap >= 30) "Большая перемена" else "Перемена"
            "$label · до ${activeBreak.second.pair}-й пары ${durationLabel(activeBreak.second.startMinutes - nowMinutes)}"
        }
        nowMinutes < (rows.firstOrNull()?.startMinutes ?: 0) -> {
            "До ${rows.first().pair}-й пары ${durationLabel(rows.first().startMinutes - nowMinutes)}"
        }
        personal -> "На сегодня пары закончились"
        else -> "С ${formatClock(officialBells.first().startMinutes)} до ${formatClock(officialBells.last().endMinutes)}"
    }

    ZifraBottomSheet(onDismissRequest = onDismiss) {
        SheetTitle(title = "Расписание звонков", subtitle = description, onClose = onDismiss)
        Spacer(Modifier.height(ZifraSpacing.md))

        // Borderless bell-now row separated by a single hairline, matching BellsModal.svelte.
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
        ) {
            Text(
                text = statusText,
                modifier = Modifier.weight(1f),
                style = ZifraTypography.tabular(MaterialTheme.typography.titleSmall).copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textPrimary,
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatClock(nowMinutes.coerceIn(0, 1439)),
                    style = ZifraTypography.tabular(MaterialTheme.typography.titleLarge).copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Сейчас в колледже",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = colors.textSecondary,
                )
            }
        }
        HorizontalDivider(color = colors.divider)
        Spacer(Modifier.height(4.dp))

        val animationsEnabled = LocalZifraAnimationsEnabled.current
        val chevronRotation by animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            animationSpec = if (animationsEnabled) ZifraMotion.settle() else snap(),
            label = "bellsExpandChevron",
        )
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .animateContentSize(animationSpec = if (animationsEnabled) ZifraMotion.settle() else snap()),
        ) {
            AnimatedContent(
                targetState = Pair(personal, rows),
                transitionSpec = {
                    if (!animationsEnabled) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    else fadeIn(tween(180)) togetherWith fadeOut(tween(110))
                },
                label = "bellsRowsTransition",
            ) { (isPersonal, currentRows) ->
                Column {
                    currentRows.forEachIndexed { index, row ->
                        val isLive = isToday && nowMinutes in row.startMinutes until row.endMinutes
                        val nextRow = currentRows.getOrNull(index + 1)
                        val gap = if (nextRow != null) nextRow.startMinutes - row.endMinutes else 0
                        val rowBg = if (isLive) colors.scheduleAccent.copy(alpha = 0.09f) else Color.Transparent

                        if (isPersonal) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(rowBg)
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.width(54.dp)) {
                                    Text(
                                        text = formatClock(row.startMinutes),
                                        style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium).copy(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = formatClock(row.endMinutes),
                                        style = ZifraTypography.tabular(MaterialTheme.typography.bodySmall).copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = colors.textSecondary,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "${row.pair}-я пара",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = colors.textSecondary,
                                        )
                                        if (isLive) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                LiveBreathingDot(color = colors.scheduleAccent, size = 5.5.dp)
                                                Text(
                                                    text = "Сейчас",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                    color = colors.scheduleAccent,
                                                )
                                            }
                                        }
                                    }
                                    row.subjects.forEach { subject ->
                                        Text(
                                            text = bellSubjectMeta(subject, subgroup),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = colors.textPrimary,
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(rowBg)
                                    .padding(horizontal = 6.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "${row.pair}-я пара",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 14.sp,
                                            fontWeight = if (isLive) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        color = if (isLive) colors.textPrimary else colors.textSecondary,
                                    )
                                    if (isLive) {
                                        LiveBreathingDot(color = colors.scheduleAccent, size = 5.5.dp)
                                    }
                                }
                                Text(
                                    text = "${formatClock(row.startMinutes)} - ${formatClock(row.endMinutes)}",
                                    style = ZifraTypography.tabular(MaterialTheme.typography.bodyMedium).copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = if (isLive) colors.scheduleAccent else colors.textPrimary,
                                )
                            }
                        }

                        if (gap > 0) {
                            val isBig = gap >= 30
                            val breakLabel = if (isBig) "Большая перемена" else "Перемена"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = if (isBig) 5.dp else 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (isBig) {
                                    Icon(
                                        imageVector = ZifraIcons.Coffee,
                                        contentDescription = null,
                                        tint = colors.scheduleAccent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "$breakLabel · ${durationLabel(gap)}",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = colors.scheduleAccent,
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = "${formatClock(row.endMinutes)} - ${formatClock(nextRow!!.startMinutes)}",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = colors.scheduleAccent,
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .then(if (isPersonal) Modifier.width(58.dp) else Modifier.weight(1f))
                                            .height(1.dp)
                                            .background(colors.divider),
                                    )
                                    Text(
                                        text = "$breakLabel · ${durationLabel(gap)}",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 12.sp),
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (agenda.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    onClick = {
                        haptics.tick()
                        expanded = !expanded
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceElevated,
                    contentColor = colors.textPrimary,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (expanded) "Вернуться к моим парам" else "Все 6 звонков колледжа",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        )
                        Icon(
                            imageVector = ZifraIcons.Expand,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = chevronRotation },
                        )
                    }
                }
            }

            Spacer(Modifier.height(ZifraSpacing.xs))
        }
    }
}

private fun bellSubjectMeta(item: Lesson, selectedSubgroup: Int): String {
    val place = when {
        item.isOnline -> "Дистант"
        item.room.isBlank() -> ""
        item.room.trim().equals("спортзал", ignoreCase = true) -> "Спортзал"
        item.room.trim().startsWith("каб", ignoreCase = true) -> item.room.trim()
        else -> "каб.\u00A0${item.room.trim()}"
    }
    val sub = if (selectedSubgroup == 0 && item.subgroup > 0) "${item.subgroup}-я подгр." else ""
    return listOf(item.discipline, place, sub).filter(String::isNotBlank).joinToString(" · ")
}
