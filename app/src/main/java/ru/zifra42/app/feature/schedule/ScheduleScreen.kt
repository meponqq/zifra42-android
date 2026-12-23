package ru.zifra42.app.feature.schedule

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.zifra42.app.core.data.LoadFailureKind
import ru.zifra42.app.core.data.userMessage
import ru.zifra42.app.core.calendar.ScheduleIcs
import ru.zifra42.app.core.datastore.LessonNotesStore
import ru.zifra42.app.core.datastore.lessonNoteKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import ru.zifra42.app.core.designsystem.ZifraMotion
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraBrandLogo
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraButtonStyle
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraEmptyState
import ru.zifra42.app.core.designsystem.ZifraErrorState
import ru.zifra42.app.core.designsystem.ZifraIconButton
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraSegmentedControl
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSkeleton
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraToolbarButton
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.designsystem.rememberZifraHaptics
import ru.zifra42.app.core.designsystem.zifraPressScale
import ru.zifra42.app.feature.tour.tourTarget
import ru.zifra42.app.core.model.AcademicStatus
import ru.zifra42.app.core.model.CardDensity
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.scheduleMinute
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.formatClock
import ru.zifra42.app.core.model.formatDayMonthWeekday
import ru.zifra42.app.core.model.parseClock
import ru.zifra42.app.core.notifications.LessonReminderScheduler
import ru.zifra42.app.core.notifications.OngoingLessonNotifier
import ru.zifra42.app.core.notifications.ReminderResult
import java.time.LocalDate
import java.io.File

private enum class ScheduleSheet { CALENDAR, GROUPS, LESSON, BELLS, SEARCH }

/**
 * Колбэки экрана расписания. Простыми функциями отделяем UI от ViewModel и
 * можем проверять экран через Preview с фиксированным состоянием.
 */
class ScheduleCallbacks(
    val onGroupClick: () -> Unit = {},
    val onCalendarClick: () -> Unit = {},
    val onSearchClick: () -> Unit = {},
    val onShareDay: () -> Unit = {},
    val onDateSelected: (LocalDate) -> Unit = {},
    val onPreviousDay: () -> Unit = {},
    val onNextDay: () -> Unit = {},
    val onToday: () -> Unit = {},
    val onModeChange: (ScheduleViewMode) -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onLessonClick: (Lesson, LocalDate) -> Unit = { _, _ -> },
    val onShowWeek: () -> Unit = {},
    val onBellsClick: () -> Unit = {},
    val onOpenAuth: () -> Unit = {},
)

