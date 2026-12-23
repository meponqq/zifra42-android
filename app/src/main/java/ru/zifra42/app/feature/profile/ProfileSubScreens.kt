package ru.zifra42.app.feature.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.zifra42.app.core.data.AcademicCalendarInfo
import ru.zifra42.app.core.data.BackendResult
import ru.zifra42.app.core.data.NewsFeedResult
import ru.zifra42.app.core.data.NewsItem
import ru.zifra42.app.core.data.ProfileBackendRepository
import ru.zifra42.app.core.data.ServerNotificationSettings
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraButtonStyle
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraEmptyState
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraListItem
import ru.zifra42.app.core.designsystem.ZifraSegmentedControl
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraToolbarButton
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.model.reminderLeadOptions
import ru.zifra42.app.core.security.AuthSession

enum class ProfileSection {
    HUB,
    NOTIFICATIONS,
    NEWS,
    CALENDAR,
    APPEARANCE,
    APP_SECURITY,
}

private enum class NewsTab(val label: String, val wire: String) {
    UPDATES("Обновления", "updates"),
    NEWS("Новости", "news"),
}

private val studyDays = listOf(
    1 to "Пн",
    2 to "Вт",
    3 to "Ср",
    4 to "Чт",
    5 to "Пт",
    6 to "Сб",
)

