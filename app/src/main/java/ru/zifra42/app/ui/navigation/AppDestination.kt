package ru.zifra42.app.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Ключи Navigation 3. Маршруты не содержат пользовательских данных и секретов,
 * поэтому безопасно сохраняются в back stack после пересоздания процесса.
 * Новый экран: отдельный `@Serializable data object/class : NavKey`, затем
 * ветка в `entryProvider` в `ui/ZifraApp.kt`.
 */
@Serializable
data object HomeRoute : NavKey

@Serializable
data object SettingsRoute : NavKey