@Composable
fun ScheduleRoute(
    viewModel: ScheduleViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    notificationsEnabled: Boolean = true,
    reminderLeadMinutes: Int = 10,
    autoDayReminders: Boolean = false,
    liveLessonNotification: Boolean = false,
    favoriteGroups: List<String> = emptyList(),
    onToggleFavoriteGroup: ((String) -> Unit)? = null,
    allowGroupSelection: Boolean = true,
    lessonNotesStore: LessonNotesStore? = null,
    initialOpenBells: Boolean = false,
    onOpenBellsConsumed: () -> Unit = {},
    onOpenAuth: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notesByKey by remember(lessonNotesStore) {
        lessonNotesStore?.notes ?: kotlinx.coroutines.flow.flowOf(emptyMap())
    }.collectAsStateWithLifecycle(initialValue = emptyMap())
    val context = LocalContext.current
    val clipboard = remember(context) { context.getSystemService(ClipboardManager::class.java) }
    val scope = rememberCoroutineScope()
    var sheet by remember { mutableStateOf<ScheduleSheet?>(null) }
    LaunchedEffect(initialOpenBells) {
        if (initialOpenBells) {
            sheet = ScheduleSheet.BELLS
            onOpenBellsConsumed()
        }
    }
    var selectedLessonKey by remember { mutableStateOf<String?>(null) }
    var selectedLessonDate by remember { mutableStateOf<LocalDate?>(null) }
    val reminderScheduler = remember(context) { LessonReminderScheduler(context) }
    var pendingReminder by remember { mutableStateOf<Pair<Lesson, LocalDate>?>(null) }

    fun scheduleReminder(lesson: Lesson, date: LocalDate) {
        when (val result = reminderScheduler.schedule(lesson, date, reminderLeadMinutes, state.group)) {
            is ReminderResult.Scheduled -> {
                sheet = null
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (result.delayMillis == 0L) {
                            "Напоминание появится в ближайшее время: ${lesson.discipline}"
                        } else {
                            "Напомню за ${result.leadMinutes} минут: ${lesson.discipline}"
                        },
                    )
                }
            }
            ReminderResult.TooLate -> {
                scope.launch { snackbarHostState.showSnackbar("Пара уже прошла - напоминание не поставлено") }
            }
            ReminderResult.Invalid -> {
                scope.launch { snackbarHostState.showSnackbar("Для этой пары нельзя поставить напоминание") }
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val pending = pendingReminder
        pendingReminder = null
        if (pending != null) {
            if (granted || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                scheduleReminder(pending.first, pending.second)
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar("Без разрешения уведомлений напоминание не покажется")
                }
            }
        }
    }

    val selectedLesson = selectedLessonKey?.let { key ->
        val day = when (state.viewMode) {
            ScheduleViewMode.DAY -> state.day?.takeIf { it.date == selectedLessonDate }
            ScheduleViewMode.WEEK -> state.week?.days?.firstOrNull { it.date == selectedLessonDate }
        }
        day?.lessons?.firstOrNull { it.key == key }
    }
    val currentDay = when (state.viewMode) {
        ScheduleViewMode.DAY -> state.day
        ScheduleViewMode.WEEK -> state.week?.days?.firstOrNull { it.date == state.selectedDate }
    }
    val latestCurrentDay by rememberUpdatedState(currentDay)
    val isExpandedTwoPane = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() } >= 840.dp
    val latestTwoPane by rememberUpdatedState(isExpandedTwoPane)
    val callbacks = remember(viewModel, context, onOpenAuth) {
        ScheduleCallbacks(
            onGroupClick = { sheet = ScheduleSheet.GROUPS },
            onCalendarClick = { sheet = ScheduleSheet.CALENDAR },
            onSearchClick = { sheet = ScheduleSheet.SEARCH },
            onShareDay = {
                latestCurrentDay?.let { shareText(context, dayShareText(it), "Поделиться расписанием") }
            },
            onDateSelected = {
                viewModel.selectDate(it)
                sheet = null
            },
            onPreviousDay = viewModel::previousDay,
            onNextDay = viewModel::nextDay,
            onToday = viewModel::today,
            onModeChange = viewModel::setViewMode,
            onRefresh = viewModel::refresh,
            onLessonClick = { lesson, date ->
                selectedLessonKey = lesson.key
                selectedLessonDate = date
                if (!latestTwoPane) sheet = ScheduleSheet.LESSON
            },
            onShowWeek = { viewModel.setViewMode(ScheduleViewMode.WEEK) },
            onBellsClick = { sheet = ScheduleSheet.BELLS },
            onOpenAuth = onOpenAuth,
        )
    }

    // Автонапоминания на весь загруженный день и живое уведомление текущей пары с минутным тиком.
    LaunchedEffect(state.day, autoDayReminders, notificationsEnabled, reminderLeadMinutes) {
        val loadedDay = state.day ?: return@LaunchedEffect
        if (notificationsEnabled && autoDayReminders && loadedDay.date == CollegeTime.now().toLocalDate()) {
            reminderScheduler.scheduleDay(loadedDay, reminderLeadMinutes)
        }
    }
    LaunchedEffect(state.day, state.group, liveLessonNotification) {
        if (!liveLessonNotification) {
            OngoingLessonNotifier.cancel(context)
            return@LaunchedEffect
        }
        val today = CollegeTime.now().toLocalDate()
        val todaySchedule = state.day?.takeIf { it.date == today } ?: return@LaunchedEffect
        while (true) {
            val minute = currentCollegeMinute()
            val activeLesson = todaySchedule.lessons.firstOrNull {
                !it.isCancelled && it.startMinutes > 0 && minute in it.startMinutes until it.endMinutes
            }
            if (activeLesson != null) {
                val total = (activeLesson.endMinutes - activeLesson.startMinutes).coerceAtLeast(1)
                val pct = ((minute - activeLesson.startMinutes) * 100 / total).coerceIn(0, 100)
                OngoingLessonNotifier.show(
                    context = context,
                    group = state.group,
                    lesson = activeLesson,
                    progressPercent = pct,
                    minutesLeft = (activeLesson.endMinutes - minute).coerceAtLeast(0),
                )
                val secs = CollegeTime.now().second
                delay(((60 - secs).coerceAtLeast(1)) * 1000L)
            } else {
                OngoingLessonNotifier.cancel(context)
                break
            }
        }
    }

    fun canRemindFor(lesson: Lesson, date: LocalDate): Boolean {
        val now = CollegeTime.now()
        val nowMinutes = now.hour * 60 + now.minute
        return notificationsEnabled &&
            !lesson.isCancelled &&
            lesson.startMinutes > 0 &&
            (date.isAfter(now.toLocalDate()) || (date == now.toLocalDate() && lesson.startMinutes > nowMinutes))
    }

    fun requestRemind(lesson: Lesson, date: LocalDate) {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingReminder = lesson to date
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            scheduleReminder(lesson, date)
        }
    }

    fun addToCalendar(lesson: Lesson, date: LocalDate, note: String) {
        val intent = ScheduleIcs.buildCalendarInsertIntent(
            lesson = lesson,
            date = date,
            group = state.group,
            note = note,
        ) ?: return
        runCatching { context.startActivity(intent) }
            .onFailure {
                scope.launch { snackbarHostState.showSnackbar("На устройстве нет приложения календаря") }
            }
    }

    val paneLessonPair: Pair<Lesson, LocalDate>? = if (isExpandedTwoPane) {
        if (selectedLesson != null) {
            selectedLesson to (selectedLessonDate ?: state.selectedDate)
        } else {
            val fallbackDay = currentDay
            val fallbackLesson = fallbackDay?.lessons?.firstOrNull { !it.isCancelled } ?: fallbackDay?.lessons?.firstOrNull()
            if (fallbackDay != null && fallbackLesson != null) fallbackLesson to fallbackDay.date else null
        }
    } else {
        null
    }

    val detailPaneComposable: (@Composable (Modifier) -> Unit)? = if (isExpandedTwoPane) {
        { paneModifier ->
            ZifraCard(modifier = paneModifier.padding(end = ZifraSpacing.screenHorizontal, top = ZifraSpacing.xs, bottom = ZifraSpacing.xxl)) {
                if (paneLessonPair != null) {
                    val (lesson, date) = paneLessonPair
                    val noteKey = lessonNoteKey(date, lesson.pairNumber, lesson.discipline)
                    val note = notesByKey[noteKey].orEmpty()
                    LessonDetailContent(
                        lesson = lesson,
                        date = date,
                        onShare = { shareText(context, lessonShareText(lesson), "Поделиться занятием") },
                        onCopyRoom = {
                            clipboard?.setPrimaryClip(ClipData.newPlainText("room", lesson.room))
                            scope.launch {
                                snackbarHostState.showSnackbar("Кабинет скопирован: ${lesson.room}")
                            }
                        },
                        onRemind = if (canRemindFor(lesson, date)) {
                            { requestRemind(lesson, date) }
                        } else null,
                        onAddToCalendar = if (!lesson.isCancelled && lesson.startMinutes > 0 && lesson.endMinutes > lesson.startMinutes) {
                            { addToCalendar(lesson, date, note) }
                        } else null,
                        reminderLeadMinutes = reminderLeadMinutes,
                        note = note,
                        onSaveNote = if (lessonNotesStore != null) {
                            { text -> scope.launch { lessonNotesStore.setNote(noteKey, text) } }
                        } else null,
                        modifier = Modifier.padding(ZifraSpacing.lg),
                    )
                } else {
                    ZifraEmptyState(
                        icon = ZifraIcons.Calendar,
                        title = "Выберите пару",
                        message = "Нажмите на занятие слева, чтобы открыть кабинет, преподавателя, заметку и напоминания.",
                    )
                }
            }
        }
    } else {
        null
    }

    ScheduleScreenContent(
        state = state,
        callbacks = callbacks,
        modifier = modifier,
        notesByKey = notesByKey,
        detailPane = detailPaneComposable,
    )

    when (sheet) {
        ScheduleSheet.BELLS -> BellsSheet(
            nowMinutes = currentCollegeMinute(),
            lessons = state.day?.lessons.orEmpty().filter {
                !it.isCancelled && (state.subgroup == 0 || it.subgroup == 0 || it.subgroup == state.subgroup)
            },
            group = state.group,
            subgroup = state.subgroup,
            isToday = state.selectedDate == CollegeTime.now().toLocalDate(),
            onDismiss = { sheet = null },
        )
        ScheduleSheet.SEARCH -> {
            LaunchedEffect(Unit) { viewModel.ensureWeekLoaded() }
            ScheduleSearchSheet(
                day = state.day,
                weekDays = state.week?.days.orEmpty(),
                weekLoading = state.weekLoading,
                onHitClick = { hitDate, hitLesson ->
                    viewModel.selectDate(hitDate)
                    if (state.viewMode != ScheduleViewMode.DAY) {
                        viewModel.setViewMode(ScheduleViewMode.DAY)
                    }
                    selectedLessonKey = hitLesson.key
                    selectedLessonDate = hitDate
                    sheet = if (isExpandedTwoPane) null else ScheduleSheet.LESSON
                },
                onDismiss = { sheet = null },
            )
        }
        ScheduleSheet.CALENDAR -> {
            val exportDays = when (state.viewMode) {
                ScheduleViewMode.DAY -> listOfNotNull(state.day)
                ScheduleViewMode.WEEK -> state.week?.days.orEmpty()
            }
            val canExport = exportDays.any { day ->
                day.dataAvailable && day.lessons.any { !it.isCancelled && it.startMinutes > 0 }
            }
            CalendarSheet(
                selectedDate = state.selectedDate,
                onDateSelected = {
                    viewModel.selectDate(it)
                    sheet = null
                },
                onDismiss = { sheet = null },
                onExportIcs = if (canExport) {
                    {
                        sheet = null
                        scope.launch {
                            val message = shareScheduleIcs(context, exportDays)
                            if (message != null) {
                                snackbarHostState.showSnackbar(message)
                            }
                        }
                    }
                } else {
                    null
                },
            )
        }
        ScheduleSheet.GROUPS -> GroupPickerSheet(
            groups = state.groups,
            selectedGroup = state.group,
            selectedSubgroup = state.subgroup,
            favoriteGroups = favoriteGroups,
            onToggleFavorite = onToggleFavoriteGroup,
            onGroupSelected = {
                viewModel.selectGroup(it)
                sheet = null
            },
            onSubgroupSelected = {
                viewModel.selectSubgroup(it)
                sheet = null
            },
            allowGroupSelection = allowGroupSelection,
            onDismiss = { sheet = null },
        )
        ScheduleSheet.LESSON -> if (selectedLesson != null) {
            val reminderDate = selectedLessonDate ?: state.selectedDate
            val noteKey = lessonNoteKey(reminderDate, selectedLesson.pairNumber, selectedLesson.discipline)
            val note = notesByKey[noteKey].orEmpty()
            LessonDetailSheet(
                lesson = selectedLesson,
                date = reminderDate,
                onShare = {
                    shareText(context, lessonShareText(selectedLesson), "Поделиться занятием")
                },
                onCopyRoom = {
                    clipboard?.setPrimaryClip(ClipData.newPlainText("room", selectedLesson.room))
                    scope.launch {
                        snackbarHostState.showSnackbar("Кабинет скопирован: ${selectedLesson.room}")
                    }
                },
                onRemind = if (canRemindFor(selectedLesson, reminderDate)) {
                    { requestRemind(selectedLesson, reminderDate) }
                } else {
                    null
                },
                onAddToCalendar = if (!selectedLesson.isCancelled && selectedLesson.startMinutes > 0 && selectedLesson.endMinutes > selectedLesson.startMinutes) {
                    { addToCalendar(selectedLesson, reminderDate, note) }
                } else {
                    null
                },
                reminderLeadMinutes = reminderLeadMinutes,
                note = note,
                onSaveNote = if (lessonNotesStore != null) {
                    { text ->
                        scope.launch {
                            lessonNotesStore.setNote(noteKey, text)
                        }
                    }
                } else {
                    null
                },
                onDismiss = { sheet = null },
            )
        }
        null -> Unit
    }
}