@Composable
internal fun SubScreenHeader(
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
    ) {
        ZifraToolbarButton(
            icon = ZifraIcons.ChevronLeft,
            contentDescription = "Назад в профиль",
            onClick = onBack,
            tint = colors.textPrimary,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

@Composable
internal fun NotificationsSubScreen(
    settings: UserSettings,
    session: AuthSession,
    repository: ProfileBackendRepository?,
    onBack: () -> Unit,
    onOpenAuth: () -> Unit,
    onNotifyClassesChange: (Boolean) -> Unit,
    onNotifyChangesChange: (Boolean) -> Unit,
    onNotifyDeadlinesChange: (Boolean) -> Unit,
    onAutoDayRemindersChange: (Boolean) -> Unit,
    onLiveLessonNotificationChange: (Boolean) -> Unit,
    onReminderLeadMinutesChange: (Int) -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onServerSummaryChanged: (String) -> Unit,
) {
    val colors = LocalZifraColors.current
    val scope = rememberCoroutineScope()
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    var serverLoading by remember { mutableStateOf(false) }
    var serverSaving by remember { mutableStateOf(false) }
    var serverError by remember { mutableStateOf<String?>(null) }
    var serverSettings by remember { mutableStateOf<ServerNotificationSettings?>(null) }
    var testStatus by remember { mutableStateOf<String?>(null) }
    var testFailed by remember { mutableStateOf(false) }
    var testBusy by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }

    val canSyncServer = repository != null && session.isAuthenticated && !session.accessToken.isNullOrBlank()
    LaunchedEffect(canSyncServer, settings.group, reloadKey) {
        if (!canSyncServer || repository == null) {
            serverSettings = null
            serverError = null
            return@LaunchedEffect
        }
        serverLoading = true
        serverError = null
        when (val res = repository.loadServerNotifications(settings.group)) {
            is BackendResult.Success -> {
                serverSettings = res.value
                val count = res.value.enabledCount(session.eiosLinked)
                val total = res.value.totalCount(session.eiosLinked)
                onServerSummaryChanged("Telegram: $count из $total")
            }
            BackendResult.NotAuthenticated -> serverError = "Сессия истекла. Войдите снова."
            is BackendResult.Error -> serverError = res.message
        }
        serverLoading = false
    }

    fun toggleServer(field: String, applyLocal: (ServerNotificationSettings) -> ServerNotificationSettings) {
        val current = serverSettings ?: return
        val repo = repository ?: return
        if (serverSaving) return
        val next = applyLocal(current)
        serverSettings = next
        serverSaving = true
        serverError = null
        scope.launch {
            when (val res = repo.toggleServerNotification(field)) {
                is BackendResult.Success -> {
                    val count = next.enabledCount(session.eiosLinked)
                    val total = next.totalCount(session.eiosLinked)
                    onServerSummaryChanged("Telegram: $count из $total")
                }
                BackendResult.NotAuthenticated -> {
                    serverSettings = current
                    serverError = "Сессия истекла. Войдите снова."
                }
                is BackendResult.Error -> {
                    serverSettings = current
                    serverError = res.message
                }
            }
            serverSaving = false
        }
    }

    fun changeDays(day: Int? = null, action: String? = null) {
        val current = serverSettings ?: return
        val repo = repository ?: return
        if (serverSaving) return
        if (day != null && current.digestDays.size == 1 && current.digestDays.contains(day)) {
            serverError = "Оставьте хотя бы один день рассылки."
            return
        }
        serverSaving = true
        serverError = null
        scope.launch {
            when (val res = repo.updateDigestDays(day = day, action = action)) {
                is BackendResult.Success -> serverSettings = current.copy(digestDays = res.value)
                BackendResult.NotAuthenticated -> serverError = "Сессия истекла. Войдите снова."
                is BackendResult.Error -> serverError = res.message
            }
            serverSaving = false
        }
    }

    LazyColumn(
        modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
        contentPadding = PaddingValues(
            start = ZifraSpacing.screenHorizontal,
            end = ZifraSpacing.screenHorizontal,
            top = ZifraSpacing.md,
            bottom = ZifraSpacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(ZifraSpacing.lg),
    ) {
        item(key = "header") {
            SubScreenHeader(
                title = "Уведомления",
                onBack = onBack,
                trailing = if (canSyncServer) {
                    {
                        ZifraToolbarButton(
                            icon = ZifraIcons.Refresh,
                            contentDescription = "Обновить настройки",
                            onClick = { if (!serverLoading) reloadKey += 1 },
                        )
                    }
                } else null,
            )
        }

        item(key = "telegram-section") {
            Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                SectionLabel("Telegram-бот")
                if (!canSyncServer) {
                    ZifraCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                        ) {
                            Text(
                                "Войдите, чтобы синхронизировать рассылки бота",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                            Text(
                                "Утренняя сводка, замены, оценки и задания из ЭИОС настраиваются здесь и работают в Telegram.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                            ZifraButton(
                                text = "Войти в аккаунт",
                                onClick = onOpenAuth,
                                modifier = Modifier.fillMaxWidth(),
                                style = ZifraButtonStyle.SECONDARY,
                            )
                        }
                    }
                } else if (serverLoading && serverSettings == null) {
                    ZifraCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.scheduleAccent)
                            Text("Загружаем настройки Telegram-бота…", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                } else {
                    serverError?.let { err ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = ZifraShapes.small,
                            color = colors.error.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, colors.error.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                            ) {
                                Text(err, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                Text(
                                    "Повторить",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.scheduleAccent,
                                    modifier = Modifier.clickable { reloadKey += 1 },
                                )
                            }
                        }
                    }
                    serverSettings?.let { s ->
                        ZifraCard {
                            Column {
                                ToggleRow(
                                    title = "Расписание утром в 07:40",
                                    subtitle = "Сводка пар и кабинетов по времени колледжа",
                                    checked = s.notifyMorning,
                                    onCheckedChange = { v -> toggleServer("notify_morning") { it.copy(notifyMorning = v) } },
                                )
                                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                ToggleRow(
                                    title = "Замены и изменения",
                                    subtitle = "Если сменили кабинет или перенесли пару",
                                    checked = s.notifyChanges,
                                    onCheckedChange = { v -> toggleServer("notify_changes") { it.copy(notifyChanges = v) } },
                                )
                                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                ToggleRow(
                                    title = "Напоминание за 10 мин до пары",
                                    subtitle = "С номером кабинета и временем начала",
                                    checked = s.notifyBeforePair,
                                    onCheckedChange = { v -> toggleServer("notify_before_pair") { it.copy(notifyBeforePair = v) } },
                                )
                                if (session.eiosLinked) {
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ToggleRow(
                                        title = "Оценки и пропуски",
                                        subtitle = "Новые баллы и отметки в ЭИОС",
                                        checked = s.notifyMarks,
                                        onCheckedChange = { v -> toggleServer("notify_marks") { it.copy(notifyMarks = v) } },
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ToggleRow(
                                        title = "Новые задания и файлы",
                                        subtitle = "Публикации и материалы преподавателей",
                                        checked = s.notifyAssignments,
                                        onCheckedChange = { v -> toggleServer("notify_assignments") { it.copy(notifyAssignments = v) } },
                                    )
                                }
                                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        SettingLabel("Дни уведомлений")
                                        Spacer(Modifier.weight(1f))
                                        Text(
                                            "${s.digestDays.size} из 6",
                                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                            color = colors.textSecondary,
                                        )
                                    }
                                    Text(
                                        "Для утренней сводки и напоминаний, не для замен.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        studyDays.forEach { (num, short) ->
                                            val selected = s.digestDays.contains(num)
                                            Surface(
                                                onClick = { changeDays(day = num) },
                                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 42.dp),
                                                shape = ZifraShapes.control,
                                                color = if (selected) colors.scheduleAccent.copy(alpha = 0.16f) else colors.surfaceElevated,
                                                border = BorderStroke(1.dp, if (selected) colors.scheduleAccent else colors.border),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = short,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        ),
                                                        color = if (selected) colors.scheduleAccent else colors.textSecondary,
                                                        textAlign = TextAlign.Center,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                                        val isWeekdays = s.digestDays == setOf(1, 2, 3, 4, 5)
                                        val isAll = s.digestDays == setOf(1, 2, 3, 4, 5, 6)
                                        PresetChip("Пн-Пт", selected = isWeekdays) { if (!isWeekdays) changeDays(action = "weekdays") }
                                        PresetChip("Пн-Сб", selected = isAll) { if (!isAll) changeDays(action = "all") }
                                    }
                                    ZifraButton(
                                        text = if (testBusy) "Отправляем…" else "Тест в Telegram",
                                        onClick = {
                                            val repo = repository ?: return@ZifraButton
                                            if (testBusy) return@ZifraButton
                                            testBusy = true
                                            testStatus = null
                                            scope.launch {
                                                when (val res = repo.sendServerTestNotification("morning")) {
                                                    is BackendResult.Success -> {
                                                        testFailed = false
                                                        testStatus = res.value
                                                    }
                                                    BackendResult.NotAuthenticated -> {
                                                        testFailed = true
                                                        testStatus = "Сессия истекла."
                                                    }
                                                    is BackendResult.Error -> {
                                                        testFailed = true
                                                        testStatus = res.message
                                                    }
                                                }
                                                testBusy = false
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        style = ZifraButtonStyle.SECONDARY,
                                        enabled = !testBusy,
                                        leadingIcon = ZifraIcons.Send,
                                    )
                                    testStatus?.let { status ->
                                        Text(
                                            text = status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (testFailed) colors.error else colors.success,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "device-section") {
            Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                SectionLabel("Телефон (Android)")
                ZifraCard {
                    Column {
                        ToggleRow(
                            title = "Напоминания о парах",
                            subtitle = "Кнопка «Напомнить за ${settings.reminderLeadMinutes} мин» в карточке",
                            checked = settings.notifyClasses,
                            onCheckedChange = onNotifyClassesChange,
                        )
                        AnimatedVisibility(
                            visible = settings.notifyClasses,
                            enter = if (animationsEnabled) fadeIn() + expandVertically() else EnterTransition.None,
                            exit = if (animationsEnabled) fadeOut() + shrinkVertically() else ExitTransition.None,
                        ) {
                            Column {
                                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                Column(
                                    modifier = Modifier.padding(horizontal = ZifraSpacing.lg, vertical = ZifraSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                                ) {
                                    SettingLabel("За сколько напоминать")
                                    ZifraSegmentedControl(
                                        options = reminderLeadOptions,
                                        selected = settings.reminderLeadMinutes,
                                        label = { "$it мин" },
                                        onSelect = onReminderLeadMinutesChange,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                ToggleRow(
                                    title = "Автонапоминания на день",
                                    subtitle = "Ставить на будущие пары при загрузке дня",
                                    checked = settings.autoDayReminders,
                                    onCheckedChange = onAutoDayRemindersChange,
                                )
                            }
                        }
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                        ToggleRow(
                            title = "Живое уведомление пары",
                            subtitle = "Индикатор прогресса и времени в шторке",
                            checked = settings.liveLessonNotification,
                            onCheckedChange = onLiveLessonNotificationChange,
                        )
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                        ToggleRow(
                            title = "Изменения и замены",
                            subtitle = "Оповещать при переносе кабинета или отмене",
                            checked = settings.notifyChanges,
                            onCheckedChange = onNotifyChangesChange,
                        )
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                        ToggleRow(
                            title = "Дедлайны ЭИОС",
                            subtitle = "Предупреждать о скорых сроках сдачи работ",
                            checked = settings.notifyDeadlines,
                            onCheckedChange = onNotifyDeadlinesChange,
                        )
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                        ZifraListItem(
                            title = "Тестовое на телефон",
                            subtitle = "Пример уведомления с кнопкой «Отложить»",
                            leadingIcon = ZifraIcons.NotificationsActive,
                            onClick = onSendTestNotification,
                        )
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                        ZifraListItem(
                            title = "Системные настройки Android",
                            subtitle = "Разрешения и каналы уведомлений",
                            leadingIcon = ZifraIcons.Bell,
                            onClick = onOpenNotificationSettings,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalZifraColors.current
    Surface(
        onClick = onClick,
        shape = ZifraShapes.full,
        color = if (selected) colors.surfaceSelected else colors.surfaceElevated,
        border = BorderStroke(1.dp, if (selected) colors.scheduleAccent else colors.border),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) colors.textPrimary else colors.textSecondary,
        )
    }
}

@Composable
internal fun NewsSubScreen(
    repository: ProfileBackendRepository?,
    onBack: () -> Unit,
    onCheckUpdates: (() -> Unit)?,
    onOpenUrl: (String) -> Unit,
    onUnreadChanged: (Int) -> Unit,
) {
    val colors = LocalZifraColors.current
    val scope = rememberCoroutineScope()
    var activeTab by rememberSaveable { mutableStateOf(NewsTab.UPDATES) }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<NewsFeedResult?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeTab, reloadKey) {
        val repo = repository ?: return@LaunchedEffect
        loading = true
        val loaded = repo.loadNews(activeTab.wire)
        result = loaded
        if (loaded is NewsFeedResult.Ready && !loaded.fromGitHubFallback) {
            val unread = loaded.items.filter { it.unread }
            unread.forEach { repo.markNewsRead(it.id) }
            if (unread.isNotEmpty()) onUnreadChanged(0)
        }
        loading = false
    }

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
        item(key = "header") {
            SubScreenHeader(
                title = "Новости и обновления",
                onBack = onBack,
                trailing = {
                    ZifraToolbarButton(
                        icon = ZifraIcons.Refresh,
                        contentDescription = "Обновить ленту",
                        onClick = { if (!loading) reloadKey += 1 },
                    )
                },
            )
        }
        item(key = "tabs") {
            ZifraSegmentedControl(
                options = NewsTab.entries,
                selected = activeTab,
                label = { it.label },
                onSelect = { activeTab = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (loading && result == null) {
            item(key = "loading") {
                ZifraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.scheduleAccent)
                        Text("Загружаем ${activeTab.label.lowercase()}…", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
        } else {
            when (val current = result) {
                is NewsFeedResult.Ready -> {
                    if (current.fromGitHubFallback) {
                        item(key = "gh-note") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                            ) {
                                Text(
                                    text = "Список изменений из GitHub Releases",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                if (onCheckUpdates != null) {
                                    Text(
                                        text = "Проверить апдейт",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.scheduleAccent,
                                        modifier = Modifier.clickable(onClick = onCheckUpdates),
                                    )
                                }
                            }
                        }
                    }
                    if (current.items.isEmpty()) {
                        item(key = "empty") {
                            ZifraEmptyState(
                                icon = ZifraIcons.Info,
                                title = "Пока пусто",
                                message = "Здесь появятся свежие публикации и списки изменений.",
                            )
                        }
                    } else {
                        items(current.items, key = { it.id }) { item ->
                            NewsItemCard(
                                item = item,
                                onOpenUrl = onOpenUrl,
                                onReact = { emoji ->
                                    val repo = repository ?: return@NewsItemCard
                                    scope.launch {
                                        val res = repo.setNewsReaction(item.id, emoji)
                                        if (res is BackendResult.Success) {
                                            result = current.copy(
                                                items = current.items.map { existing ->
                                                    if (existing.id == item.id) existing.copy(reactions = res.value) else existing
                                                },
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
                NewsFeedResult.ServerDisabled -> {
                    item(key = "disabled") {
                        ZifraEmptyState(
                            icon = ZifraIcons.Info,
                            title = "Новости скоро появятся",
                            message = "Серверная лента новостей сейчас отключена. Обновления приложения доступны во вкладке «Обновления».",
                            actionLabel = "Открыть обновления",
                            onAction = { activeTab = NewsTab.UPDATES },
                        )
                    }
                }
                is NewsFeedResult.Error -> {
                    item(key = "error") {
                        ZifraEmptyState(
                            icon = ZifraIcons.Warning,
                            title = "Не удалось загрузить",
                            message = current.message,
                            actionLabel = "Повторить",
                            onAction = { reloadKey += 1 },
                        )
                    }
                }
                null -> Unit
            }
        }
    }
}

@Composable
private fun NewsItemCard(
    item: NewsItem,
    onOpenUrl: (String) -> Unit,
    onReact: (String?) -> Unit,
) {
    val colors = LocalZifraColors.current
    ZifraCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
            ) {
                if (item.unread) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.scheduleAccent))
                }
                item.version?.let { ver ->
                    Box(
                        modifier = Modifier
                            .clip(ZifraShapes.full)
                            .background(colors.scheduleAccent.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = ver,
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontWeight = FontWeight.Bold),
                            color = colors.scheduleAccent,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (item.publishedLabel.isNotBlank()) {
                    Text(item.publishedLabel, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
            if (item.body.isNotBlank()) {
                Text(item.body, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            NewsBulletGroup("Новые функции", item.features)
            NewsBulletGroup("Исправлено", item.fixes)
            NewsBulletGroup("Известные баги", item.knownIssues)
            if (item.reactions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item.reactions.forEach { reaction ->
                        Surface(
                            onClick = { onReact(if (reaction.reacted) null else reaction.emoji) },
                            shape = ZifraShapes.full,
                            color = if (reaction.reacted) colors.scheduleAccent.copy(alpha = 0.18f) else colors.surfaceElevated,
                            border = BorderStroke(1.dp, if (reaction.reacted) colors.scheduleAccent else colors.border),
                        ) {
                            Text(
                                text = if (reaction.count > 0) "${reaction.emoji} ${reaction.count}" else reaction.emoji,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }
            item.htmlUrl?.let { url ->
                Row(
                    modifier = Modifier
                        .clip(ZifraShapes.tiny)
                        .clickable(role = Role.Button) { onOpenUrl(url) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Подробнее на GitHub",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.scheduleAccent,
                    )
                    Icon(ZifraIcons.ChevronRight, null, modifier = Modifier.size(14.dp), tint = colors.scheduleAccent)
                }
            }
        }
    }
}

@Composable
private fun NewsBulletGroup(title: String, items: List<String>) {
    if (items.isEmpty()) return
    val colors = LocalZifraColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
        )
        items.forEach { line ->
            Text(
                text = "• $line",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
internal fun AcademicCalendarSubScreen(
    group: String,
    session: AuthSession,
    repository: ProfileBackendRepository?,
    onBack: () -> Unit,
    onOpenAuth: () -> Unit,
    onCaptionLoaded: (String) -> Unit,
) {
    val colors = LocalZifraColors.current
    val today = remember { CollegeTime.now().toLocalDate() }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<AcademicCalendarInfo?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    val canLoad = repository != null && session.isAuthenticated && !session.accessToken.isNullOrBlank()
    LaunchedEffect(canLoad, group, reloadKey) {
        if (!canLoad || repository == null) {
            info = null
            error = null
            return@LaunchedEffect
        }
        loading = true
        error = null
        when (val res = repository.loadAcademicCalendar(group, today)) {
            is BackendResult.Success -> {
                info = res.value
                onCaptionLoaded(res.value.sessionCaption)
            }
            BackendResult.NotAuthenticated -> error = "Сессия истекла. Войдите снова."
            is BackendResult.Error -> error = res.message
        }
        loading = false
    }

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
        item(key = "header") {
            SubScreenHeader(
                title = "Учебный календарь",
                onBack = onBack,
                trailing = if (canLoad) {
                    {
                        ZifraToolbarButton(
                            icon = ZifraIcons.Refresh,
                            contentDescription = "Обновить календарь",
                            onClick = { if (!loading) reloadKey += 1 },
                        )
                    }
                } else null,
            )
        }
        if (!canLoad) {
            item(key = "guest") {
                ZifraEmptyState(
                    icon = ZifraIcons.Calendar,
                    title = "Войдите для дат семестра",
                    message = "Точные даты сессии и каникул загружаются с сервера для вашей группы.",
                    actionLabel = "Войти в аккаунт",
                    onAction = onOpenAuth,
                )
            }
        } else if (loading && info == null) {
            item(key = "loading") {
                ZifraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.scheduleAccent)
                        Text("Загружаем даты семестра…", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
        } else if (error != null && info == null) {
            item(key = "error") {
                ZifraEmptyState(
                    icon = ZifraIcons.Warning,
                    title = "Календарь недоступен",
                    message = error ?: "Попробуйте повторить.",
                    actionLabel = "Повторить",
                    onAction = { reloadKey += 1 },
                )
            }
        } else {
            info?.let { cal ->
                item(key = "semester") {
                    ZifraCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = cal.semester,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                )
                                cal.progressPct?.let { pct ->
                                    Text(
                                        text = "$pct%",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge).copy(fontWeight = FontWeight.Bold),
                                        color = colors.scheduleAccent,
                                    )
                                }
                            }
                            if (group.isNotBlank()) {
                                Text("Группа: $group", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            cal.progressPct?.let { pct ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(ZifraShapes.full)
                                        .background(colors.surfaceSelected),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight()
                                            .graphicsLayer {
                                                transformOrigin = TransformOrigin(0f, 0.5f)
                                                scaleX = (pct / 100f).coerceIn(0f, 1f)
                                            }
                                            .clip(ZifraShapes.full)
                                            .background(colors.scheduleAccent),
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "countdowns") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                    ) {
                        CalendarMetricCard(
                            title = "Сессия",
                            value = cal.sessionValue,
                            label = cal.sessionLabel,
                            modifier = Modifier.weight(1f),
                        )
                        CalendarMetricCard(
                            title = "Каникулы",
                            value = cal.vacationValue,
                            label = cal.vacationLabel,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "dates") {
                    ZifraCard {
                        Column {
                            ZifraListItem(title = "Начало семестра", subtitle = cal.startLabel, leadingIcon = ZifraIcons.Today)
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            ZifraListItem(title = "Начало сессии", subtitle = cal.sessionDateLabel, leadingIcon = ZifraIcons.Task)
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            ZifraListItem(title = "Начало каникул", subtitle = cal.vacationDateLabel, leadingIcon = ZifraIcons.Sparkle)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarMetricCard(
    title: String,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    ZifraCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Text(
                text = value,
                style = ZifraTypography.tabular(MaterialTheme.typography.headlineMedium).copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        }
    }
}
