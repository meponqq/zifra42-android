package ru.zifra42.app.feature.profile

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.mutableFloatStateOf
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.data.BackendResult
import ru.zifra42.app.core.data.DeviceTunnelRepository
import ru.zifra42.app.core.data.EiosSnapshot
import ru.zifra42.app.core.data.ProfileBackendRepository
import ru.zifra42.app.core.datastore.SettingsStore
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraBackground
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.storage.CustomBackgroundStorage
import ru.zifra42.app.core.designsystem.LocalZifraPerformanceProfile
import ru.zifra42.app.core.designsystem.ZifraBottomSheet
import ru.zifra42.app.core.designsystem.ZifraBrandLogo
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraButtonStyle
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraChoiceGrid
import ru.zifra42.app.core.designsystem.ZifraColors
import ru.zifra42.app.core.designsystem.ZifraDialog
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraIconButton
import ru.zifra42.app.core.designsystem.ZifraListItem
import ru.zifra42.app.core.designsystem.ZifraMotion
import ru.zifra42.app.core.designsystem.ZifraSegmentedControl
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraSwitch
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.designsystem.family
import ru.zifra42.app.core.designsystem.zifraPressScale
import ru.zifra42.app.feature.onboarding.rememberDeviceTilt
import ru.zifra42.app.core.model.BuildIdentity
import ru.zifra42.app.core.model.CardDensity
import ru.zifra42.app.core.model.CustomBackgroundConfig
import ru.zifra42.app.core.model.NotificationDeliveryMode
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.UpdateChannel
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.model.ZifraFont
import ru.zifra42.app.core.model.ZifraPalette
import ru.zifra42.app.core.model.reminderLeadOptions
import ru.zifra42.app.core.notifications.LessonReminderScheduler
import ru.zifra42.app.core.notifications.OngoingLessonNotifier
import ru.zifra42.app.core.notifications.LessonProgress
import ru.zifra42.app.core.notifications.SystemPermissionHelper
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.core.app.NotificationManagerCompat
import ru.zifra42.app.core.security.AuthMethod
import ru.zifra42.app.core.security.AuthSession
import ru.zifra42.app.core.security.BiometricGate
import ru.zifra42.app.core.telemetry.TelemetryRepository
import ru.zifra42.app.core.telemetry.TelemetrySnapshot
import ru.zifra42.app.core.update.AppUpdater
import ru.zifra42.app.core.update.ReleaseInfo
import ru.zifra42.app.core.update.UpdateCheckResult
import ru.zifra42.app.core.update.UpdateDownloadState

private val CURRENT_BUILD_IDENTITY: BuildIdentity
    get() = BuildIdentity.current()

/**
 * Профиль, аккаунт, живой предпросмотр оформления и все настройки уведомлений.
 */
