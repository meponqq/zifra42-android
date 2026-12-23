package ru.zifra42.app.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import ru.zifra42.app.MainActivity
import ru.zifra42.app.R
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.formatClock
import java.time.LocalDate
import java.util.concurrent.TimeUnit

sealed interface ReminderResult {
    data class Scheduled(val leadMinutes: Int, val delayMillis: Long) : ReminderResult
    data object TooLate : ReminderResult
    data object Invalid : ReminderResult
}

/**
 * Чистый расчёт задержки для напоминания. Время пары трактуется в часовом
 * поясе колледжа, а не устройства. Если триггер уже прошёл, но пара ещё не
 * закончилась, напоминание ставится с нулевой задержкой.
 */
fun reminderDelayMillis(
    lesson: Lesson,
    date: LocalDate,
    nowMillis: Long,
    leadMinutes: Int = LessonReminderScheduler.DEFAULT_LEAD_MINUTES,
): Long? {
    if (lesson.startMinutes <= 0 || leadMinutes !in 0..180) return null
    val dayStart = date.atStartOfDay(CollegeTime.zone)
    val start = dayStart.plusMinutes(lesson.startMinutes.toLong()).toInstant().toEpochMilli()
    val endMinutes = if (lesson.endMinutes > lesson.startMinutes) lesson.endMinutes else lesson.startMinutes + 75
    val end = dayStart.plusMinutes(endMinutes.toLong()).toInstant().toEpochMilli()
    if (nowMillis >= end) return null
    return (start - leadMinutes * 60_000L - nowMillis).coerceAtLeast(0)
}

/**
 * Планирует напоминания через WorkManager с брендовыми каналами и кнопкой
 * «Отложить на 5 мин». Уникальное имя включает дату и ключ пары.
 */
class LessonReminderScheduler(context: Context) {
    private val appContext = context.applicationContext

    fun schedule(
        lesson: Lesson,
        date: LocalDate,
        leadMinutes: Int = DEFAULT_LEAD_MINUTES,
        group: String = "",
        policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
    ): ReminderResult {
        val now = System.currentTimeMillis()
        val delay = reminderDelayMillis(lesson, date, now, leadMinutes)
            ?: return if (lesson.startMinutes <= 0) ReminderResult.Invalid else ReminderResult.TooLate
        val id = (lesson.key.hashCode() * 31 + date.toEpochDay().toInt()).let { it and 0x7fffffff }
        val request = OneTimeWorkRequestBuilder<LessonReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    LessonReminderWorker.KEY_TITLE to lesson.discipline,
                    LessonReminderWorker.KEY_ROOM to lesson.room,
                    LessonReminderWorker.KEY_TEACHER to lesson.teacher,
                    LessonReminderWorker.KEY_GROUP to group,
                    LessonReminderWorker.KEY_START_MINUTES to lesson.startMinutes,
                    LessonReminderWorker.KEY_END_MINUTES to lesson.endMinutes,
                    LessonReminderWorker.KEY_PAIR to lesson.pairNumber,
                    LessonReminderWorker.KEY_LEAD_MINUTES to leadMinutes,
                    LessonReminderWorker.KEY_NOTIFICATION_ID to id,
                ),
            )
            .addTag(TAG)
            .build()
        val name = "lesson-reminder-${date.toEpochDay()}-${lesson.key.hashCode()}"
        WorkManager.getInstance(appContext).enqueueUniqueWork(name, policy, request)
        return ReminderResult.Scheduled(leadMinutes = leadMinutes, delayMillis = delay)
    }

    /** Автоматически ставит напоминания на все будущие неотменённые пары дня (без повторного спама). */
    fun scheduleDay(day: ScheduleDay, leadMinutes: Int = DEFAULT_LEAD_MINUTES): Int {
        if (!day.dataAvailable) return 0
        val now = System.currentTimeMillis()
        var count = 0
        for (lesson in day.lessons) {
            if (lesson.isCancelled || lesson.startMinutes <= 0) continue
            val delay = reminderDelayMillis(lesson, day.date, now, leadMinutes) ?: continue
            if (delay <= 0L) continue
            if (schedule(lesson, day.date, leadMinutes, day.group, ExistingWorkPolicy.KEEP) is ReminderResult.Scheduled) {
                count += 1
            }
        }
        return count
    }

    /** Отключает все ещё не доставленные напоминания, когда пользователь выключил их в профиле. */
    fun cancelAll() {
        WorkManager.getInstance(appContext).cancelAllWorkByTag(TAG)
    }

    companion object {
        const val DEFAULT_LEAD_MINUTES = 10
        const val TAG = "lesson_reminder"

        /** Мгновенное тестовое уведомление из профиля для проверки стиля и разрешений. */
        fun sendTestNotification(context: Context, group: String, leadMinutes: Int) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            LessonReminderWorker.postReminder(
                context = context,
                notificationId = 4242,
                title = "Математический анализ",
                room = "каб. 312",
                teacher = "Волкова М.С.",
                group = group.ifBlank { "Zifra 42" },
                startMinutes = 9 * 60 + 55,
                endMinutes = 11 * 60 + 10,
                pairNumber = 2,
                leadMinutes = leadMinutes,
            )
        }
    }
}

class LessonReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }
        postReminder(
            context = applicationContext,
            notificationId = inputData.getInt(KEY_NOTIFICATION_ID, 4242),
            title = inputData.getString(KEY_TITLE)?.takeIf(String::isNotBlank) ?: "Занятие",
            room = inputData.getString(KEY_ROOM).orEmpty(),
            teacher = inputData.getString(KEY_TEACHER).orEmpty(),
            group = inputData.getString(KEY_GROUP).orEmpty(),
            startMinutes = inputData.getInt(KEY_START_MINUTES, 0),
            endMinutes = inputData.getInt(KEY_END_MINUTES, 0),
            pairNumber = inputData.getInt(KEY_PAIR, 0),
            leadMinutes = inputData.getInt(KEY_LEAD_MINUTES, LessonReminderScheduler.DEFAULT_LEAD_MINUTES),
        )
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = ZifraNotificationChannels.CHANNEL_REMINDERS
        const val KEY_TITLE = "title"
        const val KEY_ROOM = "room"
        const val KEY_TEACHER = "teacher"
        const val KEY_GROUP = "group"
        const val KEY_START_MINUTES = "start_minutes"
        const val KEY_END_MINUTES = "end_minutes"
        const val KEY_PAIR = "pair"
        const val KEY_LEAD_MINUTES = "lead_minutes"
        const val KEY_NOTIFICATION_ID = "notification_id"

        fun postReminder(
            context: Context,
            notificationId: Int,
            title: String,
            room: String,
            teacher: String,
            group: String,
            startMinutes: Int,
            endMinutes: Int,
            pairNumber: Int,
            leadMinutes: Int,
        ) {
            ZifraNotificationChannels.ensureCreated(context)
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                notificationId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val snoozeIntent = PendingIntent.getBroadcast(
                context,
                notificationId + 17,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_SNOOZE_REMINDER
                    putExtra(KEY_NOTIFICATION_ID, notificationId)
                    putExtra(KEY_TITLE, title)
                    putExtra(KEY_ROOM, room)
                    putExtra(KEY_TEACHER, teacher)
                    putExtra(KEY_GROUP, group)
                    putExtra(KEY_START_MINUTES, startMinutes)
                    putExtra(KEY_END_MINUTES, endMinutes)
                    putExtra(KEY_PAIR, pairNumber)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val timeRange = when {
                startMinutes > 0 && endMinutes > startMinutes ->
                    "${formatClock(startMinutes)}-${formatClock(endMinutes)}"
                startMinutes > 0 -> "в ${formatClock(startMinutes)}"
                else -> ""
            }
            val metaLine = listOfNotNull(
                timeRange.takeIf(String::isNotBlank),
                room.takeIf(String::isNotBlank),
            ).joinToString(" · ")
            val bigText = buildString {
                append(title)
                if (metaLine.isNotBlank()) append("\n$metaLine")
                if (teacher.isNotBlank()) append("\n$teacher")
            }
            val compactText = listOfNotNull(
                title,
                room.takeIf(String::isNotBlank),
            ).joinToString(" · ")
            val heading = when {
                pairNumber > 0 && leadMinutes > 0 -> "$pairNumber-я пара через $leadMinutes мин"
                pairNumber > 0 -> "Скоро $pairNumber-я пара"
                else -> "Скоро занятие"
            }
            val subText = if (startMinutes > 0) formatClock(startMinutes) else group.ifBlank { null }

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_zifra)
                .setColor(ZifraNotificationChannels.BRAND_ACCENT_COLOR)
                .setSubText(subText)
                .setContentTitle(heading)
                .setContentText(compactText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(bigText).setBigContentTitle(heading))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .addAction(0, "Отложить на 5 мин", snoozeIntent)
                .addAction(0, "Открыть", contentIntent)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
