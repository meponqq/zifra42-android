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
import ru.zifra42.app.core.model.BackgroundScaleMode
import ru.zifra42.app.core.model.CardDensity
import ru.zifra42.app.core.model.CustomBackgroundConfig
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

internal const val MAX_PUSH_WATERMARKS = 8

internal fun parsePushWatermarks(raw: String?): Map<String, Long> {
    if (raw.isNullOrBlank()) return emptyMap()
    val result = LinkedHashMap<String, Long>()
    for (entry in raw.split(';')) {
        val parts = entry.split('=', limit = 2)
        if (parts.size != 2) continue
        val key = parts[0].trim()
        val id = parts[1].trim().toLongOrNull() ?: continue
        if (key.isEmpty() || id <= 0L) continue
        result[key] = id
    }
    if (result.size <= MAX_PUSH_WATERMARKS) return result
    return result.entries.toList().takeLast(MAX_PUSH_WATERMARKS).associate { it.key to it.value }
}

internal fun serializePushWatermarks(map: Map<String, Long>): String =
    map.entries
        .filter { it.key.isNotBlank() && it.value > 0L }
        .toList()
        .takeLast(MAX_PUSH_WATERMARKS)
        .joinToString(";") { "${it.key}=${it.value}" }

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
    private val notifyAbsencesKey = booleanPreferencesKey("notify_absences")
    private val notifyDeadlinesKey = booleanPreferencesKey("notify_deadlines")
    private val notifyChatKey = booleanPreferencesKey("notify_chat")
    private val autoDayRemindersKey = booleanPreferencesKey("auto_day_reminders")
    private val liveLessonNotificationKey = booleanPreferencesKey("live_lesson_notification")
    private val reminderLeadMinutesKey = intPreferencesKey("reminder_lead_minutes")
    private val lastPushEventIdKey = longPreferencesKey("last_push_event_id")
    private val pushWatermarksKey = stringPreferencesKey("last_push_event_ids_by_account")
    private val updateChannelKey = stringPreferencesKey("update_channel")
    private val autoUpdateEnabledKey = booleanPreferencesKey("auto_update_enabled")
    private val lastAutoUpdateCheckKey = longPreferencesKey("last_auto_update_check_ms")
    private val lastNotifiedUpdateTagKey = stringPreferencesKey("last_notified_update_tag")
    private val dismissedUpdateTagKey = stringPreferencesKey("dismissed_update_tag")
    private val telemetryEnabledKey = booleanPreferencesKey("telemetry_enabled")
    private val privacyScreenEnabledKey = booleanPreferencesKey("privacy_screen_enabled")
    private val biometricLockEnabledKey = booleanPreferencesKey("biometric_lock_enabled")
    private val favoriteGroupsKey = stringPreferencesKey("favorite_groups")
    private val groupKey = stringPreferencesKey("group")
    private val subgroupKey = intPreferencesKey("subgroup")
    private val subgroupConfiguredGroupKey = stringPreferencesKey("subgroup_configured_group")
    private val demoModeKey = booleanPreferencesKey("demo_mode")
    private val onboardingCompletedKey = booleanPreferencesKey("onboarding_completed")
    private val tourCompletedKey = booleanPreferencesKey("tour_completed")
    private val bgPathKey = stringPreferencesKey("custom_bg_path")
    private val bgIsGifKey = booleanPreferencesKey("custom_bg_is_gif")
    private val bgScaleModeKey = stringPreferencesKey("custom_bg_scale_mode")
    private val bgZoomKey = floatPreferencesKey("custom_bg_zoom")
    private val bgOffsetXKey = floatPreferencesKey("custom_bg_offset_x")
    private val bgOffsetYKey = floatPreferencesKey("custom_bg_offset_y")
    private val bgBlurDpKey = floatPreferencesKey("custom_bg_blur_dp")
    private val bgDimAlphaKey = floatPreferencesKey("custom_bg_dim_alpha")
    private val bgAnimateGifKey = booleanPreferencesKey("custom_bg_animate_gif")
    private val bgGlassCardsKey = booleanPreferencesKey("custom_bg_glass_cards")
    private val bgLuminanceKey = floatPreferencesKey("custom_bg_luminance")
    private val bgAccentsKey = stringPreferencesKey("custom_bg_accents")
    private val customAccentHexKey = stringPreferencesKey("custom_accent_hex")
    private val dynamicColorKey = booleanPreferencesKey("dynamic_color_enabled")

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
                notifyAbsences = preferences[notifyAbsencesKey] ?: (preferences[notifyMarksKey] ?: true),
                notifyDeadlines = preferences[notifyDeadlinesKey] ?: true,
                notifyChat = preferences[notifyChatKey] ?: true,
                autoDayReminders = preferences[autoDayRemindersKey] ?: false,
                liveLessonNotification = preferences[liveLessonNotificationKey] ?: false,
                reminderLeadMinutes = reminderLeadFromStored(preferences[reminderLeadMinutesKey]),
                lastPushEventId = (preferences[lastPushEventIdKey] ?: 0L).coerceAtLeast(0L),
                pushWatermarks = parsePushWatermarks(preferences[pushWatermarksKey]),
                updateChannel = updateChannelFromStored(preferences[updateChannelKey]),
                autoUpdateEnabled = preferences[autoUpdateEnabledKey] ?: true,
                lastAutoUpdateCheckAtMs = preferences[lastAutoUpdateCheckKey] ?: 0L,
                lastNotifiedUpdateTag = preferences[lastNotifiedUpdateTagKey].orEmpty(),
                dismissedUpdateTag = preferences[dismissedUpdateTagKey].orEmpty(),
                telemetryEnabled = preferences[telemetryEnabledKey] ?: true,
                privacyScreenEnabled = preferences[privacyScreenEnabledKey] ?: false,
                biometricLockEnabled = preferences[biometricLockEnabledKey] ?: false,
                favoriteGroups = favoriteGroupsFromStored(preferences[favoriteGroupsKey]),
                group = preferences[groupKey].orEmpty(),
                subgroup = (preferences[subgroupKey] ?: 0).coerceIn(0, 2),
                subgroupConfiguredGroup = preferences[subgroupConfiguredGroupKey].orEmpty(),
                demoMode = preferences[demoModeKey] ?: defaultDemoMode,
                // Alpha-установки без нового ключа один раз увидят знакомство.
                onboardingCompleted = preferences[onboardingCompletedKey] ?: false,
                tourCompleted = preferences[tourCompletedKey] ?: false,
                customBackground = CustomBackgroundConfig(
                    path = preferences[bgPathKey].orEmpty(),
                    isGif = preferences[bgIsGifKey] ?: false,
                    scaleMode = BackgroundScaleMode.entries.firstOrNull { it.name == preferences[bgScaleModeKey] }
                        ?: BackgroundScaleMode.CROP,
                    zoom = (preferences[bgZoomKey] ?: 1f).coerceIn(1f, 2.2f),
                    offsetX = (preferences[bgOffsetXKey] ?: 0f).coerceIn(-1f, 1f),
                    offsetY = (preferences[bgOffsetYKey] ?: 0f).coerceIn(-1f, 1f),
                    blurDp = (preferences[bgBlurDpKey] ?: 8f).coerceIn(0f, 28f),
                    dimAlpha = (preferences[bgDimAlphaKey] ?: 0.70f).coerceIn(0f, 0.9f),
                    animateGif = preferences[bgAnimateGifKey] ?: true,
                    glassCards = preferences[bgGlassCardsKey] ?: true,
                    imageLuminance = preferences[bgLuminanceKey] ?: -1f,
                    extractedAccents = preferences[bgAccentsKey]
                        ?.split(',')
                        ?.map(String::trim)
                        ?.filter { it.matches(Regex("^#[0-9A-Fa-f]{6}$")) }
                        ?.take(4)
                        .orEmpty(),
                ),
                customAccentHex = preferences[customAccentHexKey]
                    ?.takeIf { it.matches(Regex("^#[0-9A-Fa-f]{6}$")) },
                dynamicColorEnabled = preferences[dynamicColorKey] ?: false,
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

    suspend fun setNotifyAbsences(value: Boolean) = dataStore.edit { it[notifyAbsencesKey] = value }

    suspend fun setNotifyDeadlines(value: Boolean) = dataStore.edit { it[notifyDeadlinesKey] = value }

    suspend fun setNotifyChat(value: Boolean) = dataStore.edit { it[notifyChatKey] = value }

    suspend fun setLastPushEventId(value: Long, accountKey: String? = null) {
        if (value <= 0L) return
        dataStore.edit { prefs ->
            if (accountKey.isNullOrBlank()) {
                val current = prefs[lastPushEventIdKey] ?: 0L
                if (value > current) prefs[lastPushEventIdKey] = value
            } else {
                val map = LinkedHashMap(parsePushWatermarks(prefs[pushWatermarksKey]))
                val current = map[accountKey] ?: 0L
                if (value > current) {
                    map.remove(accountKey)
                    map[accountKey] = value
                    prefs[pushWatermarksKey] = serializePushWatermarks(map)
                }
            }
        }
    }

    suspend fun setAutoDayReminders(value: Boolean) = dataStore.edit { it[autoDayRemindersKey] = value }

    suspend fun setLiveLessonNotification(value: Boolean) =
        dataStore.edit { it[liveLessonNotificationKey] = value }

    suspend fun setReminderLeadMinutes(value: Int) =
        dataStore.edit { it[reminderLeadMinutesKey] = reminderLeadFromStored(value) }

    suspend fun setUpdateChannel(value: UpdateChannel) =
        dataStore.edit { it[updateChannelKey] = value.name }

    suspend fun setAutoUpdateEnabled(value: Boolean) =
        dataStore.edit { it[autoUpdateEnabledKey] = value }

    suspend fun setLastAutoUpdateCheckAtMs(value: Long) =
        dataStore.edit { it[lastAutoUpdateCheckKey] = value }

    suspend fun setLastNotifiedUpdateTag(value: String) =
        dataStore.edit { it[lastNotifiedUpdateTagKey] = value }

    suspend fun setDismissedUpdateTag(value: String) =
        dataStore.edit { it[dismissedUpdateTagKey] = value }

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
        val next = group.trim()
        if (!it[groupKey].orEmpty().equals(next, ignoreCase = true)) {
            it[subgroupKey] = 0
            it.remove(subgroupConfiguredGroupKey)
        }
        it[groupKey] = next
    }

    suspend fun markSubgroupConfigured(group: String) = dataStore.edit {
        val clean = group.trim()
        if (clean.isNotEmpty()) {
            it[subgroupConfiguredGroupKey] = clean
        }
    }

    suspend fun clearSubgroupConfiguration() = dataStore.edit {
        it.remove(subgroupConfiguredGroupKey)
        it[subgroupKey] = 0
    }

    suspend fun setCustomAccentHex(hex: String?) = dataStore.edit { p ->
        val clean = hex?.trim()?.uppercase()?.takeIf { it.matches(Regex("^#[0-9A-F]{6}$")) }
        if (clean == null) p.remove(customAccentHexKey) else p[customAccentHexKey] = clean
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) =
        dataStore.edit { it[dynamicColorKey] = enabled }

    suspend fun setCustomBackground(config: CustomBackgroundConfig) = dataStore.edit { p ->
        p[bgPathKey] = config.path
        p[bgIsGifKey] = config.isGif
        p[bgScaleModeKey] = config.scaleMode.name
        p[bgZoomKey] = config.zoom.coerceIn(1f, 2.2f)
        p[bgOffsetXKey] = config.offsetX.coerceIn(-1f, 1f)
        p[bgOffsetYKey] = config.offsetY.coerceIn(-1f, 1f)
        p[bgBlurDpKey] = config.blurDp.coerceIn(0f, 28f)
        p[bgDimAlphaKey] = config.dimAlpha.coerceIn(0f, 0.9f)
        p[bgAnimateGifKey] = config.animateGif
        p[bgGlassCardsKey] = config.glassCards
        p[bgLuminanceKey] = config.imageLuminance
        p[bgAccentsKey] = config.extractedAccents.take(4).joinToString(",")
    }

    suspend fun clearCustomBackground() = dataStore.edit { p ->
        p.remove(bgPathKey)
        p.remove(bgIsGifKey)
        p.remove(bgScaleModeKey)
        p.remove(bgZoomKey)
        p.remove(bgOffsetXKey)
        p.remove(bgOffsetYKey)
        p.remove(bgBlurDpKey)
        p.remove(bgDimAlphaKey)
        p.remove(bgAnimateGifKey)
        p.remove(bgGlassCardsKey)
        p.remove(bgLuminanceKey)
        p.remove(bgAccentsKey)
    }

    suspend fun resetAppearance() = dataStore.edit { preferences ->
        preferences.remove(themeKey)
        preferences.remove(paletteKey)
        preferences.remove(fontKey)
        preferences.remove(densityKey)
        preferences.remove(animationsKey)
        preferences.remove(hapticsKey)
        preferences.remove(textScaleKey)
        preferences.remove(customAccentHexKey)
        preferences.remove(dynamicColorKey)
        preferences.remove(bgPathKey)
        preferences.remove(bgIsGifKey)
        preferences.remove(bgScaleModeKey)
        preferences.remove(bgZoomKey)
        preferences.remove(bgOffsetXKey)
        preferences.remove(bgOffsetYKey)
        preferences.remove(bgBlurDpKey)
        preferences.remove(bgDimAlphaKey)
        preferences.remove(bgAnimateGifKey)
        preferences.remove(bgGlassCardsKey)
        preferences.remove(bgLuminanceKey)
        preferences.remove(bgAccentsKey)
    }
}
