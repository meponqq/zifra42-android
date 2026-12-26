package ru.zifra42.app.core.model

/** Режим оформления. По умолчанию приложение открывается в тёмном Graphite. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED,
}

/** Шесть курируемых дизайнерских палитр Zifra 42 (enum ID сохранены для совместимости DataStore). */
enum class ZifraPalette(val title: String) {
    GRAPHITE("Графит"),
    STONE("Камень"),
    EMERALD("Шалфей"),
    TERRACOTTA("Терракота"),
    RUBY("Rosé Pine"),
    SAPPHIRE("Catppuccin"),
}

/** Шрифты, которые были доступны в Mini App. Onest остаётся основным. */
enum class ZifraFont(val title: String) {
    ONEST("Onest"),
    MANROPE("Manrope"),
    INTER("Inter"),
    MONTSERRAT("Montserrat"),
}

enum class CardDensity(val title: String) {
    COMFORTABLE("Свободно"),
    COMPACT("Компактно"),
}

/** Канал автообновлений из GitHub Releases. */
enum class UpdateChannel(val title: String) {
    STABLE("Релиз"),
    BETA("Бета"),
}

/** Режим доставки уведомлений между Android-приложением и Telegram-ботом. */
enum class NotificationDeliveryMode(val wire: String, val label: String) {
    APP_ONLY("app_only", "В приложении"),
    APP_AND_TELEGRAM("app_and_telegram", "В прилож. + TG"),
    TELEGRAM_ONLY("telegram_only", "Только TG"),
}

enum class BackgroundScaleMode(val title: String) {
    CROP("Заполнить"),
    FIT("Вместить"),
    STRETCH("Растянуть"),
}

/** Локальные настройки кастомного фона (фото или анимированный GIF). */
data class CustomBackgroundConfig(
    val path: String = "",
    val isGif: Boolean = false,
    val scaleMode: BackgroundScaleMode = BackgroundScaleMode.CROP,
    val zoom: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val blurDp: Float = 8f,
    val dimAlpha: Float = 0.70f,
    val animateGif: Boolean = true,
    val glassCards: Boolean = true,
    val imageLuminance: Float = -1f,
    val extractedAccents: List<String> = emptyList(),
) {
    val active: Boolean get() = path.isNotBlank()
}

/** Допустимые интервалы, за которые можно напомнить о паре. */
val reminderLeadOptions: List<Int> = listOf(5, 10, 15, 30)

/**
 * Локальные настройки пользователя.
 *
 * Здесь нет токенов, логинов и паролей. Сетевые секреты должны жить отдельно
 * и только в защищённом хранилище.
 */
data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val palette: ZifraPalette = ZifraPalette.GRAPHITE,
    val font: ZifraFont = ZifraFont.ONEST,
    val density: CardDensity = CardDensity.COMFORTABLE,
    val animationsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val textScale: Float = 1f,
    val deliveryMode: NotificationDeliveryMode = NotificationDeliveryMode.APP_ONLY,
    val instantPushEnabled: Boolean = true,
    val notifyMorningDigest: Boolean = true,
    val notifyWeeklyDigest: Boolean = true,
    val morningDigestDays: Set<Int> = setOf(1, 2, 3, 4, 5),
    val notifyClasses: Boolean = true,
    val notifyChanges: Boolean = true,
    val notifyMarks: Boolean = true,
    val notifyAbsences: Boolean = true,
    val notifyDeadlines: Boolean = true,
    val notifyChat: Boolean = true,
    val autoDayReminders: Boolean = false,
    val liveLessonNotification: Boolean = false,
    val reminderLeadMinutes: Int = 10,
    val lastPushEventId: Long = 0L,
    val pushWatermarks: Map<String, Long> = emptyMap(),
    val updateChannel: UpdateChannel = UpdateChannel.BETA,
    val autoUpdateEnabled: Boolean = true,
    val lastAutoUpdateCheckAtMs: Long = 0L,
    val lastNotifiedUpdateTag: String = "",
    val dismissedUpdateTag: String = "",
    val telemetryEnabled: Boolean = true,
    val privacyScreenEnabled: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val favoriteGroups: List<String> = emptyList(),
    val group: String = "",
    val subgroup: Int = 0,
    /** Группа, для которой пользователь уже подтвердил выбор подгруппы после входа. */
    val subgroupConfiguredGroup: String = "",
    /** Только debug-сборка может использовать синтетический источник. */
    val demoMode: Boolean = false,
    /** Первый запуск показывает знакомство; старые установки его не увидят повторно. */
    val onboardingCompleted: Boolean = false,
    /** Короткая spotlight-экскурсия по основным экранам после входа. */
    val tourCompleted: Boolean = false,
    val customBackground: CustomBackgroundConfig = CustomBackgroundConfig(),
    /** Optional user-picked `#RRGGBB` accent color overriding the active palette accent. */
    val customAccentHex: String? = null,
    /** Opt-in Material You system dynamic colors on Android 12+. */
    val dynamicColorEnabled: Boolean = false,
) {
    fun lastPushEventIdFor(accountKey: String?): Long =
        if (accountKey.isNullOrBlank()) lastPushEventId else (pushWatermarks[accountKey] ?: 0L)
}
