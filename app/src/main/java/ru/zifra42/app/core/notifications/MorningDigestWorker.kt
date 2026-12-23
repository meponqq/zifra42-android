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
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.MainActivity
import ru.zifra42.app.R
import ru.zifra42.app.ZifraApplication
import ru.zifra42.app.core.data.LoadResult
import ru.zifra42.app.core.model.NotificationDeliveryMode
import ru.zifra42.app.core.model.formatClock
import ru.zifra42.app.feature.widget.ZifraScheduleWidgetProvider
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

private val collegeZone: ZoneId = ZoneId.of("Asia/Novokuznetsk")

/**
 * Computes delay until the next allowed morning digest slot (07:40 Asia/Novokuznetsk).
 * Pure JVM helper covered by unit tests.
 */
fun nextMorningDigestDelayMillis(
    now: ZonedDateTime,
    digestDays: Set<Int>,
    hour: Int = 7,
    minute: Int = 40,
): Long {
    val safeDays = digestDays.filter { it in 1..6 }.toSet().ifEmpty { setOf(1, 2, 3, 4, 5) }
    val local = now.withZoneSameInstant(collegeZone)
    val slotTime = LocalTime.of(hour, minute)
    for (offset in 0L..7L) {
        val candidateDate = local.toLocalDate().plusDays(offset)
        val dow = candidateDate.dayOfWeek.value // 1=Mon..7=Sun
        if (dow !in safeDays) continue
        val candidate = ZonedDateTime.of(candidateDate, slotTime, collegeZone)
        if (candidate.isAfter(local.plusSeconds(30))) {
            return Duration.between(local, candidate).toMillis().coerceAtLeast(60_000L)
        }
    }
    return TimeUnit.DAYS.toMillis(1)
}

/**
 * Computes delay until the next Sunday 18:00 Asia/Novokuznetsk weekly digest slot.
 */
fun nextWeeklyDigestDelayMillis(
    now: ZonedDateTime,
    hour: Int = 18,
    minute: Int = 0,
): Long {
    val local = now.withZoneSameInstant(collegeZone)
    val slotTime = LocalTime.of(hour, minute)
    for (offset in 0L..7L) {
        val candidateDate = local.toLocalDate().plusDays(offset)
        if (candidateDate.dayOfWeek != DayOfWeek.SUNDAY) continue
        val candidate = ZonedDateTime.of(candidateDate, slotTime, collegeZone)
        if (candidate.isAfter(local.plusSeconds(30))) {
            return Duration.between(local, candidate).toMillis().coerceAtLeast(60_000L)
        }
    }
    return TimeUnit.DAYS.toMillis(7)
}

object MorningDigestScheduler {
    const val WORK_MORNING = "zifra_morning_digest_next"
    const val WORK_WEEKLY = "zifra_weekly_digest_next"

    fun syncMorning(context: Context, enabled: Boolean, digestDays: Set<Int>) {
        val manager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            manager.cancelUniqueWork(WORK_MORNING)
            return
        }
        val delayMs = nextMorningDigestDelayMillis(ZonedDateTime.now(collegeZone), digestDays)
        val request = OneTimeWorkRequestBuilder<MorningDigestWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        manager.enqueueUniqueWork(WORK_MORNING, ExistingWorkPolicy.REPLACE, request)
    }

    fun syncWeekly(context: Context, enabled: Boolean) {
        val manager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            manager.cancelUniqueWork(WORK_WEEKLY)
            return
        }
        val delayMs = nextWeeklyDigestDelayMillis(ZonedDateTime.now(collegeZone))
        val request = OneTimeWorkRequestBuilder<WeeklyDigestWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        manager.enqueueUniqueWork(WORK_WEEKLY, ExistingWorkPolicy.REPLACE, request)
    }
}

class MorningDigestWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? ZifraApplication ?: return Result.success()
        val container = app.container
        val settings = container.settingsStore.settings.first()
        val appDelivery = settings.deliveryMode != NotificationDeliveryMode.TELEGRAM_ONLY
        if (!settings.notifyMorningDigest || !appDelivery || settings.group.isBlank()) {
            return Result.success()
        }
        try {
            val today = ZonedDateTime.now(collegeZone).toLocalDate()
            val result = if (BuildConfig.DEBUG && settings.demoMode) {
                container.demoScheduleRepository.loadDay(settings.group, today, settings.subgroup, force = true)
            } else {
                container.remoteScheduleRepository.loadDay(settings.group, today, settings.subgroup, force = true)
            }
            val day = (result as? LoadResult.Success)?.value
            if (day != null && day.dataAvailable) {
                val active = day.lessons.filterNot { it.isCancelled }
                if (active.isNotEmpty()) {
                    if (settings.autoDayReminders && settings.notifyClasses) {
                        LessonReminderScheduler(applicationContext).scheduleDay(day, settings.reminderLeadMinutes)
                    }
                    postMorningDigest(applicationContext, day.group, active.map {
                        "${it.pairNumber} пара (${formatClock(it.startMinutes)}) · ${it.discipline}" +
                            if (it.room.isNotBlank()) " · ${it.room}" else ""
                    })
                }
            }
        } finally {
            MorningDigestScheduler.syncMorning(applicationContext, true, settings.morningDigestDays)
        }
        return Result.success()
    }

    private fun postMorningDigest(context: Context, group: String, lines: List<String>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ZifraNotificationChannels.ensureCreated(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(ZifraScheduleWidgetProvider.EXTRA_TARGET, "today")
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val inbox = NotificationCompat.InboxStyle().setBigContentTitle("Сегодня в расписании ($group)")
        lines.take(6).forEach { inbox.addLine(it) }
        val notification = NotificationCompat.Builder(context, ZifraNotificationChannels.CHANNEL_MORNING_DIGEST)
            .setSmallIcon(R.drawable.ic_stat_zifra)
            .setColor(ZifraNotificationChannels.BRAND_ACCENT_COLOR)
            .setContentTitle("Доброе утро · ${lines.size} пар")
            .setContentText(lines.first())
            .setStyle(inbox)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val NOTIFICATION_ID = 4285
    }
}

class WeeklyDigestWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? ZifraApplication ?: return Result.success()
        val container = app.container
        val settings = container.settingsStore.settings.first()
        val appDelivery = settings.deliveryMode != NotificationDeliveryMode.TELEGRAM_ONLY
        if (!settings.notifyWeeklyDigest || !appDelivery || settings.group.isBlank()) {
            return Result.success()
        }
        try {
            when (val res = container.profileBackendRepository.loadDigestSummary(settings.group, settings.subgroup)) {
                is ru.zifra42.app.core.data.BackendResult.Success -> {
                    val info = res.value
                    if (info.weekTotal > 0) {
                        val busy = info.busiestDay?.let { " · пик: $it (${info.busiestCount})" }.orEmpty()
                        PushNotificationDispatcher.post(
                            applicationContext,
                            PushEventRecord(
                                id = System.currentTimeMillis() / 1000L,
                                kind = "weekly",
                                title = "Сводка на неделю (${settings.group})",
                                body = "Всего пар: ${info.weekTotal}, учебных дней: ${info.studyDays}$busy",
                                deepLink = "week",
                            ),
                        )
                    }
                }
                else -> Unit
            }
        } finally {
            MorningDigestScheduler.syncWeekly(applicationContext, true)
        }
        return Result.success()
    }
}
