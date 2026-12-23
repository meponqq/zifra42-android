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
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.MainActivity
import ru.zifra42.app.R
import ru.zifra42.app.ZifraApplication
import ru.zifra42.app.core.data.EiosLoadResult
import ru.zifra42.app.core.data.EiosSnapshot
import ru.zifra42.app.core.data.EiosTaskBucket
import java.io.IOException
import java.util.concurrent.TimeUnit

private val Context.eiosNotifDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zifra_eios_notif_v1",
)

data class EiosFingerprint(
    val gradeKeys: Set<String>,
    val deadlineIds: Set<String>,
    val totalUnread: Int,
)

sealed interface EiosNotice {
    val summary: String

    data class NewGrades(val count: Int, val firstSubject: String) : EiosNotice {
        override val summary: String = if (count == 1) {
            "Новая оценка: $firstSubject"
        } else {
            "Новых оценок: $count ($firstSubject и др.)"
        }
    }

    data class NewDeadlines(val count: Int, val firstTitle: String) : EiosNotice {
        override val summary: String = if (count == 1) {
            "Новое задание: $firstTitle"
        } else {
            "Новых заданий: $count ($firstTitle и др.)"
        }
    }

    data class UnreadMessages(val delta: Int) : EiosNotice {
        override val summary: String = "Новых сообщений в чате ЭИОС: $delta"
    }
}

/**
 * Pure diff engine comparing previous and current EIOS snapshots.
 * Returns empty list when [previous] is null so first sync seeds baseline without spam.
 */
object EiosUpdateDetector {
    fun fingerprint(snapshot: EiosSnapshot): EiosFingerprint {
        val gradeKeys = snapshot.grades.map { grade ->
            "${grade.subject}:${grade.history.size}:${grade.latest.orEmpty()}"
        }.toSet()
        val deadlineIds = snapshot.tasks
            .filter { !it.completed && (it.bucket == EiosTaskBucket.SOON || it.bucket == EiosTaskBucket.OVERDUE) }
            .map { it.id }
            .toSet()
        val totalUnread = snapshot.threads.sumOf { it.unread.coerceAtLeast(0) }
        return EiosFingerprint(
            gradeKeys = gradeKeys,
            deadlineIds = deadlineIds,
            totalUnread = totalUnread,
        )
    }

    fun diff(previous: EiosFingerprint?, current: EiosSnapshot): List<EiosNotice> {
        if (!current.linked) return emptyList()
        val now = fingerprint(current)
        if (previous == null) return emptyList()

        val notices = mutableListOf<EiosNotice>()
        val newGradeKeys = now.gradeKeys - previous.gradeKeys
        if (newGradeKeys.isNotEmpty()) {
            val firstSubject = newGradeKeys.first().substringBefore(':').ifBlank { "ЭИОС" }
            notices += EiosNotice.NewGrades(newGradeKeys.size, firstSubject)
        }
        val newDeadlineIds = now.deadlineIds - previous.deadlineIds
        if (newDeadlineIds.isNotEmpty()) {
            val firstTitle = current.tasks.firstOrNull { it.id in newDeadlineIds }?.title ?: "Задание"
            notices += EiosNotice.NewDeadlines(newDeadlineIds.size, firstTitle)
        }
        val unreadDelta = now.totalUnread - previous.totalUnread
        if (unreadDelta > 0) {
            notices += EiosNotice.UnreadMessages(unreadDelta)
        }
        return notices
    }
}

object EiosUpdateScheduler {
    const val UNIQUE_WORK_NAME = "zifra_eios_updates_periodic"

    fun sync(context: Context, enabled: Boolean) {
        val manager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            manager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<EiosUpdateWorker>(60, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        manager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
}

class EiosUpdateWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    private val gradesKey = stringPreferencesKey("grade_keys")
    private val deadlinesKey = stringPreferencesKey("deadline_ids")
    private val unreadKey = intPreferencesKey("total_unread")

    override suspend fun doWork(): Result {
        val app = applicationContext as? ZifraApplication ?: return Result.success()
        val container = app.container
        val settings = container.settingsStore.settings.first()
        if (!settings.notifyDeadlines || (BuildConfig.DEBUG && settings.demoMode)) {
            return Result.success()
        }
        if (container.authRepository.currentAccessToken().isNullOrBlank()) {
            container.authRepository.refreshAccessTokenSingleFlight(null)
        }
        val result = container.eiosRepository.loadSnapshot(force = false)
        val snapshot = when (result) {
            is EiosLoadResult.Success -> result.snapshot
            EiosLoadResult.NotAuthenticated -> return Result.success()
            is EiosLoadResult.Error -> return Result.retry()
        }
        if (!snapshot.linked) return Result.success()

        val prefs = try {
            applicationContext.eiosNotifDataStore.data.first()
        } catch (_: IOException) {
            emptyPreferences()
        }
        val hasBaseline = prefs[unreadKey] != null
        val previous = if (hasBaseline) {
            EiosFingerprint(
                gradeKeys = prefs[gradesKey].orEmpty().split('\n').filter(String::isNotBlank).toSet(),
                deadlineIds = prefs[deadlinesKey].orEmpty().split('\n').filter(String::isNotBlank).toSet(),
                totalUnread = prefs[unreadKey] ?: 0,
            )
        } else {
            null
        }

        val notices = EiosUpdateDetector.diff(previous, snapshot)
        val currentFp = EiosUpdateDetector.fingerprint(snapshot)
        applicationContext.eiosNotifDataStore.edit { store ->
            store[gradesKey] = currentFp.gradeKeys.joinToString("\n")
            store[deadlinesKey] = currentFp.deadlineIds.joinToString("\n")
            store[unreadKey] = currentFp.totalUnread
        }

        if (notices.isNotEmpty()) {
            postGroupedNotification(applicationContext, notices)
        }
        return Result.success()
    }

    private fun postGroupedNotification(context: Context, notices: List<EiosNotice>) {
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
        val inbox = NotificationCompat.InboxStyle().setBigContentTitle("Обновления ЭИОС")
        notices.take(5).forEach { inbox.addLine(it.summary) }
        val notification = NotificationCompat.Builder(context, ZifraNotificationChannels.CHANNEL_DEADLINES)
            .setSmallIcon(R.drawable.ic_stat_zifra)
            .setColor(ZifraNotificationChannels.BRAND_ACCENT_COLOR)
            .setContentTitle(if (notices.size == 1) "Обновление в ЭИОС" else "Обновлений в ЭИОС: ${notices.size}")
            .setContentText(notices.first().summary)
            .setStyle(inbox)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val NOTIFICATION_ID = 4290
    }
}
