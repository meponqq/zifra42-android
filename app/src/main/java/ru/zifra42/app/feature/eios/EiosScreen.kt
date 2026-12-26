package ru.zifra42.app.feature.eios

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.zifra42.app.core.data.EiosUploadedFile
import ru.zifra42.app.core.data.MAX_CHAT_UPLOAD_BYTES
import ru.zifra42.app.core.data.MAX_TASK_UPLOAD_BYTES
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
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.semantics.heading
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.zifra42.app.core.data.EiosActionResult
import ru.zifra42.app.core.data.EiosAttachment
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
import ru.zifra42.app.core.designsystem.LocalZifraBackground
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
    viewModel: EiosViewModel? = null,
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
    val vmState = viewModel?.state?.collectAsStateWithLifecycle()?.value
    var localLoading by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var localSnapshot by remember {
        mutableStateOf<EiosSnapshot?>(if (useRealData && viewModel == null) eiosRepository.cachedSnapshotOrNull() else null)
    }
    var realRefreshKey by remember { mutableIntStateOf(0) }
    var localDeadlinesLoading by remember { mutableStateOf(false) }
    var localRoomsLoading by remember { mutableStateOf(false) }
    var localCoursesLoading by remember { mutableStateOf(false) }
    var localChatLoading by remember { mutableStateOf(false) }
    var chatRefreshKey by remember { mutableIntStateOf(0) }
    var pendingTeacherQuery by remember { mutableStateOf<String?>(null) }

    val realLoading = if (viewModel != null) vmState?.loading ?: false else localLoading
    val realError = if (viewModel != null) vmState?.error else localError
    val realSnapshot = if (viewModel != null) vmState?.snapshot else localSnapshot
    val deadlinesStageLoading = if (viewModel != null) vmState?.deadlinesLoading ?: false else localDeadlinesLoading
    val roomsStageLoading = if (viewModel != null) vmState?.roomsLoading ?: false else localRoomsLoading
    val tasksStageLoading = deadlinesStageLoading || roomsStageLoading
    val coursesStageLoading = if (viewModel != null) vmState?.coursesLoading ?: false else localCoursesLoading
    val chatStageLoading = if (viewModel != null) vmState?.chatLoading ?: false else localChatLoading

    LaunchedEffect(viewModel, useRealData, realRefreshKey) {
        if (viewModel != null) return@LaunchedEffect
        if (!useRealData) {
            localLoading = false
            localError = null
            localSnapshot = null
            localDeadlinesLoading = false
            localRoomsLoading = false
            localCoursesLoading = false
            localChatLoading = false
            return@LaunchedEffect
        }
        val force = realRefreshKey > 0
        if (localSnapshot == null) {
            eiosRepository.cachedSnapshotOrNull()?.let { localSnapshot = it }
        }
        localLoading = localSnapshot == null
        // All secondary sections are pending until their own actual response arrives.
        // Do not infer an empty list from the initial journal-only snapshot.
        localDeadlinesLoading = true
        localRoomsLoading = true
        localCoursesLoading = true
        localChatLoading = true
        // Stage 1: fetch grades first so UI opens almost immediately.
        when (val result = eiosRepository.loadGradesStage(force = force)) {
            is EiosLoadResult.Success -> {
                localError = null
                localSnapshot = result.snapshot
                localLoading = false
                if (!result.snapshot.linked) {
                    localDeadlinesLoading = false
                    localRoomsLoading = false
                    localCoursesLoading = false
                    localChatLoading = false
                    return@LaunchedEffect
                }
            }
            EiosLoadResult.NotAuthenticated -> {
                localSnapshot = null
                localError = "Сессия истекла. Войдите снова."
                localLoading = false
                localDeadlinesLoading = false
                localRoomsLoading = false
                localCoursesLoading = false
                localChatLoading = false
                return@LaunchedEffect
            }
            is EiosLoadResult.Error -> {
                // Keep the cached journal visible, but do not imply this refresh succeeded.
                localError = result.message
                localLoading = false
                localDeadlinesLoading = false
                localRoomsLoading = false
                localCoursesLoading = false
                localChatLoading = false
                return@LaunchedEffect
            }
        }
        // Stage 2: run secondary sections independently so a slow/503 endpoint
        // never freezes Courses or Chat spinners forever.
        coroutineScope {
            launch {
                eiosRepository.loadDeadlinesStage()?.let { localSnapshot = it }
                localDeadlinesLoading = false
            }
            launch {
                eiosRepository.loadRoomsStage()?.let { localSnapshot = it }
                localRoomsLoading = false
            }
            launch {
                delay(200L)
                eiosRepository.loadCoursesStage()?.let { localSnapshot = it }
                localCoursesLoading = false
            }
            launch {
                delay(400L)
                eiosRepository.loadChatThreadsStage(sync = force)?.let { localSnapshot = it }
                localChatLoading = false
            }
        }
    }

    LaunchedEffect(viewModel, useRealData, chatRefreshKey) {
        if (viewModel != null || !useRealData || chatRefreshKey == 0) return@LaunchedEffect
        localChatLoading = true
        eiosRepository.loadChatThreadsStage(sync = true)?.let { localSnapshot = it }
        localChatLoading = false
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

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .padding(top = ZifraSpacing.md),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ZifraSpacing.screenHorizontal),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "ЭИОС",
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary,
                    )
                    realSnapshot?.group?.takeIf(String::isNotBlank)?.let { group ->
                        Text(
                            text = "Журнал · $group",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
                if (useRealData) {
                    val updating = realLoading || tasksStageLoading || coursesStageLoading || chatStageLoading
                    ZifraToolbarButton(
                        icon = ZifraIcons.Refresh,
                        contentDescription = if (updating) "Обновляем данные ЭИОС" else "Обновить данные ЭИОС",
                        onClick = {
                            if (!updating) {
                                if (viewModel != null) viewModel.refreshAll() else realRefreshKey += 1
                            }
                        },
                        enabled = !updating,
                        tint = colors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(ZifraSpacing.md))

            if (!isDemo && !useRealData) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = ZifraSpacing.screenHorizontal)) {
                    ZifraEmptyState(
                        icon = ZifraIcons.Lock,
                        title = if (isAuthenticated) "ЭИОС пока не привязан" else "Войдите для доступа к ЭИОС",
                        message = "Оценки, задания, курсы и чат появятся после входа через аккаунт ЭИОС или Telegram-бота.",
                        actionLabel = "Войти в аккаунт",
                        onAction = onOpenAuth,
                    )
                }
            } else if (useRealData && realLoading && realSnapshot == null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = ZifraSpacing.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                ) {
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
            } else if (useRealData && realError != null && realSnapshot?.linked != true) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = ZifraSpacing.screenHorizontal)) {
                    ZifraEmptyState(
                        icon = ZifraIcons.Warning,
                        title = "Не удалось загрузить ЭИОС",
                        message = realError,
                        actionLabel = "Повторить",
                        onAction = {
                            if (viewModel != null) viewModel.refreshAll() else realRefreshKey += 1
                        },
                    )
                }
            } else if (useRealData && realSnapshot?.linked == false) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = ZifraSpacing.screenHorizontal)) {
                    ZifraEmptyState(
                        icon = ZifraIcons.Lock,
                        title = "ЭИОС пока не привязан",
                        message = "Привяжите логин и пароль ЭИОС, чтобы видеть оценки, задания, курсы и чаты.",
                        actionLabel = "Войти в ЭИОС",
                        onAction = onOpenAuth,
                    )
                }
            } else {
                val staleReason = realError?.takeIf { useRealData && realSnapshot?.linked == true }
                val staleMessage = staleReason?.let { "Показаны сохранённые данные. $it" }
                    ?: if (realSnapshot?.phoneOffline == true) {
                        "Телефон с ЭИОС офлайн. Показаны сохранённые данные; новые появятся после восстановления связи."
                    } else {
                        null
                    }
                if (staleMessage != null) {
                    ZifraCard(
                        color = colors.warning.copy(alpha = 0.10f),
                        borderColor = colors.warning.copy(alpha = 0.35f),
                        modifier = Modifier.padding(horizontal = ZifraSpacing.screenHorizontal),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                        ) {
                            Icon(
                                imageVector = if (staleReason != null) ZifraIcons.Warning else ZifraIcons.WifiOff,
                                contentDescription = null,
                                tint = colors.warning,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = staleMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(ZifraSpacing.md))
                }
                val unreadTotal = realSnapshot?.threads?.sumOf { it.unread.coerceAtLeast(0) } ?: 0
                val pendingTasksCount = remember(realSnapshot?.tasks) {
                    buildEiosStudyPlan(realSnapshot?.tasks.orEmpty()).items.count {
                        it.state == StudyTaskState.OVERDUE || it.state == StudyTaskState.UPCOMING ||
                            it.state == StudyTaskState.REVIEW
                    }
                }
                val tabLabel: (EiosTab) -> String = { item ->
                    when {
                        item == EiosTab.TASKS && pendingTasksCount > 0 -> "${item.label} · $pendingTasksCount"
                        item == EiosTab.CHAT && unreadTotal > 0 -> "${item.label} · $unreadTotal"
                        else -> item.label
                    }
                }
                Box(modifier = Modifier.padding(horizontal = ZifraSpacing.screenHorizontal)) {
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
                Spacer(Modifier.height(ZifraSpacing.md))

                // HorizontalPager owns viewport height; each tab has its own independent LazyColumn.
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) { page ->
                    val pageListState = rememberLazyListState()
                    val snap = realSnapshot
                    LazyColumn(
                        state = pageListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = ZifraSpacing.screenHorizontal,
                            end = ZifraSpacing.screenHorizontal,
                            bottom = ZifraSpacing.xxl,
                        ),
                        verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                    ) {
                        if (snap != null) {
                            when (EiosTab.entries[page]) {
                                EiosTab.GRADES -> item(key = "real-grades") {
                                    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
                                        RealGradesSection(
                                            snapshot = snap,
                                            tasksLoading = tasksStageLoading,
                                            stale = realError != null || snap.phoneOffline,
                                            onOpenTasks = { taskFilter = TaskFilter.ALL; selectTab(EiosTab.TASKS) },
                                            onTaskClick = { activeRealTask = it },
                                            onMessageTeacher = { teacher ->
                                                pendingTeacherQuery = teacher
                                                selectTab(EiosTab.CHAT)
                                            },
                                        )
                                    }
                                }
                                EiosTab.TASKS -> {
                                    item(key = "real-tasks") {
                                        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
                                            RealTasksSection(
                                                snapshot = snap,
                                                deadlinesLoading = deadlinesStageLoading,
                                                roomsLoading = roomsStageLoading,
                                                stale = realError != null || snap.phoneOffline,
                                                filter = taskFilter,
                                                onFilterChange = { taskFilter = it },
                                                onTaskClick = { activeRealTask = it },
                                                onRoomClick = { activeRealRoom = it },
                                                onRetryDeadlines = if (deadlinesStageLoading) null else ({
                                                    if (viewModel != null) viewModel.retryDeadlines()
                                                    else if (!tasksStageLoading) realRefreshKey += 1
                                                }),
                                                onRetryRooms = if (roomsStageLoading) null else ({
                                                    if (viewModel != null) viewModel.retryRooms()
                                                    else if (!tasksStageLoading) realRefreshKey += 1
                                                }),
                                            )
                                        }
                                    }
                                }
                                EiosTab.COURSES -> {
                                    if (coursesStageLoading && snap.courses.isEmpty()) {
                                        item(key = "courses-loader") { StageInlineLoader("Загрузка онлайн-курсов...") }
                                    } else if (!snap.coursesAvailable) {
                                        item(key = "courses-unavailable") {
                                            ZifraEmptyState(
                                                icon = ZifraIcons.Warning,
                                                title = "Курсы временно недоступны",
                                                message = "Не удалось загрузить онлайн-курсы ЭИОС.",
                                                actionLabel = if (!coursesStageLoading) "Повторить обновление" else null,
                                                onAction = {
                                                    if (viewModel != null) viewModel.retryCourses()
                                                    else if (!coursesStageLoading) realRefreshKey += 1
                                                },
                                            )
                                        }
                                    } else if (snap.courses.isEmpty()) {
                                        item(key = "courses-empty") {
                                            ZifraEmptyState(
                                                icon = ZifraIcons.Eios,
                                                title = if (realError != null || snap.phoneOffline) "Нет сохранённых курсов" else "Курсов пока нет",
                                                message = if (realError != null || snap.phoneOffline) "Список онлайн-курсов не обновился."
                                                    else "Список онлайн-курсов появится после назначения в ЭИОС.",
                                            )
                                        }
                                    } else {
                                        items(
                                            items = snap.courses,
                                            key = { "course-${it.id}-${it.title}" },
                                            contentType = { "course-card" },
                                        ) { course ->
                                            RealCourseCard(course = course, onClick = { activeRealCourse = course })
                                        }
                                    }
                                }
                                EiosTab.CHAT -> item(key = "real-chat") {
                                    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
                                        RealChatSection(
                                            snapshot = snap,
                                            repository = eiosRepository,
                                            loadingThreads = chatStageLoading,
                                            stale = realError != null || snap.phoneOffline,
                                            initialPeerQuery = pendingTeacherQuery,
                                            onConsumeInitialPeerQuery = { pendingTeacherQuery = null },
                                            onRefreshThreads = {
                                                if (viewModel != null) viewModel.refreshChat(sync = true)
                                                else if (!chatStageLoading) chatRefreshKey += 1
                                            },
                                            onThreadClick = { activeRealThread = it },
                                        )
                                    }
                                }
                            }
                        } else {
                            when (EiosTab.entries[page]) {
                                EiosTab.GRADES -> item(key = "demo-grades") {
                                    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
                                        GradesSection(onOpenTasks = { selectTab(EiosTab.TASKS) })
                                    }
                                }
                                EiosTab.TASKS -> item(key = "demo-tasks") {
                                    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
                                        TasksSection(taskFilter) { taskFilter = it }
                                    }
                                }
                                EiosTab.COURSES -> items(
                                    items = demoCourses,
                                    key = { "demo-course-${it.title}" },
                                    contentType = { "course-card" },
                                ) { course ->
                                    DemoCourseCard(course = course, onOpenMaterial = openDemoPdf)
                                }
                                EiosTab.CHAT -> item(key = "demo-chat") {
                                    ChatSection(onOpenChat = { activeChat = it })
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
                    Text("Только чтение", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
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
                modifier = Modifier.heightIn(min = 44.dp),
                shape = ZifraShapes.control,
                color = if (active) colors.surfaceSelected else colors.surfaceElevated,
                border = if (active) BorderStroke(0.75.dp, colors.border) else null,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) colors.textPrimary else colors.textSecondary,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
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
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier.fillMaxWidth().zifraPressScale(interaction, pressedScale = 0.985f),
        shape = ZifraShapes.card,
        color = colors.surface,
        border = BorderStroke(if (colors.isLight) 0.75.dp else 0.5.dp, colors.border),
        shadowElevation = if (colors.isLight) 2.dp else 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ZifraSpacing.lg, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = eyebrow,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = dueLabel.replaceFirstChar(Char::titlecase),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = dueTone,
                    maxLines = 1,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = subjectMeta,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (trailingActionLabel != null && onTrailingAction != null) {
                    Text(
                        text = trailingActionLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.accent,
                        modifier = Modifier
                            .clip(ZifraShapes.tiny)
                            .clickable(onClick = onTrailingAction)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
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
    val customBgActive = LocalZifraBackground.current.active
    val gpaBadgeLabel = if (gpaNumeric >= 4.5) "Отлично" else "Цель 4,50"
    val gpaBadgeTone = if (gpaNumeric >= 4.5) colors.success else colors.textSecondary
    val gpaBadgeBg = if (gpaNumeric >= 4.5) colors.success.copy(alpha = 0.14f) else colors.surfaceSelected
    val gpaBarTone = if (gpaNumeric >= 4.5) colors.success else colors.scheduleAccent
    val clampedGpa = gpaProgress.coerceIn(0.04f, 1f)
    val clampedAtt = (attendancePct / 100f).coerceIn(0.04f, 1f)
    val trackColor = colors.surfaceSelected
    val stackVertically = LocalDensity.current.fontScale >= 1.3f

    val gpaColumn: @Composable (Modifier) -> Unit = { colMod ->
        Column(modifier = colMod, verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        .background(gpaBadgeBg)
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
            val kpiMarkerColor = colors.textSecondary.copy(alpha = 0.72f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .drawWithCache {
                        val barH = 4.dp.toPx()
                        val barTop = (size.height - barH) / 2f
                        val r = CornerRadius(barH / 2f, barH / 2f)
                        val targetX = size.width * (4.5f / 5.0f)
                        val dash = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 2.dp.toPx()), 0f)
                        onDrawBehind {
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(0f, barTop),
                                size = Size(size.width, barH),
                                cornerRadius = r,
                            )
                            drawRoundRect(
                                color = gpaBarTone,
                                topLeft = Offset(0f, barTop),
                                size = Size(size.width * clampedGpa, barH),
                                cornerRadius = r,
                            )
                            drawLine(
                                color = kpiMarkerColor,
                                start = Offset(targetX, 0f),
                                end = Offset(targetX, size.height),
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
    }

    val attendanceColumn: @Composable (Modifier) -> Unit = { colMod ->
        Column(modifier = colMod, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Посещаемость",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
            )
            Text(
                text = "$attendancePct%",
                style = ZifraTypography.tabular(MaterialTheme.typography.headlineLarge),
                color = if (attendancePct < 70) colors.error else colors.textPrimary,
                fontWeight = FontWeight.Bold,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ZifraShapes.card,
        color = if (customBgActive) colors.surface.copy(alpha = if (colors.isLight) 0.90f else 0.88f) else colors.surface,
        border = BorderStroke(if (colors.isLight) 0.75.dp else 0.5.dp, colors.border.copy(alpha = if (customBgActive) 0.72f else if (colors.isLight) 1f else 0.52f)),
        shadowElevation = if (colors.isLight && !customBgActive) 2.dp else 0.dp,
    ) {
        if (stackVertically) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
            ) {
                gpaColumn(Modifier.fillMaxWidth())
                HorizontalDivider(color = colors.divider)
                attendanceColumn(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.lg),
            ) {
                gpaColumn(Modifier.weight(1f))
                VerticalDivider(modifier = Modifier.height(78.dp), color = colors.divider)
                attendanceColumn(Modifier.weight(1f))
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
            .background(tone.copy(alpha = 0.14f))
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

    var analyticsExpanded by rememberSaveable { mutableStateOf(false) }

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

    // Compact recent grades immediately after urgent work.
    ZifraCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ZifraSpacing.lg, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Последние оценки",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
            demoRecentGrades.take(3).forEachIndexed { idx, item ->
                if (idx > 0) {
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ZifraSpacing.lg, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.subject,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${item.type} · ${item.dateShort}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    GradeMarkPill(item.grade)
                }
            }
        }
    }

    EiosKpiHeroCard(
        gpaText = "4,47",
        gpaNumeric = 4.47,
        gpaProgress = 0.894f,
        attendancePct = 92,
        missedHours = 4,
        subjectsCount = demoGrades.size,
    )

    // Single expandable card containing header + divider + segmented analytics chart.
    ZifraCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { analyticsExpanded = !analyticsExpanded }
                .heightIn(min = 50.dp)
                .padding(horizontal = ZifraSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Аналитика успеваемости",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            val chevronRot by animateFloatAsState(
                targetValue = if (analyticsExpanded) 180f else 0f,
                animationSpec = if (LocalZifraAnimationsEnabled.current) ZifraMotion.settle() else snap(),
                label = "analyticsChevron",
            )
            Icon(
                imageVector = ZifraIcons.Expand,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.graphicsLayer { rotationZ = chevronRot },
            )
        }
        AnimatedVisibility(visible = analyticsExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = ZifraSpacing.lg, end = ZifraSpacing.lg, bottom = ZifraSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
            ) {
                HorizontalDivider(color = colors.divider)
                EiosAnalyticsCard(
                    grades = demoEiosGrades,
                    recentGrades = demoRecentGrades,
                    selectedSubject = selectedDemoSubject,
                    onSelectSubject = { subject ->
                        selectedDemoSubject = if (selectedDemoSubject == subject) null else subject
                    },
                )
            }
        }
    }

    demoGrades.forEach { grade ->
        val numericAvg = grade.average.replace(',', '.').toDoubleOrNull() ?: 0.0
        val gradeColor = subjectGpaColor(numericAvg, colors)
        val isSelected = selectedDemoSubject == grade.subject
        val customBgActive = LocalZifraBackground.current.active
        val baseGradeColor = if (isSelected) lerp(colors.surface, colors.scheduleAccent, 0.07f) else colors.surface
        Surface(
            onClick = { selectedDemoSubject = if (isSelected) null else grade.subject },
            modifier = Modifier
                .fillMaxWidth()
                .semantics { stateDescription = "Средний балл ${grade.average}" },
            shape = ZifraShapes.card,
            color = if (customBgActive) baseGradeColor.copy(alpha = if (colors.isLight) 0.90f else 0.88f) else baseGradeColor,
            border = BorderStroke(
                width = if (isSelected) 0.9.dp else 0.5.dp,
                color = if (isSelected) colors.scheduleAccent.copy(alpha = 0.45f) else colors.border.copy(alpha = if (customBgActive) 0.72f else if (colors.isLight) 0.90f else 0.52f),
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
                fadeIn(tween(130, easing = ZifraMotion.standardEase)) togetherWith
                    fadeOut(tween(80, easing = ZifraMotion.standardEase))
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
                val colors = LocalZifraColors.current
                ZifraCard {
                    list.forEachIndexed { idx, task ->
                        if (idx > 0) {
                            HorizontalDivider(
                                color = colors.divider,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(horizontal = ZifraSpacing.lg),
                            )
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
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
private fun DemoCourseCard(course: DemoCourse, onOpenMaterial: (String) -> Unit) {
    val colors = LocalZifraColors.current
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = { onOpenMaterial(course.sampleFile) },
        interactionSource = interaction,
        modifier = Modifier.fillMaxWidth().zifraPressScale(interaction, pressedScale = 0.982f),
        shape = ZifraShapes.card,
        color = colors.surface,
        border = BorderStroke(if (colors.isLight) 0.75.dp else 0.5.dp, colors.border.copy(alpha = if (colors.isLight) 1f else 0.52f)),
        shadowElevation = if (colors.isLight) 2.dp else 0.dp,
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
                    text = "Открыть материал (${course.sampleFile})",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.scheduleAccent,
                )
            }
        }
    }
}

@Composable
private fun ChatSection(onOpenChat: (DemoChat) -> Unit) {
    val colors = LocalZifraColors.current
    val customBgActive = LocalZifraBackground.current.active
    if (demoChats.isEmpty()) return
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ZifraShapes.card,
        color = if (customBgActive) colors.surface.copy(alpha = if (colors.isLight) 0.90f else 0.88f) else colors.surface,
        border = BorderStroke(0.5.dp, colors.border.copy(alpha = if (customBgActive) 0.72f else if (colors.isLight) 0.90f else 0.52f)),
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
    val textState = rememberTextFieldState(initialText = value)
    LaunchedEffect(value) {
        if (textState.text.toString() != value) {
            textState.setTextAndPlaceCursorAtEnd(value)
        }
    }
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }.collect { current ->
            if (current != value) onValueChange(current)
        }
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ZifraShapes.control,
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = ZifraIcons.Search,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
            Box(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
                if (textState.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    state = textState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.scheduleAccent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (textState.text.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            textState.setTextAndPlaceCursorAtEnd("")
                            onValueChange("")
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ZifraIcons.Close,
                        contentDescription = "Очистить поиск",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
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
private fun studyTaskTone(state: StudyTaskState): Color {
    val colors = LocalZifraColors.current
    return when (state) {
        StudyTaskState.REVIEW, StudyTaskState.UPCOMING -> colors.warning
        StudyTaskState.OVERDUE -> colors.error
        StudyTaskState.COMPLETED -> colors.success
        StudyTaskState.OPEN -> colors.textSecondary
    }
}

@Composable
private fun StudyPlanPreview(
    plan: EiosStudyPlan,
    available: Boolean,
    loading: Boolean,
    stale: Boolean,
    onOpenTasks: () -> Unit,
    onTaskClick: (EiosTask) -> Unit,
) {
    val colors = LocalZifraColors.current
    val pending = plan.pending
    ZifraCard {
        Column(Modifier.fillMaxWidth().padding(ZifraSpacing.lg), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Учебный план", Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            when {
                loading -> Text("Обновляем сроки", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                stale || !available -> Text("Не все сроки подтверждены", style = MaterialTheme.typography.bodySmall, color = colors.warning)
                pending.isEmpty() -> Text("В доступном списке нет дел, требующих внимания.",
                    style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            if (plan.items.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (state in StudyTaskState.entries) {
                        val count = plan.count(state)
                        if (count > 0) Text("${state.label} · $count",
                            style = MaterialTheme.typography.labelMedium, color = studyTaskTone(state))
                    }
                }
            }
        }
        pending.take(3).forEach { entry ->
            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
            Row(
                modifier = Modifier.fillMaxWidth().clickable(enabled = entry.state != StudyTaskState.REVIEW, role = Role.Button) {
                    onTaskClick(entry.task)
                }
                    .heightIn(min = 48.dp).padding(horizontal = ZifraSpacing.lg, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(resolveReadableTaskTitle(entry.task.title, entry.task.description, entry.task.subject),
                        style = MaterialTheme.typography.titleSmall, color = colors.textPrimary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(buildString {
                        append(entry.task.subject)
                        if (entry.state != StudyTaskState.REVIEW) {
                            append(" · ")
                            append(entry.task.dueLabel)
                        }
                    }, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(if (entry.state == StudyTaskState.REVIEW) "Сведения расходятся. Проверьте в предмете." else entry.state.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = studyTaskTone(entry.state))
                }
                if (entry.state != StudyTaskState.REVIEW) {
                    Icon(ZifraIcons.ChevronRight, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
        Row(
            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpenTasks)
                .heightIn(min = 48.dp).padding(horizontal = ZifraSpacing.lg, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Все задания и предметы", Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            Icon(ZifraIcons.ChevronRight, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun RealGradesSection(
    snapshot: EiosSnapshot,
    tasksLoading: Boolean = false,
    stale: Boolean = false,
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

    val plan = remember(snapshot.tasks) { buildEiosStudyPlan(snapshot.tasks) }
    StudyPlanPreview(plan = plan, available = snapshot.tasksAvailable, loading = tasksLoading,
        stale = stale, onOpenTasks = onOpenTasks, onTaskClick = onTaskClick)

    var analyticsExpanded by rememberSaveable { mutableStateOf(false) }

    if (snapshot.recentGrades.isNotEmpty()) {
        RecentGradesCard(
            grades = snapshot.recentGrades,
            onOpenAll = { showHistorySheet = true },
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

    if (snapshot.grades.isEmpty()) {
        ZifraEmptyState(
            icon = ZifraIcons.Eios,
            title = "Оценок пока нет",
            message = "Когда в журнале появятся оценки, они отобразятся здесь.",
        )
        return
    }

    ZifraCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { analyticsExpanded = !analyticsExpanded }
                .heightIn(min = 50.dp)
                .padding(horizontal = ZifraSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Аналитика успеваемости",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            val chevronRot by animateFloatAsState(
                targetValue = if (analyticsExpanded) 180f else 0f,
                animationSpec = if (LocalZifraAnimationsEnabled.current) ZifraMotion.settle() else snap(),
                label = "realAnalyticsChevron",
            )
            Icon(
                imageVector = ZifraIcons.Expand,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.graphicsLayer { rotationZ = chevronRot },
            )
        }
        AnimatedVisibility(visible = analyticsExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = ZifraSpacing.lg, end = ZifraSpacing.lg, bottom = ZifraSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
            ) {
                HorizontalDivider(color = colors.divider)
                EiosAnalyticsCard(
                    grades = snapshot.grades,
                    recentGrades = snapshot.recentGrades,
                    selectedSubject = expandedSubject,
                    onSelectSubject = { subject ->
                        subTab = GradesSubTab.ALL
                        expandedSubject = if (expandedSubject == subject) null else subject
                    },
                )
            }
        }
    }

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
                                border = BorderStroke(0.5.dp, colors.border.copy(alpha = if (colors.isLight) 0.90f else 0.52f)),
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
                                        modifier = Modifier.heightIn(min = 44.dp).padding(horizontal = 12.dp, vertical = 6.dp),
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
    deadlinesLoading: Boolean,
    roomsLoading: Boolean,
    stale: Boolean,
    filter: TaskFilter,
    onFilterChange: (TaskFilter) -> Unit,
    onTaskClick: (EiosTask) -> Unit,
    onRoomClick: (EiosRoom) -> Unit,
    onRetryDeadlines: (() -> Unit)?,
    onRetryRooms: (() -> Unit)?,
) {
    val colors = LocalZifraColors.current
    var roomQuery by rememberSaveable { mutableStateOf("") }
    val plan = remember(snapshot.tasks) { buildEiosStudyPlan(snapshot.tasks) }

    if (deadlinesLoading && snapshot.tasks.isEmpty()) {
        StageInlineLoader("Загрузка сроков...")
    } else if (!snapshot.tasksAvailable && snapshot.tasks.isEmpty()) {
        ZifraEmptyState(
            icon = ZifraIcons.Warning,
            title = "Сроки недоступны",
            message = "Не удалось получить список дедлайнов. Это не означает, что заданий нет.",
            actionLabel = if (onRetryDeadlines != null) "Повторить обновление" else null,
            onAction = onRetryDeadlines,
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Сроки и задания", Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(
                "${plan.pending.size} требуют внимания · ${plan.completedCount} отмечено выполненными",
                style = MaterialTheme.typography.bodySmall, color = colors.textSecondary,
            )
            if (deadlinesLoading) Text("Обновляем сроки. Показаны последние записи.",
                style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        ScrollableChipRow(
            options = TaskFilter.entries,
            selected = filter,
            label = { it.label },
            onSelect = onFilterChange,
        )
        val visible = plan.items.filter { entry ->
            when (filter) {
                TaskFilter.ALL -> true
                TaskFilter.ACTIVE -> entry.state == StudyTaskState.OPEN || entry.state == StudyTaskState.REVIEW
                TaskFilter.SOON -> entry.state == StudyTaskState.UPCOMING
                TaskFilter.OVERDUE -> entry.state == StudyTaskState.OVERDUE
            }
        }
        if (visible.isEmpty()) {
            ZifraEmptyState(
                icon = ZifraIcons.Task,
                title = if (stale) "Нет сохранённых записей" else "В этом разделе пока пусто",
                message = if (stale) "Сроки не обновились." else "В доступном списке нет записей по выбранному фильтру.",
            )
        } else {
            ZifraCard {
                visible.forEachIndexed { idx, entry ->
                    val task = entry.task
                    if (idx > 0) {
                        HorizontalDivider(
                            color = colors.divider,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(horizontal = ZifraSpacing.lg),
                        )
                    }
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zifraPressScale(interaction, pressedScale = 0.99f)
                            .clickable(interactionSource = interaction, indication = null,
                                enabled = entry.state != StudyTaskState.REVIEW, role = Role.Button) { onTaskClick(task) }
                            .padding(ZifraSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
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
                            Text(
                                if (entry.state == StudyTaskState.REVIEW) "Сведения расходятся. Проверьте в предмете." else task.dueLabel,
                                style = MaterialTheme.typography.labelSmall, color = colors.textSecondary,
                            )
                            Text(
                                text = entry.state.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = studyTaskTone(entry.state),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }

    if (roomsLoading && snapshot.rooms.isEmpty()) {
        StageInlineLoader("Загрузка предметов...")
    } else if (!snapshot.roomsAvailable && snapshot.rooms.isEmpty()) {
        ZifraEmptyState(
            icon = ZifraIcons.Warning,
            title = "Предметы недоступны",
            message = "Список комнат не загрузился. Это не означает, что комнат нет.",
            actionLabel = if (onRetryRooms != null) "Повторить обновление" else null,
            onAction = onRetryRooms,
        )
    } else if (snapshot.rooms.isEmpty()) {
        Text(if (stale) "Нет сохранённого списка предметов" else "В доступном списке пока нет предметов.",
            style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    } else {
        Spacer(Modifier.height(ZifraSpacing.md))
        Text(
            text = "Комнаты и предметы (${snapshot.rooms.size})",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
        )
        CompactSearchBox(
            value = roomQuery,
            onValueChange = { roomQuery = it },
            placeholder = "Поиск предмета или преподавателя",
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
                    border = BorderStroke(0.5.dp, colors.border.copy(alpha = if (colors.isLight) 0.90f else 0.52f)),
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
                            border = BorderStroke(0.5.dp, colors.border.copy(alpha = if (colors.isLight) 0.90f else 0.52f)),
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
private fun RealCourseCard(
    course: EiosCourse,
    onClick: () -> Unit,
) {
    val colors = LocalZifraColors.current
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier.fillMaxWidth().zifraPressScale(interaction, pressedScale = 0.985f),
        shape = ZifraShapes.card,
        color = colors.surface,
        border = BorderStroke(if (colors.isLight) 0.75.dp else 0.5.dp, colors.border.copy(alpha = if (colors.isLight) 1f else 0.52f)),
        shadowElevation = if (colors.isLight) 2.dp else 0.dp,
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
    stale: Boolean = false,
    initialPeerQuery: String? = null,
    onConsumeInitialPeerQuery: () -> Unit = {},
    onRefreshThreads: () -> Unit = {},
    onThreadClick: (EiosChatThread) -> Unit,
) {
    val colors = LocalZifraColors.current
    val scope = rememberCoroutineScope()
    var threadSearch by rememberSaveable { mutableStateOf("") }
    // Empty or unavailable data is not a request to search the people directory.
    // Open it only after the learner taps Write or a deliberate teacher shortcut.
    var showPeers by rememberSaveable { mutableStateOf(false) }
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
                text = when {
                    loadingThreads -> "Обновление"
                    stale -> "Сохранённые диалоги: ${snapshot.threads.size}"
                    !snapshot.chatAvailable -> "Список недоступен"
                    else -> "Диалогов: ${snapshot.threads.size}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
        }
        Surface(
            onClick = { showPeers = !showPeers },
            shape = ZifraShapes.full,
            color = if (showPeers) colors.surfaceSelected else colors.surfaceElevated,
            border = BorderStroke(0.5.dp, colors.border.copy(alpha = if (colors.isLight) 0.90f else 0.52f)),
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
            enabled = !loadingThreads,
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
            border = BorderStroke(0.5.dp, colors.border.copy(alpha = if (colors.isLight) 0.90f else 0.52f)),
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
            message = "Не удалось загрузить переписки ЭИОС. Повторите обновление позже.",
            actionLabel = "Повторить",
            onAction = onRefreshThreads,
        )
        return
    }
    if (snapshot.threads.isEmpty() && !loadingThreads) {
        ZifraEmptyState(
            icon = if (stale) ZifraIcons.Warning else ZifraIcons.Chat,
            title = if (stale) "Нет сохранённых переписок" else "Переписок пока нет",
            message = if (stale) "Список диалогов не обновился." else "Откройте каталог, чтобы выбрать преподавателя или одногруппника.",
            actionLabel = if (!stale && !showPeers) "Начать диалог" else null,
            onAction = { showPeers = true },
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
    if (visibleThreads.isEmpty() && threadSearch.isNotBlank() && snapshot.threads.isNotEmpty()) {
        ZifraEmptyState(
            icon = ZifraIcons.Chat, title = "Ничего не найдено",
            message = "Измените запрос или вернитесь к списку диалогов.",
            actionLabel = "Сбросить поиск", onAction = { threadSearch = "" },
        )
    } else if (visibleThreads.isNotEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ZifraShapes.card,
            color = colors.surface,
            border = BorderStroke(0.5.dp, colors.border.copy(alpha = if (colors.isLight) 0.90f else 0.52f)),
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val listState = rememberLazyListState()
    val threadId = thread.numericId
    val pageMutex = remember(thread.id) { Mutex() }
    var history by remember(thread.id) { mutableStateOf(ChatHistory()) }
    val messages = history.messages
    var loading by remember(thread.id) { mutableStateOf(threadId != null) }
    var olderLoading by remember(thread.id) { mutableStateOf(false) }
    var olderError by remember(thread.id) { mutableStateOf<String?>(null) }
    var error by remember(thread.id) { mutableStateOf<String?>(null) }
    var draft by remember(thread.id) { mutableStateOf("") }
    var pendingFiles by remember(thread.id) { mutableStateOf<List<EiosUploadedFile>>(emptyList()) }
    var uploadingFile by remember(thread.id) { mutableStateOf(false) }
    var sending by remember(thread.id) { mutableStateOf(false) }
    val chatFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val targetThreadId = threadId ?: return@rememberLauncherForActivityResult
        if (uri == null || uploadingFile || pendingFiles.size >= 5) return@rememberLauncherForActivityResult
        uploadingFile = true
        error = null
        scope.launch {
            val loaded = readPickedAttachment(context, uri, MAX_CHAT_UPLOAD_BYTES)
            val triple = loaded.getOrElse { err ->
                error = err.message ?: "Не удалось прочитать выбранный файл."
                uploadingFile = false
                return@launch
            }
            when (val res = repository.uploadChatFile(targetThreadId, triple.first, triple.third, triple.second)) {
                is EiosActionResult.Success -> {
                    pendingFiles = pendingFiles + res.value
                    error = null
                }
                is EiosActionResult.Error -> error = res.message
            }
            uploadingFile = false
        }
    }

    LaunchedEffect(threadId, lifecycleOwner) {
        if (threadId == null) {
            error = "Идентификатор диалога недоступен."
            loading = false
            return@LaunchedEffect
        }
        repository.markChatRead(threadId)
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                pageMutex.withLock {
                    when (val res = repository.loadChatPage(threadId)) {
                        is EiosActionResult.Success -> {
                            val previousNewest = history.messages.lastOrNull()?.id
                            val atEnd = !listState.canScrollForward && !listState.isScrollInProgress
                            history = history.withLatest(res.value)
                            error = null
                            if (shouldFollowLatest(previousNewest, history.messages.lastOrNull()?.id, atEnd)) {
                                listState.requestScrollToItem(history.messages.lastIndex + if (history.hasMore) 1 else 0)
                            }
                        }
                        is EiosActionResult.Error -> {
                            if (history.messages.isEmpty()) error = res.message
                        }
                    }
                    loading = false
                }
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
            history.pinned?.let { pinned ->
                Surface(color = colors.surfaceElevated) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(3.dp).height(36.dp).background(colors.scheduleAccent, CircleShape))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Закреплено", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Text(
                                pinned.text.ifBlank { pinned.files.firstOrNull()?.name ?: "Сообщение" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                HorizontalDivider(color = colors.divider)
            }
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
                        if (history.hasMore && threadId != null) {
                            item(key = "chat-older") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = ZifraSpacing.sm),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.xs),
                                ) {
                                    ZifraButton(
                                        text = "Показать раньше",
                                        enabled = !olderLoading,
                                        loading = olderLoading,
                                        style = ZifraButtonStyle.GHOST,
                                        onClick = {
                                            if (olderLoading) return@ZifraButton
                                            olderLoading = true
                                            olderError = null
                                            scope.launch {
                                                try {
                                                    pageMutex.withLock {
                                                        val cursor = history.before ?: return@withLock
                                                        if (!history.hasMore) return@withLock
                                                        when (val result = repository.loadChatPage(threadId, before = cursor)) {
                                                            is EiosActionResult.Success -> history = history.withOlder(result.value)
                                                            is EiosActionResult.Error -> olderError = result.message
                                                        }
                                                    }
                                                } finally {
                                                    olderLoading = false
                                                }
                                            }
                                        },
                                    )
                                    olderError?.let {
                                        Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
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
                                            ChatAttachmentItem(
                                                file = file,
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
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (pendingFiles.isNotEmpty() || uploadingFile) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (uploadingFile) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.surfaceElevated,
                                        border = BorderStroke(0.5.dp, colors.border),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(12.dp),
                                                strokeWidth = 1.8.dp,
                                                color = colors.scheduleAccent,
                                            )
                                            Text(
                                                "Загрузка файла…",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary,
                                            )
                                        }
                                    }
                                }
                                pendingFiles.forEach { uploaded ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.surfaceElevated,
                                        border = BorderStroke(0.5.dp, colors.border),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = ZifraIcons.AttachFile,
                                                contentDescription = null,
                                                tint = colors.scheduleAccent,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                uploaded.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = 160.dp),
                                            )
                                            Surface(
                                                onClick = {
                                                    pendingFiles = pendingFiles.filterNot { it.id == uploaded.id }
                                                },
                                                shape = CircleShape,
                                                color = Color.Transparent,
                                                modifier = Modifier.size(22.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = ZifraIcons.Close,
                                                        contentDescription = "Убрать файл",
                                                        tint = colors.textSecondary,
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val canAttach = !sending && !uploadingFile && pendingFiles.size < 5
                            Surface(
                                onClick = { chatFilePicker.launch(arrayOf("*/*")) },
                                enabled = canAttach,
                                shape = CircleShape,
                                color = colors.surfaceElevated,
                                border = BorderStroke(0.5.dp, colors.border.copy(alpha = if (colors.isLight) 0.90f else 0.52f)),
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (uploadingFile) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = colors.scheduleAccent,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = ZifraIcons.AttachFile,
                                            contentDescription = "Прикрепить файл",
                                            tint = if (canAttach) colors.textPrimary else colors.textSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                            val draftState = rememberTextFieldState(initialText = draft)
                            LaunchedEffect(draft) {
                                if (draftState.text.toString() != draft) {
                                    draftState.setTextAndPlaceCursorAtEnd(draft)
                                }
                            }
                            LaunchedEffect(draftState) {
                                snapshotFlow { draftState.text.toString() }.collect { current ->
                                    if (current != draft) draft = current
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = colors.surfaceElevated,
                                border = BorderStroke(0.5.dp, colors.border.copy(alpha = if (colors.isLight) 0.90f else 0.52f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (draftState.text.isEmpty()) {
                                        Text("Сообщение…", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                                    }
                                    BasicTextField(
                                        state = draftState,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                        cursorBrush = SolidColor(colors.scheduleAccent),
                                        lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 4),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            val canSend = (draft.isNotBlank() || pendingFiles.isNotEmpty()) && !sending && !uploadingFile
                            Surface(
                                onClick = {
                                    val text = draft.trim()
                                    val fileIds = pendingFiles.map { it.id }
                                    if ((text.isEmpty() && fileIds.isEmpty()) || sending || uploadingFile) return@Surface
                                    sending = true
                                    scope.launch {
                                        when (val res = repository.sendChatMessage(threadId, text, fileIds)) {
                                            is EiosActionResult.Success -> {
                                                draft = ""
                                                pendingFiles = emptyList()
                                                error = null
                                                pageMutex.withLock {
                                                    when (val reload = repository.loadChatPage(threadId)) {
                                                        is EiosActionResult.Success -> {
                                                            history = history.withLatest(reload.value)
                                                            if (history.messages.isNotEmpty()) {
                                                                listState.requestScrollToItem(history.messages.lastIndex + if (history.hasMore) 1 else 0)
                                                            }
                                                        }
                                                        is EiosActionResult.Error -> Unit
                                                    }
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
}

private suspend fun readPickedAttachment(
    context: android.content.Context,
    uri: android.net.Uri,
    maxBytes: Int,
): Result<Triple<String, String, ByteArray>> = withContext(Dispatchers.IO) {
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
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0
            val maxMb = (maxBytes / (1024 * 1024)).coerceAtLeast(1)
            while (true) {
                val n = stream.read(buf)
                if (n <= 0) break
                total += n
                if (total > maxBytes) {
                    error("Файл превышает лимит $maxMb МБ.")
                }
                out.write(buf, 0, n)
            }
            out.toByteArray()
        } ?: error("Не удалось прочитать файл.")
        Triple(displayName, mime, bytes)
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
            val loaded = readPickedAttachment(context, uri, MAX_TASK_UPLOAD_BYTES)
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
                                border = BorderStroke(0.5.dp, colors.border.copy(alpha = if (colors.isLight) 0.90f else 0.52f)),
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
