package ru.zifra42.app.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.model.CardDensity
import ru.zifra42.app.core.model.NotificationDeliveryMode
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.UpdateChannel
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.model.ZifraFont
import ru.zifra42.app.core.model.ZifraPalette
import ru.zifra42.app.core.model.reminderLeadOptions
import java.io.IOException

private val Context.zifraSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zifra_settings_v2",
)

internal fun themeModeFromStored(raw: String?): ThemeMode =
    ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK

internal fun paletteFromStored(raw: String?): ZifraPalette =
    ZifraPalette.entries.firstOrNull { it.name == raw } ?: ZifraPalette.GRAPHITE

internal fun fontFromStored(raw: String?): ZifraFont =
    ZifraFont.entries.firstOrNull { it.name == raw } ?: ZifraFont.ONEST

internal fun densityFromStored(raw: String?): CardDensity =
    CardDensity.entries.firstOrNull { it.name == raw } ?: CardDensity.COMFORTABLE

internal fun reminderLeadFromStored(raw: Int?): Int =
    raw?.takeIf { it in reminderLeadOptions } ?: 10

internal fun deliveryModeFromStored(raw: String?): NotificationDeliveryMode =
    NotificationDeliveryMode.entries.firstOrNull { it.name == raw || it.wire == raw }
        ?: NotificationDeliveryMode.APP_ONLY

internal fun digestDaysFromStored(raw: String?): Set<Int> {
    if (raw.isNullOrBlank()) return setOf(1, 2, 3, 4, 5)
    val parsed = raw.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..6 }.toSet()
    return parsed.ifEmpty { setOf(1, 2, 3, 4, 5) }
}

internal fun updateChannelFromStored(raw: String?, versionName: String = BuildConfig.VERSION_NAME): UpdateChannel =
    UpdateChannel.entries.firstOrNull { it.name == raw }
        ?: if (versionName.contains('-')) UpdateChannel.BETA else UpdateChannel.STABLE

internal fun favoriteGroupsFromStored(raw: String?): List<String> =
    raw.orEmpty()
        .split('|')
        .map(String::trim)
        .filter(String::isNotBlank)
        .distinct()
        .take(12)

/**
 * Локальные настройки на DataStore Preferences.
 *
 * Хранит только пользовательские предпочтения. Refresh-токены и пароли сюда
 * не записываются. Значения неизвестных enum безопасно откатываются к
 * значениям по умолчанию, чтобы обновление приложения не ломало запуск.
 */
