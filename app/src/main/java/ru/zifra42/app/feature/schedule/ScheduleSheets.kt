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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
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
import ru.zifra42.app.core.model.decodeCollegeRoom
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
    onOpenWeek: (() -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    ZifraBottomSheet(onDismissRequest = onDismiss) {
        SheetTitle(title = "Календарь", onClose = onDismiss)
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
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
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
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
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
            if (onOpenWeek != null) {
                Spacer(Modifier.height(ZifraSpacing.sm))
                ZifraButton(
                    text = "Открыть эту неделю",
                    onClick = onOpenWeek,
                    modifier = Modifier.fillMaxWidth(),
                    style = ZifraButtonStyle.SECONDARY,
                )
            }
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
    allowGroupSelection: Boolean = false,
    isInitialSubgroupPrompt: Boolean = false,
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
            title = when {
                allowGroupSelection -> "Группа и подгруппа"
                isInitialSubgroupPrompt -> "Выберите подгруппу"
                else -> "Подгруппа"
            },
            subtitle = if (selectedGroup.isBlank()) "Определяется аккаунтом ЭИОС" else "Группа $selectedGroup · из ЭИОС",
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
                        border = null,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (selectedGroup.isBlank()) "Группа из ЭИОС" else "Группа $selectedGroup",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Группа привязана к вашему аккаунту ЭИОС и не меняется. При делении пар выберите подгруппу выше.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    if (isInitialSubgroupPrompt) {
                        Spacer(Modifier.height(ZifraSpacing.md))
                        ZifraButton(
                            text = "Готово",
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                        )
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
            trailingIcon = if (query.isNotEmpty()) {
                {
                    ZifraIconButton(
                        icon = ZifraIcons.Close,
                        contentDescription = "Очистить поиск",
                        onClick = { query = "" },
                        tint = colors.textSecondary,
                    )
                }
            } else null,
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
                            border = null,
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
        "${formatClock(lesson.startMinutes)}-${formatClock(lesson.endMinutes)}"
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
            subtitle = if (!lesson.isOnline) decodeCollegeRoom(room) else null,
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
    subtitle: String? = null,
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
        Column(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = value,
                style = ZifraTypography.tabular(MaterialTheme.typography.bodyLarge),
                color = colors.textPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
        }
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
        ZifraButton(
            text = if (onRemind != null) "Напомнить за $reminderLeadMinutes\u00A0минут" else "Поделиться занятием",
            onClick = onRemind ?: onShare,
            modifier = Modifier.weight(1f),
            leadingIcon = if (onRemind != null) ZifraIcons.Bell else ZifraIcons.Share,
        )
        if (onAddToCalendar != null) {
            ZifraIconButton(ZifraIcons.EventAvailable, "Добавить в календарь", onAddToCalendar)
        }
        if (onRemind != null) {
            ZifraIconButton(ZifraIcons.Share, "Поделиться занятием", onShare)
        }
    }
}

internal data class BellPairSubjectHint(
    val discipline: String,
    val rooms: String = "",
)

internal fun formatBellPairSubjects(lessons: List<Lesson>): BellPairSubjectHint {
    val active = lessons.filter { !it.isCancelled }
    if (active.isEmpty()) return BellPairSubjectHint("")
    val byDiscipline = active.groupBy { it.discipline.trim() }
    return if (byDiscipline.size == 1) {
        val (discipline, items) = byDiscipline.entries.first()
        val rooms = items
            .map { formatRoomLabel(it.room, it.isOnline).removePrefix("Каб. ").trim() }
            .filter(String::isNotBlank)
            .distinct()
        BellPairSubjectHint(discipline = discipline, rooms = rooms.joinToString(", "))
    } else {
        BellPairSubjectHint(
            discipline = byDiscipline.keys.filter(String::isNotBlank).joinToString(" / "),
        )
    }
}

/** Personal agenda and the standard college grid are separate views. */
@Composable
fun BellsSheet(
    nowMinutes: Int,
    onDismiss: () -> Unit,
    lessons: List<Lesson> = emptyList(),
    group: String = "",
    subgroup: Int = 0,
    isToday: Boolean = true,
    nowSecondsOverride: Int? = null,
    personalScheduleAvailable: Boolean = lessons.isNotEmpty(),
    cachedSchedule: Boolean = false,
) {
    val colors = LocalZifraColors.current
    val inspection = LocalInspectionMode.current
    val liveSecondsState = rememberCollegeSeconds(
        enabled = isToday && nowSecondsOverride == null && !inspection,
        fastTick = false,
    )
    val nowSeconds = when {
        nowSecondsOverride != null -> nowSecondsOverride.coerceIn(0, 86_399)
        isToday && !inspection -> liveSecondsState.value
        else -> (nowMinutes * 60).coerceIn(0, 86_399)
    }
    val minute = nowSeconds / 60
    val personalSlots = remember(lessons, subgroup) { personalBellAgenda(lessons, subgroup) }
    val canShowPersonal = isToday && personalScheduleAvailable
    var showReference by rememberSaveable(group, subgroup) { mutableStateOf(false) }
    val personal = canShowPersonal && !showReference
    val slots = if (personal) personalSlots else collegeBellAgenda
    val gaps = remember(slots) { bellAgendaGaps(slots) }
    val status = when {
        personal && slots.isEmpty() && lessons.any {
            !it.isCancelled && (subgroup !in 1..2 || it.subgroup == 0 || it.subgroup == subgroup)
        } -> BellAgendaStatus("Время занятий не определено")
        personal -> bellAgendaStatus(slots, nowSeconds)
        else -> BellAgendaStatus("Общая сетка колледжа", "6 пар по 75 мин")
    }
    val subjectGroup = listOfNotNull(
        group.takeIf { it.isNotBlank() },
        subgroupLabel(subgroup).takeIf { group.isNotBlank() },
    ).joinToString(" · ")

    ZifraBottomSheet(onDismissRequest = onDismiss) {
        SheetTitle(
            title = "Расписание звонков",
            subtitle = if (personal) {
                listOf("Сегодня", subjectGroup, if (cachedSchedule) "Сохранённые данные" else "")
                    .filter(String::isNotBlank).joinToString(" · ")
            } else {
                "Справочник времени занятий"
            },
            onClose = onDismiss,
        )
        Spacer(Modifier.height(8.dp))
        if (canShowPersonal) {
            ZifraSegmentedControl(
                options = listOf(false, true),
                selected = showReference,
                label = { if (it) "Все звонки" else "Мои пары" },
                onSelect = { showReference = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (isToday) {
                Text(
                    text = "Сейчас в колледже · ${formatClock(minute)}",
                    style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium),
                    color = colors.textSecondary,
                )
            }
            Text(
                text = listOf(status.title, status.detail).filter(String::isNotBlank).joinToString(" · "),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            status.progress?.let { progress ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(ZifraShapes.full)
                        .background(colors.surfaceSelected),
                ) {
                    Box(
                        Modifier.fillMaxWidth(progress).height(3.dp).clip(ZifraShapes.full).background(colors.accent)
                    )
                }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.divider)
        if (personal && slots.isEmpty()) {
            Text(
                text = if (status.title == "Сегодня пар нет") "В общей сетке можно посмотреть время всех шести пар."
                    else "Проверьте время в расписании группы или откройте общую сетку.",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                slots.forEachIndexed { index, slot ->
                    val active = personal && slot.activeAt(minute)
                    val past = personal && minute >= slot.endMinutes
                    BellAgendaRow(slot, active, past, subgroup, personal)
                    gaps[index]?.let { gap ->
                        BellAgendaGapRow(gap, current = personal && minute in gap.startMinutes until gap.endMinutes)
                    }
                }
            }
        }
        Spacer(Modifier.height(ZifraSpacing.xs))
    }
}

@Composable
private fun BellAgendaRow(
    slot: BellAgendaSlot,
    active: Boolean,
    past: Boolean,
    subgroup: Int,
    personal: Boolean,
) {
    val colors = LocalZifraColors.current
    val titleColor = if (past) colors.textSecondary else colors.textPrimary
    val rowColor = if (active) colors.surfaceSelected else Color.Transparent
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(rowColor)
            .padding(horizontal = 10.dp, vertical = if (personal) 10.dp else 8.dp),
        verticalAlignment = if (personal) Alignment.Top else Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                slot.start,
                style = ZifraTypography.tabular(MaterialTheme.typography.titleSmall),
                fontWeight = FontWeight.Bold,
                color = titleColor,
            )
            Text(
                slot.end,
                style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium),
                color = colors.textSecondary,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (personal) 5.dp else 2.dp),
        ) {
            Text(
                "${slot.pair}-я пара" + if (active) " · Сейчас" else "",
                style = MaterialTheme.typography.labelMedium,
                color = if (active) colors.textPrimary else colors.textSecondary,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            )
            if (personal) {
                val grouped = remember(slot.subjects) {
                    slot.subjects.groupBy { it.discipline.trim() }
                }
                grouped.forEach { (discipline, items) ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            discipline,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (past) FontWeight.Medium else FontWeight.SemiBold,
                            color = titleColor,
                        )
                        items.forEach { lesson ->
                            val place = formatRoomLabel(lesson.room, lesson.isOnline)
                            val meta = listOfNotNull(
                                place.takeIf { it.isNotBlank() },
                                subgroupLabel(lesson.subgroup).takeIf { subgroup == 0 && lesson.subgroup in 1..2 },
                            ).joinToString(" · ")
                            if (meta.isNotEmpty()) {
                                Text(meta, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BellAgendaGapRow(gap: BellAgendaGap, current: Boolean) {
    val colors = LocalZifraColors.current
    val tone = if (current) colors.textPrimary else colors.textSecondary
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (current) colors.surfaceElevated else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalDivider(Modifier.width(22.dp), color = colors.divider)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                (if (current) "Сейчас · " else "") + "${gap.title} · ${durationLabel(gap.minutes)}",
                style = MaterialTheme.typography.labelMedium,
                color = tone,
                fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
            )
            if (gap.minutes >= 30) {
                Text(
                    "${formatClock(gap.startMinutes)}-${formatClock(gap.endMinutes)}",
                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                    color = colors.textSecondary,
                )
            }
        }
    }
}
