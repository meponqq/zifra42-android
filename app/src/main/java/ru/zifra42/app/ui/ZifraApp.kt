package ru.zifra42.app.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
import ru.zifra42.app.AppContainer
import ru.zifra42.app.data.settings.ThemeMode
import ru.zifra42.app.ui.home.HomeScreen
import ru.zifra42.app.ui.home.HomeViewModel
import ru.zifra42.app.ui.navigation.HomeRoute
import ru.zifra42.app.ui.navigation.SettingsRoute
import ru.zifra42.app.ui.settings.SettingsScreen
import ru.zifra42.app.ui.theme.ZifraTheme
import kotlinx.coroutines.launch

private data class NavItem(
    val route: NavKey,
    val label: String,
    val icon: ImageVector,
)

@Composable
fun ZifraApp(container: AppContainer) {
    val themeMode by container.settingsStore.themeMode.collectAsStateWithLifecycle(
        initialValue = ThemeMode.SYSTEM,
    )
    ZifraTheme(themeMode = themeMode) {
        val backStack = rememberNavBackStack(HomeRoute)
        val coroutineScope = rememberCoroutineScope()
        val items = remember {
            listOf(
                NavItem(HomeRoute, "Сегодня", Icons.Filled.Home),
                NavItem(SettingsRoute, "Настройки", Icons.Filled.Settings),
            )
        }
        val current = backStack.lastOrNull()

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar {
                    items.forEach { item ->
                        NavigationBarItem(
                            selected = current == item.route,
                            onClick = {
                                if (current != item.route) {
                                    backStack.clear()
                                    backStack.add(item.route)
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.label) },
                        )
                    }
                }
            },
        ) { innerPadding ->
            NavDisplay(
                backStack = backStack,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider {
                    entry<HomeRoute> {
                        val vm: HomeViewModel = viewModel(
                            factory = viewModelFactory {
                                initializer { HomeViewModel(container.homeRepository) }
                            },
                        )
                        HomeScreen(
                            viewModel = vm,
                            onOpenSettings = {
                                if (backStack.lastOrNull() != SettingsRoute) {
                                    backStack.add(SettingsRoute)
                                }
                            },
                        )
                    }
                    entry<SettingsRoute> {
                        SettingsScreen(
                            themeMode = themeMode,
                            onThemeChange = { mode ->
                                // Persisted by the store; the UI follows its Flow.
                                coroutineScope.launch {
                                    container.settingsStore.setThemeMode(mode)
                                }
                            },
                        )
                    }
                },
            )
        }
    }
}
