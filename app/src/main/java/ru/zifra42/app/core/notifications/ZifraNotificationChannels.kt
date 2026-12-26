package ru.zifra42.app.core.notifications

import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Центральная регистрация каналов уведомлений Zifra 42.
 * Вызывается один раз при старте процесса в [ru.zifra42.app.ZifraApplication].
 */
object ZifraNotificationChannels {
    const val GROUP_STUDY = "zifra_study_group"
    const val CHANNEL_REMINDERS = "zifra_lesson_reminders"
    const val CHANNEL_CHANGES = "zifra_schedule_changes"
    const val CHANNEL_DEADLINES = "zifra_deadlines"
    const val CHANNEL_ONGOING = "zifra_ongoing_lesson"
    const val CHANNEL_MORNING_DIGEST = "zifra_morning_digest"
    const val CHANNEL_NEWS = "zifra_news_updates"
    const val CHANNEL_PUSH_SERVICE = "zifra_instant_push_service"

    const val BRAND_ACCENT_COLOR = 0xFF18181B.toInt()

    fun ensureCreated(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannelGroup(
            NotificationChannelGroup(GROUP_STUDY, "Учёба и расписание"),
        )
        val channels = listOf(
            NotificationChannel(
                CHANNEL_REMINDERS,
                "Напоминания о парах",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Предупреждения перед началом выбранных пар"
                group = GROUP_STUDY
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_CHANGES,
                "Изменения и замены",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Уведомления о заменах, отменах и переносе кабинета"
                group = GROUP_STUDY
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_MORNING_DIGEST,
                "Сводки расписания",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Утренняя сводка в 07:40 и недельная сводка по воскресеньям"
                group = GROUP_STUDY
            },
            NotificationChannel(
                CHANNEL_DEADLINES,
                "ЭИОС: оценки, пропуски и задания",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Новые оценки, пропуски, сроки сдачи заданий и сообщения ЭИОС"
                group = GROUP_STUDY
            },
            NotificationChannel(
                CHANNEL_NEWS,
                "Новости и обновления",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Новые версии и объявления Цифра 42"
                group = GROUP_STUDY
            },
            NotificationChannel(
                CHANNEL_ONGOING,
                "Текущая пара",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Тихое уведомление с прогрессом и временем до конца пары"
                group = GROUP_STUDY
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            },
            NotificationChannel(
                CHANNEL_PUSH_SERVICE,
                "Фоновый канал доставки",
                NotificationManager.IMPORTANCE_MIN,
            ).apply {
                description = "Можно отключить, чтобы скрыть постоянную плашку в шторке. Уведомления продолжат приходить."
                group = GROUP_STUDY
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            },
        )
        manager.createNotificationChannels(channels)
    }

    /** Returns true if the user hid the persistent push-service shade card in Android settings. */
    fun isPushServiceChannelHidden(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        val channel = manager.getNotificationChannel(CHANNEL_PUSH_SERVICE) ?: return false
        return channel.importance == NotificationManager.IMPORTANCE_NONE
    }

    /** Opens Android notification settings directly on the persistent push-service channel. */
    fun openPushServiceChannelSettingsIntent(context: Context): Intent {
        ensureCreated(context)
        return Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_PUSH_SERVICE)
        }
    }
}
