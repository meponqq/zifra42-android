package ru.zifra42.app.feature.eios

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.zifra42.app.core.data.EiosUploadedFile
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.zifra42.app.core.data.EiosActionResult
import ru.zifra42.app.core.data.EiosAttachment
import ru.zifra42.app.core.data.EiosChatMessage
import ru.zifra42.app.core.data.EiosChatPeer
import ru.zifra42.app.core.data.EiosChatThread
import ru.zifra42.app.core.data.EiosCourse
import ru.zifra42.app.core.data.EiosCourseDetails
import ru.zifra42.app.core.data.EiosGrade
import ru.zifra42.app.core.data.EiosLoadResult
import ru.zifra42.app.core.data.EiosRoom
import ru.zifra42.app.core.data.EiosRoomPost
import ru.zifra42.app.core.data.resolveReadableTaskTitle
import ru.zifra42.app.core.data.EiosRecentGrade
import ru.zifra42.app.core.data.EiosRepository
import ru.zifra42.app.core.data.EiosSnapshot
import ru.zifra42.app.core.data.EiosTask
import ru.zifra42.app.core.data.EiosTaskBucket
import ru.zifra42.app.core.designsystem.ZifraColorTokens
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraBottomSheet
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraButtonStyle
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraEmptyState
import ru.zifra42.app.core.designsystem.ZifraIconButton
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraMotion
import ru.zifra42.app.core.designsystem.ZifraSegmentedControl
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTextField
import ru.zifra42.app.core.designsystem.ZifraToolbarButton
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.designsystem.rememberZifraHaptics
import ru.zifra42.app.core.designsystem.zifraPressScale
import ru.zifra42.app.feature.materials.MaterialSource
import ru.zifra42.app.feature.materials.MaterialViewerDialog

private enum class EiosTab(val label: String) {
    GRADES("Оценки"),
    TASKS("Задания"),
    COURSES("Курсы"),
    CHAT("Чат"),
}

private enum class TaskFilter(val label: String) {
    ALL("Все"),
    ACTIVE("Активные"),
    SOON("Скоро"),
    OVERDUE("Просрочены"),
}

private data class DemoGrade(
    val subject: String,
    val teacher: String,
    val average: String,
    val latest: Int?,
    val missedHours: Int,
    val history: List<Int>,
)

private data class DemoTask(
    val title: String,
    val subject: String,
    val due: String,
    val status: TaskFilter,
)

private data class DemoCourse(
    val title: String,
    val meta: String,
    val progress: Float,
    val sampleFile: String,
)

private data class DemoChat(
    val title: String,
    val preview: String,
    val time: String,
    val unread: Int,
    val initials: String,
    val messages: List<DemoChatMessage>,
)

private data class DemoChatMessage(
    val sender: String,
    val text: String,
    val time: String,
    val isMine: Boolean,
    val attachmentName: String? = null,
)

private val demoGrades = listOf(
    DemoGrade("Высшая математика", "Волкова М.С.", "4,67", 5, 2, listOf(4, 5, 5)),
    DemoGrade("Основы проектирования баз данных", "Лебедев И.А.", "4,50", 5, 0, listOf(4, 5)),
    DemoGrade("Разработка программных модулей", "Романова Е.П.", "4,25", 4, 2, listOf(4, 4, 5, 4)),
)

private val demoTasks = listOf(
    DemoTask("Практическая работа № 4", "Основы проектирования баз данных", "до 25 декабря", TaskFilter.SOON),
    DemoTask("Лабораторная работа № 3", "Разработка программных модулей", "до 27 декабря", TaskFilter.ACTIVE),
    DemoTask("Домашнее задание № 2", "Высшая математика", "до 20 декабря", TaskFilter.OVERDUE),
    DemoTask("Итоговый тест по разделу", "Высшая математика", "до 30 декабря", TaskFilter.ACTIVE),
)

private val demoCourses = listOf(
    DemoCourse("Основы проектирования баз данных", "14 материалов · 3 раздела", 0.72f, "Лекция_04.pdf"),
    DemoCourse("Разработка программных модулей", "9 материалов · 2 раздела", 0.48f, "Лекция_04.pdf"),
    DemoCourse("Высшая математика", "12 материалов · 4 раздела", 0.35f, "Лекция_04.pdf"),
    DemoCourse("Иностранный язык", "7 материалов · 2 раздела", 0.18f, "Лекция_04.pdf"),
)

private val demoChats = listOf(
    DemoChat(
        title = "ИС-251 · группа",
        preview = "Староста: Завтра консультация в 15:10, кабинет 228.",
        time = "10:42",
        unread = 2,
        initials = "ИС",
        messages = listOf(
            DemoChatMessage("Староста", "Коллеги, напоминаю про сдачу практической № 4 в пятницу.", "10:38", false),
            DemoChatMessage("Вы", "Принял, спасибо! Методичка есть?", "10:40", true),
            DemoChatMessage("Староста", "Да, прикрепил ниже. Завтра консультация в 15:10, кабинет 228.", "10:42", false, "Лекция_04.pdf"),
        ),
    ),
    DemoChat(
        title = "Куратор · Волкова М.С.",
        preview = "Вы: Спасибо, задание посмотрю вечером.",
        time = "Вчера",
        unread = 0,
        initials = "ВМ",
        messages = listOf(
            DemoChatMessage("Волкова М.С.", "Добрый день! Не забудьте загрузить конспект по пределам.", "16:15", false),
            DemoChatMessage("Вы", "Спасибо, задание посмотрю вечером.", "16:28", true),
        ),
    ),
    DemoChat(
        title = "Команда проекта",
        preview = "Лебедев И.А.: Схему базы прикрепил в курс.",
        time = "Вчера",
        unread = 1,
        initials = "КП",
        messages = listOf(
            DemoChatMessage("Лебедев И.А.", "Схему базы прикрепил в курс.", "14:05", false, "Лекция_04.pdf"),
        ),
    ),
)

/**
 * Раздел ЭИОС. В debug demo mode показывает согласованный набор примеров
 * с живым просмотром материалов и чатов. Реальные данные подключаются после
 * активации серверного входа.
 */
