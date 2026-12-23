package ru.zifra42.app.core.model

/** Режим оформления. По умолчанию приложение открывается в тёмном Graphite. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED,
}

/** Шесть подписных палитр Zifra 42. */
enum class ZifraPalette(val title: String) {
    OBSIDIAN("Обсидиан"),
    SAPPHIRE("Сапфир"),
    GRAPHITE("Графит"),
    EMERALD("Изумруд"),
    TERRACOTTA("Терракота"),
    RUBY("Рубин"),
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
    val notifyDeadlines: Boolean = true,
    val notifyChat: Boolean = true,
    val autoDayReminders: Boolean = false,
    val liveLessonNotification: Boolean = false,
    val reminderLeadMinutes: Int = 10,
    val lastPushEventId: Long = 0L,
    val updateChannel: UpdateChannel = UpdateChannel.BETA,
    val telemetryEnabled: Boolean = true,
    val privacyScreenEnabled: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val favoriteGroups: List<String> = emptyList(),
    val group: String = "",
    val subgroup: Int = 0,
    /** Только debug-сборка может использовать синтетический источник. */
    val demoMode: Boolean = false,
    /** Первый запуск показывает знакомство; старые установки его не увидят повторно. */
    val onboardingCompleted: Boolean = false,
    /** Короткая spotlight-экскурсия по основным экранам после входа. */
    val tourCompleted: Boolean = false,
)
