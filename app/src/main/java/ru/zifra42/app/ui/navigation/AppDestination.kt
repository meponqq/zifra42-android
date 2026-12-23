package ru.zifra42.app.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Ключи Navigation 3. Маршруты не содержат пользовательских данных и секретов,
 * поэтому безопасно сохраняются в back stack после пересоздания процесса.
 * Новый экран: отдельный `@Serializable data object/class : NavKey`, затем
 * ветка в `entryProvider` в `ui/ZifraApp.kt`.
 */
/** Главная: расписание. Корневая вкладка нижней навигации. */
@Serializable
data object HomeRoute : NavKey

/** ЭИОС: оценки, задания, курсы и чат. */
@Serializable
data object EiosRoute : NavKey

/** Профиль: персонализация, поведение и сведения о приложении. */
@Serializable
data object ProfileRoute : NavKey

/** Debug-only витрина дизайн-системы. В release-навигацию не добавляется. */
@Serializable
data object GalleryRoute : NavKey

val RootTabs = listOf<NavKey>(HomeRoute, EiosRoute, ProfileRoute)

fun NavKey.tabKey(): String = when (this) {
    HomeRoute -> "home"
    EiosRoute -> "eios"
    ProfileRoute -> "profile"
    GalleryRoute -> "gallery"
    else -> "home"
}
