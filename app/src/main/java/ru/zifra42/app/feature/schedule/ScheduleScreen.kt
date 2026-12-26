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
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.zifra42.app.core.data.LoadFailureKind
import ru.zifra42.app.core.data.userMessage
import ru.zifra42.app.core.calendar.ScheduleIcs
import ru.zifra42.app.core.datastore.LessonNotesStore
import ru.zifra42.app.core.datastore.lessonNoteKey
import ru.zifra42.app.core.designsystem.ZifraMotion
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraBackground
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
    favoriteGroups: List<String> = emptyList(),
    onToggleFavoriteGroup: ((String) -> Unit)? = null,
    allowGroupSelection: Boolean = false,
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

    // Schedule reminders for the loaded day.
    LaunchedEffect(state.day, autoDayReminders, notificationsEnabled, reminderLeadMinutes) {
        val loadedDay = state.day ?: return@LaunchedEffect
        if (notificationsEnabled && autoDayReminders && loadedDay.date == CollegeTime.now().toLocalDate()) {
            reminderScheduler.scheduleDay(loadedDay, reminderLeadMinutes)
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
        ScheduleSheet.BELLS -> {
            val today = CollegeTime.now().toLocalDate()
            val sourceDay = when (state.viewMode) {
                ScheduleViewMode.DAY -> state.day
                ScheduleViewMode.WEEK -> state.week?.days?.firstOrNull { it.date == today }
            }?.takeIf {
                it.date == today && it.group == state.group && it.subgroup == state.subgroup &&
                    it.dataAvailable && !it.eiosRequired && !it.pendingConfirmation
            }
            val currentLoadError = if (state.viewMode == ScheduleViewMode.DAY) state.dayError else state.weekError
            val knownToday = sourceDay != null && (currentLoadError == null || sourceDay.isOffline)
            BellsSheet(
                nowMinutes = currentCollegeMinute(),
                lessons = sourceDay?.lessons.orEmpty(),
                group = state.group,
                subgroup = state.subgroup,
                isToday = state.selectedDate == today,
                personalScheduleAvailable = knownToday,
                cachedSchedule = sourceDay?.isOffline == true,
                onDismiss = { sheet = null },
            )
        }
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
                onOpenWeek = if (state.viewMode == ScheduleViewMode.DAY) {
                    {
                        viewModel.setViewMode(ScheduleViewMode.WEEK)
                        sheet = null
                    }
                } else null,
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
    val refreshing = if (state.viewMode == ScheduleViewMode.DAY) state.dayRefreshing else state.weekRefreshing
    val listState = rememberLazyListState()
    val swipeOffsetX = remember { Animatable(0f) }
    val latestCallbacks by rememberUpdatedState(callbacks)
    val latestAnimationsEnabled by rememberUpdatedState(animationsEnabled)
    val latestHaptics by rememberUpdatedState(haptics)
    val effectiveToday = if (nowMinutesOverride != null) state.selectedDate else CollegeTime.now().toLocalDate()

    Box(
        modifier = modifier
            .fillMaxSize()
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
                            val damped = 56f * kotlin.math.tanh(totalX / 220f)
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
                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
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
                            val dayForSummary = when (state.viewMode) {
                                ScheduleViewMode.DAY -> state.day
                                ScheduleViewMode.WEEK -> state.week?.days?.firstOrNull { it.date == state.selectedDate }
                            }
                            TopBrandRow(
                                state = state,
                                today = effectiveToday,
                                canShare = dayForSummary?.dataAvailable == true,
                                onGroupClick = callbacks.onGroupClick,
                                onToday = callbacks.onToday,
                                onSearchClick = callbacks.onSearchClick,
                                onBellsClick = callbacks.onBellsClick,
                                onShareClick = callbacks.onShareDay,
                            )
                        }
                        item(key = "date", contentType = "date") {
                            val weekLabel = state.week?.days?.takeIf { state.viewMode == ScheduleViewMode.WEEK && it.isNotEmpty() }?.let { days ->
                                val first = days.first().date
                                val last = days.last().date
                                if (first.month == last.month) {
                                    "${first.dayOfMonth}-${last.dayOfMonth} ${CollegeTime.formatDayMonth(last).substringAfter(' ')}"
                                } else {
                                    "${CollegeTime.formatDayMonth(first)}-${CollegeTime.formatDayMonth(last)}"
                                }
                            }
                            val (summaryText, updateLabel) = rememberScheduleSummary(state, refreshing)
                            ScheduleControlsRow(
                                selectedDate = state.selectedDate,
                                viewMode = state.viewMode,
                                onCalendarClick = callbacks.onCalendarClick,
                                onModeChange = callbacks.onModeChange,
                                weekLabel = weekLabel,
                                summaryText = summaryText,
                                updateLabel = updateLabel,
                                refreshing = refreshing,
                            )
                        }
                        item(key = "strip", contentType = "strip") {
                            val stripAnimated = LocalZifraAnimationsEnabled.current && !LocalInspectionMode.current
                            AnimatedVisibility(
                                visible = state.viewMode == ScheduleViewMode.DAY,
                                enter = if (stripAnimated) {
                                    expandVertically(tween(170, easing = ZifraMotion.standardEase)) +
                                        fadeIn(tween(150, easing = ZifraMotion.standardEase))
                                } else {
                                    EnterTransition.None
                                },
                                exit = if (stripAnimated) {
                                    shrinkVertically(tween(150, easing = ZifraMotion.standardEase)) +
                                        fadeOut(tween(110, easing = ZifraMotion.standardEase))
                                } else {
                                    ExitTransition.None
                                },
                            ) {
                                WeekCalendar(
                                    selectedDate = state.selectedDate,
                                    today = effectiveToday,
                                    onDateSelected = callbacks.onDateSelected,
                                    modifier = Modifier.tourTarget("tour_schedule"),
                                )
                            }
                        }
                        if (state.viewMode == ScheduleViewMode.DAY) {
                            dayContent(
                                state = state,
                                today = effectiveToday,
                                nowMinutes = nowMinutes,
                                nowSecondsOverride = nowMinutesOverride?.times(60),
                                density = density,
                                notesByKey = notesByKey,
                                swipeOffsetProvider = { swipeOffsetX.value },
                                callbacks = callbacks,
                            )
                        } else {
                            weekContent(
                                state = state,
                                today = effectiveToday,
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
    val visible by remember { derivedStateOf { kotlin.math.abs(offsetProvider()) / 64f > 0.08f } }
    if (!visible) return
    val goingPrev by remember { derivedStateOf { offsetProvider() > 0f } }
    val committed by remember { derivedStateOf { (kotlin.math.abs(offsetProvider()) / 64f).coerceIn(0f, 1f) >= 0.85f } }
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .align(if (goingPrev) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 12.dp)
                .graphicsLayer {
                    val progress = (kotlin.math.abs(offsetProvider()) / 64f).coerceIn(0f, 1f)
                    alpha = progress
                    val s = 0.86f + 0.14f * progress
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
    canShare: Boolean,
    onGroupClick: () -> Unit,
    onToday: () -> Unit,
    onSearchClick: () -> Unit,
    onBellsClick: () -> Unit,
    onShareClick: () -> Unit,
    today: LocalDate = CollegeTime.now().toLocalDate(),
) {
    val colors = LocalZifraColors.current
    val density = LocalDensity.current
    val isWide = with(density) { LocalWindowInfo.current.containerSize.width.toDp() } >= 600.dp
    val isToday = state.selectedDate == today
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // На планшете тот же знак уже стоит в навигационном рельсе слева.
        if (!isWide) {
            ZifraBrandLogo(size = 30.dp, cornerRadius = 8.dp)
            Spacer(Modifier.width(4.dp))
        }
        val canOpenSubgroups = state.hasSubgroups && state.group.isNotBlank()
        Row(
            modifier = Modifier.weight(1f)
                .clip(ZifraShapes.small)
                .then(
                    if (canOpenSubgroups) {
                        Modifier.clickable(role = Role.Button, onClick = onGroupClick)
                    } else {
                        Modifier
                    },
                )
                .heightIn(min = 48.dp)
                .padding(start = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(Modifier.weight(1f, fill = false)) {
                Text(
                    state.group.ifBlank { "Загрузка…" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (canOpenSubgroups) {
                    Text(
                        subgroupLabel(state.subgroup),
                        color = colors.textSecondary, style = MaterialTheme.typography.labelSmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (canOpenSubgroups) {
                Icon(ZifraIcons.Expand, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.textSecondary)
            }
        }
        if (!isToday) {
            Box(
                modifier = Modifier.clip(ZifraShapes.small)
                    .clickable(role = Role.Button, onClick = onToday)
                    .semantics { contentDescription = "Сегодня" }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Сегодня", style = MaterialTheme.typography.labelLarge, color = colors.scheduleAccent)
            }
        }
        ZifraIconButton(
            icon = ZifraIcons.Clock,
            contentDescription = "Расписание звонков",
            onClick = onBellsClick,
            tint = colors.textSecondary,
            modifier = Modifier.tourTarget("tour_bells"),
        )
        if (state.day != null || state.week != null) {
            ZifraIconButton(
                icon = ZifraIcons.Search,
                contentDescription = "Поиск по расписанию",
                onClick = onSearchClick,
                tint = colors.textSecondary,
            )
        }
        if (canShare) {
            ZifraIconButton(
                icon = ZifraIcons.Share,
                contentDescription = "Поделиться расписанием",
                onClick = onShareClick,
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
    overrideLabel: String? = null,
    summaryText: String? = null,
    updateLabel: String = "",
    refreshing: Boolean = false,
) {
    val colors = LocalZifraColors.current
    Column(
        modifier = modifier
            .clip(ZifraShapes.small)
            .clickable(role = Role.Button, onClickLabel = "Открыть календарь", onClick = onCalendarClick)
            .heightIn(min = 48.dp)
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                overrideLabel ?: CollegeTime.formatDayMonth(selectedDate),
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (overrideLabel == null) {
                Text(
                    CollegeTime.weekdayShortCapital(selectedDate),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }
            Icon(ZifraIcons.Expand, null, Modifier.size(16.dp), tint = colors.textSecondary)
        }
        val meta = listOfNotNull(summaryText?.takeIf { it.isNotBlank() }, updateLabel.takeIf { it.isNotBlank() }).joinToString(" · ")
        if (meta.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (refreshing && updateLabel.isNotEmpty()) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(9.dp),
                        strokeWidth = 1.5.dp,
                        color = colors.textSecondary,
                    )
                }
                Text(
                    text = meta,
                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ScheduleControlsRow(
    selectedDate: LocalDate,
    viewMode: ScheduleViewMode,
    onCalendarClick: () -> Unit,
    onModeChange: (ScheduleViewMode) -> Unit,
    weekLabel: String? = null,
    summaryText: String? = null,
    updateLabel: String = "",
    refreshing: Boolean = false,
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DateSelector(selectedDate, onCalendarClick, overrideLabel = weekLabel, summaryText = summaryText, updateLabel = updateLabel, refreshing = refreshing)
                modes(Modifier.fillMaxWidth())
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateSelector(selectedDate, onCalendarClick, Modifier.weight(1f), overrideLabel = weekLabel, summaryText = summaryText, updateLabel = updateLabel, refreshing = refreshing)
                modes(Modifier.width(140.dp))
            }
        }
    }
}

@Composable
fun WeekCalendar(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = CollegeTime.now().toLocalDate(),
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current && !LocalInspectionMode.current
    val days = remember(selectedDate) {
        val week = CollegeTime.calendarWeek(selectedDate)
        if (selectedDate == week.last()) week.takeLast(6) else week.take(6)
    }
    val shape = RoundedCornerShape(16.dp)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.border, shape)
            .padding(4.dp),
    ) {
        // Keep six tap targets without clipping numbers in split-screen or at large font scales.
        val minCellWidth = maxOf(48.dp, with(LocalDensity.current) { 31.sp.toDp() })
        val columns = (maxWidth / minCellWidth).toInt().coerceIn(1, days.size).let {
            when {
                it >= days.size -> days.size
                it >= 3 -> 3
                else -> it
            }
        }
        val singleRow = columns == days.size
        val selectedIndex = days.indexOf(selectedDate)
        if (singleRow) {
            val cellWidth = maxWidth / days.size
            val indicatorPos by animateFloatAsState(
                targetValue = selectedIndex.coerceAtLeast(0).toFloat(),
                animationSpec = if (animationsEnabled) {
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 540f)
                } else {
                    snap()
                },
                label = "week-calendar-pill",
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                if (selectedIndex >= 0) {
                    Box(
                        modifier = Modifier
                            .width(cellWidth)
                            .heightIn(min = 52.dp)
                            .graphicsLayer {
                                translationX = indicatorPos * cellWidth.toPx()
                            }
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.scheduleAccent),
                    )
                }
                Row(Modifier.fillMaxWidth().selectableGroup()) {
                    days.forEach { date ->
                        WeekDayCell(
                            date = date,
                            selected = date == selectedDate,
                            isToday = date == today,
                            colors = colors,
                            animateTint = animationsEnabled,
                            drawCellBackground = false,
                            onClick = { if (date != selectedDate) onDateSelected(date) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().selectableGroup()) {
                days.chunked(columns).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { date ->
                            WeekDayCell(
                                date = date,
                                selected = date == selectedDate,
                                isToday = date == today,
                                colors = colors,
                                animateTint = animationsEnabled,
                                drawCellBackground = true,
                                onClick = { if (date != selectedDate) onDateSelected(date) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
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
    animateTint: Boolean,
    drawCellBackground: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ink by animateColorAsState(
        targetValue = if (selected) colors.onAccent else colors.textPrimary,
        animationSpec = if (animateTint) ZifraMotion.quick() else snap(),
        label = "week-day-ink",
    )
    val subInk by animateColorAsState(
        targetValue = if (selected) colors.onAccent else colors.textSecondary,
        animationSpec = if (animateTint) ZifraMotion.quick() else snap(),
        label = "week-day-sub-ink",
    )
    val description = remember(date, isToday) {
        val full = CollegeTime.formatFull(date)
        if (isToday) "Сегодня, $full" else full
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (drawCellBackground && selected) {
                    Modifier.background(colors.scheduleAccent)
                } else {
                    Modifier
                },
            )
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = description }
            .heightIn(min = 52.dp)
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (isToday) {
                Box(Modifier.size(4.dp).clip(CircleShape).background(ink))
            }
            Text(
                CollegeTime.weekdayShortCapital(date),
                modifier = Modifier.clearAndSetSemantics {},
                style = MaterialTheme.typography.labelSmall,
                color = subInk,
                maxLines = 1,
            )
        }
        Text(
            date.dayOfMonth.toString(),
            modifier = Modifier.clearAndSetSemantics {},
            style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium),
            fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Medium,
            color = ink,
            maxLines = 1,
        )
    }
}

private fun rememberScheduleSummary(
    state: ScheduleUiState,
    refreshing: Boolean,
): Pair<String, String> {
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
            val studyDays = days.count { it.dataAvailable && it.lessons.isNotEmpty() }
            val totalPairs = days.sumOf { d -> d.lessons.filter { !it.isCancelled }.map { it.pairNumber }.distinct().size }
            if (days.isEmpty()) "Неделя"
            else "$studyDays дн. · $totalPairs ${pairWord(totalPairs)}"
        }
        dayForSummary == null -> if (state.dayError != null || state.weekError != null) "Недоступно" else "Загрузка…"
        lessons.isEmpty() -> "Пар нет"
        else -> {
            val start = active.minOfOrNull { it.startMinutes } ?: 0
            val end = active.maxOfOrNull { it.endMinutes } ?: 0
            val range = if (start > 0 && end > start) " · ${formatClock(start)}-${formatClock(end)}" else ""
            "$pairCount ${pairWord(pairCount)}$range"
        }
    }
    val updateLabel = when {
        dayForSummary == null -> ""
        refreshing -> "Обновляем…"
        state.viewMode == ScheduleViewMode.DAY && state.dayError != null -> "Кэш"
        state.viewMode == ScheduleViewMode.WEEK && state.weekError != null -> "Кэш"
        else -> ""
    }
    return summary to updateLabel
}

private fun LazyListScope.dayContent(
    today: LocalDate,
    state: ScheduleUiState,
    nowMinutes: Int,
    nowSecondsOverride: Int?,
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
                text = "Показаны сохранённые данные. Нажмите «Обновить», чтобы запросить свежее расписание.",
                actionLabel = "Обновить",
                onAction = callbacks.onRefresh,
            )
        }
    }
    val dayIsLiveHero = day.date == today && day.lessons.any { !it.isCancelled && it.startMinutes > 0 }
    if (day.isChanged && !dayIsLiveHero) {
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
                    (slideInHorizontally(tween(160, easing = ZifraMotion.standardEase)) { w -> if (forward) w / 14 else -w / 14 } +
                        fadeIn(tween(150, easing = ZifraMotion.standardEase))) togetherWith
                        fadeOut(tween(90, easing = ZifraMotion.standardEase))
                }
            },
            label = "dayTimelineTransition",
        ) { targetDay ->
            var expanded by rememberSaveable(targetDay.date, targetDay.group, targetDay.subgroup) { mutableStateOf(false) }
            val targetMinute = scheduleMinute(targetDay.date, today, nowMinutes)
            val isToday = targetDay.date == today
            val allSlots = remember(targetDay.lessons) { groupSubgroupLessons(targetDay.lessons) }
            val (pastSlots, activeAndUpcoming) = allSlots.partition { isToday && it.hasEnded(targetMinute) }
            val nextKey = if (isToday) {
                ru.zifra42.app.core.model.nextLessonKey(targetDay.lessons, targetMinute)
            } else {
                null
            }
            val heroSlot = if (isToday) activeAndUpcoming.firstOrNull { !it.primary.isCancelled } else null
            val listSlots = when {
                heroSlot != null -> activeAndUpcoming.filterNot { it === heroSlot }
                else -> activeAndUpcoming
            }
            val noteKeyFn: (Lesson) -> String = { item ->
                lessonNoteKey(targetDay.date, item.pairNumber, item.discipline)
            }
            val tomorrowFirst = state.week?.days
                ?.firstOrNull { it.date == targetDay.date.plusDays(1) && it.dataAvailable }
                ?.lessons
                ?.filterNot { it.isCancelled }
                ?.minByOrNull { it.startMinutes }

            val heroTimeline = heroSlot?.let {
                ru.zifra42.app.core.model.timelineFor(it.primary, targetMinute, nextKey)
            }
            ScheduleDayPanel(
                heroSlot = heroSlot,
                heroTimeline = heroTimeline,
                listSlots = listSlots,
                pastSlots = pastSlots,
                pastExpanded = expanded,
                onTogglePast = { expanded = !expanded },
                notesByKey = notesByKey,
                onLessonClick = { callbacks.onLessonClick(it, targetDay.date) },
                tomorrowFirst = tomorrowFirst,
                isFinishedToday = isToday && heroSlot == null && pastSlots.any { !it.primary.isCancelled },
                onTomorrowClick = callbacks.onNextDay,
                liveProgress = nowSecondsOverride == null,
                noteKeyProvider = noteKeyFn,
            )
        }
    }
}

private fun LazyListScope.weekContent(
    state: ScheduleUiState,
    today: LocalDate = CollegeTime.now().toLocalDate(),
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
                isToday = day.date == today,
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
    val cardColor = lerp(colors.surface, tone, if (colors.isLight) 0.03f else 0.04f)
    val borderColor = tone.copy(alpha = if (colors.isLight) 0.22f else 0.22f)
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
        color = cardColor,
        contentColor = colors.textPrimary,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(tone.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tone,
                        modifier = Modifier.size(13.dp),
                    )
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    when {
                        changed.size == 1 -> {
                            val lesson = changed.first()
                            val kind = if (lesson.isCancelled) "Отмена" else "Замена"
                            val timePart = if (lesson.startMinutes > 0) " · ${formatClock(lesson.startMinutes)}" else ""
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
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        changed.size > 1 -> {
                            Text(
                                text = "Изменений в расписании: ${changed.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = tone,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        else -> {
                            Text(
                                text = "Расписание обновлено",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = tone,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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
    appendLine("Расписание · ${day.group.ifBlank { "Zifra 42" }}")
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
