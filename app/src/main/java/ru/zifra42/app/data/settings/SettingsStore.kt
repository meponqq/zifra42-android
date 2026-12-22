package ru.zifra42.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Пользовательский режим темы. `SYSTEM` следует настройке Android, остальные
 * значения выбирают конкретную палитру из `ui/theme/Color.kt`.
 * `AMOLED` всегда темный и использует чистый черный фон.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED,
}

/**
 * Читает значение из DataStore безопасно: неизвестная строка после смены
 * формата не должна ронять экран. Возвращаем системную тему по умолчанию.
 */
internal fun themeModeFromStored(raw: String?): ThemeMode =
    ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zifra_settings",
)

/**
 * Локальные настройки приложения на DataStore Preferences.
 *
 * Хранит только `theme_mode`. Токены сюда не писать: для refresh нужен
 * отдельный слой с Android Keystore. Ошибка чтения диска трактуется как
 * пустые настройки, запись выполняет вызывающий coroutine.
 */
class SettingsStore(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore
    private val themeKey = stringPreferencesKey("theme_mode")

    val themeMode: Flow<ThemeMode> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> themeModeFromStored(preferences[themeKey]) }
        .distinctUntilChanged()

    /** Сохраняет режим темы. Вызывается из корутины экрана. */
    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[themeKey] = mode.name
        }
    }
}
