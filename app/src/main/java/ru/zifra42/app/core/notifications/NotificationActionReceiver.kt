package ru.zifra42.app.core.notifications

import android.content.BroadcastReceiver
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/**
 * Обрабатывает быстрые кнопки из системной шторки уведомлений:
 * отложить напоминание на 5 минут или скрыть живую карточку текущей пары.
 */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_SNOOZE_REMINDER -> {
                val notificationId = intent.getIntExtra(LessonReminderWorker.KEY_NOTIFICATION_ID, 4242)
                NotificationManagerCompat.from(context).cancel(notificationId)
                val request = OneTimeWorkRequestBuilder<LessonReminderWorker>()
                    .setInitialDelay(SNOOZE_MINUTES, TimeUnit.MINUTES)
                    .setInputData(
                        workDataOf(
                            LessonReminderWorker.KEY_TITLE to intent.getStringExtra(LessonReminderWorker.KEY_TITLE),
                            LessonReminderWorker.KEY_ROOM to intent.getStringExtra(LessonReminderWorker.KEY_ROOM),
                            LessonReminderWorker.KEY_TEACHER to intent.getStringExtra(LessonReminderWorker.KEY_TEACHER),
                            LessonReminderWorker.KEY_GROUP to intent.getStringExtra(LessonReminderWorker.KEY_GROUP),
                            LessonReminderWorker.KEY_START_MINUTES to intent.getIntExtra(LessonReminderWorker.KEY_START_MINUTES, 0),
                            LessonReminderWorker.KEY_END_MINUTES to intent.getIntExtra(LessonReminderWorker.KEY_END_MINUTES, 0),
                            LessonReminderWorker.KEY_PAIR to intent.getIntExtra(LessonReminderWorker.KEY_PAIR, 0),
                            LessonReminderWorker.KEY_LEAD_MINUTES to SNOOZE_MINUTES.toInt(),
                            LessonReminderWorker.KEY_NOTIFICATION_ID to notificationId,
                        ),
                    )
                    .addTag(LessonReminderScheduler.TAG)
                    .build()
                WorkManager.getInstance(context).enqueueUniqueWork(
                    "lesson-snooze-$notificationId",
                    ExistingWorkPolicy.REPLACE,
                    request,
                )
            }
            LessonProgress.UPDATE -> {
                val pending = goAsync()
                val app = context.applicationContext
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        withTimeout(8000) { LessonProgress.sync(app) }
                    } finally {
                        pending.finish()
                    }
                }
            }
            ACTION_DISMISS_ONGOING -> {
                val end = intent.getLongExtra("until", 0)
                if (end > System.currentTimeMillis()) {
                    context.getSharedPreferences("ongoing", Context.MODE_PRIVATE).edit { putLong("hiddenEnd", end) }
                    OngoingLessonNotifier.cancel(context)
                }
            }
        }
    }

    companion object {
        const val ACTION_SNOOZE_REMINDER = "ru.zifra42.app.action.SNOOZE_REMINDER"
        const val ACTION_DISMISS_ONGOING = "ru.zifra42.app.action.DISMISS_ONGOING"
        private const val SNOOZE_MINUTES = 5L
    }
}
