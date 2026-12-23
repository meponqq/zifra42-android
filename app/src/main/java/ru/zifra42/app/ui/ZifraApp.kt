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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import ru.zifra42.app.core.designsystem.LocalZifraPerformanceProfile
import ru.zifra42.app.core.designsystem.ZifraAdaptiveScaffold
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraMotion
import ru.zifra42.app.core.designsystem.ZifraNavItem
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.designsystem.rememberZifraHaptics
import ru.zifra42.app.feature.auth.AuthRoute
import ru.zifra42.app.feature.eios.EiosScreen
import ru.zifra42.app.feature.gallery.UIGalleryScreen
import ru.zifra42.app.feature.onboarding.OnboardingRoute
import ru.zifra42.app.feature.profile.ProfileRoute as ProfileDestination
import ru.zifra42.app.feature.schedule.GroupPickerSheet
import ru.zifra42.app.feature.schedule.ScheduleRoute
import ru.zifra42.app.feature.schedule.ScheduleViewModel
import ru.zifra42.app.feature.schedule.ScheduleViewMode
import ru.zifra42.app.ui.navigation.EiosRoute
import ru.zifra42.app.ui.navigation.GalleryRoute
import ru.zifra42.app.ui.navigation.HomeRoute
import ru.zifra42.app.ui.navigation.ProfileRoute
import ru.zifra42.app.ui.navigation.tabKey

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

    LaunchedEffect(container) {
        container.authRepository.restoreSession()
    }

    val settings = loadedSettings
    if (settings == null) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0D0E11)))
        return
    }

    ZifraTheme(settings = settings) {
        val animationsEnabled = LocalZifraAnimationsEnabled.current
        val perfProfile = LocalZifraPerformanceProfile.current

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

        AnimatedContent(
            targetState = settings.onboardingCompleted,
            transitionSpec = {
                if (!animationsEnabled) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.97f)) togetherWith
                        fadeOut(tween(150))
                }
            },
            label = "rootOnboardingTransition",
        ) { completed ->
            if (!completed) {
                OnboardingRoute(
                    settings = settings,
                    settingsStore = container.settingsStore,
                    groups = if (BuildConfig.DEBUG && settings.demoMode) DemoData.groups else emptyList(),
                )
            } else {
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
                                        onOpenAuth = { showAuth = true },
                                        onLogout = { container.authRepository.logout() },
                                        onClearScheduleCache = { container.scheduleCache.clear() },
                                        onOpenGroupPicker = { showProfileGroupPicker = true },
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
                    GroupPickerSheet(
                        groups = pickerState.groups.ifEmpty {
                            if (BuildConfig.DEBUG && settings.demoMode) DemoData.groups else emptyList()
                        },
                        selectedGroup = settings.group,
                        selectedSubgroup = settings.subgroup,
                        onGroupSelected = { group ->
                            scope.launch { container.settingsStore.selectGroup(group) }
                            showProfileGroupPicker = false
                        },
                        onSubgroupSelected = { subgroup ->
                            scope.launch { container.settingsStore.setSubgroup(subgroup) }
                            showProfileGroupPicker = false
                        },
                        onDismiss = { showProfileGroupPicker = false },
                    )
                }
            }
        }
    }
}
