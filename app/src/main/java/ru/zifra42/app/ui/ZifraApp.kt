package ru.zifra42.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.SystemClock
import android.widget.Toast
import androidx.core.net.toUri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.zifra42.app.AppContainer
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.LocalZifraPerformanceProfile
import ru.zifra42.app.core.designsystem.ZifraAdaptiveScaffold
import ru.zifra42.app.core.designsystem.ZifraBrandLogo
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraMotion
import ru.zifra42.app.core.designsystem.ZifraNavItem
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.designsystem.rememberZifraHaptics
import ru.zifra42.app.core.model.BuildIdentity
import ru.zifra42.app.core.model.NotificationDeliveryMode
import ru.zifra42.app.core.model.UpdateChannel
import ru.zifra42.app.core.update.AppUpdater
import ru.zifra42.app.core.update.ReleaseInfo
import ru.zifra42.app.core.update.UpdateCheckResult
import ru.zifra42.app.core.update.UpdateDownloadState
import ru.zifra42.app.core.notifications.EiosUpdateScheduler
import ru.zifra42.app.core.notifications.DeviceTunnelController
import ru.zifra42.app.core.notifications.ForegroundPushMonitor
import ru.zifra42.app.core.notifications.InstantPushController
import ru.zifra42.app.core.notifications.PushTransportBridge
import ru.zifra42.app.core.notifications.MorningDigestScheduler
import ru.zifra42.app.core.security.AuthMethod
import ru.zifra42.app.core.security.BiometricGate
import ru.zifra42.app.core.security.SyncWindowSecureFlag
import ru.zifra42.app.feature.auth.AuthRoute
import ru.zifra42.app.feature.eios.EiosScreen
import ru.zifra42.app.feature.eios.EiosViewModel
import ru.zifra42.app.feature.gallery.UIGalleryScreen
import ru.zifra42.app.feature.onboarding.OnboardingRoute
import ru.zifra42.app.feature.profile.ProfileRoute as ProfileDestination
import ru.zifra42.app.feature.profile.UpdateBottomSheet
import ru.zifra42.app.feature.schedule.GroupPickerSheet
import ru.zifra42.app.feature.schedule.ScheduleRoute
import ru.zifra42.app.feature.schedule.ScheduleViewModel
import ru.zifra42.app.feature.schedule.ScheduleViewMode
import ru.zifra42.app.feature.tour.LocalTourRegistry
import ru.zifra42.app.feature.tour.TourOverlay
import ru.zifra42.app.ui.navigation.EiosRoute
import ru.zifra42.app.ui.navigation.GalleryRoute
import ru.zifra42.app.ui.navigation.HomeRoute
import ru.zifra42.app.ui.navigation.ProfileRoute
import ru.zifra42.app.ui.navigation.tabKey

private enum class RootGate {
    ONBOARDING,
    AUTH_GATE,
    MAIN,
}

private val navigationItems = listOf(
    ZifraNavItem("home", "Главная", ZifraIcons.Home),
    ZifraNavItem("eios", "ЭИОС", ZifraIcons.Eios),
    ZifraNavItem("profile", "Профиль", ZifraIcons.Profile),
)

internal data class PostAuthSyncAction(
    val disableDemoMode: Boolean = false,
    val selectGroup: String? = null,
)

internal fun resolvePostAuthSync(
    settings: ru.zifra42.app.core.model.UserSettings,
    session: ru.zifra42.app.core.security.AuthSession,
): PostAuthSyncAction {
    if (!session.isAuthenticated || session.method == AuthMethod.DEMO) {
        return PostAuthSyncAction()
    }
    val wasDemo = settings.demoMode
    val syncedGroup = session.group?.takeIf(String::isNotBlank)
    val nextGroup = if (syncedGroup != null && (settings.group != syncedGroup || wasDemo)) {
        syncedGroup
    } else {
        null
    }
    return PostAuthSyncAction(
        disableDemoMode = wasDemo,
        selectGroup = nextGroup,
    )
}

/**
 * Корневая композиция Zifra 42.
 *
 * Связывает настройки DataStore, Keystore-защищённую сессию, 3D-онбординг,
 * экран двойного входа (overlay поверх сохранённого backStack), телеметрию,
 * заметки, ярлыки/виджет и направленные spring-переходы Navigation 3.
 */
