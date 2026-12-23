package ru.zifra42.app.core.notifications

import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.content.Context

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
                CHANNEL_DEADLINES,
                "Дедлайны ЭИОС",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Сроки сдачи лабораторных, практических и тестов"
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
        )
        manager.createNotificationChannels(channels)
    }
}