@Composable
fun ProfileRoute(
    settings: UserSettings,
    settingsStore: SettingsStore,
    modifier: Modifier = Modifier,
    session: AuthSession = AuthSession(),
    eiosSnapshot: EiosSnapshot? = null,
    appUpdater: AppUpdater? = null,
    telemetryRepository: TelemetryRepository? = null,
    profileBackendRepository: ProfileBackendRepository? = null,
    deviceTunnelRepository: DeviceTunnelRepository? = null,
    onOpenAuth: () -> Unit = {},
    onLogout: suspend () -> Unit = {},
    onClearScheduleCache: suspend () -> Unit = {},
    onOpenGroupPicker: (() -> Unit)? = null,
    hasSubgroups: Boolean = false,
    onStartTour: () -> Unit = {},
    onSubScreenChange: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val perfProfile = LocalZifraPerformanceProfile.current
    val scope = rememberCoroutineScope()
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var showUpdateSheet by rememberSaveable { mutableStateOf(false) }
    var showInstallPermissionDialog by rememberSaveable { mutableStateOf(false) }
    var showTelemetrySheet by rememberSaveable { mutableStateOf(false) }
    var telemetrySnapshot by remember { mutableStateOf<TelemetrySnapshot?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var downloadState by remember { mutableStateOf<UpdateDownloadState>(UpdateDownloadState.Idle) }
    var canInstallPackages by remember {
        mutableStateOf(appUpdater?.canRequestPackageInstalls() ?: true)
    }

    LaunchedEffect(showTelemetrySheet, settings, perfProfile.tier) {
        if (showTelemetrySheet && telemetryRepository != null) {
            telemetrySnapshot = telemetryRepository.snapshot(settings, perfProfile.tier)
        }
    }

    fun triggerUpdateCheck(channel: UpdateChannel = settings.updateChannel) {
        val updater = appUpdater ?: return
        showUpdateSheet = true
        checkingUpdate = true
        updateResult = null
        downloadState = UpdateDownloadState.Idle
        scope.launch {
            updateResult = updater.checkLatestRelease(channel = channel)
            checkingUpdate = false
        }
    }

    val sendSampleNotification: () -> Unit = {
        LessonReminderScheduler.sendTestNotification(context, settings.group, settings.reminderLeadMinutes)
        Toast.makeText(context, "Тестовое уведомление отправлено", Toast.LENGTH_SHORT).show()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) sendSampleNotification()
        else Toast.makeText(context, "Разрешите уведомления в настройках системы", Toast.LENGTH_SHORT).show()
    }
    var notificationsGranted by remember {
        mutableStateOf(SystemPermissionHelper.isNotificationsGranted(context))
    }
    var notificationPromptAttempted by rememberSaveable { mutableStateOf(false) }
    var enableLiveAfterPermission by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(context) {
        notificationsGranted = SystemPermissionHelper.isNotificationsGranted(context)
        canInstallPackages = appUpdater?.canRequestPackageInstalls() ?: true
        LessonProgress.request(context)
        onPauseOrDispose { }
    }
    val requestNotificationsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsGranted = SystemPermissionHelper.isNotificationsGranted(context) || granted
        if (notificationsGranted && enableLiveAfterPermission) {
            scope.launch { settingsStore.setLiveLessonNotification(true) }
        }
        enableLiveAfterPermission = false
        if (!notificationsGranted) {
            if (notificationPromptAttempted) {
                SystemPermissionHelper.openAppNotificationSettings(context)
            } else {
                notificationPromptAttempted = true
                Toast.makeText(context, "Разрешите уведомления в настройках системы", Toast.LENGTH_SHORT).show()
            }
        }
    }

    ProfileScreen(
        settings = settings,
        session = session,
        eiosSnapshot = eiosSnapshot,
        profileBackendRepository = profileBackendRepository,
        deviceTunnelRepository = deviceTunnelRepository,
        modifier = modifier,
        onOpenAuth = onOpenAuth,
        onRequestLogout = { showLogoutDialog = true },
        onThemeModeChange = { value ->
            scope.launch {
                settingsStore.setThemeMode(value)
                ru.zifra42.app.feature.widget.WidgetUpdates.notify(context)
            }
        },
        onPaletteChange = { value ->
            scope.launch {
                settingsStore.setPalette(value)
                ru.zifra42.app.feature.widget.WidgetUpdates.notify(context)
            }
        },
        onFontChange = { value -> scope.launch { settingsStore.setFont(value) } },
        onDensityChange = { value -> scope.launch { settingsStore.setDensity(value) } },
        onAnimationsChange = { value -> scope.launch { settingsStore.setAnimations(value) } },
        onHapticsChange = { value -> scope.launch { settingsStore.setHaptics(value) } },
        onTextScaleChange = { value -> scope.launch { settingsStore.setTextScale(value) } },
        onDynamicColorChange = { enabled ->
            scope.launch {
                settingsStore.setDynamicColorEnabled(enabled)
                ru.zifra42.app.feature.widget.WidgetUpdates.notify(context)
            }
        },
        onCustomAccentHexChange = { hex ->
            scope.launch {
                settingsStore.setCustomAccentHex(hex)
                ru.zifra42.app.feature.widget.WidgetUpdates.notify(context)
            }
        },
        onCustomBackgroundChange = { cfg -> scope.launch { settingsStore.setCustomBackground(cfg) } },
        onClearCustomBackground = { scope.launch { settingsStore.clearCustomBackground() } },
        onNotifyClassesChange = { value ->
            scope.launch {
                settingsStore.setNotifyClasses(value)
                if (!value) LessonReminderScheduler(context).cancelAll()
            }
        },
        onDeliveryModeChange = { mode -> scope.launch { settingsStore.setDeliveryMode(mode) } },
        onInstantPushChange = { value -> scope.launch { settingsStore.setInstantPushEnabled(value) } },
        onNotifyMorningDigestChange = { value -> scope.launch { settingsStore.setNotifyMorningDigest(value) } },
        onNotifyWeeklyDigestChange = { value -> scope.launch { settingsStore.setNotifyWeeklyDigest(value) } },
        onMorningDigestDaysChange = { days -> scope.launch { settingsStore.setMorningDigestDays(days) } },
        onNotifyMarksChange = { value -> scope.launch { settingsStore.setNotifyMarks(value) } },
        onNotifyAbsencesChange = { value -> scope.launch { settingsStore.setNotifyAbsences(value) } },
        onNotifyChatChange = { value -> scope.launch { settingsStore.setNotifyChat(value) } },
        notificationsGranted = notificationsGranted,
        onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationPromptAttempted) {
                notificationPromptAttempted = true
                requestNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                SystemPermissionHelper.openAppNotificationSettings(context)
            }
        },
        onNotifyChangesChange = { value -> scope.launch { settingsStore.setNotifyChanges(value) } },
        onNotifyDeadlinesChange = { value -> scope.launch { settingsStore.setNotifyDeadlines(value) } },
        onAutoDayRemindersChange = { value -> scope.launch { settingsStore.setAutoDayReminders(value) } },
        onLiveLessonNotificationChange = { value ->
            if (value && !notificationsGranted) {
                if (Build.VERSION.SDK_INT >= 33) {
                    enableLiveAfterPermission = true
                    requestNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else openNotificationSettings(context)
            } else {
                scope.launch {
                    settingsStore.setLiveLessonNotification(value)
                    if (!value) OngoingLessonNotifier.cancel(context)
                }
            }
        },
        onReminderLeadMinutesChange = { value ->
            scope.launch { settingsStore.setReminderLeadMinutes(value) }
        },
        onSendTestNotification = {
            val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            if (needsPermission) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                sendSampleNotification()
            }
        },
        onDemoModeChange = { value ->
            if (BuildConfig.DEBUG) scope.launch { settingsStore.setDemoMode(value) }
        },
        onRestartOnboarding = { scope.launch { settingsStore.restartOnboarding() } },
        onStartTour = onStartTour,
        onResetAppearance = { showResetDialog = true },
        onOpenNotificationSettings = { openNotificationSettings(context) },
        onClearScheduleCache = { showClearCacheDialog = true },
        onTelemetryEnabledChange = { value ->
            scope.launch { settingsStore.setTelemetryEnabled(value) }
        },
        onPrivacyScreenChange = { value ->
            scope.launch { settingsStore.setPrivacyScreenEnabled(value) }
        },
        onBiometricLockChange = { enabled ->
            if (enabled) {
                if (!BiometricGate.isDeviceAuthAvailable(context)) {
                    Toast.makeText(context, "Настройте биометрию (отпечаток или лицо) в настройках Android", Toast.LENGTH_SHORT).show()
                } else {
                    BiometricGate.requestDeviceAuth(
                        context = context,
                        title = "Включить блокировку Zifra 42",
                        subtitle = "Подтвердите личность для защиты входа",
                        onSuccess = { scope.launch { settingsStore.setBiometricLockEnabled(true) } },
                        onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
                    )
                }
            } else {
                if (BiometricGate.isDeviceAuthAvailable(context)) {
                    BiometricGate.requestDeviceAuth(
                        context = context,
                        title = "Отключить блокировку",
                        subtitle = "Подтвердите личность, чтобы снять защиту",
                        onSuccess = { scope.launch { settingsStore.setBiometricLockEnabled(false) } },
                        onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
                    )
                } else {
                    scope.launch { settingsStore.setBiometricLockEnabled(false) }
                }
            }
        },
        onOpenTelemetryDiagnostics = if (telemetryRepository != null) { { showTelemetrySheet = true } } else null,
        onOpenGroupPicker = onOpenGroupPicker,
        hasSubgroups = hasSubgroups,
        onUpdateChannelChange = { value -> scope.launch { settingsStore.setUpdateChannel(value) } },
        canInstallPackages = canInstallPackages,
        onAutoUpdateEnabledChange = { enabled ->
            scope.launch { settingsStore.setAutoUpdateEnabled(enabled) }
            if (enabled && appUpdater != null && !appUpdater.canRequestPackageInstalls()) {
                showInstallPermissionDialog = true
            }
        },
        onRequestInstallPermission = {
            appUpdater?.let { updater ->
                runCatching { context.startActivity(updater.buildInstallPermissionIntent()) }
                    .onFailure {
                        Toast.makeText(context, "Откройте настройки установки приложений вручную", Toast.LENGTH_SHORT).show()
                    }
            }
        },
        onCheckUpdates = if (appUpdater != null) { { triggerUpdateCheck(settings.updateChannel) } } else null,
        onOpenUrl = { url -> openUrl(context, url) },
        onSubScreenChange = onSubScreenChange,
    )
    if (showLogoutDialog) {
        ZifraDialog(
            title = "Выйти из аккаунта?",
            text = "Локальные токены и кэш расписания будут удалены. Настройки оформления сохранятся.",
            confirmLabel = "Выйти",
            onConfirm = {
                showLogoutDialog = false
                scope.launch {
                    onLogout()
                    Toast.makeText(context, "Вы вышли из аккаунта", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showLogoutDialog = false },
        )
    }
    if (showResetDialog) {
        ZifraDialog(
            title = "Сбросить оформление?",
            text = "Тема, палитра, шрифт, плотность и размер текста вернутся к значениям по умолчанию. Выбранная группа и остальные данные сохранятся.",
            confirmLabel = "Сбросить",
            onConfirm = {
                showResetDialog = false
                scope.launch {
                    CustomBackgroundStorage.clear(context)
                    settingsStore.resetAppearance()
                }
            },
            onDismiss = { showResetDialog = false },
        )
    }
    if (showClearCacheDialog) {
        ZifraDialog(
            title = "Очистить сохранённый кэш?",
            text = "Локальные копии загруженных дней и недель будут удалены. Настройки, группа и активные напоминания останутся. Без сети расписание снова будет недоступно до следующей загрузки.",
            confirmLabel = "Очистить",
            onConfirm = {
                showClearCacheDialog = false
                scope.launch {
                    try {
                        onClearScheduleCache()
                        Toast.makeText(context, "Локальный кэш расписания очищен", Toast.LENGTH_SHORT).show()
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Throwable) {
                        Toast.makeText(context, "Не удалось очистить кэш", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = { showClearCacheDialog = false },
        )
    }
    if (showInstallPermissionDialog && appUpdater != null) {
        ZifraDialog(
            title = "Разрешить установку обновлений?",
            text = "Чтобы Zifra 42 могла устанавливать проверенные по SHA-256 APK прямо из приложения, разрешите установку из этого источника. Либо можно обновляться вручную со страницы GitHub.",
            confirmLabel = "Разрешить",
            dismissLabel = "Вручную с GitHub",
            onConfirm = {
                showInstallPermissionDialog = false
                runCatching { context.startActivity(appUpdater.buildInstallPermissionIntent()) }
                    .onFailure {
                        Toast.makeText(context, "Не удалось открыть настройки установки", Toast.LENGTH_SHORT).show()
                    }
            },
            onDismiss = {
                showInstallPermissionDialog = false
                Toast.makeText(context, "При выходе новой версии предложим страницу GitHub", Toast.LENGTH_SHORT).show()
            },
        )
    }
    if (showUpdateSheet && appUpdater != null) {
        UpdateBottomSheet(
            channel = settings.updateChannel,
            checking = checkingUpdate,
            result = updateResult,
            downloadState = downloadState,
            canInstallPackages = canInstallPackages,
            onRequestInstallPermission = {
                runCatching { context.startActivity(appUpdater.buildInstallPermissionIntent()) }
                    .onFailure {
                        Toast.makeText(context, "Откройте настройки установки приложений вручную", Toast.LENGTH_SHORT).show()
                    }
            },
            onRetryCheck = { triggerUpdateCheck(settings.updateChannel) },
            onSwitchToBeta = {
                scope.launch { settingsStore.setUpdateChannel(UpdateChannel.BETA) }
                triggerUpdateCheck(UpdateChannel.BETA)
            },
            onDownload = { release ->
                scope.launch {
                    appUpdater.downloadAndVerify(release) { st -> downloadState = st }
                }
            },
            onInstall = { file ->
                try {
                    if (!appUpdater.canRequestPackageInstalls()) {
                        context.startActivity(appUpdater.buildInstallPermissionIntent())
                        Toast.makeText(context, "Разрешите установку обновлений для Zifra 42", Toast.LENGTH_SHORT).show()
                    } else {
                        context.startActivity(appUpdater.buildInstallIntent(file))
                    }
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, "Не удалось открыть установщик пакетов", Toast.LENGTH_SHORT).show()
                } catch (_: Throwable) {
                    Toast.makeText(context, "Разрешите установку из неизвестных источников", Toast.LENGTH_SHORT).show()
                }
            },
            onOpenReleasesPage = { url -> openUrl(context, url ?: CURRENT_BUILD_IDENTITY.releasesUrl) },
            onDismiss = { showUpdateSheet = false },
        )
    }
    if (showTelemetrySheet && telemetryRepository != null) {
        TelemetryDiagnosticsSheet(
            telemetryEnabled = settings.telemetryEnabled,
            snapshot = telemetrySnapshot,
            onCopyJson = { jsonText ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("zifra42-diagnostics", jsonText))
                Toast.makeText(context, "JSON диагностики скопирован", Toast.LENGTH_SHORT).show()
            },
            onClearBuffer = {
                scope.launch {
                    telemetryRepository.clearLocalData()
                    telemetrySnapshot = telemetryRepository.snapshot(settings, perfProfile.tier)
                    Toast.makeText(context, "Буфер событий очищен", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showTelemetrySheet = false },
        )
    }
}

@Composable
fun ProfileScreen(
    settings: UserSettings,
    modifier: Modifier = Modifier,
    session: AuthSession = AuthSession(),
    eiosSnapshot: EiosSnapshot? = null,
    profileBackendRepository: ProfileBackendRepository? = null,
    deviceTunnelRepository: DeviceTunnelRepository? = null,
    onOpenAuth: () -> Unit = {},
    onRequestLogout: () -> Unit = {},
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onPaletteChange: (ZifraPalette) -> Unit = {},
    onFontChange: (ZifraFont) -> Unit = {},
    onDensityChange: (CardDensity) -> Unit = {},
    onAnimationsChange: (Boolean) -> Unit = {},
    onHapticsChange: (Boolean) -> Unit = {},
    onTextScaleChange: (Float) -> Unit = {},
    onDynamicColorChange: (Boolean) -> Unit = {},
    onCustomAccentHexChange: (String?) -> Unit = {},
    onCustomBackgroundChange: (CustomBackgroundConfig) -> Unit = {},
    onClearCustomBackground: () -> Unit = {},
    onNotifyClassesChange: (Boolean) -> Unit = {},
    onDeliveryModeChange: (NotificationDeliveryMode) -> Unit = {},
    onInstantPushChange: (Boolean) -> Unit = {},
    onNotifyMorningDigestChange: (Boolean) -> Unit = {},
    onNotifyWeeklyDigestChange: (Boolean) -> Unit = {},
    onMorningDigestDaysChange: (Set<Int>) -> Unit = {},
    onNotifyMarksChange: (Boolean) -> Unit = {},
    onNotifyAbsencesChange: (Boolean) -> Unit = {},
    onNotifyChatChange: (Boolean) -> Unit = {},
    notificationsGranted: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    onNotifyChangesChange: (Boolean) -> Unit = {},
    onNotifyDeadlinesChange: (Boolean) -> Unit = {},
    onAutoDayRemindersChange: (Boolean) -> Unit = {},
    onLiveLessonNotificationChange: (Boolean) -> Unit = {},
    onReminderLeadMinutesChange: (Int) -> Unit = {},
    onSendTestNotification: () -> Unit = {},
    onDemoModeChange: (Boolean) -> Unit = {},
    onRestartOnboarding: () -> Unit = {},
    onStartTour: () -> Unit = {},
    onResetAppearance: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onClearScheduleCache: () -> Unit = {},
    onTelemetryEnabledChange: (Boolean) -> Unit = {},
    onPrivacyScreenChange: (Boolean) -> Unit = {},
    onBiometricLockChange: (Boolean) -> Unit = {},
    onOpenTelemetryDiagnostics: (() -> Unit)? = null,
    onOpenGroupPicker: (() -> Unit)? = null,
    hasSubgroups: Boolean = false,
    onUpdateChannelChange: (UpdateChannel) -> Unit = {},
    canInstallPackages: Boolean = true,
    onAutoUpdateEnabledChange: (Boolean) -> Unit = {},
    onRequestInstallPermission: () -> Unit = {},
    onCheckUpdates: (() -> Unit)? = null,
    onOpenUrl: (String) -> Unit = {},
    onSubScreenChange: (Boolean) -> Unit = {},
) {
    val colors = LocalZifraColors.current
    val systemDark = isSystemInDarkTheme()
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    var backProgress by remember { mutableFloatStateOf(0f) }

    var section by rememberSaveable { mutableStateOf(ProfileSection.HUB) }
    LaunchedEffect(section) {
        onSubScreenChange(section != ProfileSection.HUB)
        backProgress = 0f
    }
    var unreadNewsCount by remember { mutableIntStateOf(0) }
    var serverNotifCaption by remember(settings.deliveryMode) {
        mutableStateOf(
            when (settings.deliveryMode) {
                NotificationDeliveryMode.APP_ONLY -> "В приложении"
                NotificationDeliveryMode.APP_AND_TELEGRAM -> "Телефон и TG"
                NotificationDeliveryMode.TELEGRAM_ONLY -> "Только Telegram"
            },
        )
    }
    var calendarCaption by remember { mutableStateOf("Даты сессии и каникул") }

    PredictiveBackHandler(enabled = section != ProfileSection.HUB) { progress ->
        try {
            progress.collect { event ->
                backProgress = event.progress
            }
            backProgress = 0f
            section = if (section == ProfileSection.WALLPAPER_EDITOR) ProfileSection.APPEARANCE else ProfileSection.HUB
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    val effectiveGroup = settings.group.ifBlank {
        if (settings.demoMode && BuildConfig.DEBUG) "ИС-251" else ""
    }
    LaunchedEffect(profileBackendRepository, session.isAuthenticated, session.accessToken, settings.group) {
        val repo = profileBackendRepository ?: return@LaunchedEffect
        if (!session.isAuthenticated || session.accessToken.isNullOrBlank()) return@LaunchedEffect
        coroutineScope {
            launch {
                unreadNewsCount = repo.loadNewsUnreadCount()
            }
            launch {
                when (val res = repo.loadServerNotifications(settings.group)) {
                    is BackendResult.Success -> {
                        val c = res.value.enabledCount(session.eiosLinked)
                        val t = res.value.totalCount(session.eiosLinked)
                        serverNotifCaption = when (settings.deliveryMode) {
                            NotificationDeliveryMode.APP_ONLY -> "В приложении · $c из $t"
                            NotificationDeliveryMode.APP_AND_TELEGRAM -> "Телефон и TG · $c из $t"
                            NotificationDeliveryMode.TELEGRAM_ONLY -> "Telegram · $c из $t"
                        }
                    }
                    else -> Unit
                }
            }
            if (settings.group.isNotBlank()) {
                launch {
                    when (val cal = repo.loadAcademicCalendar(settings.group, CollegeTime.now().toLocalDate())) {
                        is BackendResult.Success -> calendarCaption = cal.value.sessionCaption
                        else -> Unit
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                if (section != ProfileSection.HUB && backProgress > 0f) {
                    translationX = backProgress * 48.dp.toPx()
                    val s = 1f - backProgress * 0.04f
                    scaleX = s
                    scaleY = s
                    alpha = 1f - backProgress * 0.15f
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedContent(
            targetState = section,
            transitionSpec = {
                if (!animationsEnabled) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val forward = targetState != ProfileSection.HUB && initialState == ProfileSection.HUB
                    val enter = if (forward) {
                        androidx.compose.animation.slideInHorizontally(tween(170, easing = ZifraMotion.standardEase)) { it / 10 } + fadeIn(tween(150))
                    } else {
                        androidx.compose.animation.slideInHorizontally(tween(170, easing = ZifraMotion.standardEase)) { -it / 10 } + fadeIn(tween(150))
                    }
                    val exit = if (forward) {
                        fadeOut(tween(100))
                    } else {
                        androidx.compose.animation.slideOutHorizontally(tween(140, easing = ZifraMotion.standardEase)) { it / 10 } + fadeOut(tween(100))
                    }
                    enter togetherWith exit
                }
            },
            label = "profileSectionTransition",
        ) { activeSection ->
            when (activeSection) {
                ProfileSection.HUB -> LazyColumn(
                    modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = ZifraSpacing.screenHorizontal,
                        end = ZifraSpacing.screenHorizontal,
                        top = ZifraSpacing.sm,
                        bottom = 104.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.lg),
                ) {
                    item(key = "title") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Профиль",
                                style = MaterialTheme.typography.headlineLarge,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f).semantics { heading() },
                            )
                            val newsCount = unreadNewsCount.coerceAtLeast(0)
                            ZifraButton(
                                text = if (newsCount == 0) "Новости" else "Новости · ${if (newsCount > 99) "99+" else newsCount}",
                                onClick = { section = ProfileSection.NEWS },
                                modifier = Modifier.widthIn(max = 170.dp).semantics {
                                    contentDescription = if (newsCount > 0) {
                                        "Новости и обновления, непрочитанных: $newsCount"
                                    } else {
                                        "Новости и обновления"
                                    }
                                },
                                style = ZifraButtonStyle.SECONDARY,
                            )
                        }
                    }
                    item(key = "account") {
                        AccountCard(
                            session = session,
                            group = settings.group,
                            eiosSnapshot = eiosSnapshot,
                            onOpenAuth = onOpenAuth,
                            onRequestLogout = onRequestLogout,
                        )
                    }
                    if (session.isAuthenticated && !session.accessToken.isNullOrBlank() &&
                        profileBackendRepository != null && settings.group.isNotBlank()
                    ) {
                        item(key = "digest-summary") {
                            DigestSummaryCard(
                                group = settings.group,
                                subgroup = settings.subgroup,
                                repository = profileBackendRepository,
                                authenticated = true,
                                compact = true,
                            )
                        }
                    }
                    item(key = "hub-account-settings") {
                        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                            SectionLabel("Учётная запись")
                            ZifraCard {
                                Column {
                                    if (hasSubgroups && onOpenGroupPicker != null) {
                                        val subgroup = when (settings.subgroup) {
                                            1 -> "1-я подгруппа"
                                            2 -> "2-я подгруппа"
                                            else -> "Вся группа"
                                        }
                                        ZifraListItem(
                                            title = "Подгруппа",
                                            subtitle = if (effectiveGroup.isBlank()) subgroup else "$effectiveGroup · $subgroup",
                                            leadingIcon = ZifraIcons.School,
                                            onClick = onOpenGroupPicker,
                                        )
                                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    } else if (effectiveGroup.isNotBlank()) {
                                        ZifraListItem(
                                            title = "Группа",
                                            subtitle = "$effectiveGroup · из аккаунта ЭИОС",
                                            leadingIcon = ZifraIcons.School,
                                            onClick = null,
                                        )
                                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    }
                                    ZifraListItem(
                                        title = "Связь через телефон",
                                        subtitle = if (session.isAuthenticated && !session.accessToken.isNullOrBlank() && session.method != AuthMethod.DEMO) {
                                            "Запросы к ЭИОС идут через этот телефон"
                                        } else {
                                            "Доступно после входа в аккаунт ЭИОС"
                                        },
                                        leadingIcon = ZifraIcons.PhoneAndroid,
                                        onClick = { section = ProfileSection.TUNNEL },
                                    )
                                }
                            }
                        }
                    }
                    item(key = "hub-schedule") {
                        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                            SectionLabel("Расписание")
                            ZifraCard {
                                Column {
                                    ZifraListItem(
                                        title = "Уведомления",
                                        subtitle = serverNotifCaption,
                                        leadingIcon = ZifraIcons.Bell,
                                        onClick = { section = ProfileSection.NOTIFICATIONS },
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ZifraListItem(
                                        title = "Виджет расписания",
                                        subtitle = "Стиль и добавление на рабочий стол",
                                        leadingIcon = ZifraIcons.Widgets,
                                        onClick = { section = ProfileSection.WIDGETS },
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ZifraListItem(
                                        title = "Учебный календарь",
                                        subtitle = calendarCaption,
                                        leadingIcon = ZifraIcons.Calendar,
                                        onClick = { section = ProfileSection.CALENDAR },
                                    )
                                }
                            }
                        }
                    }
                    item(key = "hub-system") {
                        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                            SectionLabel("Приложение")
                            ZifraCard {
                                Column {
                                    ZifraListItem(
                                        title = "Оформление и тема",
                                        subtitle = "${settings.palette.title} · ${settings.font.title}",
                                        leadingIcon = ZifraIcons.Gallery,
                                        onClick = { section = ProfileSection.APPEARANCE },
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ZifraListItem(
                                        title = "Приложение и безопасность",
                                        subtitle = "Версия ${BuildConfig.VERSION_NAME} · кэш, биометрия, обновления",
                                        leadingIcon = ZifraIcons.Lock,
                                        onClick = { section = ProfileSection.APP_SECURITY },
                                    )
                                }
                            }
                        }
                    }
                }

                ProfileSection.NOTIFICATIONS -> NotificationsSubScreen(
                    settings = settings,
                    session = session,
                    repository = profileBackendRepository,
                    notificationsGranted = notificationsGranted,
                    onRequestPermission = onRequestNotificationPermission,
                    onBack = { section = ProfileSection.HUB },
                    onOpenAuth = onOpenAuth,
                    onDeliveryModeChange = onDeliveryModeChange,
                    onInstantPushChange = onInstantPushChange,
                    onNotifyMorningDigestChange = onNotifyMorningDigestChange,
                    onNotifyWeeklyDigestChange = onNotifyWeeklyDigestChange,
                    onMorningDigestDaysChange = onMorningDigestDaysChange,
                    onNotifyClassesChange = onNotifyClassesChange,
                    onNotifyChangesChange = onNotifyChangesChange,
                    onNotifyMarksChange = onNotifyMarksChange,
                    onNotifyAbsencesChange = onNotifyAbsencesChange,
                    onNotifyDeadlinesChange = onNotifyDeadlinesChange,
                    onNotifyChatChange = onNotifyChatChange,
                    onAutoDayRemindersChange = onAutoDayRemindersChange,
                    onLiveLessonNotificationChange = onLiveLessonNotificationChange,
                    onReminderLeadMinutesChange = onReminderLeadMinutesChange,
                    onSendTestNotification = onSendTestNotification,
                    onOpenNotificationSettings = onOpenNotificationSettings,
                    onServerSummaryChanged = { serverNotifCaption = it },
                )

                ProfileSection.WIDGETS -> WidgetsSubScreen(
                    group = effectiveGroup,
                    onBack = { section = ProfileSection.HUB },
                )

                ProfileSection.NEWS -> NewsSubScreen(
                    repository = profileBackendRepository,
                    onBack = { section = ProfileSection.HUB },
                    onCheckUpdates = onCheckUpdates,
                    onOpenUrl = onOpenUrl,
                    onUnreadChanged = { unreadNewsCount = it },
                )

                ProfileSection.CALENDAR -> AcademicCalendarSubScreen(
                    group = settings.group,
                    session = session,
                    repository = profileBackendRepository,
                    onBack = { section = ProfileSection.HUB },
                    onOpenAuth = onOpenAuth,
                    onCaptionLoaded = { calendarCaption = it },
                )

                ProfileSection.APPEARANCE -> LazyColumn(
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
                        SubScreenHeader(title = "Оформление и тема", onBack = { section = ProfileSection.HUB })
                    }
                    item(key = "preview") { LiveAppearancePreview(settings = settings, systemDark = systemDark) }
                    item(key = "theme-palette") {
                        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                            SectionLabel("Тема и палитра")
                            ZifraCard {
                                Column(
                                    modifier = Modifier.padding(ZifraSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.lg),
                                ) {
                                    ZifraSegmentedControl(
                                        options = ThemeMode.entries,
                                        selected = settings.themeMode,
                                        label = ::themeLabel,
                                        onSelect = onThemeModeChange,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        HorizontalDivider(color = colors.divider)
                                        ToggleRow(
                                            title = "Цвета системы (Material You)",
                                            subtitle = "Брать палитру из обоев Android",
                                            checked = settings.dynamicColorEnabled,
                                            onCheckedChange = onDynamicColorChange,
                                        )
                                    }
                                    HorizontalDivider(color = colors.divider)
                                    PaletteGrid(
                                        settings = settings,
                                        systemDark = systemDark,
                                        onPaletteChange = {
                                            onDynamicColorChange(false)
                                            onCustomAccentHexChange(null)
                                            onPaletteChange(it)
                                        },
                                    )
                                    CustomAccentSpectrumSection(
                                        activeHex = settings.customAccentHex,
                                        onSelectHex = onCustomAccentHexChange,
                                    )
                                }
                            }
                        }
                    }
                    item(key = "custom-bg") {
                        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                            SectionLabel("Свой фон")
                            ZifraCard {
                                ZifraListItem(
                                    title = "Редактор обоев",
                                    subtitle = if (settings.customBackground.active) {
                                        if (settings.customBackground.isGif) "Анимированный GIF / WebP активен" else "Фото активно · открыть настройки"
                                    } else {
                                        "Поставить фото, WebP или GIF на фон"
                                    },
                                    leadingIcon = ZifraIcons.Gallery,
                                    onClick = { section = ProfileSection.WALLPAPER_EDITOR },
                                )
                            }
                        }
                    }
                    item(key = "typography-density") {
                        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                            SectionLabel("Шрифт и плотность")
                            ZifraCard {
                                Column(
                                    modifier = Modifier.padding(ZifraSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.lg),
                                ) {
                                    FontChoiceGrid(
                                        selected = settings.font,
                                        onSelect = onFontChange,
                                    )
                                    HorizontalDivider(color = colors.divider)
                                    SettingLabel("Плотность карточек")
                                    ZifraSegmentedControl(
                                        options = CardDensity.entries,
                                        selected = settings.density,
                                        label = { it.title },
                                        onSelect = onDensityChange,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    HorizontalDivider(color = colors.divider)
                                    SettingLabel("Размер текста")
                                    ZifraSegmentedControl(
                                        options = listOf(0.9f, 1f, 1.15f),
                                        selected = textScaleOption(settings.textScale),
                                        label = { when (it) { 0.9f -> "Меньше"; 1f -> "Обычный"; else -> "Больше" } },
                                        onSelect = onTextScaleChange,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                    item(key = "motion") {
                        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                            SectionLabel("Движение и отклик")
                            ZifraCard {
                                Column {
                                    ToggleRow(
                                        title = "Анимации",
                                        subtitle = "Плавные переходы, 3D и эффекты (выкл - убрать везде)",
                                        checked = settings.animationsEnabled,
                                        onCheckedChange = onAnimationsChange,
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ToggleRow(
                                        title = "Тактильный отклик",
                                        subtitle = "Короткая вибрация при переключении вкладок",
                                        checked = settings.hapticsEnabled,
                                        onCheckedChange = onHapticsChange,
                                    )
                                }
                            }
                        }
                    }
                    item(key = "reset") {
                        ZifraButton(
                            text = "Сбросить оформление",
                            onClick = onResetAppearance,
                            modifier = Modifier.fillMaxWidth(),
                            style = ZifraButtonStyle.GHOST,
                        )
                    }
                }

                ProfileSection.WALLPAPER_EDITOR -> WallpaperEditorSubScreen(
                    initialConfig = settings.customBackground,
                    onSave = { updated ->
                        onCustomBackgroundChange(updated)
                        section = ProfileSection.APPEARANCE
                    },
                    onClear = {
                        onClearCustomBackground()
                        section = ProfileSection.APPEARANCE
                    },
                    onCancel = { section = ProfileSection.APPEARANCE },
                    onPickAccent = { hex -> onCustomAccentHexChange(hex) },
                )

                ProfileSection.APP_SECURITY -> LazyColumn(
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
                        SubScreenHeader(title = "Приложение и безопасность", onBack = { section = ProfileSection.HUB })
                    }
                    item(key = "security") {
                        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                            SectionLabel("Безопасность и приватность")
                            ZifraCard {
                                Column {
                                    ZifraListItem(
                                        title = "Android Keystore AES-256 · TLS 1.2+",
                                        subtitle = "Токены зашифрованы аппаратно, cleartext запрещён",
                                        leadingIcon = ZifraIcons.Lock,
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ToggleRow(
                                        title = "Блокировка биометрией",
                                        subtitle = "Запрашивать биометрию при входе в приложение",
                                        checked = settings.biometricLockEnabled,
                                        onCheckedChange = onBiometricLockChange,
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ToggleRow(
                                        title = "Защита экрана",
                                        subtitle = "Скрывать экран в недавних и блокировать скриншоты",
                                        checked = settings.privacyScreenEnabled,
                                        onCheckedChange = onPrivacyScreenChange,
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ToggleRow(
                                        title = "Телеметрия устройства",
                                        subtitle = "Анонимная модель, Android и события без личных данных",
                                        checked = settings.telemetryEnabled,
                                        onCheckedChange = onTelemetryEnabledChange,
                                    )
                                    if (onOpenTelemetryDiagnostics != null) {
                                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                        ZifraListItem(
                                            title = "Диагностика и устройство",
                                            subtitle = "Посмотреть собираемые данные или очистить буфер",
                                            leadingIcon = ZifraIcons.Info,
                                            onClick = onOpenTelemetryDiagnostics,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item(key = "cache") {
                        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                            SectionLabel("Данные")
                            ZifraCard {
                                ZifraListItem(
                                    title = "Сохранённый кэш расписания",
                                    subtitle = "Удалить локальные копии загруженных дней и недель",
                                    leadingIcon = ZifraIcons.Delete,
                                    onClick = onClearScheduleCache,
                                )
                            }
                        }
                    }
                    if (false && BuildConfig.DEBUG) {
                        item(key = "debug") {
                            Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                                SectionLabel("Разработка")
                                ZifraCard {
                                    ToggleRow(
                                        title = "Локальные данные",
                                        subtitle = "Офлайн-данные для отладки интерфейса",
                                        checked = settings.demoMode,
                                        onCheckedChange = onDemoModeChange,
                                    )
                                }
                            }
                        }
                    }
                    item(key = "about") {
                        val identity = remember { BuildIdentity.current() }
                        val unofficialNotice = identity.unofficialNotice()
                        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                            SectionLabel("О приложении")
                            if (unofficialNotice != null) {
                                Surface(
                                    shape = ZifraShapes.card,
                                    color = colors.surfaceElevated,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.md),
                                        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Icon(
                                            imageVector = ZifraIcons.Info,
                                            contentDescription = null,
                                            tint = colors.scheduleAccent,
                                            modifier = Modifier.size(18.dp).padding(top = 2.dp),
                                        )
                                        Text(
                                            text = unofficialNotice,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textPrimary,
                                        )
                                    }
                                }
                            }
                            ZifraCard {
                                Column {
                                    ZifraListItem(
                                        title = identity.forkName.ifBlank { identity.originalProjectName },
                                        subtitle = "Версия ${identity.buildVersion} · ${identity.displayBuildLabel} (${identity.buildType})",
                                        leadingIcon = ZifraIcons.Info,
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ZifraListItem(
                                        title = "Сборка и коммит",
                                        subtitle = "Commit: ${identity.gitCommitHash} · ID: ${identity.applicationId}\nМетаданные носят информационный характер и не доказывают подлинность сборки.",
                                        leadingIcon = ZifraIcons.Sparkle,
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ZifraListItem(
                                        title = "Оригинальный проект",
                                        subtitle = "${identity.originalProjectName} (база ${identity.upstreamVersion}) · ${identity.originalAuthor}",
                                        leadingIcon = ZifraIcons.Link,
                                        onClick = { onOpenUrl(identity.originalProjectUrl) },
                                    )
                                    if (!identity.isOfficialBuild) {
                                        val forkParts = buildList {
                                            if (identity.forkName.isNotBlank()) add(identity.forkName)
                                            if (identity.forkAuthor.isNotBlank()) add(identity.forkAuthor)
                                            add("версия ${identity.buildVersion}")
                                        }
                                        val forkSubtitle = if (identity.forkName.isBlank() && identity.forkAuthor.isBlank()) {
                                            "Независимая сборка без указанного автора форка · версия ${identity.buildVersion}"
                                        } else {
                                            forkParts.joinToString(" · ")
                                        }
                                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                        ZifraListItem(
                                            title = "Модификация",
                                            subtitle = forkSubtitle,
                                            leadingIcon = ZifraIcons.Info,
                                            onClick = identity.forkRepositoryUrl.takeIf { it.isNotBlank() }?.let { url ->
                                                { onOpenUrl(url) }
                                            },
                                        )
                                    }
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ZifraListItem(
                                        title = "Исходный код",
                                        subtitle = identity.sourceRepositoryUrl.removePrefix("https://").removePrefix("http://"),
                                        leadingIcon = ZifraIcons.Link,
                                        onClick = { onOpenUrl(identity.sourceRepositoryUrl) },
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ZifraListItem(
                                        title = "Лицензия",
                                        subtitle = "${identity.licenseIdentifier} (GNU General Public License v3.0)",
                                        leadingIcon = ZifraIcons.Task,
                                        onClick = { onOpenUrl(identity.licenseUrl) },
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ZifraListItem(
                                        title = "Экскурсия по приложению",
                                        subtitle = "5 коротких подсказок по основным экранам",
                                        leadingIcon = ZifraIcons.Sparkle,
                                        onClick = onStartTour,
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ZifraListItem(
                                        title = "Знакомство",
                                        subtitle = "Посмотреть 3D-экскурсию и пройти 4 шага настройки",
                                        leadingIcon = ZifraIcons.Refresh,
                                        onClick = onRestartOnboarding,
                                    )
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ZifraListItem(
                                        title = "Что нового",
                                        subtitle = "Список изменений и релизы",
                                        leadingIcon = ZifraIcons.Task,
                                        onClick = { section = ProfileSection.NEWS },
                                    )
                                    if (onCheckUpdates != null) {
                                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                        ToggleRow(
                                            title = "Автопроверка обновлений",
                                            subtitle = if (settings.autoUpdateEnabled) {
                                                "Проверять при входе и присылать уведомление о важных версиях"
                                            } else {
                                                "Отключена - проверяется только вручную"
                                            },
                                            checked = settings.autoUpdateEnabled,
                                            onCheckedChange = onAutoUpdateEnabledChange,
                                        )
                                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                        ZifraListItem(
                                            title = "Установка обновлений APK",
                                            subtitle = if (canInstallPackages) {
                                                "Разрешена прямо из приложения"
                                            } else {
                                                "Только вручную с GitHub · Нажмите, чтобы разрешить"
                                            },
                                            leadingIcon = ZifraIcons.Settings,
                                            onClick = onRequestInstallPermission,
                                        )
                                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = ZifraSpacing.lg, vertical = ZifraSpacing.md),
                                            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                                        ) {
                                            SettingLabel("Канал обновлений")
                                            ZifraSegmentedControl(
                                                options = UpdateChannel.entries,
                                                selected = settings.updateChannel,
                                                label = { it.title },
                                                onSelect = onUpdateChannelChange,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                        ZifraListItem(
                                            title = "Проверить обновления",
                                            subtitle = "Канал «${settings.updateChannel.title}» · GitHub Releases + SHA-256",
                                            leadingIcon = ZifraIcons.Download,
                                            onClick = onCheckUpdates,
                                        )
                                    }
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ZifraListItem(
                                        title = "Обратная связь",
                                        subtitle = "Сообщить о проблеме или предложить идею",
                                        leadingIcon = ZifraIcons.Share,
                                        onClick = { onOpenUrl(identity.issuesUrl) },
                                    )
                                }
                            }
                        }
                    }
                }

                ProfileSection.TUNNEL -> DeviceTunnelSubScreen(
                    session = session,
                    repository = deviceTunnelRepository,
                    onBack = { section = ProfileSection.HUB },
                )
            }
        }
    }
}

internal fun resolveAccountDisplayName(session: AuthSession): String {
    val rawName = session.displayName.trim()
    if (rawName.any { it.isLetterOrDigit() }) return rawName
    val tg = session.telegramUsername?.trim()?.trimStart('@').orEmpty()
    if (tg.isNotEmpty()) return "@$tg"
    val login = session.eiosLogin?.trim().orEmpty()
    if (login.isNotEmpty()) return login
    return "Студент Цифра 42"
}

@Composable
private fun AccountCard(
    session: AuthSession,
    group: String,
    eiosSnapshot: EiosSnapshot? = null,
    onOpenAuth: () -> Unit,
    onRequestLogout: () -> Unit,
) {
    val colors = LocalZifraColors.current
    ZifraCard {
        Column(
            modifier = Modifier.padding(ZifraSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
            ) {
                ZifraBrandLogo(size = 44.dp, cornerRadius = 13.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (session.isAuthenticated) {
                            resolveAccountDisplayName(session)
                        } else {
                            "Гостевой доступ"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val caption = if (session.isAuthenticated) {
                        listOfNotNull(
                            group.takeIf(String::isNotBlank),
                            if (session.telegramLinked) "Telegram" else null,
                        ).joinToString(" · ")
                    } else {
                        "Для синхронизации войдите через Telegram или ЭИОС"
                    }
                    if (caption.isNotBlank()) {
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
                if (session.isAuthenticated) {
                    ZifraIconButton(
                        icon = ZifraIcons.Logout,
                        contentDescription = "Выйти из аккаунта",
                        onClick = onRequestLogout,
                        tint = colors.textSecondary,
                    )
                }
            }
            if (!session.isAuthenticated) {
                ZifraButton(
                    text = "Войти",
                    onClick = onOpenAuth,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = ZifraIcons.Key,
                )
            } else if (session.method != AuthMethod.DEMO) {
                HorizontalDivider(color = colors.divider)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                ) {
                    val statusColor = if (session.eiosLinked) colors.success else colors.textSecondary
                    Icon(
                        if (session.eiosLinked) ZifraIcons.Check else ZifraIcons.Lock,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (session.eiosLinked) "Аккаунт ЭИОС привязан" else "Аккаунт ЭИОС не привязан",
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor,
                    )
                }
                val academicRows = buildList {
                    if (session.eiosLinked && eiosSnapshot?.linked == true) {
                        eiosSnapshot.course?.trim()?.takeIf(String::isNotEmpty)?.let { add("Курс" to it) }
                        eiosSnapshot.specialty?.trim()?.takeIf(String::isNotEmpty)?.let { add("Специальность" to it) }
                        eiosSnapshot.curator?.trim()?.takeIf(String::isNotEmpty)?.let { add("Куратор" to it) }
                        val rank = eiosSnapshot.groupRank
                        val total = eiosSnapshot.groupTotal
                        if (rank != null && total != null && rank > 0 && total > 0) {
                            add("Место в группе" to "$rank из $total")
                        }
                    }
                }
                if (academicRows.isNotEmpty()) {
                    HorizontalDivider(color = colors.divider)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        academicRows.forEach { (label, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(0.38f),
                                )
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(0.62f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Живой мини-предпросмотр карточки пары, реагирующий на тему, палитру и шрифт. */
@Composable
private fun LiveAppearancePreview(
    settings: UserSettings,
    systemDark: Boolean,
) {
    val tokens = remember(settings.palette, settings.themeMode, systemDark, settings.customAccentHex) {
        ZifraColors.tokens(settings.palette, settings.themeMode, systemDark, settings.customAccentHex)
    }
    val customBg = LocalZifraBackground.current
    val customBgActive = customBg.active
    val accent = tokens.scheduleAccent
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val baseCardColor = lerp(tokens.surface, accent, if (tokens.isLight) 0.06f else 0.07f)
    val containerColor by animateColorAsState(
        if (customBgActive) baseCardColor.copy(alpha = ru.zifra42.app.core.designsystem.zifraWallpaperCardAlpha(tokens, customBg.glassCards)) else baseCardColor,
        if (animationsEnabled) ZifraMotion.quick() else snap(),
        label = "previewBg",
    )
    val cardPad by animateDpAsState(
        if (settings.density == CardDensity.COMPACT) 11.dp else 14.dp,
        if (animationsEnabled) ZifraMotion.settle() else snap(),
        label = "previewPad",
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel("Предпросмотр")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ZifraShapes.card,
            color = containerColor,
            border = BorderStroke(0.5.dp, tokens.border),
        ) {
            Column(
                modifier = Modifier.padding(cardPad),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "2-я пара · 09:55-11:10",
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium),
                        color = tokens.textSecondary,
                        maxLines = 1,
                    )
                    Text(
                        text = "Ещё 40 мин",
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium).copy(fontWeight = FontWeight.SemiBold),
                        color = accent,
                        maxLines = 1,
                    )
                }
                Text(
                    text = "Разработка программных модулей",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                    maxLines = 1,
                )
                Text(
                    text = "Каб. 2228 · Романова Е.П.",
                    style = ZifraTypography.tabular(MaterialTheme.typography.bodySmall),
                    color = tokens.textSecondary,
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(ZifraShapes.full)
                        .background(tokens.surfaceSelected),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.64f)
                            .fillMaxHeight()
                            .clip(ZifraShapes.full)
                            .background(accent),
                    )
                }
                Text(
                    text = "${themeLabel(settings.themeMode)} · ${settings.palette.title} · ${settings.font.title}" +
                        if (settings.customAccentHex != null) " · свой цвет" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                )
            }
        }
    }
}

private fun paletteNote(palette: ZifraPalette): String = when (palette) {
    ZifraPalette.GRAPHITE -> "Строгий монохром"
    ZifraPalette.STONE -> "Тёплый монохром"
    ZifraPalette.EMERALD -> "Спокойный хвойный"
    ZifraPalette.TERRACOTTA -> "Тёплый уголь"
    ZifraPalette.RUBY -> "Бархатная роза"
    ZifraPalette.SAPPHIRE -> "Пастель мокко"
}

@Composable
internal fun SectionLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = ZifraSpacing.xs).semantics { heading() },
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
        color = LocalZifraColors.current.textSecondary,
    )
}

@Composable
internal fun SettingLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalZifraColors.current.textPrimary,
    )
}

private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "Авто"
    ThemeMode.LIGHT -> "Светлая"
    ThemeMode.DARK -> "Тёмная"
    ThemeMode.AMOLED -> "OLED"
}

private fun textScaleOption(value: Float): Float = listOf(0.9f, 1f, 1.15f).minBy { kotlin.math.abs(it - value) }

@Composable
private fun PaletteGrid(
    settings: UserSettings,
    systemDark: Boolean,
    onPaletteChange: (ZifraPalette) -> Unit,
) {
    val colors = LocalZifraColors.current
    ZifraChoiceGrid(maxColumns = 2, modifier = Modifier.fillMaxWidth()) {
        ZifraPalette.entries.forEach { palette ->
            val selected = palette == settings.palette && settings.customAccentHex == null
            val preview = remember(palette, settings.themeMode, systemDark) {
                ZifraColors.tokens(palette, settings.themeMode, systemDark)
            }
            val interaction = remember { MutableInteractionSource() }
            Surface(
                onClick = { onPaletteChange(palette) },
                interactionSource = interaction,
                modifier = Modifier
                    .heightIn(min = 90.dp)
                    .zifraPressScale(interaction, pressedScale = 0.978f)
                    .semantics {
                        contentDescription = "Палитра ${palette.title}${if (selected) ", выбрана" else ""}"
                    },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) colors.surfaceSelected else colors.surfaceElevated,
                contentColor = colors.textPrimary,
                border = if (selected) {
                    BorderStroke(1.2.dp, preview.accent)
                } else {
                    BorderStroke(0.5.dp, colors.border)
                },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // 40dp miniature UI card preview showing real canvas, card, text bars, and accent bar.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(preview.background)
                            .border(0.75.dp, preview.border, RoundedCornerShape(10.dp))
                            .padding(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(6.dp))
                                .background(preview.surface)
                                .border(0.5.dp, preview.border, RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 5.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        Modifier.fillMaxWidth(0.58f).height(4.dp)
                                            .clip(ZifraShapes.full).background(preview.textPrimary.copy(alpha = 0.85f)),
                                    )
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clip(CircleShape)
                                                .background(preview.accent),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = ZifraIcons.Check,
                                                contentDescription = null,
                                                tint = preview.onAccent,
                                                modifier = Modifier.size(9.dp),
                                            )
                                        }
                                    } else {
                                        Box(
                                            Modifier.size(6.dp).clip(CircleShape).background(preview.accent),
                                        )
                                    }
                                }
                                Box(
                                    Modifier.fillMaxWidth(0.38f).height(3.dp)
                                        .clip(ZifraShapes.full).background(preview.textSecondary.copy(alpha = 0.6f)),
                                )
                                Box(
                                    Modifier.fillMaxWidth().height(3.dp)
                                        .clip(ZifraShapes.full).background(preview.surfaceSelected),
                                ) {
                                    Box(
                                        Modifier.fillMaxWidth(0.62f).fillMaxHeight()
                                            .clip(ZifraShapes.full).background(preview.accent),
                                    )
                                }
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = palette.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = paletteNote(palette),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FontChoiceGrid(
    selected: ZifraFont,
    onSelect: (ZifraFont) -> Unit,
) {
    val colors = LocalZifraColors.current
    ZifraChoiceGrid(maxColumns = 2, modifier = Modifier.fillMaxWidth()) {
        ZifraFont.entries.forEach { font ->
            val isSelected = font == selected
            val interaction = remember { MutableInteractionSource() }
            Surface(
                onClick = { if (!isSelected) onSelect(font) },
                interactionSource = interaction,
                modifier = Modifier
                    .heightIn(min = 58.dp)
                    .zifraPressScale(interaction, pressedScale = 0.982f)
                    .semantics { contentDescription = "Шрифт ${font.title}${if (isSelected) ", выбран" else ""}" },
                shape = ZifraShapes.control,
                color = if (isSelected) colors.surfaceSelected else colors.surfaceElevated,
                contentColor = colors.textPrimary,
                border = BorderStroke(1.dp, if (isSelected) colors.accent.copy(alpha = 0.65f) else colors.border),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = ZifraSpacing.md, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = font.title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = font.family(),
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = "Аа · 09:55",
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                fontFamily = font.family(),
                            ),
                            color = colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                    if (isSelected) {
                        Icon(ZifraIcons.Check, contentDescription = null, tint = colors.scheduleAccent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalZifraColors.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange,
                interactionSource = interaction, indication = null)
            .padding(horizontal = ZifraSpacing.lg, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        ZifraSwitch(checked = checked, onCheckedChange = null, interactionSource = interaction, onDragChange = onCheckedChange)
    }
}

internal fun isSafeExternalUrl(url: String): Boolean {
    val parsed = url.trim().toHttpUrlOrNull() ?: return false
    return parsed.isHttps &&
        parsed.username.isEmpty() &&
        parsed.password.isEmpty() &&
        parsed.host.isNotBlank()
}

private fun openUrl(context: Context, url: String) {
    if (!isSafeExternalUrl(url)) return
    try {
        val intent = Intent(Intent.ACTION_VIEW, url.trim().toUri()).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // На устройстве без браузера кнопка просто ничего не открывает.
    }
}

private fun openNotificationSettings(context: Context) {
    try {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Настройки уведомлений недоступны", Toast.LENGTH_SHORT).show()
    }
}

@Composable
internal fun UpdateBottomSheet(
    channel: UpdateChannel,
    checking: Boolean,
    result: UpdateCheckResult?,
    downloadState: UpdateDownloadState,
    canInstallPackages: Boolean = true,
    onRequestInstallPermission: () -> Unit = {},
    onRetryCheck: () -> Unit,
    onSwitchToBeta: () -> Unit,
    onDownload: (ReleaseInfo) -> Unit,
    onInstall: (java.io.File) -> Unit,
    onOpenReleasesPage: (String?) -> Unit,
    onDismiss: () -> Unit,
    onLater: ((ReleaseInfo) -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    val availableRelease = (result as? UpdateCheckResult.UpdateAvailable)?.release
    ZifraBottomSheet(onDismissRequest = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                ) {
                    Text(
                        text = if (availableRelease?.isImportant == true) "Важное обновление" else "Обновление приложения",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Box(
                        modifier = Modifier
                            .clip(ZifraShapes.tiny)
                            .background(
                                (if (availableRelease?.isImportant == true) colors.warning else colors.scheduleAccent)
                                    .copy(alpha = 0.14f),
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = if (availableRelease?.isImportant == true) "Важное" else channel.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (availableRelease?.isImportant == true) colors.warning else colors.scheduleAccent,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Text(
                    "Текущая версия: ${BuildConfig.VERSION_NAME}",
                    style = ZifraTypography.tabular(MaterialTheme.typography.bodySmall),
                    color = colors.textSecondary,
                )
            }
            ZifraIconButtonFallbackClose(onDismiss)
        }
        Spacer(Modifier.height(ZifraSpacing.md))

        when {
            checking -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = ZifraSpacing.xl),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md, Alignment.CenterHorizontally),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = colors.accent)
                    Text("Проверяем релизы GitHub...", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
            }
            result is UpdateCheckResult.UpToDate -> {
                Text(
                    "У вас установлена актуальная версия (${result.currentVersion}).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(ZifraSpacing.md))
                ZifraButton(
                    text = "Открыть релизы GitHub",
                    onClick = { onOpenReleasesPage(null) },
                    style = ZifraButtonStyle.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            result is UpdateCheckResult.NoReleases -> {
                Text(
                    text = if (channel == UpdateChannel.STABLE) {
                        "Стабильных релизов на GitHub пока нет. Вы можете переключиться на канал «Бета»."
                    } else {
                        "На GitHub пока нет опубликованных релизов. Проверьте позже."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(ZifraSpacing.md))
                if (channel == UpdateChannel.STABLE) {
                    ZifraButton(
                        text = "Переключиться на бету",
                        onClick = onSwitchToBeta,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(ZifraSpacing.sm))
                }
                ZifraButton(
                    text = "Повторить",
                    onClick = onRetryCheck,
                    style = ZifraButtonStyle.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            result is UpdateCheckResult.Error -> {
                Text(
                    result.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.error,
                )
                Spacer(Modifier.height(ZifraSpacing.md))
                ZifraButton(
                    text = "Повторить проверку",
                    onClick = onRetryCheck,
                    style = ZifraButtonStyle.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            result is UpdateCheckResult.UpdateAvailable -> {
                val release = result.release
                val sizeMb = if (release.apkAsset.size > 0L) {
                    String.format(java.util.Locale.US, "%.1f МБ", release.apkAsset.size / 1_048_576.0)
                } else {
                    ""
                }
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                ) {
                    Surface(
                        shape = ZifraShapes.small,
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(ZifraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = release.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = listOf(release.apkAsset.name, sizeMb).filter(String::isNotBlank).joinToString(" · "),
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                color = colors.textSecondary,
                            )
                            if (!release.expectedSha256.isNullOrBlank()) {
                                Text(
                                    text = "SHA-256: ${release.expectedSha256.take(16)}...${release.expectedSha256.takeLast(8)}",
                                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                    color = colors.scheduleAccent,
                                )
                            } else {
                                Text(
                                    text = "Контрольная сумма SHA-256 не указана в релизе.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.warning,
                                )
                            }
                        }
                    }

                    if (release.body.isNotBlank()) {
                        Surface(
                            shape = ZifraShapes.small,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = release.body.take(1400),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(ZifraSpacing.md),
                            )
                        }
                    }

                    if (release.isImportant) {
                        Surface(
                            shape = ZifraShapes.small,
                            color = colors.warning.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.36f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Важная версия от разработчика. Рекомендуем обновиться сейчас для стабильной работы и исправлений.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(ZifraSpacing.md),
                            )
                        }
                    }

                    if (!canInstallPackages && downloadState is UpdateDownloadState.Idle) {
                        Surface(
                            shape = ZifraShapes.small,
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(ZifraSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Нужно разрешение на установку APK",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "Разрешите установку из Zifra 42, чтобы обновить напрямую, либо скачайте APK вручную со страницы GitHub.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }

                    when (downloadState) {
                        UpdateDownloadState.Idle -> {
                            if (!canInstallPackages) {
                                ZifraButton(
                                    text = "Разрешить установку приложений",
                                    onClick = onRequestInstallPermission,
                                    leadingIcon = ZifraIcons.Settings,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                ZifraButton(
                                    text = "Установить вручную с GitHub",
                                    onClick = { onOpenReleasesPage(release.htmlUrl.ifBlank { null }) },
                                    style = ZifraButtonStyle.SECONDARY,
                                    leadingIcon = ZifraIcons.Download,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                ZifraButton(
                                    text = "Скачать и установить",
                                    onClick = { onDownload(release) },
                                    enabled = !release.expectedSha256.isNullOrBlank(),
                                    leadingIcon = ZifraIcons.Download,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        is UpdateDownloadState.Downloading -> {
                            LinearProgressIndicator(
                                progress = { downloadState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                color = colors.scheduleAccent,
                                trackColor = colors.surfaceSelected,
                            )
                            Text(
                                text = "Загрузка: ${(downloadState.progress * 100).toInt()}%",
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                color = colors.textSecondary,
                            )
                        }
                        UpdateDownloadState.Verifying -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.accent)
                                Text("Проверяем SHA-256...", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                        is UpdateDownloadState.ReadyToInstall -> {
                            Text(
                                text = "SHA-256 подтверждён",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.success,
                                fontWeight = FontWeight.SemiBold,
                            )
                            ZifraButton(
                                text = "Установить обновление",
                                onClick = { onInstall(downloadState.file) },
                                leadingIcon = ZifraIcons.Check,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        is UpdateDownloadState.ChecksumMismatch -> {
                            Text(
                                text = "Ошибка SHA-256! Файл удалён.\nОжидалось: ${downloadState.expected.take(16)}...\nПолучено: ${downloadState.actual.take(16)}...",
                                style = ZifraTypography.tabular(MaterialTheme.typography.bodySmall),
                                color = colors.error,
                            )
                            ZifraButton(
                                text = "Скачать заново",
                                onClick = { onDownload(release) },
                                style = ZifraButtonStyle.SECONDARY,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        is UpdateDownloadState.Error -> {
                            Text(downloadState.message, style = MaterialTheme.typography.bodySmall, color = colors.error)
                            ZifraButton(
                                text = "Повторить загрузку",
                                onClick = { onDownload(release) },
                                style = ZifraButtonStyle.SECONDARY,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    if (canInstallPackages) {
                        ZifraButton(
                            text = "Страница релиза на GitHub",
                            onClick = { onOpenReleasesPage(release.htmlUrl.ifBlank { null }) },
                            style = ZifraButtonStyle.GHOST,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (onLater != null && !release.isImportant) {
                        ZifraButton(
                            text = "Напомнить позже",
                            onClick = { onLater(release) },
                            style = ZifraButtonStyle.GHOST,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            else -> {
                Text(
                    text = "Нажмите «Проверить», чтобы получить актуальный релиз с GitHub.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(ZifraSpacing.md))
                ZifraButton(
                    text = "Проверить обновления",
                    onClick = onRetryCheck,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TelemetryDiagnosticsSheet(
    telemetryEnabled: Boolean,
    snapshot: TelemetrySnapshot?,
    onCopyJson: (String) -> Unit,
    onClearBuffer: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalZifraColors.current
    ZifraBottomSheet(onDismissRequest = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Диагностика и устройство", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text(
                    text = if (telemetryEnabled) "Анонимная телеметрия включена" else "Сбор событий приостановлен",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
            ZifraIconButtonFallbackClose(onDismiss)
        }
        Spacer(Modifier.height(ZifraSpacing.md))
        if (snapshot == null) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = ZifraSpacing.xl),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = colors.accent, strokeWidth = 2.5.dp)
            }
        } else {
            val d = snapshot.device
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
            ) {
                Surface(
                    shape = ZifraShapes.small,
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(ZifraSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TelemetryRow("Устройство", "${d.manufacturer} ${d.model}".trim())
                        TelemetryRow("Android", "${d.androidRelease} (API ${d.androidSdk})")
                        TelemetryRow("Экран", "${d.screenWidthDp}x${d.screenHeightDp} dp · ${d.refreshRateHz} Гц")
                        TelemetryRow("Профиль графики", "${d.performanceTier} · ${d.cpuCores} ядер")
                        TelemetryRow("ABI / Сборка", "${d.primaryAbi} · ${d.appVersion}")
                        TelemetryRow("Локаль / Пояс", "${d.locale} · ${d.timezone}")
                        TelemetryRow("ID установки", snapshot.installId.take(12) + "...")
                        TelemetryRow("Сессий / Событий", "${snapshot.sessionCount} / ${snapshot.eventCount}")
                    }
                }
                if (snapshot.recentEvents.isNotEmpty()) {
                    Text(
                        text = "Последние события",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                    )
                    Surface(
                        shape = ZifraShapes.small,
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(ZifraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            snapshot.recentEvents.forEach { ev ->
                                val meta = if (ev.attributes.isEmpty()) "" else " · " + ev.attributes.entries.joinToString(", ") { "${it.key}=${it.value}" }
                                Text(
                                    text = "${ev.name}$meta",
                                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Пароли, токены, логины ЭИОС, Telegram ID и IMEI никогда не собираются.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                ) {
                    ZifraButton(
                        text = "Копировать JSON",
                        onClick = { onCopyJson(snapshot.diagnosticJson) },
                        modifier = Modifier.weight(1f),
                    )
                    ZifraButton(
                        text = "Очистить",
                        onClick = onClearBuffer,
                        style = ZifraButtonStyle.SECONDARY,
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryRow(label: String, value: String) {
    val colors = LocalZifraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        Text(
            text = value,
            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
            color = colors.textPrimary,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun ZifraIconButtonFallbackClose(onClick: () -> Unit) {
    ru.zifra42.app.core.designsystem.ZifraIconButton(
        icon = ZifraIcons.Close,
        contentDescription = "Закрыть",
        onClick = onClick,
        tint = LocalZifraColors.current.textSecondary,
    )
}