@Composable
fun ZifraApp(
    container: AppContainer,
    launchTarget: String? = null,
    onLaunchTargetConsumed: () -> Unit = {},
) {
    // Wait for the first real DataStore emission so returning users never flash the 3D onboarding stage.
    // Keep CREATED active state so a background/BootCompletedReceiver refresh is never missed while Activity
    // sits stopped behind the lockscreen (which otherwise left stale session=false and stopped DeviceTunnelService).
    val loadedSettings by container.settingsStore.settings.collectAsStateWithLifecycle(
        initialValue = null,
        minActiveState = Lifecycle.State.CREATED,
    )
    val session by container.authRepository.session.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.CREATED,
    )
    var showAuth by rememberSaveable { mutableStateOf(false) }
    var sessionRestored by remember { mutableStateOf(false) }
    var manualTourOpen by rememberSaveable { mutableStateOf(false) }
    var unlockedThisSession by rememberSaveable { mutableStateOf(false) }
    var backgroundedAtMs by rememberSaveable { mutableLongStateOf(0L) }
    val tourRegistry = remember { mutableStateMapOf<String, Rect>() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    val context = LocalContext.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    isAppStarted = false
                    backgroundedAtMs = SystemClock.elapsedRealtime()
                }
                Lifecycle.Event.ON_START -> {
                    isAppStarted = true
                    if (backgroundedAtMs > 0L && SystemClock.elapsedRealtime() - backgroundedAtMs >= 30_000L) {
                        unlockedThisSession = false
                    }
                    backgroundedAtMs = 0L
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(container) {
        container.authRepository.restoreSession()
        sessionRestored = true
    }

    LaunchedEffect(isAppStarted, session.isAuthenticated, session.method) {
        if (isAppStarted && session.isAuthenticated && session.method != AuthMethod.DEMO) {
            container.authRepository.ensureFreshSession()
        }
    }

    LaunchedEffect(
        loadedSettings != null,
        session.isAuthenticated,
        session.method,
        session.group,
        session.isAdmin,
        session.groupLocked,
        loadedSettings?.group,
    ) {
        val currentSettings = loadedSettings ?: return@LaunchedEffect
        val action = resolvePostAuthSync(currentSettings, session)
        if (action.disableDemoMode) {
            container.settingsStore.setDemoMode(false)
        }
        action.selectGroup?.let { targetGroup ->
            container.settingsStore.selectGroup(targetGroup)
        }
    }

    val settings = loadedSettings
    if (settings == null || !sessionRestored) {
        val bg = if (isSystemInDarkTheme()) {
            ru.zifra42.app.core.designsystem.GraphiteDark.background
        } else {
            ru.zifra42.app.core.designsystem.GraphiteLight.background
        }
        Box(modifier = Modifier.fillMaxSize().background(bg))
        return
    }

    ZifraTheme(settings = settings) {
        val animationsEnabled = LocalZifraAnimationsEnabled.current
        val perfProfile = LocalZifraPerformanceProfile.current
        val requiresAuthGate = !session.isAuthenticated
        val rootGate = when {
            !settings.onboardingCompleted -> RootGate.ONBOARDING
            requiresAuthGate -> RootGate.AUTH_GATE
            else -> RootGate.MAIN
        }
        val locked = settings.biometricLockEnabled && !unlockedThisSession && BiometricGate.isDeviceAuthAvailable(context)
        SyncWindowSecureFlag(
            secure = settings.privacyScreenEnabled || (!BuildConfig.DEBUG && (showAuth || requiresAuthGate || locked)),
        )

        LaunchedEffect(
            isAppStarted,
            settings.deliveryMode,
            settings.instantPushEnabled,
            settings.notifyMorningDigest,
            settings.notifyWeeklyDigest,
            settings.morningDigestDays,
            settings.notifyChanges,
            settings.notifyMarks,
            settings.notifyAbsences,
            settings.notifyDeadlines,
            settings.notifyChat,
            settings.autoUpdateEnabled,
            settings.group,
            session.isAuthenticated,
            session.method,
        ) {
            val authed = session.isAuthenticated && session.method != AuthMethod.DEMO
            // Phone-as-egress: the foreground service must stay alive in the
            // background too, so its lifetime follows auth + explicit setting,
            // not Activity STARTED state.
            DeviceTunnelController.sync(
                context = context,
                enabled = authed,
            )
            val appDelivery = settings.deliveryMode != NotificationDeliveryMode.TELEGRAM_ONLY
            val fcmActive = withContext(Dispatchers.IO) {
                val active = PushTransportBridge.isFcmActive(context)
                EiosUpdateScheduler.sync(
                    context = context,
                    enabled = authed && (
                        (appDelivery && (
                            settings.notifyChanges ||
                                settings.notifyMarks ||
                                settings.notifyAbsences ||
                                settings.notifyDeadlines ||
                                settings.notifyChat
                            )) || settings.autoUpdateEnabled
                        ),
                    intervalMinutes = when {
                        active -> 180L
                        settings.instantPushEnabled -> 30L
                        else -> 15L
                    },
                )
                MorningDigestScheduler.syncMorning(
                    context = context,
                    enabled = settings.notifyMorningDigest && appDelivery && settings.group.isNotBlank(),
                    digestDays = settings.morningDigestDays,
                )
                MorningDigestScheduler.syncWeekly(
                    context = context,
                    enabled = settings.notifyWeeklyDigest && appDelivery && settings.group.isNotBlank(),
                )
                active
            }
            if (authed && appDelivery && fcmActive) {
                // Zero-notification FCM mode: disable persistent foreground service shade card.
                InstantPushController.sync(context = context, enabled = false)
                ForegroundPushMonitor.sync(context = context, enabled = false)
                PushTransportBridge.syncToken(context) { id, tok ->
                    container.registerFcmToken(id, tok)
                }
            } else {
                InstantPushController.sync(
                    context = context,
                    enabled = authed && appDelivery && settings.instantPushEnabled,
                )
                ForegroundPushMonitor.sync(
                    context = context,
                    enabled = isAppStarted && authed && appDelivery && !settings.instantPushEnabled,
                )
            }
        }

        LaunchedEffect(settings.telemetryEnabled, perfProfile.tier) {
            if (settings.telemetryEnabled) {
                container.telemetryRepository.recordEvent(
                    name = "app_open",
                    enabled = true,
                    attributes = mapOf(
                        "theme" to settings.themeMode.name,
                        "palette" to settings.palette.name,
                        "tier" to perfProfile.tier.name,
                    ),
                )
                container.telemetryRepository.flushIfEnabled(settings, perfProfile.tier)
            }
        }

        CompositionLocalProvider(LocalTourRegistry provides tourRegistry) {
        Box(modifier = Modifier.fillMaxSize()) {
        val rootScope = rememberCoroutineScope()
        AnimatedContent(
            targetState = rootGate,
            transitionSpec = {
                if (!animationsEnabled) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    fadeIn(tween(170, easing = ZifraMotion.standardEase)) togetherWith
                        fadeOut(tween(110, easing = ZifraMotion.standardEase))
                }
            },
            label = "rootOnboardingTransition",
        ) { gate ->
            when (gate) {
                RootGate.ONBOARDING -> {
                    OnboardingRoute(
                        settings = settings,
                        settingsStore = container.settingsStore,
                    )
                }
                RootGate.AUTH_GATE -> {
                    AuthRoute(
                        authRepository = container.authRepository,
                        mandatory = true,
                        onAuthenticated = { showAuth = false },
                        onClose = {},
                        onReplayOnboarding = {
                            rootScope.launch { container.settingsStore.restartOnboarding() }
                        },
                    )
                }
                RootGate.MAIN -> {
                val backStack = rememberNavBackStack(HomeRoute)
                val snackbarHostState = remember { SnackbarHostState() }
                val haptics = rememberZifraHaptics()
                val scope = rememberCoroutineScope()
                var openBellsFromShortcut by remember { mutableStateOf(false) }
                var showProfileGroupPicker by rememberSaveable { mutableStateOf(false) }
                var profileInSubScreen by rememberSaveable { mutableStateOf(false) }
                var forceUpdateCheckCounter by rememberSaveable { mutableIntStateOf(0) }
                var startupUpdateRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
                var startupUpdateDownloadState by remember { mutableStateOf<UpdateDownloadState>(UpdateDownloadState.Idle) }
                var canInstallStartupApps by remember {
                    mutableStateOf(container.appUpdater.canRequestPackageInstalls())
                }
                LaunchedEffect(isAppStarted) {
                    if (isAppStarted) {
                        canInstallStartupApps = container.appUpdater.canRequestPackageInstalls()
                    }
                }

                val scheduleViewModel: ScheduleViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            ScheduleViewModel(
                                settingsStore = container.settingsStore,
                                demoRepository = container.demoScheduleRepository,
                                remoteRepository = container.remoteScheduleRepository,
                                authRepository = container.authRepository,
                            )
                        }
                    },
                )
                val eiosViewModel: EiosViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            EiosViewModel(
                                settingsStore = container.settingsStore,
                                authRepository = container.authRepository,
                                eiosRepository = container.eiosRepository,
                            )
                        }
                    },
                )

                val scheduleState by scheduleViewModel.state.collectAsStateWithLifecycle()
                val effectiveGroup = scheduleState.group.ifBlank { settings.group }
                val subgroupCheckPending = session.isAuthenticated &&
                    effectiveGroup.isNotBlank() &&
                    !settings.subgroupConfiguredGroup.equals(effectiveGroup, ignoreCase = true)

                LaunchedEffect(
                    subgroupCheckPending,
                    effectiveGroup,
                    scheduleState.hasSubgroups,
                    scheduleState.dayLoading,
                    scheduleState.weekLoading,
                    scheduleState.week != null,
                    scheduleState.weekError,
                ) {
                    if (!subgroupCheckPending) return@LaunchedEffect
                    if (!scheduleState.hasSubgroups && scheduleState.week == null && !scheduleState.weekLoading) {
                        scheduleViewModel.ensureWeekLoaded()
                        return@LaunchedEffect
                    }
                    // No subgroups observed across both today and full week: skip prompt silently.
                    if (!scheduleState.hasSubgroups &&
                        !scheduleState.dayLoading &&
                        !scheduleState.weekLoading &&
                        (scheduleState.week != null || scheduleState.weekError != null)
                    ) {
                        container.settingsStore.markSubgroupConfigured(effectiveGroup)
                    }
                }

                val showInitialSubgroupPrompt = subgroupCheckPending &&
                    scheduleState.hasSubgroups &&
                    !showAuth &&
                    !locked

                fun switchTab(target: NavKey) {
                    if (target == backStack.lastOrNull()) return
                    if (target != ProfileRoute) profileInSubScreen = false
                    haptics.tick()
                    scope.launch {
                        container.telemetryRepository.recordEvent(
                            name = "screen_view",
                            enabled = settings.telemetryEnabled,
                            attributes = mapOf("screen" to target.tabKey()),
                        )
                    }
                    // Move-to-top keeps visited root tabs inside SaveableStateHolder so scroll position stays intact.
                    backStack.remove(target)
                    backStack.add(target)
                }

                LaunchedEffect(launchTarget) {
                    val target = launchTarget ?: return@LaunchedEffect
                    when (target) {
                        "today" -> {
                            scheduleViewModel.today()
                            scheduleViewModel.setViewMode(ScheduleViewMode.DAY)
                            switchTab(HomeRoute)
                        }
                        "week" -> {
                            scheduleViewModel.setViewMode(ScheduleViewMode.WEEK)
                            switchTab(HomeRoute)
                        }
                        "bells" -> {
                            switchTab(HomeRoute)
                            openBellsFromShortcut = true
                        }
                        "eios" -> switchTab(EiosRoute)
                        "profile" -> switchTab(ProfileRoute)
                        "update" -> forceUpdateCheckCounter += 1
                    }
                    onLaunchTargetConsumed()
                }

                LaunchedEffect(
                    settings.autoUpdateEnabled,
                    settings.updateChannel,
                    forceUpdateCheckCounter,
                    settings.demoMode,
                ) {
                    if (BuildConfig.DEBUG && settings.demoMode) return@LaunchedEffect
                    val explicitLaunch = forceUpdateCheckCounter > 0
                    val nowMs = System.currentTimeMillis()
                    if (!explicitLaunch) {
                        if (!settings.autoUpdateEnabled) return@LaunchedEffect
                        if (nowMs - settings.lastAutoUpdateCheckAtMs < 6L * 3600L * 1000L) return@LaunchedEffect
                    }
                    container.settingsStore.setLastAutoUpdateCheckAtMs(nowMs)
                    val res = container.appUpdater.checkLatestRelease(settings.updateChannel)
                    if (res is UpdateCheckResult.UpdateAvailable) {
                        val release = res.release
                        if (release.isImportant) {
                            startupUpdateRelease = release
                            startupUpdateDownloadState = UpdateDownloadState.Idle
                            if (settings.lastNotifiedUpdateTag != release.tagName) {
                                container.settingsStore.setLastNotifiedUpdateTag(release.tagName)
                                AppUpdater.postImportantUpdateNotification(context, release)
                            }
                        } else if (explicitLaunch || release.tagName != settings.dismissedUpdateTag) {
                            startupUpdateRelease = release
                            startupUpdateDownloadState = UpdateDownloadState.Idle
                        }
                    } else if (explicitLaunch && res is UpdateCheckResult.UpToDate) {
                        Toast.makeText(context, "У вас установлена актуальная версия (${res.currentVersion})", Toast.LENGTH_SHORT).show()
                    }
                }

                val currentRoute = backStack.lastOrNull() ?: HomeRoute
                val currentKey = currentRoute.tabKey()
                val items = remember { navigationItems }

                Box(modifier = Modifier.fillMaxSize()) {
                    ZifraAdaptiveScaffold(
                        items = items,
                        selectedKey = currentKey,
                        showBottomNavigation = currentKey != "profile" || !profileInSubScreen,
                        onSelect = { key ->
                            val target = when (key) {
                                "eios" -> EiosRoute
                                "profile" -> ProfileRoute
                                "gallery" -> GalleryRoute
                                else -> HomeRoute
                            }
                            switchTab(target)
                        },
                        snackbarHostState = snackbarHostState,
                    ) { innerPadding ->
                        NavDisplay(
                            backStack = backStack,
                            modifier = Modifier.fillMaxSize().padding(innerPadding),
                            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                            transitionSpec = {
                                if (!animationsEnabled) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    fadeIn(tween(140, easing = ZifraMotion.standardEase)) togetherWith
                                        fadeOut(tween(90, easing = ZifraMotion.standardEase))
                                }
                            },
                            popTransitionSpec = {
                                if (!animationsEnabled) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    fadeIn(tween(140, easing = ZifraMotion.standardEase)) togetherWith
                                        fadeOut(tween(90, easing = ZifraMotion.standardEase))
                                }
                            },
                            entryDecorators = listOf(
                                rememberSaveableStateHolderNavEntryDecorator(),
                                rememberViewModelStoreNavEntryDecorator(),
                            ),
                            entryProvider = entryProvider {
                                entry<HomeRoute> {
                                    ScheduleRoute(
                                        viewModel = scheduleViewModel,
                                        snackbarHostState = snackbarHostState,
                                        notificationsEnabled = settings.notifyClasses,
                                        reminderLeadMinutes = settings.reminderLeadMinutes,
                                        autoDayReminders = settings.autoDayReminders,
                                        favoriteGroups = settings.favoriteGroups,
                                        onToggleFavoriteGroup = { group ->
                                            scope.launch { container.settingsStore.toggleFavoriteGroup(group) }
                                        },
                                        allowGroupSelection = false,
                                        lessonNotesStore = container.lessonNotesStore,
                                        initialOpenBells = openBellsFromShortcut,
                                        onOpenBellsConsumed = { openBellsFromShortcut = false },
                                        onOpenAuth = { showAuth = true },
                                    )
                                }
                                entry<EiosRoute> {
                                    EiosScreen(
                                        isDemo = settings.demoMode && BuildConfig.DEBUG,
                                        isAuthenticated = session.isAuthenticated,
                                        hasAccessToken = !session.accessToken.isNullOrBlank(),
                                        eiosRepository = container.eiosRepository,
                                        viewModel = eiosViewModel,
                                        onOpenAuth = { showAuth = true },
                                    )
                                }
                                entry<ProfileRoute> {
                                    val cachedEiosSnapshot by container.eiosRepository.snapshotFlow.collectAsStateWithLifecycle()
                                    ProfileDestination(
                                        settings = settings,
                                        settingsStore = container.settingsStore,
                                        session = session,
                                        eiosSnapshot = cachedEiosSnapshot,
                                        appUpdater = container.appUpdater,
                                        telemetryRepository = container.telemetryRepository,
                                        profileBackendRepository = container.profileBackendRepository,
                                        deviceTunnelRepository = container.deviceTunnelRepository,
                                        onOpenAuth = { showAuth = true },
                                        onLogout = {
                                            PushTransportBridge.clearToken(context) { id ->
                                                container.unregisterFcmToken(id)
                                            }
                                            container.settingsStore.clearSubgroupConfiguration()
                                            container.authRepository.logout()
                                        },
                                        onClearScheduleCache = { container.remoteScheduleRepository.clearSessionCache() },
                                        onOpenGroupPicker = if (scheduleState.hasSubgroups) {
                                            { showProfileGroupPicker = true }
                                        } else {
                                            null
                                        },
                                        hasSubgroups = scheduleState.hasSubgroups,
                                        onStartTour = {
                                            manualTourOpen = true
                                            switchTab(HomeRoute)
                                        },
                                        onSubScreenChange = { profileInSubScreen = it },
                                    )
                                }
                                if (BuildConfig.DEBUG) {
                                    entry<GalleryRoute> { UIGalleryScreen() }
                                }
                            },
                        )
                    }

                    // Overlay keeps the Nav3 backStack & SaveableStateHolder scroll states alive while signing in.
                    AnimatedVisibility(
                        visible = showAuth,
                        enter = if (animationsEnabled) {
                            fadeIn(tween(170, easing = ZifraMotion.standardEase))
                        } else {
                            EnterTransition.None
                        },
                        exit = if (animationsEnabled) fadeOut(tween(110, easing = ZifraMotion.standardEase)) else ExitTransition.None,
                    ) {
                        AuthRoute(
                            authRepository = container.authRepository,
                            onAuthenticated = { showAuth = false },
                            onClose = { showAuth = false },
                        )
                    }
                }

                    if (showInitialSubgroupPrompt || (showProfileGroupPicker && scheduleState.hasSubgroups)) {
                        GroupPickerSheet(
                            groups = emptyList(),
                            selectedGroup = effectiveGroup,
                            selectedSubgroup = settings.subgroup,
                            favoriteGroups = emptyList(),
                            onToggleFavorite = null,
                            onGroupSelected = {},
                            onSubgroupSelected = { subgroup ->
                                scope.launch {
                                    container.settingsStore.setSubgroup(subgroup)
                                    if (effectiveGroup.isNotBlank()) {
                                        container.settingsStore.markSubgroupConfigured(effectiveGroup)
                                    }
                                }
                                showProfileGroupPicker = false
                            },
                            allowGroupSelection = false,
                            isInitialSubgroupPrompt = showInitialSubgroupPrompt,
                            onDismiss = {
                                if (showInitialSubgroupPrompt && effectiveGroup.isNotBlank()) {
                                    scope.launch {
                                        container.settingsStore.markSubgroupConfigured(effectiveGroup)
                                    }
                                }
                                showProfileGroupPicker = false
                            },
                        )
                    }

                    val autoTourVisible = !settings.tourCompleted &&
                        !(BuildConfig.DEBUG && settings.demoMode) &&
                        session.isAuthenticated &&
                        !subgroupCheckPending &&
                        !showInitialSubgroupPrompt &&
                        !showAuth &&
                        !locked
                    TourOverlay(
                        visible = manualTourOpen || autoTourVisible,
                        animationsEnabled = animationsEnabled,
                        onToggleAnimations = { enabled ->
                            scope.launch { container.settingsStore.setAnimations(enabled) }
                        },
                        onSelectTab = { tab ->
                            val target = when (tab) {
                                "eios" -> EiosRoute
                                "profile" -> ProfileRoute
                                else -> HomeRoute
                            }
                            switchTab(target)
                        },
                        onFinish = {
                            manualTourOpen = false
                            scope.launch { container.settingsStore.completeTour() }
                            switchTab(HomeRoute)
                        },
                    )

                    val activeStartupRelease = startupUpdateRelease
                    if (activeStartupRelease != null && !manualTourOpen && !autoTourVisible && !showAuth && !locked) {
                        UpdateBottomSheet(
                            channel = settings.updateChannel,
                            checking = false,
                            result = UpdateCheckResult.UpdateAvailable(activeStartupRelease),
                            downloadState = startupUpdateDownloadState,
                            canInstallPackages = canInstallStartupApps,
                            onRequestInstallPermission = {
                                runCatching { context.startActivity(container.appUpdater.buildInstallPermissionIntent()) }
                                    .onFailure {
                                        Toast.makeText(context, "Откройте настройки установки приложений вручную", Toast.LENGTH_SHORT).show()
                                    }
                            },
                            onRetryCheck = { forceUpdateCheckCounter += 1 },
                            onSwitchToBeta = {
                                scope.launch { container.settingsStore.setUpdateChannel(UpdateChannel.BETA) }
                            },
                            onDownload = { release ->
                                scope.launch {
                                    container.appUpdater.downloadAndVerify(release) { st ->
                                        startupUpdateDownloadState = st
                                    }
                                }
                            },
                            onInstall = { file ->
                                try {
                                    if (!container.appUpdater.canRequestPackageInstalls()) {
                                        context.startActivity(container.appUpdater.buildInstallPermissionIntent())
                                        Toast.makeText(context, "Разрешите установку обновлений для Zifra 42", Toast.LENGTH_SHORT).show()
                                    } else {
                                        context.startActivity(container.appUpdater.buildInstallIntent(file))
                                    }
                                } catch (_: ActivityNotFoundException) {
                                    Toast.makeText(context, "Не удалось открыть установщик пакетов", Toast.LENGTH_SHORT).show()
                                } catch (_: Throwable) {
                                    Toast.makeText(context, "Разрешите установку из неизвестных источников", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onOpenReleasesPage = { url ->
                                val raw = url ?: BuildIdentity.current().releasesUrl
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, raw.toUri()).addCategory(Intent.CATEGORY_BROWSABLE),
                                    )
                                }
                            },
                            onDismiss = {
                                val closing = startupUpdateRelease
                                startupUpdateRelease = null
                                if (closing != null && !closing.isImportant) {
                                    scope.launch { container.settingsStore.setDismissedUpdateTag(closing.tagName) }
                                }
                            },
                            onLater = { release ->
                                startupUpdateRelease = null
                                if (!release.isImportant) {
                                    scope.launch { container.settingsStore.setDismissedUpdateTag(release.tagName) }
                                }
                            },
                        )
                    }
                }
            }
        }

        if (locked) {
            BiometricLockOverlay(
                onUnlocked = { unlockedThisSession = true },
            )
        }
        }
        }
    }
}

@Composable
private fun BiometricLockOverlay(
    onUnlocked: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalZifraColors.current
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun prompt() {
        errorMessage = null
        BiometricGate.requestDeviceAuth(
            context = context,
            title = "Вход в Zifra 42",
            subtitle = "Подтвердите личность для доступа к расписанию",
            onSuccess = onUnlocked,
            onError = { msg -> errorMessage = msg },
        )
    }

    LaunchedEffect(Unit) { prompt() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            }
            .padding(ZifraSpacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
        ) {
            ZifraBrandLogo(size = 56.dp, cornerRadius = 16.dp)
            Text(
                text = "Zifra 42 защищён",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Подтвердите личность по отпечатку или лицу (Android Keystore).",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(ZifraSpacing.xs))
            ZifraButton(
                text = "Разблокировать",
                onClick = ::prompt,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = ZifraIcons.Fingerprint,
            )
        }
    }
}
