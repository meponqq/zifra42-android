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
import android.os.SystemClock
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
import kotlinx.coroutines.launch
import ru.zifra42.app.AppContainer
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.data.DemoData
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
import ru.zifra42.app.core.model.NotificationDeliveryMode
import ru.zifra42.app.core.notifications.EiosUpdateScheduler
import ru.zifra42.app.core.notifications.ForegroundPushMonitor
import ru.zifra42.app.core.notifications.InstantPushController
import ru.zifra42.app.core.notifications.PushTransportBridge
import ru.zifra42.app.core.notifications.MorningDigestScheduler
import ru.zifra42.app.core.security.AuthMethod
import ru.zifra42.app.core.security.BiometricGate
import ru.zifra42.app.core.security.SyncWindowSecureFlag
import ru.zifra42.app.feature.auth.AuthRoute
import ru.zifra42.app.feature.eios.EiosScreen
import ru.zifra42.app.feature.gallery.UIGalleryScreen
import ru.zifra42.app.feature.onboarding.OnboardingRoute
import ru.zifra42.app.feature.profile.ProfileRoute as ProfileDestination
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

private fun Any?.tabOrdinal(): Int = when (this) {
    HomeRoute -> 0
    EiosRoute -> 1
    ProfileRoute -> 2
    GalleryRoute -> 3
    else -> 0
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
    val loadedSettings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = null)
    val session by container.authRepository.session.collectAsStateWithLifecycle()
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

    LaunchedEffect(
        session.isAuthenticated,
        session.group,
        session.isAdmin,
        session.groupLocked,
        loadedSettings?.group,
        loadedSettings?.demoMode,
    ) {
        val currentSettings = loadedSettings ?: return@LaunchedEffect
        val syncedGroup = session.group?.takeIf(String::isNotBlank) ?: return@LaunchedEffect
        val lockedNonAdmin = !(currentSettings.demoMode && BuildConfig.DEBUG) &&
            session.isAuthenticated &&
            !session.isAdmin &&
            session.groupLocked
        if (session.isAuthenticated && (currentSettings.group.isBlank() || (lockedNonAdmin && currentSettings.group != syncedGroup))) {
            container.settingsStore.selectGroup(syncedGroup)
        }
    }

    val settings = loadedSettings
    if (settings == null || !sessionRestored) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0D0E11)))
        return
    }

    ZifraTheme(settings = settings) {
        val animationsEnabled = LocalZifraAnimationsEnabled.current
        val perfProfile = LocalZifraPerformanceProfile.current
        val requiresAuthGate = !(BuildConfig.DEBUG && settings.demoMode) && !session.isAuthenticated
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
            settings.notifyDeadlines,
            settings.notifyChat,
            settings.group,
            session.isAuthenticated,
            session.method,
        ) {
            val authed = session.isAuthenticated && session.method != AuthMethod.DEMO
            val appDelivery = settings.deliveryMode != NotificationDeliveryMode.TELEGRAM_ONLY
            val fcmActive = PushTransportBridge.isFcmActive(context)
            EiosUpdateScheduler.sync(
                context = context,
                enabled = authed && appDelivery && (
                    settings.notifyChanges || settings.notifyMarks || settings.notifyDeadlines || settings.notifyChat
                    ),
                intervalMinutes = when {
                    fcmActive -> 180L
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
                    (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.97f)) togetherWith
                        fadeOut(tween(150))
                }
            },
            label = "rootOnboardingTransition",
        ) { gate ->
            when (gate) {
                RootGate.ONBOARDING -> {
                    OnboardingRoute(
                        settings = settings,
                        settingsStore = container.settingsStore,
                        groups = if (BuildConfig.DEBUG && settings.demoMode) DemoData.groups else emptyList(),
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

                fun switchTab(target: NavKey) {
                    if (target == backStack.lastOrNull()) return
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
                    }
                    onLaunchTargetConsumed()
                }

                val currentRoute = backStack.lastOrNull() ?: HomeRoute
                val currentKey = currentRoute.tabKey()
                val items = remember {
                    if (BuildConfig.DEBUG) {
                        navigationItems + ZifraNavItem("gallery", "Галерея", ZifraIcons.Gallery)
                    } else {
                        navigationItems
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    ZifraAdaptiveScaffold(
                        items = items,
                        selectedKey = currentKey,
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
                        val canChangeGroup = (settings.demoMode && BuildConfig.DEBUG) ||
                            !session.isAuthenticated ||
                            session.isAdmin ||
                            !session.groupLocked
                        NavDisplay(
                            backStack = backStack,
                            modifier = Modifier.fillMaxSize().padding(innerPadding),
                            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                            transitionSpec = {
                                if (!animationsEnabled) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    val dir = if (targetState.key.tabOrdinal() >= initialState.key.tabOrdinal()) 1 else -1
                                    (slideInHorizontally(
                                        spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                                    ) { it * dir / 16 } +
                                        scaleIn(tween(180, easing = ZifraMotion.standardEase), initialScale = 0.985f) +
                                        fadeIn(tween(180, easing = ZifraMotion.standardEase))) togetherWith
                                        (slideOutHorizontally(tween(130, easing = ZifraMotion.standardEase)) { -it * dir / 20 } +
                                            fadeOut(tween(110)))
                                }
                            },
                            popTransitionSpec = {
                                if (!animationsEnabled) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    (slideInHorizontally(tween(170, easing = ZifraMotion.standardEase)) { -it / 16 } +
                                        fadeIn(tween(160))) togetherWith
                                        (slideOutHorizontally(tween(130, easing = ZifraMotion.standardEase)) { it / 20 } +
                                            fadeOut(tween(110)))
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
                                        liveLessonNotification = settings.liveLessonNotification,
                                        favoriteGroups = settings.favoriteGroups,
                                        onToggleFavoriteGroup = { group ->
                                            scope.launch { container.settingsStore.toggleFavoriteGroup(group) }
                                        },
                                        allowGroupSelection = canChangeGroup,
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
                                        onOpenAuth = { showAuth = true },
                                    )
                                }
                                entry<ProfileRoute> {
                                    ProfileDestination(
                                        settings = settings,
                                        settingsStore = container.settingsStore,
                                        session = session,
                                        appUpdater = container.appUpdater,
                                        telemetryRepository = container.telemetryRepository,
                                        profileBackendRepository = container.profileBackendRepository,
                                        onOpenAuth = { showAuth = true },
                                        onLogout = {
                                            PushTransportBridge.clearToken(context) { id ->
                                                container.unregisterFcmToken(id)
                                            }
                                            container.authRepository.logout()
                                        },
                                        onClearScheduleCache = { container.scheduleCache.clear() },
                                        onOpenGroupPicker = { showProfileGroupPicker = true },
                                        onStartTour = {
                                            manualTourOpen = true
                                            switchTab(HomeRoute)
                                        },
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
                            fadeIn(tween(200)) + scaleIn(tween(220, easing = ZifraMotion.standardEase), initialScale = 0.97f)
                        } else {
                            EnterTransition.None
                        },
                        exit = if (animationsEnabled) fadeOut(tween(150)) else ExitTransition.None,
                    ) {
                        AuthRoute(
                            authRepository = container.authRepository,
                            onAuthenticated = { showAuth = false },
                            onClose = { showAuth = false },
                        )
                    }
                }

                    if (showProfileGroupPicker) {
                        val pickerState by scheduleViewModel.state.collectAsStateWithLifecycle()
                        val canChangeGroup = (settings.demoMode && BuildConfig.DEBUG) ||
                            !session.isAuthenticated ||
                            session.isAdmin ||
                            !session.groupLocked
                        GroupPickerSheet(
                            groups = pickerState.groups.ifEmpty {
                                if (BuildConfig.DEBUG && settings.demoMode) DemoData.groups else emptyList()
                            },
                            selectedGroup = settings.group,
                            selectedSubgroup = settings.subgroup,
                            favoriteGroups = settings.favoriteGroups,
                            onToggleFavorite = { group ->
                                scope.launch { container.settingsStore.toggleFavoriteGroup(group) }
                            },
                            onGroupSelected = { group ->
                                scope.launch { container.settingsStore.selectGroup(group) }
                                showProfileGroupPicker = false
                            },
                            onSubgroupSelected = { subgroup ->
                                scope.launch { container.settingsStore.setSubgroup(subgroup) }
                                showProfileGroupPicker = false
                            },
                            allowGroupSelection = canChangeGroup,
                            onDismiss = { showProfileGroupPicker = false },
                        )
                    }

                    val autoTourVisible = !settings.tourCompleted &&
                        !(BuildConfig.DEBUG && settings.demoMode) &&
                        session.isAuthenticated &&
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
