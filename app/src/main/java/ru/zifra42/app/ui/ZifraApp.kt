package ru.zifra42.app.ui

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.launch
import ru.zifra42.app.AppContainer
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.designsystem.ZifraAdaptiveScaffold
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraNavItem
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.designsystem.rememberZifraHaptics
import ru.zifra42.app.core.model.UserSettings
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

/**
 * Корневая композиция Zifra 42.
 *
 * Связывает настройки DataStore, Keystore-защищённую сессию, 3D-онбординг,
 * экран двойного входа (Telegram-бот / ЭИОС), заметки, ярлыки/виджет и
 * сохранение позиции скролла между вкладками Navigation 3.
 */
@Composable
fun ZifraApp(
    container: AppContainer,
    launchTarget: String? = null,
    onLaunchTargetConsumed: () -> Unit = {},
) {
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(
        initialValue = UserSettings(demoMode = BuildConfig.DEBUG),
    )
    val session by container.authRepository.session.collectAsStateWithLifecycle()
    var showAuth by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(container) {
        container.authRepository.restoreSession()
    }

    ZifraTheme(settings = settings) {
        if (!settings.onboardingCompleted) {
            OnboardingRoute(
                settings = settings,
                settingsStore = container.settingsStore,
                groups = if (BuildConfig.DEBUG && settings.demoMode) DemoData.groups else emptyList(),
            )
            return@ZifraTheme
        }
        if (showAuth) {
            AuthRoute(
                authRepository = container.authRepository,
                onAuthenticated = { showAuth = false },
                onClose = { showAuth = false },
            )
            return@ZifraTheme
        }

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
                    )
                }
            },
        )
        val scheduleState by scheduleViewModel.state.collectAsStateWithLifecycle()

        fun switchTab(target: androidx.navigation3.runtime.NavKey) {
            if (target == backStack.lastOrNull()) return
            haptics.tick()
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

        if (showProfileGroupPicker) {
            GroupPickerSheet(
                groups = scheduleState.groups.ifEmpty {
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