class SettingsStore(
    context: Context,
    defaultDemoMode: Boolean = false,
) {
    private val dataStore = context.applicationContext.zifraSettingsDataStore

    private val themeKey = stringPreferencesKey("theme_mode")
    private val paletteKey = stringPreferencesKey("palette")
    private val fontKey = stringPreferencesKey("font")
    private val densityKey = stringPreferencesKey("density")
    private val animationsKey = booleanPreferencesKey("animations_enabled")
    private val hapticsKey = booleanPreferencesKey("haptics_enabled")
    private val textScaleKey = floatPreferencesKey("text_scale")
    private val deliveryModeKey = stringPreferencesKey("delivery_mode")
    private val instantPushEnabledKey = booleanPreferencesKey("instant_push_enabled")
    private val notifyMorningDigestKey = booleanPreferencesKey("notify_morning_digest")
    private val notifyWeeklyDigestKey = booleanPreferencesKey("notify_weekly_digest")
    private val morningDigestDaysKey = stringPreferencesKey("morning_digest_days")
    private val notifyClassesKey = booleanPreferencesKey("notify_classes")
    private val notifyChangesKey = booleanPreferencesKey("notify_changes")
    private val notifyMarksKey = booleanPreferencesKey("notify_marks")
    private val notifyDeadlinesKey = booleanPreferencesKey("notify_deadlines")
    private val notifyChatKey = booleanPreferencesKey("notify_chat")
    private val autoDayRemindersKey = booleanPreferencesKey("auto_day_reminders")
    private val liveLessonNotificationKey = booleanPreferencesKey("live_lesson_notification")
    private val reminderLeadMinutesKey = intPreferencesKey("reminder_lead_minutes")
    private val lastPushEventIdKey = longPreferencesKey("last_push_event_id")
    private val updateChannelKey = stringPreferencesKey("update_channel")
    private val telemetryEnabledKey = booleanPreferencesKey("telemetry_enabled")
    private val privacyScreenEnabledKey = booleanPreferencesKey("privacy_screen_enabled")
    private val biometricLockEnabledKey = booleanPreferencesKey("biometric_lock_enabled")
    private val favoriteGroupsKey = stringPreferencesKey("favorite_groups")
    private val groupKey = stringPreferencesKey("group")
    private val subgroupKey = intPreferencesKey("subgroup")
    private val demoModeKey = booleanPreferencesKey("demo_mode")
    private val onboardingCompletedKey = booleanPreferencesKey("onboarding_completed")
    private val tourCompletedKey = booleanPreferencesKey("tour_completed")

    val settings: Flow<UserSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            UserSettings(
                themeMode = themeModeFromStored(preferences[themeKey]),
                palette = paletteFromStored(preferences[paletteKey]),
                font = fontFromStored(preferences[fontKey]),
                density = densityFromStored(preferences[densityKey]),
                animationsEnabled = preferences[animationsKey] ?: true,
                hapticsEnabled = preferences[hapticsKey] ?: true,
                textScale = (preferences[textScaleKey] ?: 1f).coerceIn(0.8f, 1.4f),
                deliveryMode = deliveryModeFromStored(preferences[deliveryModeKey]),
                instantPushEnabled = preferences[instantPushEnabledKey] ?: true,
                notifyMorningDigest = preferences[notifyMorningDigestKey] ?: true,
                notifyWeeklyDigest = preferences[notifyWeeklyDigestKey] ?: true,
                morningDigestDays = digestDaysFromStored(preferences[morningDigestDaysKey]),
                notifyClasses = preferences[notifyClassesKey] ?: true,
                notifyChanges = preferences[notifyChangesKey] ?: true,
                notifyMarks = preferences[notifyMarksKey] ?: true,
                notifyDeadlines = preferences[notifyDeadlinesKey] ?: true,
                notifyChat = preferences[notifyChatKey] ?: true,
                autoDayReminders = preferences[autoDayRemindersKey] ?: false,
                liveLessonNotification = preferences[liveLessonNotificationKey] ?: false,
                reminderLeadMinutes = reminderLeadFromStored(preferences[reminderLeadMinutesKey]),
                lastPushEventId = (preferences[lastPushEventIdKey] ?: 0L).coerceAtLeast(0L),
                updateChannel = updateChannelFromStored(preferences[updateChannelKey]),
                telemetryEnabled = preferences[telemetryEnabledKey] ?: true,
                privacyScreenEnabled = preferences[privacyScreenEnabledKey] ?: false,
                biometricLockEnabled = preferences[biometricLockEnabledKey] ?: false,
                favoriteGroups = favoriteGroupsFromStored(preferences[favoriteGroupsKey]),
                group = preferences[groupKey].orEmpty(),
                subgroup = (preferences[subgroupKey] ?: 0).coerceIn(0, 2),
                demoMode = preferences[demoModeKey] ?: defaultDemoMode,
                // Alpha-установки без нового ключа один раз увидят знакомство.
                onboardingCompleted = preferences[onboardingCompletedKey] ?: false,
                tourCompleted = preferences[tourCompletedKey] ?: false,
            )
        }
        .distinctUntilChanged()

    suspend fun setThemeMode(value: ThemeMode) = dataStore.edit { it[themeKey] = value.name }

    suspend fun setPalette(value: ZifraPalette) = dataStore.edit { it[paletteKey] = value.name }

    suspend fun setFont(value: ZifraFont) = dataStore.edit { it[fontKey] = value.name }

    suspend fun setDensity(value: CardDensity) = dataStore.edit { it[densityKey] = value.name }

    suspend fun setAnimations(value: Boolean) = dataStore.edit { it[animationsKey] = value }

    suspend fun setHaptics(value: Boolean) = dataStore.edit { it[hapticsKey] = value }

    suspend fun setTextScale(value: Float) =
        dataStore.edit { it[textScaleKey] = value.coerceIn(0.8f, 1.4f) }

    suspend fun setDeliveryMode(value: NotificationDeliveryMode) =
        dataStore.edit { it[deliveryModeKey] = value.wire }

    suspend fun setInstantPushEnabled(value: Boolean) =
        dataStore.edit { it[instantPushEnabledKey] = value }

    suspend fun setNotifyMorningDigest(value: Boolean) =
        dataStore.edit { it[notifyMorningDigestKey] = value }

    suspend fun setNotifyWeeklyDigest(value: Boolean) =
        dataStore.edit { it[notifyWeeklyDigestKey] = value }

    suspend fun setMorningDigestDays(days: Set<Int>) {
        val clean = days.filter { it in 1..6 }.sorted()
        if (clean.isEmpty()) return
        dataStore.edit { it[morningDigestDaysKey] = clean.joinToString(",") }
    }

    suspend fun setNotifyClasses(value: Boolean) = dataStore.edit { it[notifyClassesKey] = value }

    suspend fun setNotifyChanges(value: Boolean) = dataStore.edit { it[notifyChangesKey] = value }

    suspend fun setNotifyMarks(value: Boolean) = dataStore.edit { it[notifyMarksKey] = value }

    suspend fun setNotifyDeadlines(value: Boolean) = dataStore.edit { it[notifyDeadlinesKey] = value }

    suspend fun setNotifyChat(value: Boolean) = dataStore.edit { it[notifyChatKey] = value }

    suspend fun setLastPushEventId(value: Long) {
        if (value <= 0L) return
        dataStore.edit { prefs ->
            val current = prefs[lastPushEventIdKey] ?: 0L
            if (value > current) prefs[lastPushEventIdKey] = value
        }
    }

    suspend fun setAutoDayReminders(value: Boolean) = dataStore.edit { it[autoDayRemindersKey] = value }

    suspend fun setLiveLessonNotification(value: Boolean) =
        dataStore.edit { it[liveLessonNotificationKey] = value }

    suspend fun setReminderLeadMinutes(value: Int) =
        dataStore.edit { it[reminderLeadMinutesKey] = reminderLeadFromStored(value) }

    suspend fun setUpdateChannel(value: UpdateChannel) =
        dataStore.edit { it[updateChannelKey] = value.name }

    suspend fun setTelemetryEnabled(value: Boolean) =
        dataStore.edit { it[telemetryEnabledKey] = value }

    suspend fun setPrivacyScreenEnabled(value: Boolean) =
        dataStore.edit { it[privacyScreenEnabledKey] = value }

    suspend fun setBiometricLockEnabled(value: Boolean) =
        dataStore.edit { it[biometricLockEnabledKey] = value }

    suspend fun toggleFavoriteGroup(group: String) {
        val clean = group.trim()
        if (clean.isEmpty()) return
        dataStore.edit { preferences ->
            val current = favoriteGroupsFromStored(preferences[favoriteGroupsKey])
            val updated = if (clean in current) {
                current.filterNot { it == clean }
            } else {
                (listOf(clean) + current).take(12)
            }
            preferences[favoriteGroupsKey] = updated.joinToString("|")
        }
    }

    suspend fun setSubgroup(value: Int) = dataStore.edit { it[subgroupKey] = value.coerceIn(0, 2) }

    suspend fun setDemoMode(value: Boolean) = dataStore.edit { it[demoModeKey] = value }

    suspend fun completeOnboarding() = dataStore.edit { it[onboardingCompletedKey] = true }

    /** Возвращает знакомство по кнопке «Знакомство» в профиле. */
    suspend fun restartOnboarding() = dataStore.edit { it[onboardingCompletedKey] = false }

    suspend fun completeTour() = dataStore.edit { it[tourCompletedKey] = true }

    suspend fun resetTour() = dataStore.edit { it[tourCompletedKey] = false }

    /** Выбор новой группы сбрасывает подгруппу на «вся группа» атомарно. */
    suspend fun selectGroup(group: String) = dataStore.edit {
        it[groupKey] = group.trim()
        it[subgroupKey] = 0
    }

    suspend fun resetAppearance() = dataStore.edit { preferences ->
        preferences.remove(themeKey)
        preferences.remove(paletteKey)
        preferences.remove(fontKey)
        preferences.remove(densityKey)
        preferences.remove(animationsKey)
        preferences.remove(hapticsKey)
        preferences.remove(textScaleKey)
    }
}
