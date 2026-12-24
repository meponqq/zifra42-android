package ru.zifra42.app.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import ru.zifra42.app.MainActivity
import ru.zifra42.app.R
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.decodeCollegeRoom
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
        endMillis: Long,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ZifraNotificationChannels.ensureCreated(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("extra_target", "today")
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val remaining = endMillis - System.currentTimeMillis()
        if (remaining <= 0) return
        val dismissIntent = PendingIntent.getBroadcast(
            context,
            endMillis.hashCode(),
            Intent(context, NotificationActionReceiver::class.java).putExtra("until", endMillis).setAction(
                NotificationActionReceiver.ACTION_DISMISS_ONGOING,
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val progress = progressPercent.coerceIn(0, 100)
        val room = if (lesson.isOnline) {
            "Онлайн"
        } else {
            val raw = lesson.room.trim()
            val decoded = if (raw.isNotBlank()) decodeCollegeRoom(raw)?.substringBefore(" · ") else null
            if (decoded != null) "$raw ($decoded)" else raw
        }
        val text = listOf(room, "до ${formatClock(lesson.endMinutes)}").filter(String::isNotBlank).joinToString(" · ")
        val remainingMin = ((remaining + 59_999L) / 60_000L).coerceAtLeast(1L)
        val chipText = if (remainingMin < 60L) "$remainingMin мин" else formatClock(lesson.endMinutes)
        val builder = NotificationCompat.Builder(context, ZifraNotificationChannels.CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_stat_zifra)
            .setColor(ZifraNotificationChannels.BRAND_ACCENT_COLOR)
            .setSubText(listOf(group, "${lesson.pairNumber} пара").filter(String::isNotBlank).joinToString(" · "))
            .setContentTitle(lesson.discipline)
            .setContentText(text)
            .setWhen(endMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setTimeoutAfter(remaining)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(contentIntent)
            .setDeleteIntent(dismissIntent)
            .addAction(0, "Скрыть до звонка", dismissIntent)
        if (Build.VERSION.SDK_INT >= 36) {
            val isNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val trackColor = if (isNight) 0xFFE4E4E7.toInt() else 0xFF18181B.toInt()
            val style = NotificationCompat.ProgressStyle()
                .addProgressSegment(NotificationCompat.ProgressStyle.Segment(100).setColor(trackColor))
                .setProgressTrackerIcon(IconCompat.createWithResource(context, R.drawable.ic_live_tracker))
                .setProgress(progress)
                .setStyledByProgress(true)
            builder.setStyle(style)
                .setShortCriticalText(chipText)
                .setRequestPromotedOngoing(true)
        } else {
            builder.setProgress(100, progress, false)
        }
        val standard = builder.build()
        // Android 16 originally required colorization. Rich ongoing notifications reject it.
        val notification = if (Build.VERSION.SDK_INT == 36 && !standard.hasPromotableCharacteristics()) {
            builder.setColorized(true).build().takeIf { it.hasPromotableCharacteristics() } ?: standard
        } else standard
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
}
