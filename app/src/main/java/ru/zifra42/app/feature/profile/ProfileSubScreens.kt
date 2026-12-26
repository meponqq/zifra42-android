package ru.zifra42.app.feature.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.res.painterResource
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.R
import ru.zifra42.app.core.model.decodeCollegeRoom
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import ru.zifra42.app.core.notifications.PushTransportBridge
import ru.zifra42.app.core.notifications.SystemPermissionHelper
import ru.zifra42.app.core.notifications.ZifraNotificationChannels
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import ru.zifra42.app.core.data.AcademicCalendarInfo
import ru.zifra42.app.core.data.BackendResult
import ru.zifra42.app.core.data.DeviceTunnelRepository
import ru.zifra42.app.core.data.DeviceTunnelResult
import ru.zifra42.app.core.data.DeviceTunnelState
import ru.zifra42.app.core.data.NewsCommentItem
import ru.zifra42.app.core.data.NewsFeedResult
import ru.zifra42.app.core.data.NewsItem
import ru.zifra42.app.core.data.ProfileBackendRepository
import ru.zifra42.app.core.data.ServerNotificationSettings
import ru.zifra42.app.core.designsystem.LiveBreathingDot
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraBottomSheet
import ru.zifra42.app.core.designsystem.ZifraBrandLogo
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraButtonStyle
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraEmptyState
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraListItem
import ru.zifra42.app.core.designsystem.ZifraSegmentedControl
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTextField
import ru.zifra42.app.core.designsystem.ZifraToolbarButton
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.NotificationDeliveryMode
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.model.reminderLeadOptions
import ru.zifra42.app.core.security.AuthSession
import java.util.UUID

