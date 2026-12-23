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
import ru.zifra42.app.MainActivity
import ru.zifra42.app.R
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.formatClock

/**
 * Тихое постоянное уведомление с живым прогрессом текущей пары.
 */
object OngoingLessonNotifier {
    const val NOTIFICATION_ID = 4290

    fun show(
        context: Context,
        group: String,
        lesson: Lesson,
        progressPercent: Int,
        minutesLeft: Int,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ZifraNotificationChannels.ensureCreated(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val dismissIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID + 1,
            Intent(context, NotificationActionReceiver::class.java).setAction(
                NotificationActionReceiver.ACTION_DISMISS_ONGOING,
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val timeRange = if (lesson.startMinutes > 0 && lesson.endMinutes > lesson.startMinutes) {
            "${formatClock(lesson.startMinutes)}-${formatClock(lesson.endMinutes)}"
        } else ""
        val text = listOfNotNull(
            lesson.discipline,
            lesson.room.takeIf(String::isNotBlank),
            timeRange.takeIf(String::isNotBlank),
        ).joinToString(" · ")

        val notification = NotificationCompat.Builder(context, ZifraNotificationChannels.CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_stat_zifra)
            .setColor(ZifraNotificationChannels.BRAND_ACCENT_COLOR)
            .setSubText(group.ifBlank { null })
            .setContentTitle("Идёт ${lesson.pairNumber}-я пара · осталось $minutesLeft мин")
            .setContentText(text)
            .setProgress(100, progressPercent.coerceIn(0, 100), false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(contentIntent)
            .addAction(0, "Скрыть", dismissIntent)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
}