/**
 * Чистый экран расписания без ViewModel. Его можно наполнять любым
 * состоянием в Preview и UI-тестах.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreenContent(
    state: ScheduleUiState,
    callbacks: ScheduleCallbacks,
    modifier: Modifier = Modifier,
    nowMinutesOverride: Int? = null,
    density: CardDensity = CardDensity.COMFORTABLE,
    notesByKey: Map<String, String> = emptyMap(),
    detailPane: (@Composable (Modifier) -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val haptics = rememberZifraHaptics()
    val scope = rememberCoroutineScope()
    val nowMinuteState = rememberCollegeMinute(enabled = nowMinutesOverride == null)
    val nowMinutes = nowMinutesOverride ?: nowMinuteState.value
    val liveSecondsState = rememberCollegeSeconds(enabled = nowMinutesOverride == null)
    val nowSeconds = if (nowMinutesOverride != null) nowMinutesOverride * 60 else liveSecondsState.value
    val refreshing = if (state.viewMode == ScheduleViewMode.DAY) state.dayRefreshing else state.weekRefreshing
    val listState = rememberLazyListState()
    val swipeOffsetX = remember { Animatable(0f) }
    val latestCallbacks by rememberUpdatedState(callbacks)
    val latestAnimationsEnabled by rememberUpdatedState(animationsEnabled)
    val latestHaptics by rememberUpdatedState(haptics)
    val isGraphite = colors.accent == ru.zifra42.app.core.designsystem.GraphiteDark.accent ||
        colors.accent == ru.zifra42.app.core.designsystem.GraphiteLight.accent
    val topGlowEndPx = with(LocalDensity.current) { 220.dp.toPx() }
    val accentGlow = if (isGraphite) Color.Transparent else colors.scheduleAccent.copy(alpha = 0.11f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .drawWithCache {
                val glowBrush = if (accentGlow.alpha > 0f) {
                    Brush.verticalGradient(listOf(accentGlow, Color.Transparent), endY = topGlowEndPx)
                } else {
                    null
                }
                onDrawBehind { if (glowBrush != null) drawRect(glowBrush) }
            }
            .pointerInput(Unit) {
                val threshold = 64.dp.toPx()
                val flickVelocityThreshold = 650f
                val touchSlop = viewConfiguration.touchSlop
                val velocityTracker = VelocityTracker()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    velocityTracker.resetTracking()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    var totalX = 0f
                    var totalY = 0f
                    var lockedHorizontal = false
                    var cancelled = false
                    var crossedThreshold = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val delta = change.positionChange()
                        totalX += delta.x
                        totalY += delta.y
                        if (!lockedHorizontal) {
                            val absX = kotlin.math.abs(totalX)
                            val absY = kotlin.math.abs(totalY)
                            if (absY > touchSlop && absY > absX) {
                                cancelled = true
                                break
                            }
                            if (absX > touchSlop && absX > absY * 1.25f) {
                                lockedHorizontal = true
                            }
                        }
                        if (lockedHorizontal) {
                            change.consume()
                            val isPast = kotlin.math.abs(totalX) >= threshold
                            if (isPast && !crossedThreshold) {
                                crossedThreshold = true
                                latestHaptics.tick()
                            } else if (!isPast && crossedThreshold) {
                                crossedThreshold = false
                            }
                            val damped = 96f * kotlin.math.tanh(totalX / 220f)
                            scope.launch { swipeOffsetX.snapTo(damped) }
                        }
                    }
                    if (!cancelled && lockedHorizontal) {
                        val vx = velocityTracker.calculateVelocity().x
                        when {
                            totalX > threshold || (totalX > touchSlop * 2f && vx > flickVelocityThreshold) ->
                                latestCallbacks.onPreviousDay()
                            totalX < -threshold || (totalX < -touchSlop * 2f && vx < -flickVelocityThreshold) ->
                                latestCallbacks.onNextDay()
                        }
                    }
                    if (lockedHorizontal || swipeOffsetX.value != 0f) {
                        scope.launch {
                            if (latestAnimationsEnabled) {
                                swipeOffsetX.animateTo(
                                    0f,
                                    spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
                                )
                            } else {
                                swipeOffsetX.snapTo(0f)
                            }
                        }
                    }
                }
            },
    ) {
        val listContent: @Composable (Modifier) -> Unit = { listModifier ->
            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = callbacks.onRefresh,
                modifier = listModifier,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                        contentPadding = PaddingValues(
                            start = ZifraSpacing.screenHorizontal,
                            end = ZifraSpacing.screenHorizontal,
                            top = ZifraSpacing.xs,
                            bottom = ZifraSpacing.xxl,
                        ),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        item(key = "header", contentType = "header") {
                            TopBrandRow(
                                state = state,
                                onGroupClick = callbacks.onGroupClick,
                                onToday = callbacks.onToday,
                                onSearchClick = callbacks.onSearchClick,
                                onBellsClick = callbacks.onBellsClick,
                            )
                        }
                        item(key = "date", contentType = "date") {
                            ScheduleControlsRow(state.selectedDate, state.viewMode, callbacks.onCalendarClick, callbacks.onModeChange)
                        }
                        item(key = "strip", contentType = "strip") {
                            WeekCalendar(
                                selectedDate = state.selectedDate,
                                onDateSelected = callbacks.onDateSelected,
                                modifier = Modifier.tourTarget("tour_schedule"),
                            )
                        }
                        item(key = "summary", contentType = "summary") {
                            ScheduleSummaryRow(
                                state = state,
                                refreshing = refreshing,
                                onPreviousDay = callbacks.onPreviousDay,
                                onNextDay = callbacks.onNextDay,
                                onShareDay = callbacks.onShareDay,
                            )
                        }
                        if (state.viewMode == ScheduleViewMode.DAY) {
                            dayContent(
                                state = state,
                                today = if (nowMinutesOverride != null) state.selectedDate else CollegeTime.now().toLocalDate(),
                                nowMinutes = nowMinutes,
                                nowSeconds = nowSeconds,
                                density = density,
                                notesByKey = notesByKey,
                                swipeOffsetProvider = { swipeOffsetX.value },
                                callbacks = callbacks,
                            )
                        } else {
                            weekContent(
                                state = state,
                                swipeOffsetProvider = { swipeOffsetX.value },
                                callbacks = callbacks,
                            )
                        }
                    }
                }
            }
        }
        if (detailPane != null) {
            Row(modifier = Modifier.fillMaxSize()) {
                listContent(Modifier.weight(1.05f).fillMaxHeight())
                detailPane(Modifier.weight(0.95f).fillMaxHeight())
            }
        } else {
            listContent(Modifier.fillMaxSize())
        }
        SwipeDayPeekIndicator(
            offsetProvider = { swipeOffsetX.value },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun SwipeDayPeekIndicator(
    offsetProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val visible by remember { derivedStateOf { kotlin.math.abs(offsetProvider()) / 64f > 0.08f } }
    if (!visible) return
    val goingPrev by remember { derivedStateOf { offsetProvider() > 0f } }
    val committed by remember { derivedStateOf { (kotlin.math.abs(offsetProvider()) / 64f).coerceIn(0f, 1f) >= 0.85f } }
    val commitPop by animateFloatAsState(
        targetValue = if (committed && animationsEnabled) 1.12f else 1f,
        animationSpec = if (animationsEnabled) ZifraMotion.bouncySpring() else snap(),
        label = "swipeCommitPop",
    )
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .align(if (goingPrev) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 12.dp)
                .graphicsLayer {
                    val progress = (kotlin.math.abs(offsetProvider()) / 64f).coerceIn(0f, 1f)
                    alpha = progress
                    val s = (0.78f + 0.22f * progress) * commitPop
                    scaleX = s
                    scaleY = s
                }
                .size(40.dp)
                .clip(CircleShape)
                .background(if (committed) colors.scheduleAccent else colors.surfaceElevated)
                .border(1.dp, if (committed) colors.scheduleAccent else colors.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (goingPrev) ZifraIcons.ChevronLeft else ZifraIcons.ChevronRight,
                contentDescription = null,
                tint = if (committed) colors.onAccent else colors.textSecondary,
            )
        }
    }
}

@Composable
private fun rememberCollegeMinute(enabled: Boolean): State<Int> {
    val inspection = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current
    return produceState(
        initialValue = currentCollegeMinute(),
        key1 = enabled,
        key2 = inspection,
        key3 = lifecycleOwner,
    ) {
        if (!enabled || inspection) return@produceState
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = currentCollegeMinute()
                val now = CollegeTime.now()
                val millisIntoMinute = now.second * 1000L + now.nano / 1_000_000L
                delay((60_000L - millisIntoMinute).coerceAtLeast(500L))
            }
        }
    }
}

private fun currentCollegeMinute(): Int {
    val now = CollegeTime.now()
    return now.hour * 60 + now.minute
}

@Composable
private fun TopBrandRow(
    state: ScheduleUiState,
    onGroupClick: () -> Unit,
    onToday: () -> Unit,
    onSearchClick: () -> Unit,
    onBellsClick: () -> Unit,
) {
    val colors = LocalZifraColors.current
    val density = LocalDensity.current
    val isWide = with(density) { LocalWindowInfo.current.containerSize.width.toDp() } >= 600.dp
    val isToday = state.selectedDate == CollegeTime.now().toLocalDate()
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.xs),
    ) {
        // На планшете тот же знак уже стоит в навигационном рельсе слева.
        if (!isWide) {
            ZifraBrandLogo(size = 30.dp, cornerRadius = 8.dp)
            Spacer(Modifier.width(2.dp))
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Surface(
                modifier = Modifier
                    .clip(ZifraShapes.full)
                    .clickable(role = Role.Button, onClick = onGroupClick),
                shape = ZifraShapes.full,
                color = colors.surface,
                contentColor = colors.textPrimary,
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                state.group.ifBlank { "Выбрать группу" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (state.group.isNotBlank() && density.fontScale < 1.3f && !state.isDemo) {
                                Text(
                                    subgroupLabel(state.subgroup),
                                    color = colors.textSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (state.isDemo) {
                                Box(
                                    modifier = Modifier
                                        .clip(ZifraShapes.full)
                                        .background(colors.scheduleAccent.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        "демо",
                                        color = colors.scheduleAccent,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        if (state.group.isNotBlank() && density.fontScale >= 1.3f && !state.isDemo) {
                            Text(
                                subgroupLabel(state.subgroup),
                                color = colors.textSecondary,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Icon(
                        ZifraIcons.Expand,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = colors.textSecondary,
                    )
                }
            }
        }
        if (!isToday) {
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(ZifraShapes.full)
                    .clickable(role = Role.Button, onClick = onToday)
                    .semantics { contentDescription = "Сегодня" },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = ZifraShapes.full,
                    color = colors.scheduleAccent.copy(alpha = 0.14f),
                    contentColor = colors.scheduleAccent,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.scheduleAccent.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = "Сегодня",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.scheduleAccent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }
        ZifraToolbarButton(
            icon = ZifraIcons.Clock,
            contentDescription = "Расписание звонков",
            onClick = onBellsClick,
            tint = colors.textSecondary,
            modifier = Modifier.tourTarget("tour_bells"),
        )
        if (state.day != null || state.week != null) {
            ZifraToolbarButton(
                icon = ZifraIcons.Search,
                contentDescription = "Поиск по расписанию",
                onClick = onSearchClick,
                tint = colors.textSecondary,
            )
        }
    }
}

internal fun subgroupLabel(subgroup: Int): String = when (subgroup) {
    1 -> "1-я подгруппа"
    2 -> "2-я подгруппа"
    else -> "Вся группа"
}

@Composable
fun DateSelector(
    selectedDate: LocalDate,
    onCalendarClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    Row(
        modifier = modifier.clip(ZifraShapes.small)
            .clickable(role = Role.Button, onClick = onCalendarClick).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(CollegeTime.formatDayMonth(selectedDate), style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary, fontWeight = FontWeight.Bold)
        Text(CollegeTime.weekdayShortCapital(selectedDate), style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary)
        Icon(ZifraIcons.Expand, null, Modifier.size(16.dp), tint = colors.textSecondary)
    }
}

@Composable
private fun ScheduleControlsRow(
    selectedDate: LocalDate,
    viewMode: ScheduleViewMode,
    onCalendarClick: () -> Unit,
    onModeChange: (ScheduleViewMode) -> Unit,
) {
    val modes: @Composable (Modifier) -> Unit = { modifier ->
        ZifraSegmentedControl(
            options = ScheduleViewMode.entries,
            selected = viewMode,
            label = { if (it == ScheduleViewMode.DAY) "День" else "Неделя" },
            onSelect = onModeChange,
            modifier = modifier,
        )
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 328.dp || LocalDensity.current.fontScale > 1.15f) {
            Column {
                DateSelector(selectedDate, onCalendarClick)
                modes(Modifier.fillMaxWidth())
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DateSelector(selectedDate, onCalendarClick, Modifier.weight(1f))
                modes(Modifier.width(148.dp))
            }
        }
    }
}

@Composable
fun WeekCalendar(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val fullWeek = CollegeTime.calendarWeek(selectedDate)
    val today = CollegeTime.now().toLocalDate()
    val startIdx = if (fullWeek.indexOf(selectedDate) == 6) 1 else 0
    val days = fullWeek.subList(startIdx, (startIdx + 6).coerceAtMost(fullWeek.size))
    val selectedIdx = days.indexOf(selectedDate).coerceAtLeast(0)
    val slidePos by animateFloatAsState(
        targetValue = selectedIdx.toFloat(),
        animationSpec = if (animationsEnabled) ZifraMotion.bouncySpring() else snap(),
        label = "weekStripPill",
    )
    val gap = 4.dp
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val count = days.size.coerceAtLeast(1)
        val cellWidth = (maxWidth - gap * (count - 1)) / count
        Box(
            modifier = Modifier
                .width(cellWidth)
                .height(54.dp)
                .graphicsLayer {
                    val gapPx = gap.toPx()
                    translationX = slidePos * (size.width + gapPx)
                }
                .clip(RoundedCornerShape(12.dp))
                .background(colors.scheduleAccent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .fillMaxWidth(0.54f)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(colors.scheduleAccent),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            days.forEach { date ->
                WeekDayCell(
                    date = date,
                    selected = date == selectedDate,
                    isToday = date == today,
                    colors = colors,
                    onClick = { if (date != selectedDate) onDateSelected(date) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun WeekDayCell(
    date: LocalDate,
    selected: Boolean,
    isToday: Boolean,
    colors: ru.zifra42.app.core.designsystem.ZifraColorTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = CollegeTime.weekdayShortCapital(date),
            style = MaterialTheme.typography.labelSmall,
            color = if (isToday || selected) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
        )
        Text(
            text = date.dayOfMonth.toString(),
            style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium).copy(
                fontWeight = if (selected || isToday) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected || isToday) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.24f)
                .height(3.dp)
                .clip(CircleShape)
                .background(if (!selected && isToday) colors.textSecondary else Color.Transparent),
        )
    }
}

@Composable
private fun ScheduleSummaryRow(
    state: ScheduleUiState,
    refreshing: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onShareDay: () -> Unit,
) {
    val colors = LocalZifraColors.current
    val dayForSummary = when (state.viewMode) {
        ScheduleViewMode.DAY -> state.day
        ScheduleViewMode.WEEK -> state.week?.days?.firstOrNull { it.date == state.selectedDate }
    }
    val lessons = dayForSummary?.lessons.orEmpty()
    val active = lessons.filter { !it.isCancelled }
    val pairCount = active.map { it.pairNumber }.distinct().size
    val summary = when {
        state.viewMode == ScheduleViewMode.WEEK && state.week != null -> {
            val days = state.week.days
            if (days.isEmpty()) "Неделя"
            else {
                val first = days.first().date
                val last = days.last().date
                if (first.month == last.month) {
                    "Неделя · ${first.dayOfMonth}-${last.dayOfMonth} ${CollegeTime.formatDayMonth(last).substringAfter(' ')}"
                } else {
                    "Неделя · ${CollegeTime.formatDayMonth(first)} - ${CollegeTime.formatDayMonth(last)}"
                }
            }
        }
        dayForSummary == null -> if (state.dayError != null || state.weekError != null) "Расписание недоступно" else "Загружаем расписание"
        lessons.isEmpty() -> "Пар нет"
        else -> {
            val start = active.minOfOrNull { it.startMinutes } ?: 0
            val end = active.maxOfOrNull { it.endMinutes } ?: 0
            val range = if (start > 0 && end > start) " · ${formatClock(start)}-${formatClock(end)}" else ""
            "$pairCount ${pairWord(pairCount)}$range"
        }
    }
    val lastUpdated = if (state.viewMode == ScheduleViewMode.DAY) state.dayUpdatedAt else state.weekUpdatedAt
    val updateLabel = when {
        dayForSummary == null -> if (state.isDemo) "Демо-режим" else "Расписание колледжа"
        refreshing -> "Обновляем…"
        state.viewMode == ScheduleViewMode.DAY && state.dayError != null -> "Показаны сохранённые данные"
        state.viewMode == ScheduleViewMode.WEEK && state.weekError != null -> "Показаны сохранённые данные"
        state.isDemo -> ""
        lastUpdated != null -> "Обновлено в $lastUpdated"
        else -> "Расписание колледжа"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        SummaryText(summary, updateLabel, refreshing, Modifier.weight(1f))
        if (dayForSummary?.dataAvailable == true) {
            ZifraToolbarButton(
                icon = ZifraIcons.Share,
                contentDescription = "Поделиться расписанием",
                onClick = onShareDay,
                tint = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun SummaryText(
    summary: String,
    updateLabel: String,
    refreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = if (LocalDensity.current.fontScale >= 1.5f) summary.replace(" · ", "\n") else summary,
            style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge).copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
        )
        if (updateLabel.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (refreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(10.dp),
                    strokeWidth = 1.5.dp,
                    color = colors.textSecondary,
                )
            }
            Text(
                text = updateLabel,
                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun LazyListScope.dayContent(
    today: LocalDate,
    state: ScheduleUiState,
    nowMinutes: Int,
    nowSeconds: Int,
    density: CardDensity,
    notesByKey: Map<String, String>,
    swipeOffsetProvider: () -> Float,
    callbacks: ScheduleCallbacks,
) {
    val day = state.day
    val error = state.dayError
    if (day == null) {
        if (error != null) {
            item(key = "day-failure", contentType = "state") {
                FullLoadFailure(error, callbacks.onRefresh, callbacks.onOpenAuth)
            }
        } else {
            item(key = "day-skeleton", contentType = "skeleton") { DaySkeleton() }
        }
        return
    }
    if (error != null) {
        item(key = "day-error", contentType = "notice") {
            InlineNotice(
                text = "Не удалось обновить. ${error.userMessage()} Показаны сохранённые данные.",
                actionLabel = "Повторить",
                onAction = callbacks.onRefresh,
            )
        }
    } else if (day.isOffline) {
        item(key = "day-offline", contentType = "notice") {
            InlineNotice(
                text = "Показаны сохранённые данные. Обновите расписание, когда появится сеть.",
                actionLabel = "Обновить",
                onAction = callbacks.onRefresh,
            )
        }
    }
    if (day.isChanged) {
        item(key = "day-changed", contentType = "notice") {
            ScheduleChangesBanner(
                day = day,
                onLessonClick = { callbacks.onLessonClick(it, day.date) },
            )
        }
    }
    if (day.pendingConfirmation && !day.dataAvailable) {
        item(key = "day-pending", contentType = "state") {
            Box(modifier = Modifier.graphicsLayer { translationX = swipeOffsetProvider() }) {
                ZifraEmptyState(
                    icon = ZifraIcons.Calendar,
                    title = "Уточняем расписание",
                    message = "Сервер ещё не подтвердил данные на этот день. Это не значит, что пар нет.",
                    actionLabel = "Проверить снова",
                    onAction = callbacks.onRefresh,
                )
            }
        }
        return
    }
    if (day.lessons.isEmpty()) {
        item(key = "day-empty", contentType = "state") {
            Box(modifier = Modifier.graphicsLayer { translationX = swipeOffsetProvider() }) {
                EmptyDayState(day = day, onShowWeek = callbacks.onShowWeek)
            }
        }
        return
    }
    item(key = "timeline-day-host", contentType = "timeline") {
        val colors = LocalZifraColors.current
        val animationsEnabled = LocalZifraAnimationsEnabled.current
        val inspection = LocalInspectionMode.current
        AnimatedContent(
            targetState = day,
            modifier = Modifier.graphicsLayer { translationX = swipeOffsetProvider() },
            contentKey = { "${it.date}-${it.group}-${it.subgroup}" },
            transitionSpec = {
                if (!animationsEnabled || inspection) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    val forward = targetState.date >= initialState.date
                    (slideInHorizontally(ZifraMotion.settle()) { w -> if (forward) w / 5 else -w / 5 } +
                        scaleIn(ZifraMotion.quick(), initialScale = 0.985f) +
                        fadeIn(tween(170))) togetherWith
                        (slideOutHorizontally(tween(130)) { w -> if (forward) -w / 6 else w / 6 } +
                            fadeOut(tween(110)))
                }
            },
            label = "dayTimelineTransition",
        ) { targetDay ->
            var expanded by rememberSaveable(targetDay.date, targetDay.group, targetDay.subgroup) { mutableStateOf(false) }
            val targetMinute = scheduleMinute(targetDay.date, today, nowMinutes)
            val pastLessons = if (targetDay.date == today) targetDay.lessons.takeWhile {
                !it.isCancelled && it.endMinutes in 1..targetMinute
            } else emptyList()
            val pastCount = pastLessons.size
            val fold = pastCount in 1 until targetDay.lessons.size
            val chevronRotation by animateFloatAsState(
                targetValue = if (expanded) 180f else 0f,
                animationSpec = if (animationsEnabled) ZifraMotion.settle() else snap(),
                label = "pastChevron",
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
            ) {
                if (targetDay.date == today && targetDay.lessons.any { !it.isCancelled && it.startMinutes > 0 }) {
                    ScheduleLiveHeroCard(
                        lessons = targetDay.lessons,
                        nowSeconds = nowSeconds,
                        onOpenBells = callbacks.onBellsClick,
                    )
                }
                ScheduleTimeline(
                    lessons = if (fold) targetDay.lessons.drop(pastCount) else targetDay.lessons,
                    nowMinutes = targetMinute,
                    density = density,
                    embedded = false,
                    date = targetDay.date,
                    notesByKey = notesByKey,
                    onLessonClick = { callbacks.onLessonClick(it, targetDay.date) },
                )
                if (fold) {
                    AnimatedVisibility(
                        visible = expanded,
                        enter = if (animationsEnabled) {
                            fadeIn(tween(180)) + expandVertically(tween(220))
                        } else {
                            EnterTransition.None
                        },
                        exit = if (animationsEnabled) {
                            fadeOut(tween(120)) + shrinkVertically(tween(180))
                        } else {
                            ExitTransition.None
                        },
                    ) {
                        Column(modifier = Modifier.padding(top = 2.dp)) {
                            ScheduleTimeline(
                                lessons = pastLessons,
                                nowMinutes = targetMinute,
                                density = density,
                                embedded = false,
                                date = targetDay.date,
                                notesByKey = notesByKey,
                                onLessonClick = { callbacks.onLessonClick(it, targetDay.date) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(ZifraShapes.control)
                            .background(colors.surface)
                            .border(1.dp, colors.border, ZifraShapes.control)
                            .clickable(role = Role.Button) { expanded = !expanded }
                            .heightIn(min = 48.dp).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (expanded) "Скрыть прошедшие пары" else "Прошедшие пары · $pastCount",
                            modifier = Modifier.weight(1f),
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Icon(
                            ZifraIcons.Expand,
                            null,
                            Modifier.graphicsLayer { rotationZ = chevronRotation },
                            tint = colors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.weekContent(
    state: ScheduleUiState,
    swipeOffsetProvider: () -> Float,
    callbacks: ScheduleCallbacks,
) {
    val week = state.week
    val error = state.weekError
    if (week == null) {
        if (error != null) {
            item(key = "week-failure", contentType = "state") {
                FullLoadFailure(error, callbacks.onRefresh, callbacks.onOpenAuth)
            }
        } else {
            item(key = "week-skeleton", contentType = "skeleton") { WeekSkeleton() }
        }
        return
    }
    if (error != null) {
        item(key = "week-error", contentType = "notice") {
            InlineNotice(
                text = "Не удалось обновить неделю. ${error.userMessage()} Показаны сохранённые данные.",
                actionLabel = "Повторить",
                onAction = callbacks.onRefresh,
            )
        }
    }
    items(
        items = week.days,
        key = { "week-day-${it.date}" },
        contentType = { "week-day" },
    ) { day ->
        Box(modifier = Modifier.graphicsLayer { translationX = swipeOffsetProvider() }) {
            ZifraWeekDayCard(
                day = day,
                isToday = day.date == CollegeTime.now().toLocalDate(),
                onLessonClick = { callbacks.onLessonClick(it, day.date) },
            )
        }
    }
}

@Composable
private fun FullLoadFailure(
    kind: LoadFailureKind,
    onRetry: () -> Unit,
    onOpenAuth: () -> Unit,
) {
    when (kind) {
        LoadFailureKind.NOT_AUTHENTICATED -> ZifraEmptyState(
            icon = ZifraIcons.Lock,
            title = "Нужен вход в профиль Zifra",
            message = "Войдите через Telegram-бота или аккаунт ЭИОС, чтобы загружать живое расписание.",
            actionLabel = "Войти в аккаунт",
            onAction = onOpenAuth,
        )
        LoadFailureKind.EIOS_REQUIRED -> ZifraEmptyState(
            icon = ZifraIcons.Lock,
            title = "Нужен вход в ЭИОС",
            message = "Чтобы видеть расписание своей группы, войдите в ЭИОС. После входа данные появятся на этом экране.",
            actionLabel = "Войти в ЭИОС",
            onAction = onOpenAuth,
        )
        else -> ZifraErrorState(message = kind.userMessage(), onRetry = onRetry)
    }
}

@Composable
private fun EmptyDayState(
    day: ScheduleDay,
    onShowWeek: () -> Unit,
) {
    val status = day.academicStatus
    val message = buildString {
        if (status != null && status.code != "study") {
            if (status.title.isNotBlank()) append("${status.title}. ")
            if (status.description.isNotBlank()) append(status.description.trimEnd('.'))
            if (status.description.isNotBlank()) append(". ")
        }
        append("На этот день занятий не запланировано. Откройте неделю, чтобы увидеть следующие учебные дни.")
    }
    ZifraEmptyState(
        icon = ZifraIcons.Calendar,
        title = "Пар нет - свободный день",
        message = message,
        actionLabel = "Открыть неделю",
        onAction = onShowWeek,
    )
}

@Composable
private fun ScheduleChangesBanner(
    day: ScheduleDay,
    onLessonClick: (Lesson) -> Unit,
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val changed = remember(day.lessons) {
        day.lessons.filter { it.isSubstitution || it.isCancelled }
    }
    val allCancelled = changed.isNotEmpty() && changed.all { it.isCancelled }
    val tone = if (allCancelled) colors.error else colors.warning
    val icon = if (allCancelled) ZifraIcons.Warning else ZifraIcons.Refresh
    val bgBrush = remember(tone, colors.surfaceElevated, colors.surface, colors.isLight) {
        Brush.horizontalGradient(
            colors = listOf(
                tone.copy(alpha = if (colors.isLight) 0.12f else 0.16f),
                colors.surfaceElevated,
                colors.surface,
            ),
        )
    }
    val borderBrush = remember(tone, colors.border) {
        Brush.horizontalGradient(
            colors = listOf(tone.copy(alpha = 0.45f), colors.border),
        )
    }
    val interactionSource = remember { MutableInteractionSource() }
    var expanded by rememberSaveable(day.date) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (animationsEnabled) ZifraMotion.settle() else snap(),
        label = "changesChevron",
    )

    val onHeaderClick: () -> Unit = when {
        changed.size == 1 -> ({ onLessonClick(changed.first()) })
        changed.size > 1 -> ({ expanded = !expanded })
        else -> ({})
    }

    Surface(
        onClick = onHeaderClick,
        enabled = changed.isNotEmpty(),
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (changed.isNotEmpty()) Modifier.zifraPressScale(interactionSource, pressedScale = 0.985f)
                else Modifier,
            ),
        shape = ZifraShapes.card,
        color = colors.surfaceElevated,
        contentColor = colors.textPrimary,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderBrush),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBrush)
                .drawWithCache {
                    val barW = 3.dp.toPx()
                    val vPad = 14.dp.toPx()
                    val barR = CornerRadius(barW / 2f, barW / 2f)
                    onDrawBehind {
                        val barH = (size.height - vPad * 2f).coerceAtLeast(12f)
                        drawRoundRect(
                            color = tone,
                            topLeft = Offset(1.dp.toPx(), vPad),
                            size = Size(barW, barH),
                            cornerRadius = barR,
                        )
                    }
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 15.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tone.copy(alpha = 0.15f))
                        .border(1.dp, tone.copy(alpha = 0.30f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tone,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    when {
                        changed.size == 1 -> {
                            val lesson = changed.first()
                            val kind = if (lesson.isCancelled) "Отмена" else "Замена"
                            val timePart = if (lesson.startMinutes > 0) " · ${formatClock(lesson.startMinutes)}" else ""
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = kind,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tone,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "· ${lesson.pairNumber}-я пара$timePart",
                                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                            Text(
                                text = lesson.discipline,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = when {
                                !lesson.originalDiscipline.isNullOrBlank() -> "Вместо: ${lesson.originalDiscipline}"
                                lesson.room.isNotBlank() -> lesson.room
                                else -> ""
                            }
                            if (sub.isNotEmpty()) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        changed.size > 1 -> {
                            val pairNums = changed.map { it.pairNumber }.distinct().joinToString(", ")
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Изменения в расписании",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tone,
                                    maxLines = 1,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(ZifraShapes.full)
                                        .background(tone.copy(alpha = 0.18f))
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = "${changed.size}",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = tone,
                                    )
                                }
                            }
                            Text(
                                text = "Пары: $pairNums · подробнее",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        else -> {
                            Text(
                                text = "Расписание обновлено",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tone,
                                maxLines = 1,
                            )
                            Text(
                                text = "Есть изменения на этот день",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
                when {
                    changed.size == 1 -> Icon(
                        imageVector = ZifraIcons.ChevronRight,
                        contentDescription = "Открыть замену",
                        tint = tone.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp),
                    )
                    changed.size > 1 -> Icon(
                        imageVector = ZifraIcons.Expand,
                        contentDescription = if (expanded) "Свернуть изменения" else "Показать изменения",
                        tint = colors.textSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            }
            if (changed.size > 1) {
                AnimatedVisibility(
                    visible = expanded,
                    enter = if (animationsEnabled) {
                        fadeIn(tween(160)) + expandVertically(tween(200))
                    } else {
                        EnterTransition.None
                    },
                    exit = if (animationsEnabled) {
                        fadeOut(tween(120)) + shrinkVertically(tween(160))
                    } else {
                        ExitTransition.None
                    },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 15.dp, end = 12.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
                        changed.forEach { item ->
                            val itemTone = if (item.isCancelled) colors.error else colors.warning
                            val itemLabel = if (item.isCancelled) "Отмена" else "Замена"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(ZifraShapes.small)
                                    .clickable(role = Role.Button) { onLessonClick(item) }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "${item.pairNumber} пара · ${item.discipline}",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(ZifraShapes.tiny)
                                        .background(itemTone.copy(alpha = 0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = itemLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = itemTone,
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

@Composable
private fun InlineNotice(
    text: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    tone: Color = LocalZifraColors.current.warning,
) {
    val colors = LocalZifraColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ZifraShapes.control,
        color = lerp(colors.surface, tone, if (colors.isLight) 0.08f else 0.10f),
        contentColor = colors.textPrimary,
        border = androidx.compose.foundation.BorderStroke(1.dp, tone.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(tone.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ZifraIcons.Warning,
                    contentDescription = null,
                    tint = tone,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = text,
                modifier = Modifier.weight(1f).padding(vertical = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary.copy(alpha = 0.90f),
            )
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) {
                    Text(actionLabel, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                }
            } else {
                Spacer(Modifier.width(6.dp))
            }
        }
    }
}

@Composable
private fun DaySkeleton() {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
        repeat(3) {
            ZifraCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.width(58.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZifraSkeleton(Modifier.width(36.dp).height(9.dp))
                        ZifraSkeleton(Modifier.width(48.dp).height(18.dp))
                        ZifraSkeleton(Modifier.width(42.dp).height(11.dp))
                    }
                    VerticalDivider(
                        modifier = Modifier.height(92.dp).padding(horizontal = 11.dp),
                        thickness = 1.dp,
                        color = LocalZifraColors.current.divider,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        ZifraSkeleton(Modifier.height(18.dp).fillMaxWidth(0.84f))
                        ZifraSkeleton(Modifier.height(18.dp).fillMaxWidth(0.58f))
                        Spacer(Modifier.height(2.dp))
                        ZifraSkeleton(Modifier.height(11.dp).fillMaxWidth(0.45f))
                        ZifraSkeleton(Modifier.height(11.dp).fillMaxWidth(0.34f))
                    }
                }
            }
        }
        ZifraSkeleton(Modifier.height(11.dp).width(140.dp))
    }
}

@Composable
private fun WeekSkeleton() {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
        repeat(3) {
            ZifraCard {
                Column(modifier = Modifier.padding(ZifraSpacing.lg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ZifraSkeleton(Modifier.height(16.dp).width(150.dp))
                    ZifraSkeleton(Modifier.height(12.dp).fillMaxWidth(0.86f))
                    ZifraSkeleton(Modifier.height(12.dp).fillMaxWidth(0.58f))
                }
            }
        }
    }
}

private fun dayShareText(day: ScheduleDay): String = buildString {
    appendLine("Расписание · ${day.group.ifBlank { "группа не выбрана" }}")
    appendLine(CollegeTime.formatDayMonthWeekday(day.date).replaceFirstChar(Char::titlecase))
    if (day.lessons.isEmpty()) {
        append("Пар нет - свободный день")
    } else {
        day.lessons.forEach { lesson ->
            val time = lesson.timeLabel.ifBlank {
                if (lesson.startMinutes > 0) "${formatClock(lesson.startMinutes)}-${formatClock(lesson.endMinutes)}" else ""
            }
            append("${lesson.pairNumber} пара · $time · ${lesson.discipline}")
            if (lesson.room.isNotBlank()) append(" · ${lesson.room}")
            if (lesson.teacher.isNotBlank()) append(" · ${lesson.teacher}")
            if (lesson.isSubstitution) append(" · замена")
            if (lesson.isCancelled) append(" · отменена")
            appendLine()
        }
    }
}

private fun lessonShareText(lesson: Lesson): String = buildString {
    append("${lesson.pairNumber} пара · ${lesson.timeLabel}\n")
    appendLine(lesson.discipline)
    if (lesson.teacher.isNotBlank()) appendLine(lesson.teacher)
    if (lesson.room.isNotBlank()) appendLine(lesson.room)
    if (lesson.isSubstitution) append("Замена в расписании")
}

private fun shareText(context: Context, text: String, title: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}

/** Возвращает текст ошибки для snackbar или null после открытия Sharesheet. */
private suspend fun shareScheduleIcs(context: Context, days: List<ScheduleDay>): String? {
    return try {
        val file = withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val out = File(exportDir, "zifra-${days.first().date}-${days.last().date}.ics")
            out.writeText(ScheduleIcs.build(days), Charsets.UTF_8)
            out
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = ScheduleIcs.MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Расписание Zifra 42")
            clipData = ClipData.newUri(context.contentResolver, "Расписание Zifra 42", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Открыть в календаре"))
        null
    } catch (_: ActivityNotFoundException) {
        "Нет приложения для открытия .ics"
    } catch (_: Throwable) {
        "Не удалось подготовить файл календаря"
    }
}