enum class ProfileSection {
    HUB,
    NOTIFICATIONS,
    WIDGETS,
    NEWS,
    CALENDAR,
    APPEARANCE,
    WALLPAPER_EDITOR,
    APP_SECURITY,
    TUNNEL,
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

private enum class NotifPreviewScenario(val label: String) {
    LIVE("Ход пары"),
    REMINDER("Перед парой"),
    DIGEST("Сводка"),
    CHANGE("Замена"),
}

@Composable
private fun NotificationLivePreviewCard(
    settings: UserSettings,
    notificationsGranted: Boolean,
    canSyncServer: Boolean,
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val appActive = settings.deliveryMode != NotificationDeliveryMode.TELEGRAM_ONLY
    val tgActive = settings.deliveryMode != NotificationDeliveryMode.APP_ONLY
    val hasLive = appActive && settings.liveLessonNotification
    val isPrivate = settings.privacyScreenEnabled || settings.biometricLockEnabled

    var scenario by rememberSaveable { mutableStateOf(NotifPreviewScenario.LIVE) }
    var channelTg by rememberSaveable { mutableStateOf(false) }

    val availableScenarios = remember(appActive, settings.notifyMorningDigest, settings.notifyWeeklyDigest, settings.notifyChanges) {
        buildList {
            if (appActive) add(NotifPreviewScenario.LIVE)
            add(NotifPreviewScenario.REMINDER)
            if (settings.notifyMorningDigest || settings.notifyWeeklyDigest) add(NotifPreviewScenario.DIGEST)
            if (settings.notifyChanges) add(NotifPreviewScenario.CHANGE)
        }
    }
    val effectiveScenario = if (scenario in availableScenarios) scenario else availableScenarios.first()
    val showTelegram = when {
        !appActive -> true
        !tgActive -> false
        effectiveScenario == NotifPreviewScenario.LIVE -> false
        else -> channelTg
    }

    val decodedRoom = remember { decodeCollegeRoom("каб. 1418")?.substringBefore(" · ") ?: "1 корп." }
    val daysSummary = remember(settings.morningDigestDays) {
        when (settings.morningDigestDays) {
            setOf(1, 2, 3, 4, 5) -> "Пн-Пт"
            setOf(1, 2, 3, 4, 5, 6) -> "Пн-Сб"
            else -> studyDays.filter { it.first in settings.morningDigestDays }.joinToString(", ") { it.second }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SectionLabel("Предпросмотр")
            if (tgActive && appActive && effectiveScenario != NotifPreviewScenario.LIVE) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(false to "Android", true to "TG").forEach { (isTg, label) ->
                        val active = channelTg == isTg
                        Surface(
                            onClick = { channelTg = isTg },
                            modifier = Modifier.heightIn(min = 36.dp),
                            shape = ZifraShapes.control,
                            color = if (active) colors.surfaceSelected else colors.surfaceElevated,
                            border = if (active) BorderStroke(0.75.dp, colors.border) else null,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (active) colors.textPrimary else colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            availableScenarios.forEach { item ->
                val selected = item == effectiveScenario
                Surface(
                    onClick = { scenario = item },
                    shape = ZifraShapes.full,
                    color = if (selected) colors.accent.copy(alpha = 0.15f) else colors.surface,
                    border = BorderStroke(
                        if (selected) 0.9.dp else 0.5.dp,
                        if (selected) colors.accent.copy(alpha = 0.55f) else colors.border,
                    ),
                ) {
                    Text(
                        text = if (item == NotifPreviewScenario.REMINDER) "За ${settings.reminderLeadMinutes} мин" else item.label,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (selected) colors.accent else colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        ZifraCard(
            modifier = Modifier
                .animateContentSize()
                .graphicsLayer { alpha = if (!notificationsGranted && !showTelegram) 0.62f else 1f },
        ) {
            AnimatedContent(
                targetState = Triple(effectiveScenario, showTelegram, isPrivate),
                transitionSpec = {
                    if (!animationsEnabled) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(tween(160)) + slideInVertically(tween(180)) { it / 10 }) togetherWith fadeOut(tween(100))
                    }
                },
                label = "notifPreviewTransition",
            ) { (activeScenario, isTg, lockedPrivacy) ->
                if (isTg) {
                    // Realistic Telegram bot bubble preview
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ZifraBrandLogo(size = 24.dp, cornerRadius = 7.dp)
                            Text(
                                text = "Zifra 42 Bot",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.accent,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (activeScenario == NotifPreviewScenario.DIGEST) "07:40" else "сейчас",
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                color = colors.textSecondary,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 14.dp, bottomEnd = 14.dp, bottomStart = 14.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(0.5.dp, colors.border),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                when (activeScenario) {
                                    NotifPreviewScenario.DIGEST -> {
                                        Text(
                                            "Сегодня · 3 пары ($daysSummary)",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            "1. 08:30 Компьютерные сети · 1418\n2. 09:55 Иностранный язык · 1204\n4. 13:15 Проектирование ИС · 1412",
                                            style = ZifraTypography.tabular(MaterialTheme.typography.bodySmall),
                                            color = colors.textSecondary,
                                        )
                                    }
                                    NotifPreviewScenario.CHANGE -> {
                                        Text(
                                            "Замена · 4-я пара · 13:15",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.warning,
                                        )
                                        Text(
                                            "Проектирование информационных систем\nБыло: Основы БД · Зайцев П.А., каб. 1412",
                                            style = ZifraTypography.tabular(MaterialTheme.typography.bodySmall),
                                            color = colors.textSecondary,
                                        )
                                    }
                                    else -> {
                                        Text(
                                            "Через ${settings.reminderLeadMinutes} мин · Математический анализ",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            "09:55 · каб. 1418 ($decodedRoom) · Волкова М.С.",
                                            style = ZifraTypography.tabular(MaterialTheme.typography.bodySmall),
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                        if (!canSyncServer) {
                            Text(
                                text = "Пример · доставка из Telegram заработает после входа",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                } else {
                    // Authentic Android 16 Notification / Live Update ProgressStyle preview
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceSelected),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_stat_zifra),
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Text(
                                text = when (activeScenario) {
                                    NotifPreviewScenario.LIVE -> "Zifra 42 · ИС-251 · 2 пара"
                                    NotifPreviewScenario.DIGEST -> "Zifra 42 · $daysSummary · 07:40"
                                    else -> "Zifra 42 · сейчас"
                                },
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                color = colors.textSecondary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            if (activeScenario == NotifPreviewScenario.LIVE && hasLive && !lockedPrivacy) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.accent.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "55 мин",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontWeight = FontWeight.Bold),
                                        color = colors.accent,
                                    )
                                }
                            } else if (!notificationsGranted) {
                                Text(
                                    text = "Заблокировано",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.warning,
                                )
                            }
                        }

                        if (lockedPrivacy && activeScenario == NotifPreviewScenario.LIVE) {
                            Text(
                                text = "Содержимое скрыто",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Защита экрана или биометрия скрывают предмет и кабинет на экране блокировки",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        } else {
                            when (activeScenario) {
                                NotifPreviewScenario.LIVE -> {
                                    Text(
                                        text = "Математический анализ",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = "1418 ($decodedRoom) · до 11:10",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.bodySmall),
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                    )
                                    if (hasLive) {
                                        // Android 16 ProgressStyle tracker preview
                                        Box(
                                            modifier = Modifier.fillMaxWidth().height(12.dp),
                                            contentAlignment = Alignment.CenterStart,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(ZifraShapes.full)
                                                    .background(colors.surfaceSelected),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.58f)
                                                        .fillMaxHeight()
                                                        .clip(ZifraShapes.full)
                                                        .background(colors.accent),
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.58f),
                                                contentAlignment = Alignment.CenterEnd,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.textPrimary)
                                                        .border(1.5.dp, colors.accent, CircleShape),
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Скрыть до звонка",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.accent,
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "Включите «Ход пары» ниже для живой полоски до звонка",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                                NotifPreviewScenario.REMINDER -> {
                                    Text(
                                        text = "Через ${settings.reminderLeadMinutes} мин · Математический анализ",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = "каб. 1418 · Волкова М.С. · 09:55-11:10",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.bodySmall),
                                        color = colors.textSecondary,
                                    )
                                    Text(
                                        text = "Отложить на 5 мин",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.accent,
                                    )
                                }
                                NotifPreviewScenario.DIGEST -> {
                                    Text(
                                        text = "Сегодня · 3 пары",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = "08:30 Комп. сети (1418) · 09:55 Иностр. язык · 13:15 Проект. ИС",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.bodySmall),
                                        color = colors.textSecondary,
                                    )
                                }
                                NotifPreviewScenario.CHANGE -> {
                                    Text(
                                        text = "Замена · 4-я пара · 13:15",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.warning,
                                    )
                                    Text(
                                        text = "Проектирование ИС · Зайцев П.А. · каб. 1412",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.bodySmall),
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
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing?.invoke()
    }
}

@Composable
internal fun DeviceTunnelSubScreen(
    session: AuthSession,
    repository: DeviceTunnelRepository?,
    onBack: () -> Unit,
) {
    val colors = LocalZifraColors.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val authed = session.isAuthenticated && !session.accessToken.isNullOrBlank()
    var state by remember { mutableStateOf<DeviceTunnelState?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(authed, reloadKey, lifecycleOwner) {
        val repo = repository
        if (!authed || repo == null) {
            state = null
            loadError = null
            return@LaunchedEffect
        }
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                when (val result = repo.loadState()) {
                    is DeviceTunnelResult.Success -> {
                        state = result.state
                        loadError = null
                    }
                    DeviceTunnelResult.NotAuthenticated -> {
                        state = null
                        loadError = "Сессия истекла. Войдите снова."
                        break
                    }
                    is DeviceTunnelResult.Error -> {
                        loadError = result.message
                    }
                }
                delay(4_000L)
            }
        }
    }

    val current = state
    val statusTone: Color
    val statusTitle: String
    val statusDetail: String
    when {
        !authed -> {
            statusTone = colors.textSecondary
            statusTitle = "Нужен вход"
            statusDetail = "Связь через телефон работает для аккаунта ЭИОС и включается после входа."
        }
        current == null && loadError != null -> {
            statusTone = colors.error
            statusTitle = "Нет данных"
            statusDetail = "Не удалось проверить состояние связи."
        }
        current == null -> {
            statusTone = colors.warning
            statusTitle = "Проверяем…"
            statusDetail = "Запрашиваем состояние телефона на сервере."
        }
        current.online -> {
            statusTone = colors.success
            statusTitle = "Онлайн"
            statusDetail = "Запросы к ЭИОС уходят с IP этого телефона."
        }
        current.direct -> {
            statusTone = colors.warning
            statusTitle = "Офлайн"
            statusDetail = "Телефон не на связи. Запросы к ЭИОС ждут; общий выход не используется."
        }
        current.disabled -> {
            statusTone = colors.error
            statusTitle = "Не активна"
            statusDetail = "Связь с телефоном сброшена. Войдите в аккаунт заново, чтобы включить её."
        }
        else -> {
            statusTone = colors.warning
            statusTitle = "Подключаем…"
            statusDetail = "Сервис связи запускается и регистрирует телефон."
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ZifraSpacing.screenHorizontal,
            end = ZifraSpacing.screenHorizontal,
            top = ZifraSpacing.md,
            bottom = 104.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(ZifraSpacing.lg),
    ) {
        item(key = "tunnel-header") {
            SubScreenHeader(title = "Связь через телефон", onBack = onBack)
        }
        item(key = "tunnel-status") {
            ZifraCard {
                Column(
                    modifier = Modifier.padding(ZifraSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(statusTone),
                        )
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                    }
                    Text(
                        text = statusDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    if (current?.lastSeenSeconds != null && current.online) {
                        val seconds = current.lastSeenSeconds.coerceAtLeast(0)
                        val age = formatTunnelAge(seconds)
                        Text(
                            text = if (age == "только что") "Последний контакт: только что" else "Последний контакт: $age назад",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )
                    }
                    if (loadError != null && authed) {
                        Text(
                            text = loadError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                        )
                    }
                    ZifraButton(
                        text = "Проверить состояние",
                        onClick = { reloadKey++ },
                        style = ZifraButtonStyle.SECONDARY,
                        leadingIcon = ZifraIcons.Refresh,
                        enabled = authed,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "tunnel-explainer") {
            ZifraCard {
                Column(
                    modifier = Modifier.padding(ZifraSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                ) {
                    Text(
                        text = "Как это работает",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Связь через телефон включается автоматически после входа в аккаунт ЭИОС и не отключается переключателем. Пока аккаунт активен на этом телефоне, расписание, чат, уведомления и повторный вход в ЭИОС идут через интернет телефона. Сервер не подменяет его общим пулом.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Text(
                        text = "Если телефон офлайн, запросы к ЭИОС останавливаются до восстановления связи. Уже загруженные расписание и оценки остаются на экране.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Text(
                        text = "Связь держит фоновый сервис с постоянным уведомлением. Выход из аккаунта останавливает сервис; следующий вход снова включает шлюз через этот телефон.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}
private fun formatTunnelAge(seconds: Long): String = when {
    seconds < 10L -> "только что"
    seconds < 60L -> "$seconds с"
    seconds < 3_600L -> "${seconds / 60L} мин"
    else -> "${seconds / 3_600L} ч"
}

@Composable
internal fun NotificationsSubScreen(
    settings: UserSettings,
    session: AuthSession,
    repository: ProfileBackendRepository?,
    notificationsGranted: Boolean,
    onRequestPermission: () -> Unit,
    onBack: () -> Unit,
    onOpenAuth: () -> Unit,
    onDeliveryModeChange: (NotificationDeliveryMode) -> Unit,
    onInstantPushChange: (Boolean) -> Unit,
    onNotifyMorningDigestChange: (Boolean) -> Unit,
    onNotifyWeeklyDigestChange: (Boolean) -> Unit,
    onMorningDigestDaysChange: (Set<Int>) -> Unit,
    onNotifyClassesChange: (Boolean) -> Unit,
    onNotifyChangesChange: (Boolean) -> Unit,
    onNotifyMarksChange: (Boolean) -> Unit,
    onNotifyAbsencesChange: (Boolean) -> Unit = {},
    onNotifyDeadlinesChange: (Boolean) -> Unit,
    onNotifyChatChange: (Boolean) -> Unit,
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
    var instantTestBusy by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var previewExpanded by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var sysPerms by remember { mutableStateOf(SystemPermissionHelper.readSnapshot(context)) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                sysPerms = SystemPermissionHelper.readSnapshot(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val canSyncServer = repository != null && session.isAuthenticated && !session.accessToken.isNullOrBlank()
    val hasTelegramProfile = !session.isAuthenticated || session.telegramLinked
    val appActive = !hasTelegramProfile || settings.deliveryMode != NotificationDeliveryMode.TELEGRAM_ONLY
    val tgActive = hasTelegramProfile && settings.deliveryMode != NotificationDeliveryMode.APP_ONLY

    LaunchedEffect(canSyncServer, settings.group, reloadKey) {
        val repo = if (canSyncServer) repository else null
        if (repo == null) {
            serverSettings = null
            serverError = null
            return@LaunchedEffect
        }
        serverLoading = true
        serverError = null
        when (val res = repo.loadServerNotifications(settings.group)) {
            is BackendResult.Success -> {
                serverSettings = res.value
                val modeLabel = when (settings.deliveryMode) {
                    NotificationDeliveryMode.APP_ONLY -> "В приложении"
                    NotificationDeliveryMode.APP_AND_TELEGRAM -> "Телефон и TG"
                    NotificationDeliveryMode.TELEGRAM_ONLY -> "Только Telegram"
                }
                onServerSummaryChanged(modeLabel)
            }
            BackendResult.NotAuthenticated -> serverError = "Сессия истекла. Войдите снова."
            is BackendResult.Error -> serverError = res.message
        }
        serverLoading = false
    }

    fun selectDeliveryMode(mode: NotificationDeliveryMode) {
        onDeliveryModeChange(mode)
        val label = when (mode) {
            NotificationDeliveryMode.APP_ONLY -> "В приложении"
            NotificationDeliveryMode.APP_AND_TELEGRAM -> "Телефон и TG"
            NotificationDeliveryMode.TELEGRAM_ONLY -> "Только Telegram"
        }
        onServerSummaryChanged(label)
        val repo = repository ?: return
        if (!canSyncServer) return
        scope.launch {
            when (val res = repo.setDeliveryMode(mode)) {
                is BackendResult.Success -> serverError = null
                BackendResult.NotAuthenticated -> serverError = "Сессия истекла. Войдите снова."
                is BackendResult.Error -> serverError = res.message
            }
        }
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
                is BackendResult.Success -> Unit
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
        val nextLocal = when {
            action == "weekdays" -> setOf(1, 2, 3, 4, 5)
            action == "all" -> setOf(1, 2, 3, 4, 5, 6)
            day != null -> {
                if (settings.morningDigestDays.size == 1 && day in settings.morningDigestDays) {
                    serverError = "Оставьте хотя бы один день рассылки."
                    return
                }
                if (day in settings.morningDigestDays) settings.morningDigestDays - day else settings.morningDigestDays + day
            }
            else -> settings.morningDigestDays
        }
        onMorningDigestDaysChange(nextLocal)
        val current = serverSettings ?: return
        val repo = repository ?: return
        if (!canSyncServer || serverSaving) return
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
        modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().navigationBarsPadding(),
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

        if (!notificationsGranted) {
            item(key = "permission-gate") {
                NotificationsPermissionGateCard(
                    exactAlarmsGranted = sysPerms.exactAlarmsGranted,
                    ignoringBatteryOptimizations = sysPerms.ignoringBatteryOptimizations,
                    onRequestPermission = onRequestPermission,
                    onOpenExactAlarmSettings = { SystemPermissionHelper.openExactAlarmSettings(context) },
                    onOpenBatterySettings = { SystemPermissionHelper.openBatteryOptimizationSettings(context) },
                    onOpenNotificationSettings = onOpenNotificationSettings,
                )
            }
        }

        if (notificationsGranted && appActive) {
            item(key = "live-lesson") {
                Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                    SectionLabel("На телефоне")
                    LiveLessonCard(settings, notificationsGranted, onLiveLessonNotificationChange, onOpenNotificationSettings)
                }
            }
        }

        if (notificationsGranted) {
        item(key = "schedule-section") {
            Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                if (!appActive) SectionLabel("Расписание и сводки")
                ZifraCard {
                    Column {
                        ToggleRow(
                            title = "Утренняя сводка",
                            subtitle = "Пары и кабинеты на день в 07:40",
                            checked = settings.notifyMorningDigest,
                            onCheckedChange = { v ->
                                onNotifyMorningDigestChange(v)
                                val s = serverSettings
                                if (s != null && s.notifyMorning != v) toggleServer("notify_morning") { it.copy(notifyMorning = v) }
                            },
                        )
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                        ToggleRow(
                            title = "План на неделю",
                            subtitle = "Каждое воскресенье в 18:00",
                            checked = settings.notifyWeeklyDigest,
                            onCheckedChange = { v ->
                                onNotifyWeeklyDigestChange(v)
                                val s = serverSettings
                                if (s != null && s.notifyWeekly != v) toggleServer("notify_weekly") { it.copy(notifyWeekly = v) }
                            },
                        )
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                        ToggleRow(
                            title = "Замены и изменения",
                            subtitle = "Отмены пар и смена кабинета",
                            checked = settings.notifyChanges,
                            onCheckedChange = { v ->
                                onNotifyChangesChange(v)
                                val s = serverSettings
                                if (s != null && s.notifyChanges != v) toggleServer("notify_changes") { it.copy(notifyChanges = v) }
                            },
                        )
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                        ToggleRow(
                            title = "Перед парой",
                            subtitle = "Напоминать за ${settings.reminderLeadMinutes} мин",
                            checked = settings.notifyClasses,
                            onCheckedChange = { v ->
                                onNotifyClassesChange(v)
                                val s = serverSettings
                                if (s != null && s.notifyBeforePair != v) toggleServer("notify_before_pair") { it.copy(notifyBeforePair = v) }
                            },
                        )
                        AnimatedVisibility(
                            visible = settings.notifyClasses && appActive,
                            enter = if (animationsEnabled) fadeIn() + expandVertically() else EnterTransition.None,
                            exit = if (animationsEnabled) fadeOut() + shrinkVertically() else ExitTransition.None,
                        ) {
                            Column {
                                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                Column(
                                    modifier = Modifier.padding(horizontal = ZifraSpacing.lg, vertical = ZifraSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                                ) {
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
                                    subtitle = "Ставить на будущие пары автоматически",
                                    checked = settings.autoDayReminders,
                                    onCheckedChange = onAutoDayRemindersChange,
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = settings.notifyMorningDigest || settings.notifyWeeklyDigest,
                            enter = if (animationsEnabled) fadeIn() + expandVertically() else EnterTransition.None,
                            exit = if (animationsEnabled) fadeOut() + shrinkVertically() else ExitTransition.None,
                        ) {
                            Column {
                                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                                ) {
                                    val isAllDays = settings.morningDigestDays == setOf(1, 2, 3, 4, 5, 6)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        SettingLabel("Дни сводок")
                                        Spacer(Modifier.weight(1f))
                                        Text(
                                            text = if (isAllDays) "Только Пн-Пт" else "Включая Сб",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.scheduleAccent,
                                            modifier = Modifier
                                                .clip(ZifraShapes.tiny)
                                                .clickable(role = Role.Button) {
                                                    if (isAllDays) changeDays(action = "weekdays") else changeDays(action = "all")
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                        )
                                        Text(
                                            "${settings.morningDigestDays.size} из 6",
                                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                            color = colors.textSecondary,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        studyDays.forEach { (num, short) ->
                                            val selected = settings.morningDigestDays.contains(num)
                                            Surface(
                                                onClick = { changeDays(day = num) },
                                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (selected) colors.surfaceSelected else colors.surface,
                                                contentColor = if (selected) colors.textPrimary else colors.textSecondary,
                                                border = if (selected) {
                                                    BorderStroke(1.dp, colors.accent.copy(alpha = 0.75f))
                                                } else {
                                                    BorderStroke(0.5.dp, colors.border)
                                                },
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = short,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        ),
                                                        color = if (selected) colors.textPrimary else colors.textSecondary,
                                                        textAlign = TextAlign.Center,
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
        }

        item(key = "delivery-mode") {
            Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                SectionLabel("Telegram")
                ZifraCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                        ) {
                            if (hasTelegramProfile) {
                                ZifraSegmentedControl(
                                    options = NotificationDeliveryMode.entries,
                                    selected = settings.deliveryMode,
                                    label = { mode ->
                                        when (mode) {
                                            NotificationDeliveryMode.APP_ONLY -> "Телефон"
                                            NotificationDeliveryMode.APP_AND_TELEGRAM -> "Оба"
                                            NotificationDeliveryMode.TELEGRAM_ONLY -> "Telegram"
                                        }
                                    },
                                    onSelect = ::selectDeliveryMode,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    text = when (settings.deliveryMode) {
                                        NotificationDeliveryMode.APP_ONLY -> "Уведомления приходят только на этот телефон"
                                        NotificationDeliveryMode.APP_AND_TELEGRAM -> "Дублировать в чат с ботом Zifra 42"
                                        NotificationDeliveryMode.TELEGRAM_ONLY -> "Только в чате с ботом. Ход пары на телефоне выключен."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                )
                            } else {
                                Text(
                                    text = "Профиль Telegram не привязан",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "Сейчас уведомления приходят только на этот телефон. Если войдёте в @${BuildConfig.TELEGRAM_BOT_USERNAME} тем же логином ЭИОС, Telegram свяжется автоматически.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                        if (!canSyncServer) {
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button, onClick = onOpenAuth)
                                    .padding(horizontal = ZifraSpacing.lg, vertical = ZifraSpacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                            ) {
                                Text(
                                    text = "Синхронизация с ботом доступна после входа",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "Войти",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.scheduleAccent,
                                )
                                Icon(
                                    imageVector = ZifraIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = colors.scheduleAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        serverError?.let { err ->
            item(key = "server-err") {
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
        }

        item(key = "eios-section") {
            Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                SectionLabel("ЭИОС и журнал")
                ZifraCard {
                    Column {
                        ToggleRow(
                            title = "Новые оценки",
                            subtitle = "Баллы и отметки в электронном журнале",
                            checked = settings.notifyMarks,
                            onCheckedChange = { v ->
                                onNotifyMarksChange(v)
                                val serverOn = v || settings.notifyAbsences
                                val s = serverSettings
                                if (session.eiosLinked && s != null && s.notifyMarks != serverOn) {
                                    toggleServer("notify_marks") { it.copy(notifyMarks = serverOn) }
                                }
                            },
                        )
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                        ToggleRow(
                            title = "Пропуски и посещаемость",
                            subtitle = "Новые отметки Н/НБ и пропущенные часы",
                            checked = settings.notifyAbsences,
                            onCheckedChange = { v ->
                                onNotifyAbsencesChange(v)
                                val serverOn = v || settings.notifyMarks
                                val s = serverSettings
                                if (session.eiosLinked && s != null && s.notifyMarks != serverOn) {
                                    toggleServer("notify_marks") { it.copy(notifyMarks = serverOn) }
                                }
                            },
                        )
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                        ToggleRow(
                            title = "Задания и дедлайны",
                            subtitle = "Новые публикации и файлы преподавателей",
                            checked = settings.notifyDeadlines,
                            onCheckedChange = { v ->
                                onNotifyDeadlinesChange(v)
                                val s = serverSettings
                                if (session.eiosLinked && s != null && s.notifyAssignments != v) {
                                    toggleServer("notify_assignments") { it.copy(notifyAssignments = v) }
                                }
                            },
                        )
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                        ToggleRow(
                            title = "Сообщения в чате ЭИОС",
                            subtitle = "Новые ответы преподавателей и куратора",
                            checked = settings.notifyChat,
                            onCheckedChange = onNotifyChatChange,
                        )
                    }
                }
            }
        }

        if (appActive) {
            item(key = "background-delivery") {
                Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                    SectionLabel("Фоновая доставка")
                    ZifraCard {
                        Column {

                            val context = LocalContext.current
                            val fcmActive = remember(context) { PushTransportBridge.isFcmActive(context) }
                            if (fcmActive) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ZifraSpacing.lg, vertical = ZifraSpacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                                ) {
                                    LiveBreathingDot(color = colors.success, size = 7.dp)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "Мгновенные push-уведомления",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            text = "Системный канал доставки · без фоновой плашки",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(ZifraShapes.full)
                                            .background(colors.success.copy(alpha = 0.14f))
                                            .padding(horizontal = 9.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = "Активно",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.success,
                                        )
                                    }
                                }
                            } else {
                                val lifecycleOwner = LocalLifecycleOwner.current
                                var shadeCardHidden by remember {
                                    mutableStateOf(ZifraNotificationChannels.isPushServiceChannelHidden(context))
                                }
                                DisposableEffect(lifecycleOwner, context) {
                                    val observer = LifecycleEventObserver { _, event ->
                                        if (event == Lifecycle.Event.ON_RESUME) {
                                            shadeCardHidden = ZifraNotificationChannels.isPushServiceChannelHidden(context)
                                        }
                                    }
                                    lifecycleOwner.lifecycle.addObserver(observer)
                                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                                }
                                ToggleRow(
                                    title = "Мгновенная доставка",
                                    subtitle = "Поддерживать связь с сервером в фоне",
                                    checked = settings.instantPushEnabled,
                                    onCheckedChange = onInstantPushChange,
                                )
                                if (settings.instantPushEnabled) {
                                    ZifraListItem(
                                        title = "Фоновый канал",
                                        subtitle = if (shadeCardHidden) "Значок службы скрыт" else "Настроить значок службы в шторке",
                                        leadingIcon = ZifraIcons.Settings,
                                        onClick = {
                                            try {
                                                context.startActivity(ZifraNotificationChannels.openPushServiceChannelSettingsIntent(context))
                                            } catch (_: android.content.ActivityNotFoundException) {
                                                onOpenNotificationSettings()
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "notif-preview-toggle") {
            Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                ZifraCard {
                    ZifraListItem(
                        title = "Предпросмотр уведомлений",
                        subtitle = if (previewExpanded) "Скрыть примеры" else "Показать, как выглядят пуши и TG-сообщения",
                        leadingIcon = ZifraIcons.Info,
                        onClick = { previewExpanded = !previewExpanded },
                    )
                }
                AnimatedVisibility(
                    visible = previewExpanded,
                    enter = if (animationsEnabled) fadeIn() + expandVertically() else EnterTransition.None,
                    exit = if (animationsEnabled) fadeOut() + shrinkVertically() else ExitTransition.None,
                ) {
                    NotificationLivePreviewCard(
                        settings = settings,
                        notificationsGranted = notificationsGranted,
                        canSyncServer = canSyncServer,
                    )
                }
            }
        }

        item(key = "test-section") {
            Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                SectionLabel("Проверка доставки")
                ZifraCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                    ) {
                        if (appActive && canSyncServer) {
                            ZifraButton(
                                text = if (instantTestBusy) "Отправляем…" else "Тест мгновенного пуша",
                                onClick = {
                                    val repo = repository
                                    if (instantTestBusy) return@ZifraButton
                                    instantTestBusy = true
                                    testStatus = null
                                    scope.launch {
                                        when (val res = repo.sendInstantAppTestPush()) {
                                            is BackendResult.Success -> {
                                                testFailed = false
                                                testStatus = if (res.value > 0) {
                                                    "Пуш отправлен и доставлен в реальном времени."
                                                } else {
                                                    "Событие создано. Если поток ещё подключается, придёт через несколько секунд."
                                                }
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
                                        instantTestBusy = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !instantTestBusy,
                                leadingIcon = ZifraIcons.NotificationsActive,
                            )
                        }
                        if (tgActive && canSyncServer) {
                            ZifraButton(
                                text = if (testBusy) "Отправляем…" else "Тест в Telegram",
                                onClick = {
                                    val repo = repository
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
                        }
                        testStatus?.let { status ->
                            Text(
                                text = status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (testFailed) colors.error else colors.success,
                            )
                        }
                        HorizontalDivider(color = colors.divider)
                        ZifraListItem(
                            title = "Локальный пример уведомления",
                            subtitle = "Проверить звук и кнопку «Отложить»",
                            leadingIcon = ZifraIcons.Bell,
                            onClick = onSendTestNotification,
                        )
                        HorizontalDivider(color = colors.divider)
                        ZifraListItem(
                            title = "Системные каналы Android",
                            subtitle = "Вибрация, приоритет и разрешения",
                            leadingIcon = ZifraIcons.Settings,
                            onClick = onOpenNotificationSettings,
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun NotificationsPermissionGateCard(
    exactAlarmsGranted: Boolean,
    ignoringBatteryOptimizations: Boolean,
    onRequestPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    val colors = LocalZifraColors.current
    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
        ZifraCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(ZifraShapes.small)
                            .background(colors.scheduleAccent.copy(alpha = 0.14f))
                            .border(1.dp, colors.scheduleAccent.copy(alpha = 0.3f), ZifraShapes.small),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ZifraIcons.NotificationsActive,
                            contentDescription = null,
                            tint = colors.scheduleAccent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Включите уведомления на телефоне",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Пока уведомления выключены в системе, их настройка недоступна",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )
                    }
                }

                Text(
                    text = "После включения откроются переключатели для оценок, пропусков, заданий, чата ЭИОС, замен и напоминаний перед парой.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                ZifraButton(
                    text = "Включить уведомления",
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = ZifraIcons.NotificationsActive,
                )

                ZifraButton(
                    text = "Открыть настройки Android",
                    onClick = onOpenNotificationSettings,
                    modifier = Modifier.fillMaxWidth(),
                    style = ZifraButtonStyle.SECONDARY,
                    leadingIcon = ZifraIcons.Settings,
                )
            }
        }

        SectionLabel("Дополнительные разрешения")
        ZifraCard {
            Column {
                PermissionChecklistRow(
                    title = "Системные уведомления",
                    subtitle = "Обязательно для всех оповещений и настройки разделов",
                    granted = false,
                    actionLabel = "Включить",
                    onAction = onRequestPermission,
                )
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                    PermissionChecklistRow(
                        title = "Точные напоминания",
                        subtitle = "Утренняя сводка и сигнал перед парой точно по времени",
                        granted = exactAlarmsGranted,
                        actionLabel = "Разрешить",
                        onAction = onOpenExactAlarmSettings,
                    )
                }
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                PermissionChecklistRow(
                    title = "Работа в фоне без сна",
                    subtitle = "Чтобы оценки, пропуски и замены приходили без задержек",
                    granted = ignoringBatteryOptimizations,
                    actionLabel = "Разрешить",
                    onAction = onOpenBatterySettings,
                )
            }
        }
    }
}

@Composable
private fun PermissionChecklistRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val colors = LocalZifraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (!granted) Modifier.clickable(role = Role.Button, onClick = onAction) else Modifier)
            .padding(horizontal = ZifraSpacing.lg, vertical = ZifraSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
        }
        if (granted) {
            Box(
                modifier = Modifier
                    .clip(ZifraShapes.full)
                    .background(colors.success.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "Вкл",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.success,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(ZifraShapes.full)
                    .background(colors.scheduleAccent.copy(alpha = 0.14f))
                    .border(1.dp, colors.scheduleAccent.copy(alpha = 0.34f), ZifraShapes.full)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.scheduleAccent,
                )
            }
        }
    }
}

private enum class WidgetPreviewSize(val label: String) {
    SIZE_4X1("4x1"),
    SIZE_2X2("2x2"),
    SIZE_4X2("4x2"),
    SIZE_4X3("4x3"),
}

@Composable
internal fun WidgetsSubScreen(
    group: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalZifraColors.current
    var widgetTheme by remember { mutableStateOf(ru.zifra42.app.feature.widget.WidgetPrefs.readTheme(context)) }
    var showGroup by remember { mutableStateOf(ru.zifra42.app.feature.widget.WidgetPrefs.readShowGroup(context)) }
    var previewSize by rememberSaveable { mutableStateOf(WidgetPreviewSize.SIZE_4X2) }
    val manager = remember(context) { android.appwidget.AppWidgetManager.getInstance(context) }

    val widgetPalette = remember(context, widgetTheme, colors) {
        ru.zifra42.app.feature.widget.resolveWidgetPalette(context, widgetTheme, colors)
    }
    val bgColor = when (widgetTheme) {
        ru.zifra42.app.feature.widget.WidgetTheme.TRANSPARENT -> Color(0xAD0B0D12)
        else -> Color(widgetPalette.backgroundTint ?: when (widgetTheme) {
            ru.zifra42.app.feature.widget.WidgetTheme.LIGHT -> 0xFFFFFFFF.toInt()
            ru.zifra42.app.feature.widget.WidgetTheme.MONO -> 0xFF000000.toInt()
            ru.zifra42.app.feature.widget.WidgetTheme.SYSTEM -> if (colors.isLight) 0xFFFFFFFF.toInt() else 0xFF131317.toInt()
            else -> 0xFF131317.toInt()
        })
    }
    val fgPrimary = Color(widgetPalette.textPrimary)
    val fgSecondary = Color(widgetPalette.textSecondary)
    val accentColor = Color(widgetPalette.accent)
    val dividerColor = Color(widgetPalette.divider)
    val progressTrackColor = Color(widgetPalette.progressTrack)
    val previewBorder = when (widgetTheme) {
        ru.zifra42.app.feature.widget.WidgetTheme.TRANSPARENT -> BorderStroke(1.dp, Color(0x2EFFFFFF))
        else -> BorderStroke(1.dp, dividerColor)
    }

    LazyColumn(
        modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = ZifraSpacing.screenHorizontal,
            end = ZifraSpacing.screenHorizontal,
            top = ZifraSpacing.md,
            bottom = ZifraSpacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(ZifraSpacing.lg),
    ) {
        item(key = "header") {
            SubScreenHeader(title = "Виджеты", onBack = onBack)
        }
        item(key = "preview") {
            Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                SectionLabel("Предпросмотр")
                ZifraSegmentedControl(
                    options = WidgetPreviewSize.entries,
                    selected = previewSize,
                    label = { it.label },
                    onSelect = { previewSize = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                val headerText = if (showGroup && group.isNotBlank()) "Сейчас · $group" else "Сейчас"
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = if (previewSize == WidgetPreviewSize.SIZE_2X2) Modifier.size(168.dp) else Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = bgColor,
                        border = previewBorder,
                    ) {
                        when (previewSize) {
                            WidgetPreviewSize.SIZE_4X1 -> Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Математический анализ",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = fgPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "09:55-11:10 · ещё 55 мин",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                        color = fgSecondary,
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    text = "1312",
                                    style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.Bold),
                                    color = fgPrimary,
                                )
                            }
                            WidgetPreviewSize.SIZE_2X2 -> Column(
                                modifier = Modifier.fillMaxSize().padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = headerText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = accentColor,
                                    maxLines = 1,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Математический анализ",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = fgPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "1312",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.headlineSmall).copy(fontWeight = FontWeight.Bold),
                                        color = fgPrimary,
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "09:55-11:10 · ещё 55м",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                        color = fgSecondary,
                                        maxLines = 1,
                                    )
                                    Box(
                                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(ZifraShapes.full).background(progressTrackColor),
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth(0.38f).fillMaxHeight().clip(ZifraShapes.full).background(accentColor),
                                        )
                                    }
                                }
                            }
                            WidgetPreviewSize.SIZE_4X2 -> Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Text(
                                    text = headerText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = accentColor,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Математический анализ",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = fgPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "09:55-11:10 · ещё 55 мин",
                                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                            color = fgSecondary,
                                        )
                                    }
                                    Text(
                                        text = "1312",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.titleLarge).copy(fontWeight = FontWeight.Bold),
                                        color = fgPrimary,
                                    )
                                }
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(ZifraShapes.full).background(progressTrackColor),
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(0.38f).fillMaxHeight().clip(ZifraShapes.full).background(accentColor),
                                    )
                                }
                                HorizontalDivider(color = dividerColor, thickness = 1.dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("11:50", style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall), color = fgSecondary)
                                    Text("Разработка программных модулей", style = MaterialTheme.typography.labelSmall, color = fgSecondary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("2228", style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontWeight = FontWeight.SemiBold), color = fgPrimary)
                                }
                            }
                            WidgetPreviewSize.SIZE_4X3 -> Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Text(
                                    text = headerText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = accentColor,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Математический анализ",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = fgPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "09:55-11:10 · ещё 55 мин",
                                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                            color = fgSecondary,
                                        )
                                    }
                                    Text(
                                        text = "1312",
                                        style = ZifraTypography.tabular(MaterialTheme.typography.titleLarge).copy(fontWeight = FontWeight.Bold),
                                        color = fgPrimary,
                                    )
                                }
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(ZifraShapes.full).background(progressTrackColor),
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(0.38f).fillMaxHeight().clip(ZifraShapes.full).background(accentColor),
                                    )
                                }
                                HorizontalDivider(color = dividerColor, thickness = 1.dp)
                                listOf(
                                    Triple("11:50", "Разработка программных модулей", "1 п/г · 2228"),
                                    Triple("11:50", "Тестирование программных модулей", "2 п/г · 2305"),
                                    Triple("13:15", "Проектирование инф. систем", "1412"),
                                ).forEach { (time, title, place) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(time, style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall), color = fgSecondary)
                                        Text(title, style = MaterialTheme.typography.labelSmall, color = fgSecondary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(place, style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontWeight = FontWeight.SemiBold), color = fgPrimary, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item(key = "theme") {
            Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                SectionLabel("Стиль виджета")
                ZifraCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                    ) {
                        ru.zifra42.app.core.designsystem.ZifraChoiceGrid(
                            maxColumns = 3,
                            gap = 8.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ru.zifra42.app.feature.widget.WidgetTheme.entries.forEach { option ->
                                WidgetThemeTile(
                                    label = option.title,
                                    selected = option == widgetTheme,
                                    onClick = {
                                        widgetTheme = option
                                        ru.zifra42.app.feature.widget.WidgetPrefs.writeTheme(context, option)
                                    },
                                )
                            }
                        }
                        HorizontalDivider(color = colors.divider)
                        ToggleRow(
                            title = "Показывать группу",
                            subtitle = "Отображать номер группы в заголовке",
                            checked = showGroup,
                            onCheckedChange = { checked ->
                                showGroup = checked
                                ru.zifra42.app.feature.widget.WidgetPrefs.writeShowGroup(context, checked)
                            },
                        )
                    }
                }
            }
        }
        item(key = "pin") {
            ZifraButton(
                text = "Добавить виджет на экран",
                onClick = {
                    if (manager.isRequestPinAppWidgetSupported) {
                        val provider = android.content.ComponentName(
                            context,
                            ru.zifra42.app.feature.widget.ZifraScheduleWidgetProvider::class.java,
                        )
                        if (!manager.requestPinAppWidget(provider, null, null)) {
                            android.widget.Toast.makeText(
                                context,
                                "Добавьте виджет через меню рабочего стола",
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        }
                    } else {
                        android.widget.Toast.makeText(
                            context,
                            "Добавьте виджет через удержание на рабочем столе",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                leadingIcon = ZifraIcons.Widgets,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item(key = "hint") {
            Text(
                text = "Доступны 4 размера: 4x1, 2x2, 4x2 и 4x3. Растягивайте виджет на рабочем столе - раскладка перестроится автоматически.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = ZifraSpacing.xs),
            )
        }
    }
}

@Composable
private fun WidgetThemeTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalZifraColors.current
    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp),
        shape = ZifraShapes.control,
        color = if (selected) colors.surfaceSelected else colors.surfaceElevated,
        border = BorderStroke(
            width = if (selected) 1.dp else 0.5.dp,
            color = if (selected) colors.scheduleAccent else colors.border,
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) colors.textPrimary else colors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
    var commentsPost by remember { mutableStateOf<NewsItem?>(null) }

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
        modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().navigationBarsPadding(),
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
                                onOpenComments = if (!item.isFromGitHubFallback && repository != null) {
                                    { commentsPost = item }
                                } else null,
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

    commentsPost?.let { post ->
        val repo = repository
        if (repo != null) {
            NewsCommentsSheet(
                post = post,
                repository = repo,
                onDismiss = { commentsPost = null },
            )
        }
    }
}

@Composable
private fun NewsItemCard(
    item: NewsItem,
    onOpenUrl: (String) -> Unit,
    onOpenComments: (() -> Unit)?,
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
            if (onOpenComments != null) {
                Row(
                    modifier = Modifier
                        .clip(ZifraShapes.tiny)
                        .clickable(role = Role.Button, onClick = onOpenComments)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(ZifraIcons.Chat, null, modifier = Modifier.size(16.dp), tint = colors.textSecondary)
                    Text(
                        text = "Комментарии",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary,
                    )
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
private fun NewsCommentsSheet(
    post: NewsItem,
    repository: ProfileBackendRepository,
    onDismiss: () -> Unit,
) {
    val colors = LocalZifraColors.current
    val scope = rememberCoroutineScope()
    var comments by remember(post.id) { mutableStateOf<List<NewsCommentItem>>(emptyList()) }
    var loading by remember(post.id) { mutableStateOf(true) }
    var error by remember(post.id) { mutableStateOf<String?>(null) }
    var draft by remember(post.id) { mutableStateOf("") }
    var sending by remember(post.id) { mutableStateOf(false) }

    LaunchedEffect(post.id) {
        loading = true
        when (val res = repository.loadNewsComments(post.id)) {
            is BackendResult.Success -> {
                comments = res.value
                error = null
            }
            BackendResult.NotAuthenticated -> error = "Войдите, чтобы смотреть комментарии."
            is BackendResult.Error -> error = res.message
        }
        loading = false
    }

    ZifraBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
            Text(
                text = "Обсуждение",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )
            Text(
                text = post.title,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.scheduleAccent)
            } else if (comments.isEmpty()) {
                Text("Пока нет комментариев. Напишите первым!", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            } else {
                comments.forEach { c ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = ZifraShapes.small,
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (c.mine) "${c.author} · вы" else c.author,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(c.publishedLabel, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            }
                            Text(c.body, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                            if (c.canDelete) {
                                Text(
                                    text = "Удалить",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.error,
                                    modifier = Modifier.clickable {
                                        scope.launch {
                                            if (repository.deleteNewsComment(post.id, c.id) is BackendResult.Success) {
                                                comments = comments.filterNot { it.id == c.id }
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
            error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = colors.error) }
            ZifraTextField(
                value = draft,
                onValueChange = { if (it.length <= 300) draft = it },
                label = "Ваш комментарий (под псевдонимом)",
                singleLine = false,
            )
            ZifraButton(
                text = if (sending) "Отправляем…" else "Отправить",
                enabled = !sending && draft.isNotBlank(),
                loading = sending,
                onClick = {
                    val body = draft.trim()
                    if (body.isEmpty() || sending) return@ZifraButton
                    sending = true
                    error = null
                    scope.launch {
                        val reqId = UUID.randomUUID().toString()
                        when (val res = repository.postNewsComment(post.id, body, reqId)) {
                            is BackendResult.Success -> {
                                comments = comments + res.value
                                draft = ""
                            }
                            BackendResult.NotAuthenticated -> error = "Сессия истекла."
                            is BackendResult.Error -> error = res.message
                        }
                        sending = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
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
        val repo = if (canLoad) repository else null
        if (repo == null) {
            info = null
            error = null
            return@LaunchedEffect
        }
        loading = true
        error = null
        when (val res = repo.loadAcademicCalendar(group, today)) {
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
        modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().navigationBarsPadding(),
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