@Composable
fun EiosScreen(
    isDemo: Boolean,
    modifier: Modifier = Modifier,
    isAuthenticated: Boolean = false,
    hasAccessToken: Boolean = false,
    eiosRepository: EiosRepository? = null,
    onOpenAuth: () -> Unit = {},
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val haptics = rememberZifraHaptics()
    val scope = rememberCoroutineScope()
    val largeText = LocalDensity.current.fontScale >= 1.25f
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { EiosTab.entries.size })
    val tab = EiosTab.entries[pagerState.currentPage]
    var taskFilter by rememberSaveable { mutableStateOf(TaskFilter.ALL) }
    var activeChat by remember { mutableStateOf<DemoChat?>(null) }
    var activeRealThread by remember { mutableStateOf<EiosChatThread?>(null) }
    var activeRealTask by remember { mutableStateOf<EiosTask?>(null) }
    var activeRealCourse by remember { mutableStateOf<EiosCourse?>(null) }
    var activeRealRoom by remember { mutableStateOf<EiosRoom?>(null) }
    var viewerSource by remember { mutableStateOf<MaterialSource?>(null) }

    val openRemoteAttachment: (EiosAttachment) -> Unit = { attachment ->
        viewerSource = MaterialSource.Remote(
            url = attachment.url,
            displayName = attachment.name,
            mimeType = attachment.mime,
            sessionToken = eiosRepository?.currentAccessToken(),
        )
    }

    val useRealData = !isDemo && isAuthenticated && hasAccessToken && eiosRepository != null
    var realLoading by remember { mutableStateOf(false) }
    var realError by remember { mutableStateOf<String?>(null) }
    var realSnapshot by remember {
        mutableStateOf<EiosSnapshot?>(if (useRealData) eiosRepository.cachedSnapshotOrNull() else null)
    }
    var realRefreshKey by remember { mutableIntStateOf(0) }
    var tasksStageLoading by remember { mutableStateOf(false) }
    var coursesStageLoading by remember { mutableStateOf(false) }
    var chatStageLoading by remember { mutableStateOf(false) }
    var chatRefreshKey by remember { mutableIntStateOf(0) }
    var pendingTeacherQuery by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(useRealData, realRefreshKey) {
        if (!useRealData) {
            realLoading = false
            realError = null
            realSnapshot = null
            tasksStageLoading = false
            coursesStageLoading = false
            chatStageLoading = false
            return@LaunchedEffect
        }
        val force = realRefreshKey > 0
        if (realSnapshot == null) {
            eiosRepository.cachedSnapshotOrNull()?.let { realSnapshot = it }
        }
        realLoading = realSnapshot == null
        realError = null
        // Stage 1: fetch grades first so UI opens almost immediately.
        when (val result = eiosRepository.loadGradesStage(force = force)) {
            is EiosLoadResult.Success -> {
                realSnapshot = result.snapshot
                realLoading = false
                if (!result.snapshot.linked) return@LaunchedEffect
            }
            EiosLoadResult.NotAuthenticated -> {
                realSnapshot = null
                realError = "Сессия истекла. Войдите снова."
                realLoading = false
                return@LaunchedEffect
            }
            is EiosLoadResult.Error -> {
                if (realSnapshot == null) realError = result.message
                realLoading = false
                return@LaunchedEffect
            }
        }
        // Stage 2: load tasks + rooms right after grades for the urgent card.
        tasksStageLoading = true
        eiosRepository.loadTasksAndRoomsStage()?.let { realSnapshot = it }
        tasksStageLoading = false
        // Stage 3: gently warm courses & chat in background without blocking grades.
        coursesStageLoading = true
        eiosRepository.loadCoursesStage()?.let { realSnapshot = it }
        coursesStageLoading = false
        delay(250L)
        chatStageLoading = true
        eiosRepository.loadChatThreadsStage(sync = force)?.let { realSnapshot = it }
        chatStageLoading = false
    }

    LaunchedEffect(useRealData, chatRefreshKey) {
        if (!useRealData || chatRefreshKey == 0) return@LaunchedEffect
        chatStageLoading = true
        eiosRepository.loadChatThreadsStage(sync = true)?.let { realSnapshot = it }
        chatStageLoading = false
    }

    fun selectTab(target: EiosTab) {
        scope.launch {
            if (animationsEnabled) pagerState.animateScrollToPage(target.ordinal)
            else pagerState.scrollToPage(target.ordinal)
        }
    }

    var lastHapticPage by remember { mutableIntStateOf(0) }
    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage != lastHapticPage) {
            lastHapticPage = pagerState.settledPage
            haptics.tick()
        }
    }

    val openDemoPdf: (String) -> Unit = { displayName ->
        viewerSource = MaterialSource.Asset(
            path = "demo/lecture_04.pdf",
            displayName = displayName,
            mimeType = "application/pdf",
        )
    }

    val isGraphite = colors.accent == ru.zifra42.app.core.designsystem.GraphiteDark.accent ||
        colors.accent == ru.zifra42.app.core.designsystem.GraphiteLight.accent
    val topGlowEndPx = with(LocalDensity.current) { 200.dp.toPx() }
    val glowColor = if (isGraphite) Color.Transparent else colors.scheduleAccent.copy(alpha = 0.08f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .drawWithCache {
                val glowBrush = if (glowColor.alpha > 0f) {
                    Brush.verticalGradient(colors = listOf(glowColor, Color.Transparent), endY = topGlowEndPx)
                } else {
                    null
                }
                onDrawBehind { if (glowBrush != null) drawRect(glowBrush) }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(
                start = ZifraSpacing.screenHorizontal,
                end = ZifraSpacing.screenHorizontal,
                top = ZifraSpacing.md,
                bottom = ZifraSpacing.xxl,
            ),
            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
        ) {
            item(key = "title", contentType = "title") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ЭИОС", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                            if (isDemo) {
                                Spacer(Modifier.width(ZifraSpacing.sm))
                                Box(
                                    modifier = Modifier
                                        .clip(ZifraShapes.tiny)
                                        .background(colors.scheduleAccent.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        "демо",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.scheduleAccent,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        Text(
                            text = when {
                                isDemo -> "Примеры данных, курсов и материалов"
                                realSnapshot?.group != null -> "Журнал · ${realSnapshot?.group}"
                                else -> "Учёба, задания и материалы"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    if (useRealData) {
                        ZifraToolbarButton(
                            icon = ZifraIcons.Refresh,
                            contentDescription = "Обновить данные ЭИОС",
                            onClick = { if (!realLoading) realRefreshKey += 1 },
                            tint = colors.textSecondary,
                        )
                    }
                }
            }
            if (!isDemo && !useRealData) {
                item(key = "locked", contentType = "locked") {
                    ZifraEmptyState(
                        icon = ZifraIcons.Lock,
                        title = if (isAuthenticated) "ЭИОС пока не привязан" else "Войдите для доступа к ЭИОС",
                        message = "Оценки, задания, курсы и чат появятся после входа через аккаунт ЭИОС или Telegram-бота.",
                        actionLabel = "Войти в аккаунт",
                        onAction = onOpenAuth,
                    )
                }
            } else if (useRealData && realLoading && realSnapshot == null) {
                item(key = "real-loading", contentType = "real-loading") {
                    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
                        repeat(3) {
                            ZifraCard {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp)
                                        .background(colors.surfaceSelected.copy(alpha = 0.4f)),
                                )
                            }
                        }
                    }
                }
            } else if (useRealData && realError != null && realSnapshot == null) {
                item(key = "real-error", contentType = "real-error") {
                    ZifraEmptyState(
                        icon = ZifraIcons.Warning,
                        title = "Не удалось загрузить ЭИОС",
                        message = realError ?: "Проверьте соединение и повторите.",
                        actionLabel = "Повторить",
                        onAction = { realRefreshKey += 1 },
                    )
                }
            } else if (useRealData && realSnapshot?.linked == false) {
                item(key = "real-unlinked", contentType = "real-unlinked") {
                    ZifraEmptyState(
                        icon = ZifraIcons.Lock,
                        title = "ЭИОС пока не привязан",
                        message = "Привяжите логин и пароль ЭИОС, чтобы видеть оценки, задания, курсы и чаты.",
                        actionLabel = "Войти в ЭИОС",
                        onAction = onOpenAuth,
                    )
                }
            } else {
                item(key = "tabs", contentType = "tabs") {
                    val unreadTotal = realSnapshot?.threads?.sumOf { it.unread.coerceAtLeast(0) } ?: 0
                    val pendingTasksCount = realSnapshot?.tasks?.count {
                        !it.completed && (it.bucket == EiosTaskBucket.OVERDUE || it.bucket == EiosTaskBucket.SOON)
                    } ?: 0
                    val tabLabel: (EiosTab) -> String = { item ->
                        when {
                            item == EiosTab.TASKS && pendingTasksCount > 0 -> "${item.label} · $pendingTasksCount"
                            item == EiosTab.CHAT && unreadTotal > 0 -> "${item.label} · $unreadTotal"
                            else -> item.label
                        }
                    }
                    if (largeText) {
                        ScrollableChipRow(
                            options = EiosTab.entries,
                            selected = tab,
                            label = tabLabel,
                            onSelect = ::selectTab,
                        )
                    } else {
                        ZifraSegmentedControl(
                            options = EiosTab.entries,
                            selected = tab,
                            label = tabLabel,
                            onSelect = ::selectTab,
                            modifier = Modifier.fillMaxWidth(),
                            continuousPositionProvider = {
                                (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                                    .coerceIn(0f, EiosTab.entries.lastIndex.toFloat())
                            },
                        )
                    }
                }
                item(key = "tab-content", contentType = "tab-content") {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth(),
                    ) { page ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                        ) {
                            val snap = realSnapshot
                            if (snap != null) {
                                when (EiosTab.entries[page]) {
                                    EiosTab.GRADES -> RealGradesSection(
                                        snapshot = snap,
                                        onOpenTasks = { selectTab(EiosTab.TASKS) },
                                        onTaskClick = { activeRealTask = it },
                                        onMessageTeacher = { teacher ->
                                            pendingTeacherQuery = teacher
                                            selectTab(EiosTab.CHAT)
                                        },
                                    )
                                    EiosTab.TASKS -> {
                                        if (tasksStageLoading && snap.tasks.isEmpty() && snap.rooms.isEmpty()) {
                                            StageInlineLoader("Загрузка заданий и комнат...")
                                        }
                                        RealTasksSection(
                                            snapshot = snap,
                                            filter = taskFilter,
                                            onFilterChange = { taskFilter = it },
                                            onTaskClick = { activeRealTask = it },
                                            onRoomClick = { activeRealRoom = it },
                                        )
                                    }
                                    EiosTab.COURSES -> {
                                        if (coursesStageLoading && snap.courses.isEmpty()) {
                                            StageInlineLoader("Загрузка онлайн-курсов...")
                                        }
                                        RealCoursesSection(snap, onCourseClick = { activeRealCourse = it })
                                    }
                                    EiosTab.CHAT -> RealChatSection(
                                        snapshot = snap,
                                        repository = eiosRepository,
                                        loadingThreads = chatStageLoading,
                                        initialPeerQuery = pendingTeacherQuery,
                                        onConsumeInitialPeerQuery = { pendingTeacherQuery = null },
                                        onRefreshThreads = { chatRefreshKey += 1 },
                                        onThreadClick = { activeRealThread = it },
                                    )
                                }
                            } else {
                                when (EiosTab.entries[page]) {
                                    EiosTab.GRADES -> GradesSection(onOpenTasks = { selectTab(EiosTab.TASKS) })
                                    EiosTab.TASKS -> TasksSection(taskFilter) { taskFilter = it }
                                    EiosTab.COURSES -> CoursesSection(onOpenMaterial = openDemoPdf)
                                    EiosTab.CHAT -> ChatSection(onOpenChat = { activeChat = it })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeChat?.let { chat ->
        ZifraBottomSheet(onDismissRequest = { activeChat = null }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(chat.title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text("Демо-переписка (только чтение)", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
                ZifraIconButton(
                    icon = ZifraIcons.Close,
                    contentDescription = "Закрыть чат",
                    onClick = { activeChat = null },
                    tint = colors.textSecondary,
                )
            }
            Spacer(Modifier.height(ZifraSpacing.md))
            Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                chat.messages.forEach { msg ->
                    ChatBubble(
                        text = if (msg.isMine) msg.text else "${msg.sender}: ${msg.text}",
                        timeLabel = msg.time,
                        isMine = msg.isMine,
                    )
                    if (msg.attachmentName != null) {
                        AttachmentPreview(
                            fileName = msg.attachmentName,
                            meta = "203 КБ · PDF",
                            onClick = {
                                openDemoPdf(msg.attachmentName)
                            },
                        )
                    }
                }
            }
        }
    }

    val activeRepo = eiosRepository
    if (activeRepo != null) {
        activeRealThread?.let { thread ->
            RealChatDialog(
                thread = thread,
                repository = activeRepo,
                onOpenAttachment = openRemoteAttachment,
                onDismiss = {
                    activeRealThread = null
                    realRefreshKey += 1
                },
            )
        }
        activeRealTask?.let { task ->
            RealTaskSheet(
                task = task,
                repository = activeRepo,
                onOpenAttachment = openRemoteAttachment,
                onSubmitted = { realRefreshKey += 1 },
                onDismiss = { activeRealTask = null },
            )
        }
        activeRealCourse?.let { course ->
            RealCourseSheet(
                course = course,
                repository = activeRepo,
                onOpenAttachment = openRemoteAttachment,
                onProgressChanged = { realRefreshKey += 1 },
                onDismiss = { activeRealCourse = null },
            )
        }
        activeRealRoom?.let { room ->
            RealRoomPostsDialog(
                room = room,
                repository = activeRepo,
                onOpenAttachment = openRemoteAttachment,
                onSubmitted = { realRefreshKey += 1 },
                onDismiss = { activeRealRoom = null },
            )
        }
    }

    viewerSource?.let { source ->
        MaterialViewerDialog(
            source = source,
            onDismiss = { viewerSource = null },
        )
    }
}

@Composable
private fun <T> ScrollableChipRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    val colors = LocalZifraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
    ) {
        options.forEach { option ->
            val active = option == selected
            Surface(
                onClick = { if (!active) onSelect(option) },
                shape = ZifraShapes.control,
                color = if (active) colors.surfaceSelected else colors.surface,
                border = BorderStroke(1.dp, if (active) colors.scheduleAccent.copy(alpha = 0.6f) else colors.border),
            ) {
                Text(
                    text = label(option),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) colors.textPrimary else colors.textSecondary,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun EiosUrgentTaskCard(
    eyebrow: String,
    subjectMeta: String,
    title: String,
    dueLabel: String,
    dueTone: Color,
    trailingActionLabel: String?,
    onTrailingAction: (() -> Unit)?,
    onClick: () -> Unit,
) {
    val colors = LocalZifraColors.current
    val borderBrush = remember(dueTone, colors.border, colors.isLight) {
        Brush.verticalGradient(
            colors = listOf(
                dueTone.copy(alpha = if (colors.isLight) 0.28f else 0.34f),
                colors.border,
            ),
        )
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = ZifraShapes.card,
        color = lerp(colors.surface, dueTone, if (colors.isLight) 0.04f else 0.06f),
        border = BorderStroke(1.dp, borderBrush),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val barW = 3.dp.toPx()
                    val vPad = 14.dp.toPx()
                    val barR = CornerRadius(barW / 2f, barW / 2f)
                    onDrawBehind {
                        val barH = (size.height - vPad * 2f).coerceAtLeast(12f)
                        drawRoundRect(
                            color = dueTone,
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
                    .padding(start = 16.dp, end = 14.dp, top = 13.dp, bottom = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(dueTone.copy(alpha = 0.14f))
                        .border(1.dp, dueTone.copy(alpha = 0.26f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ZifraIcons.Task,
                        contentDescription = null,
                        tint = dueTone,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = eyebrow,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (trailingActionLabel != null && onTrailingAction != null) {
                            Text(
                                text = trailingActionLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.scheduleAccent,
                                modifier = Modifier
                                    .clip(ZifraShapes.tiny)
                                    .clickable(onClick = onTrailingAction)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        } else {
                            Icon(
                                imageVector = ZifraIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Text(
                        text = subjectMeta,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                    ) {
                        Text(
                            text = title,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .clip(ZifraShapes.tiny)
                                .background(dueTone.copy(alpha = 0.14f))
                                .border(1.dp, dueTone.copy(alpha = 0.28f), ZifraShapes.tiny)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = dueLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = dueTone,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EiosKpiHeroCard(
    gpaText: String,
    gpaNumeric: Double,
    gpaProgress: Float,
    attendancePct: Int,
    missedHours: Int,
    subjectsCount: Int,
    groupRank: Int? = null,
    groupTotal: Int? = null,
) {
    val colors = LocalZifraColors.current
    val attendanceColor = when {
        attendancePct >= 85 -> colors.success
        attendancePct >= 70 -> colors.warning
        else -> colors.error
    }
    val gpaBadgeLabel = if (gpaNumeric >= 4.5) "Отлично" else "Цель 4,50"
    val gpaBadgeTone = if (gpaNumeric >= 4.5) colors.success else colors.scheduleAccent
    val heroBorder = remember(colors.isLight, colors.border) {
        Brush.verticalGradient(
            colors = listOf(
                if (colors.isLight) colors.border else Color.White.copy(alpha = 0.11f),
                colors.border,
            ),
        )
    }
    val clampedGpa = gpaProgress.coerceIn(0.04f, 1f)
    val clampedAtt = (attendancePct / 100f).coerceIn(0.04f, 1f)
    val trackColor = colors.surfaceSelected
    val markerColor = colors.textSecondary.copy(alpha = 0.55f)
    val gpaFillStart = gpaBadgeTone.copy(alpha = 0.72f)
    val gpaFillEnd = gpaBadgeTone

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ZifraShapes.card,
        color = colors.surface,
        border = BorderStroke(1.dp, heroBorder),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.lg),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Средний балл",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .clip(ZifraShapes.tiny)
                            .background(gpaBadgeTone.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = gpaBadgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = gpaBadgeTone,
                            maxLines = 1,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = gpaText,
                        style = ZifraTypography.tabular(MaterialTheme.typography.headlineLarge),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "из 5,0",
                        modifier = Modifier.padding(bottom = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .drawWithCache {
                            val r = CornerRadius(size.height / 2f, size.height / 2f)
                            val fillBrush = Brush.horizontalGradient(listOf(gpaFillStart, gpaFillEnd))
                            val targetX = size.width * (4.5f / 5.0f)
                            val dash = PathEffect.dashPathEffect(floatArrayOf(3f, 3f), 0f)
                            onDrawBehind {
                                drawRoundRect(color = trackColor, size = size, cornerRadius = r)
                                drawRoundRect(
                                    brush = fillBrush,
                                    size = Size(size.width * clampedGpa, size.height),
                                    cornerRadius = r,
                                )
                                drawLine(
                                    color = markerColor,
                                    start = Offset(targetX, -1.dp.toPx()),
                                    end = Offset(targetX, size.height + 1.dp.toPx()),
                                    strokeWidth = 1.5.dp.toPx(),
                                    pathEffect = dash,
                                )
                            }
                        },
                )
                if (groupRank != null && groupTotal != null) {
                    Text(
                        text = "Место в группе: $groupRank из $groupTotal",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
            VerticalDivider(modifier = Modifier.height(78.dp), color = colors.divider)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Посещаемость",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
                Text(
                    text = "$attendancePct%",
                    style = ZifraTypography.tabular(MaterialTheme.typography.headlineLarge),
                    color = attendanceColor,
                    fontWeight = FontWeight.Bold,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(ZifraShapes.full)
                        .background(trackColor),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                scaleX = clampedAtt
                            }
                            .clip(ZifraShapes.full)
                            .background(attendanceColor),
                    )
                }
                Text(
                    text = "$missedHours ч проп. · $subjectsCount предм.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun GradeMarkPill(label: String, modifier: Modifier = Modifier) {
    val colors = LocalZifraColors.current
    val tone = singleMarkColor(label, colors)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 28.dp)
            .clip(ZifraShapes.tiny)
            .background(tone.copy(alpha = 0.15f))
            .border(1.dp, tone.copy(alpha = 0.32f), ZifraShapes.tiny)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontWeight = FontWeight.Bold),
            color = tone,
            maxLines = 1,
        )
    }
}

@Composable
private fun GradesSection(onOpenTasks: () -> Unit) {
    val colors = LocalZifraColors.current
    var selectedDemoSubject by rememberSaveable { mutableStateOf<String?>(null) }
    val demoEiosGrades = remember {
        demoGrades.map { g ->
            EiosGrade(
                subject = g.subject,
                teacher = g.teacher,
                average = g.average,
                latest = g.latest?.toString(),
                missedHours = g.missedHours,
                history = g.history.map(Int::toString),
                numericAverage = g.average.replace(',', '.').toDoubleOrNull(),
            )
        }
    }
    val demoRecentGrades = remember {
        listOf(
            EiosRecentGrade("Высшая математика", "Контрольная", "5", 5.0, "2026-12-23", "23 дек", "23 декабря", "Волкова М.С.", true),
            EiosRecentGrade("Основы проектирования баз данных", "Практическая № 4", "5", 5.0, "2026-12-21", "21 дек", "21 декабря", "Лебедев И.А.", false),
            EiosRecentGrade("Разработка программных модулей", "Лабораторная № 2", "4", 4.0, "2026-12-19", "19 дек", "19 декабря", "Романова Е.П.", false),
            EiosRecentGrade("Высшая математика", "Семинар", "5", 5.0, "2026-12-17", "17 дек", "17 декабря", "Волкова М.С.", false),
            EiosRecentGrade("Разработка программных модулей", "Опрос", "5", 5.0, "2026-12-15", "15 дек", "15 декабря", "Романова Е.П.", false),
        )
    }

    EiosUrgentTaskCard(
        eyebrow = "Что делать сегодня",
        subjectMeta = "Компьютерные сети · Задание",
        title = "Отчёт по лабораторной",
        dueLabel = "сегодня",
        dueTone = colors.scheduleAccent,
        trailingActionLabel = null,
        onTrailingAction = null,
        onClick = onOpenTasks,
    )

    EiosKpiHeroCard(
        gpaText = "4,47",
        gpaNumeric = 4.47,
        gpaProgress = 0.894f,
        attendancePct = 92,
        missedHours = 4,
        subjectsCount = demoGrades.size,
    )

    EiosAnalyticsCard(
        grades = demoEiosGrades,
        recentGrades = demoRecentGrades,
        selectedSubject = selectedDemoSubject,
        onSelectSubject = { subject ->
            selectedDemoSubject = if (selectedDemoSubject == subject) null else subject
        },
    )

    demoGrades.forEach { grade ->
        val numericAvg = grade.average.replace(',', '.').toDoubleOrNull() ?: 0.0
        val gradeColor = subjectGpaColor(numericAvg, colors)
        val isSelected = selectedDemoSubject == grade.subject
        Surface(
            onClick = { selectedDemoSubject = if (isSelected) null else grade.subject },
            modifier = Modifier
                .fillMaxWidth()
                .semantics { stateDescription = "Средний балл ${grade.average}" },
            shape = ZifraShapes.card,
            color = if (isSelected) lerp(colors.surface, colors.scheduleAccent, 0.08f) else colors.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (isSelected) colors.scheduleAccent.copy(alpha = 0.45f) else colors.border,
            ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                ) {
                    if (maxWidth < 220.dp * LocalDensity.current.fontScale) {
                        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                            GradeSubject(grade)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(ZifraSpacing.xs),
                            ) {
                                Text("Средний балл ${grade.average}", style = MaterialTheme.typography.labelLarge, color = gradeColor)
                                grade.latest?.let {
                                    Text("посл. $it", style = MaterialTheme.typography.labelLarge, color = gradeColor)
                                }
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                        ) {
                            GradeSubject(grade, Modifier.weight(1f))
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 56.dp)
                                        .clip(ZifraShapes.control)
                                        .background(gradeColor.copy(alpha = 0.14f))
                                        .border(1.dp, gradeColor.copy(alpha = 0.30f), ZifraShapes.control)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = grade.average,
                                        style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium),
                                        color = gradeColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                grade.latest?.let { latest ->
                                    Text(
                                        text = "посл. $latest",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(colors.surfaceElevated),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                scaleX = (numericAvg / 5.0).toFloat().coerceIn(0.04f, 1f)
                            }
                            .background(gradeColor.copy(alpha = 0.78f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun GradeSubject(grade: DemoGrade, modifier: Modifier = Modifier) {
    val colors = LocalZifraColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = grade.subject,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
        )
        Text(
            text = if (grade.missedHours > 0) "${grade.teacher} · ${grade.missedHours} ч проп." else grade.teacher,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
        if (grade.history.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                grade.history.forEach { mark ->
                    GradeMarkPill(mark.toString())
                }
            }
        }
    }
}

@Composable
private fun TasksSection(
    filter: TaskFilter,
    onFilterChange: (TaskFilter) -> Unit,
) {
    ScrollableChipRow(
        options = TaskFilter.entries,
        selected = filter,
        label = { it.label },
        onSelect = onFilterChange,
    )
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val visible = if (filter == TaskFilter.ALL) demoTasks else demoTasks.filter { it.status == filter }
    AnimatedContent(
        targetState = Pair(filter, visible),
        transitionSpec = {
            if (!animationsEnabled) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (fadeIn(tween(180)) + slideInVertically(ZifraMotion.settle()) { it / 12 }) togetherWith
                    fadeOut(tween(110))
            }
        },
        label = "eiosTaskFilter",
    ) { (_, list) ->
        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
            if (list.isEmpty()) {
                ZifraEmptyState(
                    icon = ZifraIcons.Task,
                    title = "Заданий нет",
                    message = "В этой выборке пока ничего нет. Выберите другой фильтр.",
                )
            } else {
                list.forEach { task ->
                    val colors = LocalZifraColors.current
                    ZifraCard {
                        Column(modifier = Modifier.padding(ZifraSpacing.lg), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = task.title.replace("№ ", "№\u00A0"),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(task.subject, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(ZifraSpacing.xs),
                            ) {
                                Text(task.due, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                Text(
                                    when (task.status) {
                                        TaskFilter.SOON -> "Скоро"
                                        TaskFilter.OVERDUE -> "Просрочено"
                                        TaskFilter.ACTIVE -> "Активно"
                                        TaskFilter.ALL -> task.due
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (task.status) {
                                        TaskFilter.OVERDUE -> colors.error
                                        TaskFilter.SOON -> colors.warning
                                        else -> colors.scheduleAccent
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoursesSection(onOpenMaterial: (String) -> Unit) {
    demoCourses.forEach { course ->
        val colors = LocalZifraColors.current
        val interaction = remember { MutableInteractionSource() }
        Surface(
            onClick = { onOpenMaterial(course.sampleFile) },
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().zifraPressScale(interaction, pressedScale = 0.982f),
            shape = ZifraShapes.card,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Column(modifier = Modifier.padding(ZifraSpacing.lg), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        course.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${(course.progress * 100).toInt()}%",
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge),
                        color = colors.scheduleAccent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(course.meta, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(ZifraShapes.full)
                        .background(colors.surfaceSelected),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                scaleX = course.progress
                            }
                            .clip(ZifraShapes.full)
                            .background(colors.scheduleAccent),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(ZifraIcons.Eios, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                    Text(
                        text = "Открыть пример материала (${course.sampleFile})",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.scheduleAccent,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatSection(onOpenChat: (DemoChat) -> Unit) {
    val colors = LocalZifraColors.current
    if (demoChats.isEmpty()) return
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ZifraShapes.card,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            demoChats.forEachIndexed { index, chat ->
                val interaction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(interactionSource = interaction, indication = null) { onOpenChat(chat) }
                        .zifraPressScale(interaction, pressedScale = 0.99f)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ContactAvatar(initials = chat.initials, seed = chat.title, size = 46.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = chat.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = chat.time,
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 11.sp),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = chat.preview,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (chat.unread > 0) {
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                                        .clip(CircleShape)
                                        .background(colors.scheduleAccent)
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        chat.unread.toString(),
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 11.sp),
                                        color = colors.onAccent,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
                if (index < demoChats.lastIndex) {
                    HorizontalDivider(
                        color = colors.divider,
                        modifier = Modifier.padding(start = 72.dp),
                    )
                }
            }
        }
    }
}

private enum class GradesSubTab(val label: String) {
    ALL("Все"),
    ATTENDANCE("Пропуски"),
    DEBTS("Долги"),
}

private enum class SubjectSortMode(val label: String) {
    DEFAULT("По баллу"),
    MISSED("По пропускам"),
    NAME("А-Я"),
}

@Composable
private fun StageInlineLoader(label: String) {
    val colors = LocalZifraColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ZifraShapes.small,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = colors.scheduleAccent,
            )
            Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}

@Composable
private fun CompactSearchBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ZifraShapes.control,
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = ZifraIcons.Search,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.scheduleAccent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) {
                Icon(
                    imageVector = ZifraIcons.Close,
                    contentDescription = "Очистить поиск",
                    tint = colors.textSecondary,
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .clickable { onValueChange("") },
                )
            }
        }
    }
}

private fun subjectGpaColor(avg: Double?, colors: ZifraColorTokens): Color = when {
    avg == null || avg <= 0.0 -> colors.textSecondary
    avg >= 4.5 -> colors.success
    avg >= 3.5 -> colors.scheduleAccent
    avg >= 2.5 -> colors.warning
    else -> colors.error
}

private fun singleMarkColor(label: String, colors: ZifraColorTokens): Color {
    if (label == "Незачёт") return colors.error
    if (label == "Зачёт") return colors.success
    val n = label.replace(',', '.').toDoubleOrNull() ?: return colors.textSecondary
    return when {
        n >= 4.5 -> colors.success
        n >= 3.5 -> colors.scheduleAccent
        n >= 2.5 -> colors.warning
        else -> colors.error
    }
}

@Composable
private fun RealGradesSection(
    snapshot: EiosSnapshot,
    onOpenTasks: () -> Unit,
    onTaskClick: (EiosTask) -> Unit,
    onMessageTeacher: (String) -> Unit = {},
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    var subTab by rememberSaveable { mutableStateOf(GradesSubTab.ALL) }
    var sortMode by rememberSaveable { mutableStateOf(SubjectSortMode.DEFAULT) }
    var subjectSearch by rememberSaveable { mutableStateOf("") }
    var expandedSubject by rememberSaveable { mutableStateOf<String?>(null) }
    var showHistorySheet by remember { mutableStateOf(false) }

    val urgentTask = remember(snapshot.tasks) {
        snapshot.tasks
            .filter { !it.completed }
            .sortedWith(
                compareBy<EiosTask>(
                    {
                        when (it.bucket) {
                            EiosTaskBucket.OVERDUE -> 0
                            EiosTaskBucket.SOON -> 1
                            EiosTaskBucket.ACTIVE -> 2
                        }
                    },
                    { if (it.dueLabel.contains("Без срока", ignoreCase = true)) 1 else 0 },
                ),
            )
            .firstOrNull()
    }
    if (urgentTask != null) {
        val dueTone = when (urgentTask.bucket) {
            EiosTaskBucket.OVERDUE -> colors.error
            EiosTaskBucket.SOON -> colors.warning
            EiosTaskBucket.ACTIVE -> colors.scheduleAccent
        }
        EiosUrgentTaskCard(
            eyebrow = "Что делать сегодня",
            subjectMeta = urgentTask.subject,
            title = resolveReadableTaskTitle(urgentTask.title, urgentTask.description, urgentTask.subject),
            dueLabel = urgentTask.dueLabel,
            dueTone = dueTone,
            trailingActionLabel = "Все задания",
            onTrailingAction = onOpenTasks,
            onClick = { onTaskClick(urgentTask) },
        )
    }

    EiosKpiHeroCard(
        gpaText = snapshot.gpa,
        gpaNumeric = snapshot.gpa.replace(',', '.').toDoubleOrNull() ?: 0.0,
        gpaProgress = snapshot.gpaProgress,
        attendancePct = snapshot.attendancePct,
        missedHours = snapshot.missedHours,
        subjectsCount = snapshot.grades.size,
        groupRank = snapshot.groupRank,
        groupTotal = snapshot.groupTotal,
    )

    if (snapshot.recentGrades.isNotEmpty()) {
        RecentGradesCard(
            grades = snapshot.recentGrades,
            onOpenAll = { showHistorySheet = true },
        )
    }

    if (snapshot.grades.isEmpty()) {
        ZifraEmptyState(
            icon = ZifraIcons.Eios,
            title = "Оценок пока нет",
            message = "Когда в журнале появятся оценки, они отобразятся здесь.",
        )
        return
    }

    EiosAnalyticsCard(
        grades = snapshot.grades,
        recentGrades = snapshot.recentGrades,
        selectedSubject = expandedSubject,
        onSelectSubject = { subject ->
            subTab = GradesSubTab.ALL
            expandedSubject = if (expandedSubject == subject) null else subject
        },
    )

    val debtCount = snapshot.debts.size.takeIf { it > 0 } ?: snapshot.grades.count { it.hasDebts }
    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Предметы",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${snapshot.grades.size} предм.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
        }
        ZifraSegmentedControl(
            options = GradesSubTab.entries,
            selected = subTab,
            label = { tab ->
                if (tab == GradesSubTab.DEBTS && debtCount > 0) "Долги · $debtCount" else tab.label
            },
            onSelect = { subTab = it },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    when (subTab) {
        GradesSubTab.ALL -> {
            if (snapshot.grades.size >= 4) {
                CompactSearchBox(
                    value = subjectSearch,
                    onValueChange = { subjectSearch = it },
                    placeholder = "Поиск по предмету или преподавателю",
                )
                ScrollableChipRow(
                    options = SubjectSortMode.entries,
                    selected = sortMode,
                    label = { it.label },
                    onSelect = { sortMode = it },
                )
            }
            val displayedGrades = remember(snapshot.grades, subjectSearch, sortMode) {
                val q = subjectSearch.trim()
                val filtered = if (q.isEmpty()) {
                    snapshot.grades
                } else {
                    snapshot.grades.filter {
                        it.subject.contains(q, ignoreCase = true) ||
                            it.teacher.contains(q, ignoreCase = true)
                    }
                }
                when (sortMode) {
                    SubjectSortMode.DEFAULT -> filtered.sortedByDescending { it.numericAverage ?: -1.0 }
                    SubjectSortMode.MISSED -> filtered.sortedByDescending { it.missedHours }
                    SubjectSortMode.NAME -> filtered.sortedBy { it.subject.lowercase() }
                }
            }
            if (displayedGrades.isEmpty()) {
                ZifraEmptyState(
                    icon = ZifraIcons.Search,
                    title = "Ничего не найдено",
                    message = "Попробуйте изменить запрос поиска.",
                )
            } else {
                displayedGrades.forEach { grade ->
                    val expanded = expandedSubject == grade.subject
                    ExpandableSubjectCard(
                        grade = grade,
                        expanded = expanded,
                        animationsEnabled = animationsEnabled,
                        onToggle = {
                            expandedSubject = if (expanded) null else grade.subject
                        },
                        onMessageTeacher = if (grade.teacher.isNotBlank()) {
                            { onMessageTeacher(grade.teacher) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
        GradesSubTab.ATTENDANCE -> {
            val sorted = remember(snapshot.grades) {
                snapshot.grades.sortedByDescending { it.missedHours }
            }
            if (sorted.all { it.missedHours == 0 }) {
                ZifraEmptyState(
                    icon = ZifraIcons.Done,
                    title = "Пропусков нет",
                    message = "По всем дисциплинам нет отмеченных пропусков.",
                )
            } else {
                ZifraCard {
                    Column {
                        sorted.forEachIndexed { idx, grade ->
                            val missTone = when {
                                grade.missedHours >= 20 -> colors.error
                                grade.missedHours >= 8 -> colors.warning
                                else -> colors.textSecondary
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ZifraSpacing.lg, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        grade.subject,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (grade.teacher.isNotBlank()) {
                                        Text(grade.teacher, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(ZifraShapes.control)
                                        .background(missTone.copy(alpha = 0.14f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = "${grade.missedHours} ч",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge).copy(fontWeight = FontWeight.Bold),
                                        color = missTone,
                                    )
                                }
                            }
                            if (idx != sorted.lastIndex) {
                                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            }
                        }
                    }
                }
            }
        }
        GradesSubTab.DEBTS -> {
            val fallbackDebts = remember(snapshot.grades) { snapshot.grades.filter { it.hasDebts } }
            if (snapshot.debts.isEmpty() && fallbackDebts.isEmpty()) {
                ZifraEmptyState(
                    icon = ZifraIcons.Done,
                    title = "Долгов нет",
                    message = "Академических задолженностей в журнале не найдено.",
                )
            } else {
                snapshot.debts.forEach { debt ->
                    ZifraCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(debt.subject, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                            Text(debt.title, style = MaterialTheme.typography.bodySmall, color = colors.error)
                            if (debt.reason.isNotBlank()) {
                                Text(debt.reason, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            }
                        }
                    }
                }
                if (snapshot.debts.isEmpty()) {
                    fallbackDebts.forEach { grade ->
                        ZifraCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(grade.subject, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text("Есть академическая задолженность", style = MaterialTheme.typography.bodySmall, color = colors.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        AllGradesHistorySheet(
            grades = snapshot.recentGrades,
            onDismiss = { showHistorySheet = false },
        )
    }
}

@Composable
private fun RecentGradesCard(
    grades: List<EiosRecentGrade>,
    onOpenAll: () -> Unit,
) {
    val colors = LocalZifraColors.current
    val preview = grades.take(3)
    ZifraCard {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenAll)
                    .padding(horizontal = ZifraSpacing.lg, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Последние оценки",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Вся история",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.scheduleAccent,
                )
                Icon(
                    imageVector = ZifraIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.scheduleAccent,
                    modifier = Modifier.size(16.dp),
                )
            }
            HorizontalDivider(color = colors.divider)
            preview.forEachIndexed { idx, mark ->
                val tone = singleMarkColor(mark.grade, colors)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ZifraSpacing.lg, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                ) {
                    Text(
                        text = mark.dateShort,
                        modifier = Modifier.width(52.dp),
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = mark.type.ifBlank { mark.subject },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (mark.type.isNotBlank()) {
                            Text(
                                text = mark.subject,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 34.dp)
                            .clip(ZifraShapes.tiny)
                            .background(tone.copy(alpha = 0.14f))
                            .border(1.dp, tone.copy(alpha = 0.3f), ZifraShapes.tiny)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = mark.grade,
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge).copy(fontWeight = FontWeight.Bold),
                            color = tone,
                        )
                    }
                }
                if (idx != preview.lastIndex) {
                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                }
            }
        }
    }
}

@Composable
private fun AllGradesHistorySheet(
    grades: List<EiosRecentGrade>,
    onDismiss: () -> Unit,
) {
    val colors = LocalZifraColors.current
    val grouped = remember(grades) { grades.groupBy { it.dateLabel } }
    ZifraBottomSheet(onDismissRequest = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Последние оценки",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            ZifraToolbarButton(
                icon = ZifraIcons.Close,
                contentDescription = "Закрыть историю оценок",
                onClick = onDismiss,
            )
        }
        Spacer(Modifier.height(ZifraSpacing.sm))
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
        ) {
            grouped.forEach { (dateLabel, entries) ->
                item(key = dateLabel) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                        )
                        entries.forEach { mark ->
                            val tone = singleMarkColor(mark.grade, colors)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = ZifraShapes.small,
                                color = colors.surfaceElevated,
                                border = BorderStroke(1.dp, colors.border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = mark.subject,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary,
                                        )
                                        val meta = listOfNotNull(
                                            mark.type.takeIf(String::isNotBlank),
                                            mark.teacher.takeIf(String::isNotBlank),
                                        ).joinToString(" · ")
                                        if (meta.isNotEmpty()) {
                                            Text(meta, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(ZifraShapes.tiny)
                                            .background(tone.copy(alpha = 0.14f))
                                            .padding(horizontal = 9.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = mark.grade,
                                            style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge).copy(fontWeight = FontWeight.Bold),
                                            color = tone,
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
}

@Composable
private fun ExpandableSubjectCard(
    grade: EiosGrade,
    expanded: Boolean,
    animationsEnabled: Boolean,
    onToggle: () -> Unit,
    onMessageTeacher: (() -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    val gradeColor = subjectGpaColor(grade.numericAverage, colors)
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (animationsEnabled) ZifraMotion.settle() else snap(),
        label = "subjectChevron",
    )
    ZifraCard {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onToggle)
                    .padding(horizontal = ZifraSpacing.lg, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = grade.subject,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!expanded && grade.history.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            grade.history.takeLast(5).forEach { mark ->
                                GradeMarkPill(mark)
                            }
                            if (grade.missedHours > 0) {
                                Text(
                                    text = "${grade.missedHours} ч проп.",
                                    modifier = Modifier.align(Alignment.CenterVertically).padding(start = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (grade.missedHours > 10) colors.warning else colors.textSecondary,
                                )
                            }
                        }
                    } else if (!expanded && grade.missedHours > 0) {
                        Text(
                            text = "${grade.missedHours} ч проп.",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (grade.missedHours > 10) colors.warning else colors.textSecondary,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 50.dp)
                        .clip(ZifraShapes.control)
                        .background(gradeColor.copy(alpha = 0.14f))
                        .border(1.dp, gradeColor.copy(alpha = 0.30f), ZifraShapes.control)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = grade.average,
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge).copy(fontWeight = FontWeight.Bold),
                        color = gradeColor,
                    )
                }
                Icon(
                    imageVector = ZifraIcons.Expand,
                    contentDescription = if (expanded) "Свернуть предмет" else "Развернуть предмет",
                    tint = colors.textSecondary,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                )
            }
            if ((grade.numericAverage ?: 0.0) > 0.0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(colors.surfaceElevated),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                scaleX = ((grade.numericAverage ?: 0.0) / 5.0).toFloat().coerceIn(0.04f, 1f)
                            }
                            .background(gradeColor.copy(alpha = 0.78f)),
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (animationsEnabled) fadeIn() + expandVertically() else EnterTransition.None,
                exit = if (animationsEnabled) fadeOut() + shrinkVertically() else ExitTransition.None,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = ZifraSpacing.lg, end = ZifraSpacing.lg, bottom = ZifraSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                ) {
                    HorizontalDivider(color = colors.divider)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = grade.teacher.ifBlank { "Оценки" },
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Пропуски: ${grade.missedHours} ч",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (grade.missedHours > 10) colors.warning else colors.textSecondary,
                        )
                    }
                    if (grade.history.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            grade.history.forEach { mark ->
                                val tone = singleMarkColor(mark, colors)
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 30.dp)
                                        .clip(ZifraShapes.tiny)
                                        .background(tone.copy(alpha = 0.14f))
                                        .border(1.dp, tone.copy(alpha = 0.3f), ZifraShapes.tiny)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = mark,
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium).copy(fontWeight = FontWeight.Bold),
                                        color = tone,
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Пока нет оценок",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    DisciplineCalendarSection(marks = grade.marks)
                    val numericMarks = remember(grade) { numericMarksForGrade(grade) }
                    val fivesNeeded = remember(numericMarks) { computeFivesToTarget(numericMarks, target = 4.5) }
                    if (fivesNeeded != null || onMessageTeacher != null) {
                        HorizontalDivider(color = colors.divider)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                        ) {
                            if (fivesNeeded != null) {
                                Text(
                                    text = if (fivesNeeded == 0) {
                                        "Цель 4,50 достигнута"
                                    } else {
                                        "До 4,50: ещё ${formatFivesCountRu(fivesNeeded)}"
                                    },
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (fivesNeeded == 0) colors.success else colors.textSecondary,
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            if (onMessageTeacher != null) {
                                Surface(
                                    onClick = onMessageTeacher,
                                    shape = ZifraShapes.control,
                                    color = colors.scheduleAccent.copy(alpha = 0.14f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = ZifraIcons.Chat,
                                            contentDescription = null,
                                            tint = colors.scheduleAccent,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Написать",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.scheduleAccent,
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
}

private enum class RoomPostFilter(val label: String) {
    ALL("Все"),
    TO_SUBMIT("К сдаче"),
    WITH_DEADLINE("С дедлайном"),
    REVIEW("На проверке"),
    GRADED("С оценкой"),
}

@Composable
private fun RealTasksSection(
    snapshot: EiosSnapshot,
    filter: TaskFilter,
    onFilterChange: (TaskFilter) -> Unit,
    onTaskClick: (EiosTask) -> Unit,
    onRoomClick: (EiosRoom) -> Unit,
) {
    val colors = LocalZifraColors.current
    var roomQuery by rememberSaveable { mutableStateOf("") }

    if (!snapshot.tasksAvailable && snapshot.rooms.isEmpty()) {
        ZifraEmptyState(
            icon = ZifraIcons.Warning,
            title = "Задания временно недоступны",
            message = "Сервер ЭИОС не вернул список дедлайнов и комнат. Попробуйте обновить позже.",
        )
        return
    }
    if (snapshot.tasksAvailable) {
        ScrollableChipRow(
            options = TaskFilter.entries,
            selected = filter,
            label = { it.label },
            onSelect = onFilterChange,
        )
        val visible = snapshot.tasks.filter { task ->
            when (filter) {
                TaskFilter.ALL -> true
                TaskFilter.ACTIVE -> task.bucket == EiosTaskBucket.ACTIVE
                TaskFilter.SOON -> task.bucket == EiosTaskBucket.SOON
                TaskFilter.OVERDUE -> task.bucket == EiosTaskBucket.OVERDUE
            }
        }
        if (visible.isEmpty()) {
            ZifraEmptyState(
                icon = ZifraIcons.Task,
                title = "Срочных дедлайнов нет",
                message = "В выбранном фильтре пока нет активных дедлайнов. Все материалы предметов ниже.",
            )
        } else {
            visible.forEach { task ->
                val interaction = remember { MutableInteractionSource() }
                Surface(
                    onClick = { onTaskClick(task) },
                    interactionSource = interaction,
                    modifier = Modifier.fillMaxWidth().zifraPressScale(interaction, pressedScale = 0.985f),
                    shape = ZifraShapes.card,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(modifier = Modifier.padding(ZifraSpacing.lg), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = resolveReadableTaskTitle(task.title, task.description, task.subject),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(task.subject, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.xs),
                        ) {
                            Text(task.dueLabel, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(
                                text = when (task.bucket) {
                                    EiosTaskBucket.OVERDUE -> "Просрочено"
                                    EiosTaskBucket.SOON -> "Скоро"
                                    EiosTaskBucket.ACTIVE -> "Активно"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when (task.bucket) {
                                    EiosTaskBucket.OVERDUE -> colors.error
                                    EiosTaskBucket.SOON -> colors.warning
                                    EiosTaskBucket.ACTIVE -> colors.scheduleAccent
                                },
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }

    if (snapshot.rooms.isNotEmpty()) {
        Spacer(Modifier.height(ZifraSpacing.md))
        Text(
            text = "Комнаты и предметы (${snapshot.rooms.size})",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
        )
        ZifraTextField(
            value = roomQuery,
            onValueChange = { roomQuery = it },
            label = "Поиск предмета или преподавателя",
            singleLine = true,
        )
        val filteredRooms = remember(snapshot.rooms, roomQuery) {
            val q = roomQuery.trim().lowercase()
            if (q.isEmpty()) snapshot.rooms
            else snapshot.rooms.filter {
                it.subject.lowercase().contains(q) || it.teachers.lowercase().contains(q)
            }
        }
        if (filteredRooms.isEmpty()) {
            Text(
                text = "По запросу ничего не найдено.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        } else {
            filteredRooms.forEach { room ->
                val interaction = remember { MutableInteractionSource() }
                Surface(
                    onClick = { onRoomClick(room) },
                    interactionSource = interaction,
                    modifier = Modifier.fillMaxWidth().zifraPressScale(interaction, pressedScale = 0.985f),
                    shape = ZifraShapes.card,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = room.subject,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (room.teachers.isNotBlank()) {
                                Text(
                                    text = room.teachers,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (room.postsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(ZifraShapes.full)
                                    .background(colors.scheduleAccent.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "${room.postsCount}",
                                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontWeight = FontWeight.Bold),
                                    color = colors.scheduleAccent,
                                )
                            }
                        }
                        Icon(ZifraIcons.ChevronRight, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun RealRoomPostsDialog(
    room: EiosRoom,
    repository: EiosRepository,
    onOpenAttachment: (EiosAttachment) -> Unit,
    onSubmitted: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalZifraColors.current
    val scope = rememberCoroutineScope()
    var filter by rememberSaveable(room.id) { mutableStateOf(RoomPostFilter.ALL) }
    var loading by remember(room.id) { mutableStateOf(true) }
    var error by remember(room.id) { mutableStateOf<String?>(null) }
    var posts by remember(room.id) { mutableStateOf<List<EiosRoomPost>>(emptyList()) }
    var activePost by remember(room.id) { mutableStateOf<EiosRoomPost?>(null) }
    var reloadKey by remember(room.id) { mutableIntStateOf(0) }

    LaunchedEffect(room.id, reloadKey) {
        loading = true
        when (val res = repository.loadRoomPosts(room.id, force = reloadKey > 0)) {
            is EiosActionResult.Success -> {
                posts = res.value
                error = null
            }
            is EiosActionResult.Error -> error = res.message
        }
        loading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ZifraSpacing.screenHorizontal, vertical = ZifraSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
            ) {
                ZifraToolbarButton(
                    icon = ZifraIcons.ChevronLeft,
                    contentDescription = "Закрыть комнату",
                    onClick = onDismiss,
                    tint = colors.textPrimary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.subject,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (room.teachers.isNotBlank()) {
                        Text(
                            text = room.teachers,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                ZifraToolbarButton(
                    icon = ZifraIcons.Refresh,
                    contentDescription = "Обновить комнату",
                    onClick = { if (!loading) reloadKey += 1 },
                )
            }
            HorizontalDivider(color = colors.divider)
            Box(modifier = Modifier.padding(horizontal = ZifraSpacing.screenHorizontal, vertical = ZifraSpacing.sm)) {
                ScrollableChipRow(
                    options = RoomPostFilter.entries,
                    selected = filter,
                    label = { it.label },
                    onSelect = { filter = it },
                )
            }
            val visiblePosts = remember(posts, filter) {
                posts.filter { post ->
                    when (filter) {
                        RoomPostFilter.ALL -> true
                        RoomPostFilter.TO_SUBMIT -> post.needsSubmission
                        RoomPostFilter.WITH_DEADLINE -> post.hasDeadline
                        RoomPostFilter.REVIEW -> post.isPendingReview
                        RoomPostFilter.GRADED -> post.isGraded
                    }
                }
            }
            if (loading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.scheduleAccent)
                }
            } else if (error != null) {
                Box(modifier = Modifier.fillMaxSize().padding(ZifraSpacing.xl), contentAlignment = Alignment.Center) {
                    ZifraEmptyState(
                        icon = ZifraIcons.Warning,
                        title = "Ошибка загрузки",
                        message = error.orEmpty(),
                        actionLabel = "Повторить",
                        onAction = { reloadKey += 1 },
                    )
                }
            } else if (visiblePosts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(ZifraSpacing.xl), contentAlignment = Alignment.Center) {
                    ZifraEmptyState(
                        icon = ZifraIcons.Task,
                        title = "Публикаций нет",
                        message = "В выбранном фильтре пока нет записей.",
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(ZifraSpacing.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                ) {
                    items(visiblePosts, key = { it.id }) { post ->
                        Surface(
                            onClick = { activePost = post },
                            modifier = Modifier.fillMaxWidth(),
                            shape = ZifraShapes.card,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                                ) {
                                    Text(
                                        text = resolveReadableTaskTitle(post.title, post.body, room.subject),
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val mark = post.answer?.mark
                                    if (!mark.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .clip(ZifraShapes.control)
                                                .background(colors.success.copy(alpha = 0.16f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                        ) {
                                            Text(
                                                text = mark,
                                                style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium).copy(fontWeight = FontWeight.Bold),
                                                color = colors.success,
                                            )
                                        }
                                    } else if (post.isPendingReview) {
                                        Text(
                                            text = "На проверке",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.warning,
                                        )
                                    }
                                }
                                if (post.body.isNotBlank()) {
                                    Text(
                                        text = post.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    post.deadlineLabel?.let {
                                        Text("Срок: $it", style = MaterialTheme.typography.labelSmall, color = colors.warning)
                                    }
                                    post.lessonDate?.let {
                                        Text(it, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    }
                                    if (post.files.isNotEmpty()) {
                                        Text("Файлов: ${post.files.size}", style = MaterialTheme.typography.labelSmall, color = colors.scheduleAccent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activePost?.let { post ->
        val task = EiosTask(
            id = "post_${post.id}",
            title = post.title,
            subject = room.subject,
            dueLabel = post.deadlineLabel ?: "Без срока",
            bucket = if (post.hasDeadline) EiosTaskBucket.SOON else EiosTaskBucket.ACTIVE,
            completed = post.isGraded,
            postId = post.id,
            roomId = room.id,
            description = post.body,
            files = post.files,
        )
        RealTaskSheet(
            task = task,
            repository = repository,
            onOpenAttachment = onOpenAttachment,
            onSubmitted = {
                reloadKey += 1
                onSubmitted()
            },
            onDismiss = { activePost = null },
        )
    }
}

@Composable
private fun RealCoursesSection(
    snapshot: EiosSnapshot,
    onCourseClick: (EiosCourse) -> Unit,
) {
    if (!snapshot.coursesAvailable) {
        ZifraEmptyState(
            icon = ZifraIcons.Warning,
            title = "Курсы временно недоступны",
            message = "Не удалось загрузить онлайн-курсы ЭИОС.",
        )
        return
    }
    if (snapshot.courses.isEmpty()) {
        ZifraEmptyState(
            icon = ZifraIcons.Eios,
            title = "Курсов пока нет",
            message = "Список онлайн-курсов появится после назначения в ЭИОС.",
        )
        return
    }
    val colors = LocalZifraColors.current
    snapshot.courses.forEach { course ->
        val interaction = remember { MutableInteractionSource() }
        Surface(
            onClick = { onCourseClick(course) },
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().zifraPressScale(interaction, pressedScale = 0.985f),
            shape = ZifraShapes.card,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Column(modifier = Modifier.padding(ZifraSpacing.lg), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                    Text(course.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    if (course.progress >= 0.999f) {
                        Icon(
                            imageVector = ZifraIcons.Done,
                            contentDescription = "Завершён",
                            tint = colors.success,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "${(course.progress * 100).toInt()}%",
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge),
                        color = if (course.progress >= 0.999f) colors.success else colors.scheduleAccent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(course.meta, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(ZifraShapes.full)
                        .background(colors.surfaceSelected),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                scaleX = course.progress
                            }
                            .clip(ZifraShapes.full)
                            .background(if (course.progress >= 0.999f) colors.success else colors.scheduleAccent),
                    )
                }
            }
        }
    }
}

private enum class PeerRoleFilter(val label: String) {
    ALL("Все"),
    TEACHERS("Преподаватели"),
    STUDENTS("Студенты"),
}

@Composable
private fun RealChatSection(
    snapshot: EiosSnapshot,
    repository: EiosRepository?,
    loadingThreads: Boolean = false,
    initialPeerQuery: String? = null,
    onConsumeInitialPeerQuery: () -> Unit = {},
    onRefreshThreads: () -> Unit = {},
    onThreadClick: (EiosChatThread) -> Unit,
) {
    val colors = LocalZifraColors.current
    val scope = rememberCoroutineScope()
    var threadSearch by rememberSaveable { mutableStateOf("") }
    var showPeers by rememberSaveable { mutableStateOf(snapshot.threads.isEmpty()) }
    var peerQuery by rememberSaveable { mutableStateOf("") }
    var peerRoleFilter by rememberSaveable { mutableStateOf(PeerRoleFilter.ALL) }
    var peers by remember { mutableStateOf<List<EiosChatPeer>>(emptyList()) }
    var peersLoading by remember { mutableStateOf(false) }
    var peersError by remember { mutableStateOf<String?>(null) }
    var peersReloadKey by remember { mutableIntStateOf(0) }
    var openingPeerId by remember { mutableStateOf<Long?>(null) }
    var openError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialPeerQuery) {
        val target = initialPeerQuery?.trim().orEmpty()
        if (target.isNotEmpty()) {
            showPeers = true
            peerRoleFilter = PeerRoleFilter.TEACHERS
            peerQuery = target
            onConsumeInitialPeerQuery()
        }
    }

    LaunchedEffect(showPeers, peerQuery, peersReloadKey, repository) {
        if (!showPeers || repository == null) return@LaunchedEffect
        if (peerQuery.isNotBlank()) delay(300L)
        peersLoading = true
        peersError = null
        when (val res = repository.loadChatPeers(peerQuery, force = peersReloadKey > 0)) {
            is EiosActionResult.Success -> {
                peers = res.value.peers
                peersError = null
            }
            is EiosActionResult.Error -> {
                peersError = res.message
            }
        }
        peersLoading = false
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Переписки",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )
            Text(
                text = "${snapshot.threads.size} диалогов",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
        }
        Surface(
            onClick = { showPeers = !showPeers },
            shape = ZifraShapes.full,
            color = if (showPeers) colors.surfaceSelected else colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = if (showPeers) ZifraIcons.Close else ZifraIcons.Chat,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (showPeers) "Скрыть" else "Написать",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
            }
        }
        ZifraToolbarButton(
            icon = ZifraIcons.Refresh,
            contentDescription = "Обновить чаты",
            onClick = onRefreshThreads,
        )
    }

    if (loadingThreads && snapshot.threads.isEmpty()) {
        StageInlineLoader("Загрузка чатов...")
    }

    openError?.let { err ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ZifraShapes.small,
            color = colors.error.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, colors.error.copy(alpha = 0.35f)),
        ) {
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }

    val peersAnim = LocalZifraAnimationsEnabled.current
    AnimatedVisibility(
        visible = showPeers,
        enter = if (peersAnim) fadeIn() + expandVertically() else EnterTransition.None,
        exit = if (peersAnim) fadeOut() + shrinkVertically() else ExitTransition.None,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ZifraShapes.card,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                ) {
                    Text(
                        text = "Новый диалог",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                    CompactSearchBox(
                        value = peerQuery,
                        onValueChange = { peerQuery = it },
                        placeholder = "Имя преподавателя или группа",
                    )
                    ScrollableChipRow(
                        options = PeerRoleFilter.entries,
                        selected = peerRoleFilter,
                        label = { it.label },
                        onSelect = { peerRoleFilter = it },
                    )
                }
                val visiblePeers = remember(peers, peerRoleFilter) {
                    when (peerRoleFilter) {
                        PeerRoleFilter.ALL -> peers
                        PeerRoleFilter.TEACHERS -> peers.filter { it.isTeacher }
                        PeerRoleFilter.STUDENTS -> peers.filterNot { it.isTeacher }
                    }
                }
                when {
                    repository == null -> Text(
                        text = "Список собеседников доступен после входа.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                    peersLoading && visiblePeers.isEmpty() -> Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        StageInlineLoader("Ищем собеседников...")
                    }
                    peersError != null && visiblePeers.isEmpty() -> Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(peersError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        ZifraButton(
                            text = "Повторить",
                            onClick = { peersReloadKey += 1 },
                            style = ZifraButtonStyle.SECONDARY,
                        )
                    }
                    visiblePeers.isEmpty() -> Text(
                        text = "Никого не найдено. Попробуйте другую фамилию или группу.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                    else -> {
                        val shownPeers = visiblePeers.take(25)
                        HorizontalDivider(color = colors.divider)
                        shownPeers.forEachIndexed { idx, peer ->
                            val isOpening = openingPeerId == peer.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (openingPeerId != null) return@clickable
                                        openingPeerId = peer.id
                                        openError = null
                                        scope.launch {
                                            when (val res = repository.openChatWithPeer(peer.id)) {
                                                is EiosActionResult.Success -> onThreadClick(res.value)
                                                is EiosActionResult.Error -> openError = res.message
                                            }
                                            openingPeerId = null
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                ContactAvatar(initials = peer.initials, seed = peer.name, size = 40.dp)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = peer.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(colors.surfaceElevated)
                                                .padding(horizontal = 6.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = if (peer.isTeacher) "Преподаватель" else "Студент",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                            )
                                        }
                                        val extraMeta = listOfNotNull(
                                            peer.role?.takeIf(String::isNotBlank),
                                            peer.group?.takeIf(String::isNotBlank),
                                        ).joinToString(" · ")
                                        if (extraMeta.isNotBlank()) {
                                            Text(
                                                text = extraMeta,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (isOpening) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.scheduleAccent,
                                    )
                                } else {
                                    Icon(
                                        imageVector = ZifraIcons.ChevronRight,
                                        contentDescription = "Открыть чат",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                            if (idx < shownPeers.lastIndex) {
                                HorizontalDivider(
                                    color = colors.divider,
                                    modifier = Modifier.padding(start = 66.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (snapshot.threads.isNotEmpty()) {
        CompactSearchBox(
            value = threadSearch,
            onValueChange = { threadSearch = it },
            placeholder = "Поиск по чатам",
        )
    }

    if (!snapshot.chatAvailable && snapshot.threads.isEmpty() && !loadingThreads) {
        ZifraEmptyState(
            icon = ZifraIcons.Warning,
            title = "Чаты временно недоступны",
            message = "Не удалось загрузить переписки ЭИОС. Попробуйте обновить или написать через каталог выше.",
            actionLabel = "Повторить",
            onAction = onRefreshThreads,
        )
        return
    }
    if (snapshot.threads.isEmpty() && !loadingThreads) {
        ZifraEmptyState(
            icon = ZifraIcons.Chat,
            title = "Переписок пока нет",
            message = "Выберите преподавателя или одногруппника в блоке выше, чтобы начать диалог.",
        )
        return
    }
    val visibleThreads = remember(snapshot.threads, threadSearch) {
        val q = threadSearch.trim()
        if (q.isEmpty()) snapshot.threads
        else snapshot.threads.filter {
            it.title.contains(q, ignoreCase = true) || it.preview.contains(q, ignoreCase = true)
        }
    }
    if (visibleThreads.isNotEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ZifraShapes.card,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                visibleThreads.forEachIndexed { index, chat ->
                    val interaction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(interactionSource = interaction, indication = null) { onThreadClick(chat) }
                            .zifraPressScale(interaction, pressedScale = 0.99f)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ContactAvatar(initials = chat.initials, seed = chat.title, size = 46.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = chat.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (chat.timeLabel.isNotBlank()) {
                                    Text(
                                        text = chat.timeLabel,
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 11.sp),
                                        color = colors.textSecondary,
                                        modifier = Modifier.padding(start = 8.dp),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = chat.preview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (chat.unread > 0) {
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                                            .clip(CircleShape)
                                            .background(colors.scheduleAccent)
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            chat.unread.toString(),
                                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 11.sp),
                                            color = colors.onAccent,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (index < visibleThreads.lastIndex) {
                        HorizontalDivider(
                            color = colors.divider,
                            modifier = Modifier.padding(start = 72.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RealChatDialog(
    thread: EiosChatThread,
    repository: EiosRepository,
    onOpenAttachment: (EiosAttachment) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalZifraColors.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val listState = rememberLazyListState()
    val threadId = thread.numericId
    var messages by remember(thread.id) { mutableStateOf<List<EiosChatMessage>>(emptyList()) }
    var loading by remember(thread.id) { mutableStateOf(threadId != null) }
    var error by remember(thread.id) { mutableStateOf<String?>(null) }
    var draft by remember(thread.id) { mutableStateOf("") }
    var sending by remember(thread.id) { mutableStateOf(false) }

    LaunchedEffect(threadId, lifecycleOwner) {
        if (threadId == null) {
            error = "Идентификатор диалога недоступен."
            loading = false
            return@LaunchedEffect
        }
        repository.markChatRead(threadId)
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                when (val res = repository.loadChatMessages(threadId)) {
                    is EiosActionResult.Success -> {
                        val grew = res.value.size > messages.size
                        messages = res.value
                        error = null
                        if (grew && messages.isNotEmpty()) {
                            listState.scrollToItem(messages.lastIndex)
                        }
                    }
                    is EiosActionResult.Error -> {
                        if (messages.isEmpty()) error = res.message
                    }
                }
                loading = false
                delay(12_000L)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Surface(color = colors.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ZifraSpacing.sm, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ZifraToolbarButton(
                        icon = ZifraIcons.ChevronLeft,
                        contentDescription = "Назад к чатам",
                        onClick = onDismiss,
                    )
                    ContactAvatar(initials = thread.initials, seed = thread.title, size = 38.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            thread.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "Личная переписка ЭИОС",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = colors.textSecondary,
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.divider)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), color = colors.scheduleAccent, strokeWidth = 2.dp)
                    }
                    error != null && messages.isEmpty() -> Box(Modifier.fillMaxSize().padding(ZifraSpacing.xl), contentAlignment = Alignment.Center) {
                        Text(error.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = colors.error)
                    }
                    messages.isEmpty() -> Box(Modifier.fillMaxSize().padding(ZifraSpacing.xl), contentAlignment = Alignment.Center) {
                        Text("Сообщений пока нет.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                    else -> LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = ZifraSpacing.md),
                        verticalArrangement = Arrangement.Top,
                    ) {
                        itemsIndexed(messages, key = { _, it -> it.id }) { index, msg ->
                            val prev = messages.getOrNull(index - 1)
                            val next = messages.getOrNull(index + 1)
                            val prevSameSender = prev != null && prev.isMine == msg.isMine && prev.senderName == msg.senderName
                            val nextSameSender = next != null && next.isMine == msg.isMine && next.senderName == msg.senderName
                            val bubbleShape = if (msg.isMine) {
                                RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = if (prevSameSender) 6.dp else 18.dp,
                                    bottomStart = 18.dp,
                                    bottomEnd = if (nextSameSender) 6.dp else 4.dp,
                                )
                            } else {
                                RoundedCornerShape(
                                    topStart = if (prevSameSender) 6.dp else 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (nextSameSender) 6.dp else 4.dp,
                                    bottomEnd = 18.dp,
                                )
                            }
                            val myBubbleBg = if (colors.isLight) Color(0xFF18181B) else lerp(colors.surfaceElevated, colors.scheduleAccent, 0.14f)
                            val myBubbleText = if (colors.isLight) Color(0xFFF5F5F7) else colors.textPrimary
                            val myBubbleBorder = if (colors.isLight) Color.Transparent else colors.scheduleAccent.copy(alpha = 0.24f)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = if (index == 0) 0.dp else if (prevSameSender) 3.dp else 10.dp),
                                horizontalAlignment = if (msg.isMine) Alignment.End else Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                if (!msg.isMine && !prevSameSender && msg.senderName.isNotBlank()) {
                                    Text(
                                        msg.senderName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                        color = colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                    )
                                }
                                Surface(
                                    shape = bubbleShape,
                                    color = if (msg.isMine) myBubbleBg else colors.surface,
                                    border = if (msg.isMine && myBubbleBorder == Color.Transparent) null
                                    else BorderStroke(1.dp, if (msg.isMine) myBubbleBorder else colors.border),
                                    modifier = Modifier.widthIn(max = 310.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        if (msg.text.isNotBlank()) {
                                            Text(
                                                msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (msg.isMine) myBubbleText else colors.textPrimary,
                                            )
                                        }
                                        msg.files.forEach { file ->
                                            AttachmentPreview(
                                                fileName = file.name,
                                                meta = file.mime ?: "Вложение",
                                                onClick = { onOpenAttachment(file) },
                                            )
                                        }
                                        if (msg.timeLabel.isNotBlank()) {
                                            Text(
                                                msg.timeLabel,
                                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 10.sp),
                                                color = if (msg.isMine) myBubbleText.copy(alpha = 0.62f) else colors.textSecondary,
                                                modifier = Modifier.align(Alignment.End),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (error != null && messages.isNotEmpty()) {
                Text(
                    error.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.error,
                    modifier = Modifier.padding(horizontal = ZifraSpacing.screenHorizontal, vertical = 4.dp),
                )
            }
            if (threadId != null) {
                HorizontalDivider(color = colors.divider)
                Surface(color = colors.surface) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (draft.isEmpty()) {
                                    Text("Сообщение…", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                                }
                                BasicTextField(
                                    value = draft,
                                    onValueChange = { draft = it },
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                    cursorBrush = SolidColor(colors.scheduleAccent),
                                    maxLines = 4,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        val canSend = draft.isNotBlank() && !sending
                        Surface(
                            onClick = {
                                val text = draft.trim()
                                if (text.isEmpty() || sending) return@Surface
                                sending = true
                                scope.launch {
                                    when (val res = repository.sendChatMessage(threadId, text)) {
                                        is EiosActionResult.Success -> {
                                            draft = ""
                                            error = null
                                            when (val reload = repository.loadChatMessages(threadId)) {
                                                is EiosActionResult.Success -> {
                                                    messages = reload.value
                                                    if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
                                                }
                                                is EiosActionResult.Error -> Unit
                                            }
                                        }
                                        is EiosActionResult.Error -> error = res.message
                                    }
                                    sending = false
                                }
                            },
                            enabled = canSend,
                            shape = CircleShape,
                            color = if (canSend) colors.accent else colors.surfaceElevated,
                            border = BorderStroke(1.dp, if (canSend) colors.accent else colors.border),
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (sending) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.onAccent,
                                    )
                                } else {
                                    Icon(
                                        imageVector = ZifraIcons.Send,
                                        contentDescription = "Отправить",
                                        tint = if (canSend) colors.onAccent else colors.textSecondary,
                                        modifier = Modifier.size(18.dp),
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
private fun RealTaskSheet(
    task: EiosTask,
    repository: EiosRepository,
    onOpenAttachment: (EiosAttachment) -> Unit,
    onSubmitted: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalZifraColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var answerText by remember(task.id) { mutableStateOf("") }
    var attachedFiles by remember(task.id) { mutableStateOf<List<EiosUploadedFile>>(emptyList()) }
    var uploadingFile by remember(task.id) { mutableStateOf(false) }
    var submitting by remember(task.id) { mutableStateOf(false) }
    var feedback by remember(task.id) { mutableStateOf<String?>(null) }
    var isError by remember(task.id) { mutableStateOf(false) }
    val roomId = task.roomId
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val targetRoomId = roomId ?: return@rememberLauncherForActivityResult
        if (uri == null || uploadingFile || attachedFiles.size >= 5) return@rememberLauncherForActivityResult
        uploadingFile = true
        feedback = null
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = context.contentResolver
                    val mime = resolver.getType(uri) ?: "application/octet-stream"
                    var displayName = "file.bin"
                    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) {
                            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) {
                                displayName = c.getString(idx)?.takeIf(String::isNotBlank) ?: displayName
                            }
                        }
                    }
                    val bytes = resolver.openInputStream(uri)?.use { stream ->
                        val maxBytes = 20 * 1024 * 1024
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(16 * 1024)
                        var total = 0
                        while (true) {
                            val n = stream.read(buf)
                            if (n <= 0) break
                            total += n
                            if (total > maxBytes) {
                                error("Файл превышает лимит 20 МБ.")
                            }
                            out.write(buf, 0, n)
                        }
                        out.toByteArray()
                    } ?: error("Не удалось прочитать файл.")
                    Triple(displayName, mime, bytes)
                }
            }
            val triple = loaded.getOrElse { err ->
                isError = true
                feedback = err.message ?: "Не удалось прочитать выбранный файл."
                uploadingFile = false
                return@launch
            }
            when (val res = repository.uploadTaskFile(targetRoomId, triple.first, triple.third, triple.second)) {
                is EiosActionResult.Success -> {
                    attachedFiles = attachedFiles + res.value
                    isError = false
                    feedback = "Файл прикреплён: ${res.value.name}"
                }
                is EiosActionResult.Error -> {
                    isError = true
                    feedback = res.message
                }
            }
            uploadingFile = false
        }
    }

    val normalizedTitle = task.title.trimEnd('.', '…', ' ')
    val titleDuplicatesBody = task.description.isNotBlank() &&
        normalizedTitle.length >= 16 &&
        task.description.trimStart().startsWith(normalizedTitle.take(24), ignoreCase = true)
    val sheetHeading = if (titleDuplicatesBody) {
        task.subject.ifBlank { "Задание ЭИОС" }
    } else {
        resolveReadableTaskTitle(task.title, task.description, task.subject)
    }
    val sheetSubheading = if (titleDuplicatesBody) {
        task.dueLabel
    } else {
        "${task.subject} · ${task.dueLabel}"
    }

    ZifraBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = sheetHeading,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(sheetSubheading, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
            ZifraIconButton(
                icon = ZifraIcons.Close,
                contentDescription = "Закрыть задание",
                onClick = onDismiss,
                tint = colors.textSecondary,
            )
        }
        Spacer(Modifier.height(ZifraSpacing.md))
        if (task.description.isNotBlank()) {
            Text(
                text = task.description,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Normal,
                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.15f,
                ),
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(ZifraSpacing.md))
        }
        if (task.files.isNotEmpty()) {
            task.files.forEach { file ->
                AttachmentPreview(
                    fileName = file.name,
                    meta = file.mime ?: "Файл задания",
                    onClick = { onOpenAttachment(file) },
                )
                Spacer(Modifier.height(ZifraSpacing.xs))
            }
            Spacer(Modifier.height(ZifraSpacing.sm))
        }
        val postId = task.postId
        if (postId != null) {
            ZifraTextField(
                value = answerText,
                onValueChange = { answerText = it },
                label = "Текст ответа",
                singleLine = false,
            )
            if (roomId != null) {
                Spacer(Modifier.height(ZifraSpacing.sm))
                if (attachedFiles.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        attachedFiles.forEach { uploaded ->
                            Surface(
                                onClick = { attachedFiles = attachedFiles.filterNot { it.id == uploaded.id } },
                                shape = ZifraShapes.full,
                                color = colors.surfaceElevated,
                                border = BorderStroke(1.dp, colors.border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = uploaded.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(
                                        imageVector = ZifraIcons.Close,
                                        contentDescription = "Убрать файл ${uploaded.name}",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                ZifraButton(
                    text = when {
                        uploadingFile -> "Загружаем файл…"
                        attachedFiles.size >= 5 -> "Лимит 5 файлов"
                        else -> "Прикрепить файл (${attachedFiles.size}/5)"
                    },
                    loading = uploadingFile,
                    enabled = !uploadingFile && !submitting && attachedFiles.size < 5,
                    style = ZifraButtonStyle.SECONDARY,
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(ZifraSpacing.sm))
            ZifraButton(
                text = if (submitting) "Отправляем…" else "Отправить ответ",
                loading = submitting,
                enabled = !submitting && !uploadingFile && (answerText.isNotBlank() || attachedFiles.isNotEmpty()),
                onClick = {
                    val clean = answerText.trim()
                    val fileIds = attachedFiles.map { it.id }
                    if ((clean.isEmpty() && fileIds.isEmpty()) || submitting || uploadingFile) return@ZifraButton
                    submitting = true
                    feedback = null
                    scope.launch {
                        when (val res = repository.submitTaskAnswer(postId, clean, fileIds)) {
                            is EiosActionResult.Success -> {
                                isError = false
                                feedback = "Ответ отправлен."
                                answerText = ""
                                attachedFiles = emptyList()
                                onSubmitted()
                            }
                            is EiosActionResult.Error -> {
                                isError = true
                                feedback = res.message
                            }
                        }
                        submitting = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (feedback != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    feedback.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isError) colors.error else colors.success,
                )
            }
        }
    }
}

@Composable
private fun RealCourseSheet(
    course: EiosCourse,
    repository: EiosRepository,
    onOpenAttachment: (EiosAttachment) -> Unit,
    onProgressChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalZifraColors.current
    val scope = rememberCoroutineScope()
    val courseId = course.numericId
    var details by remember(course.id) { mutableStateOf<EiosCourseDetails?>(null) }
    var loading by remember(course.id) { mutableStateOf(courseId != null) }
    var error by remember(course.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(courseId) {
        if (courseId == null) {
            error = "Идентификатор курса недоступен."
            loading = false
            return@LaunchedEffect
        }
        when (val res = repository.loadCourseDetails(courseId)) {
            is EiosActionResult.Success -> details = res.value
            is EiosActionResult.Error -> error = res.message
        }
        loading = false
    }

    ZifraBottomSheet(onDismissRequest = onDismiss) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(course.title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text(course.meta, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
            ZifraIconButton(
                icon = ZifraIcons.Close,
                contentDescription = "Закрыть курс",
                onClick = onDismiss,
                tint = colors.textSecondary,
            )
        }
        Spacer(Modifier.height(ZifraSpacing.md))
        when {
            loading -> Box(Modifier.fillMaxWidth().padding(ZifraSpacing.xl), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), color = colors.scheduleAccent, strokeWidth = 2.dp)
            }
            error != null -> Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.error)
            details == null || details?.sections.isNullOrEmpty() ->
                Text("Материалы курса пока не загружены.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            else -> LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
            ) {
                details?.sections.orEmpty().forEach { section ->
                    item(key = "sec_${section.title}") {
                        Text(
                            section.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textSecondary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(section.items, key = { "${section.title}_${it.id}" }) { item ->
                        ZifraCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                                ) {
                                    Text(
                                        item.title,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                    )
                                    val itemId = item.numericId
                                    if (courseId != null && itemId != null) {
                                        ZifraIconButton(
                                            icon = if (item.done) ZifraIcons.Done else ZifraIcons.Check,
                                            contentDescription = if (item.done) "Снять отметку" else "Отметить изученным",
                                            tint = if (item.done) colors.success else colors.textSecondary,
                                            onClick = {
                                                val nextDone = !item.done
                                                scope.launch {
                                                    if (repository.setCourseItemDone(courseId, itemId, nextDone) is EiosActionResult.Success) {
                                                        when (val reload = repository.loadCourseDetails(courseId, force = false)) {
                                                            is EiosActionResult.Success -> details = reload.value
                                                            is EiosActionResult.Error -> Unit
                                                        }
                                                        onProgressChanged()
                                                    }
                                                }
                                            },
                                        )
                                    }
                                }
                                item.files.forEach { file ->
                                    AttachmentPreview(
                                        fileName = file.name,
                                        meta = file.mime ?: "Материал курса",
                                        onClick = { onOpenAttachment(file) },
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
