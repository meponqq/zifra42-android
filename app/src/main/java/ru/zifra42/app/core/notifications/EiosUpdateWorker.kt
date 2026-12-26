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
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.MainActivity
import ru.zifra42.app.R
import ru.zifra42.app.ZifraApplication
import ru.zifra42.app.core.data.EiosLoadResult
import ru.zifra42.app.core.data.EiosSnapshot
import ru.zifra42.app.core.data.EiosTaskBucket
import ru.zifra42.app.core.data.LoadResult
import ru.zifra42.app.core.model.NotificationDeliveryMode
import ru.zifra42.app.core.security.accountWatermarkKey
import ru.zifra42.app.feature.widget.ZifraScheduleWidgetProvider
import ru.zifra42.app.mayReadScheduleGroup
import java.io.IOException
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

private val Context.eiosNotifDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zifra_eios_notif_v1",
)

// Previous versions used a device-wide baseline; seed v2 instead of diffing against it.
private val accountKeyPref = stringPreferencesKey("account_key_v2")
private val gradesKey = stringPreferencesKey("grade_keys_v2")
private val absenceKeysPref = stringPreferencesKey("absence_keys_v2")
private val deadlinesKey = stringPreferencesKey("deadline_ids_v2")
private val unreadKey = intPreferencesKey("total_unread_v2")

data class EiosFingerprint(
    val gradeKeys: Set<String>,
    val deadlineIds: Set<String>,
    val totalUnread: Int,
    val absenceKeys: Set<String> = emptySet(),
    val absenceBaselineSeeded: Boolean = true,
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

    data class NewAbsences(val count: Int, val firstSubject: String) : EiosNotice {
        override val summary: String = if (count == 1) {
            "Новый пропуск: $firstSubject"
        } else {
            "Новых пропусков: $count ($firstSubject и др.)"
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
    fun canSeedBaseline(snapshot: EiosSnapshot): Boolean =
        snapshot.linked && !snapshot.phoneOffline && snapshot.tasksAvailable && snapshot.chatAvailable

    fun resolvePreviousFingerprint(
        storedAccountKey: String?,
        currentAccountKey: String?,
        hasUnreadBaseline: Boolean,
        gradeKeysRaw: String?,
        deadlineIdsRaw: String?,
        totalUnread: Int,
        absenceKeysRaw: String? = null,
    ): EiosFingerprint? {
        if (!hasUnreadBaseline) return null
        if (storedAccountKey.isNullOrBlank() || currentAccountKey.isNullOrBlank()) return null
        if (storedAccountKey != currentAccountKey) return null
        return EiosFingerprint(
            gradeKeys = gradeKeysRaw.orEmpty().split('\n').filter(String::isNotBlank).toSet(),
            deadlineIds = deadlineIdsRaw.orEmpty().split('\n').filter(String::isNotBlank).toSet(),
            totalUnread = totalUnread,
            absenceKeys = absenceKeysRaw.orEmpty().split('\n').filter(String::isNotBlank).toSet(),
            absenceBaselineSeeded = absenceKeysRaw != null,
        )
    }

    fun fingerprint(snapshot: EiosSnapshot): EiosFingerprint {
        val gradeKeys = snapshot.grades.map { grade ->
            "${grade.subject}:${grade.history.size}:${grade.latest.orEmpty()}"
        }.toSet()
        val absenceKeys = buildSet {
            snapshot.grades.forEach { grade ->
                grade.marks.filter { it.absent }.forEachIndexed { idx, mark ->
                    val marker = mark.isoDate?.takeIf(String::isNotBlank)
                        ?: mark.dateRaw.takeIf(String::isNotBlank)
                        ?: "m$idx"
                    add("${grade.subject}:mark:$marker:${mark.note}")
                }
                if (grade.missedHours > 0) {
                    add("${grade.subject}:hours:${grade.missedHours}")
                }
            }
        }
        val deadlineIds = snapshot.tasks
            .filter { !it.completed && (it.bucket == EiosTaskBucket.SOON || it.bucket == EiosTaskBucket.OVERDUE) }
            .map { it.id }
            .toSet()
        val totalUnread = snapshot.threads.sumOf { it.unread.coerceAtLeast(0) }
        return EiosFingerprint(
            gradeKeys = gradeKeys,
            deadlineIds = deadlineIds,
            totalUnread = totalUnread,
            absenceKeys = absenceKeys,
            absenceBaselineSeeded = true,
        )
    }

    fun diff(
        previous: EiosFingerprint?,
        current: EiosSnapshot,
        includeMarks: Boolean = true,
        includeAbsences: Boolean = true,
        includeDeadlines: Boolean = true,
        includeChat: Boolean = true,
    ): List<EiosNotice> {
        if (!current.linked) return emptyList()
        val now = fingerprint(current)
        if (previous == null) return emptyList()

        val notices = mutableListOf<EiosNotice>()
        if (includeMarks) {
            val newGradeKeys = now.gradeKeys - previous.gradeKeys
            if (newGradeKeys.isNotEmpty()) {
                val firstSubject = newGradeKeys.first().substringBefore(':').ifBlank { "ЭИОС" }
                notices += EiosNotice.NewGrades(newGradeKeys.size, firstSubject)
            }
        }
        if (includeAbsences && previous.absenceBaselineSeeded) {
            val newAbsences = now.absenceKeys - previous.absenceKeys
            if (newAbsences.isNotEmpty()) {
                val subjectsWithMarks = newAbsences
                    .filter { it.contains(":mark:") }
                    .map { it.substringBefore(":mark:") }
                    .toSet()
                val effective = newAbsences.filterNot { entry ->
                    entry.contains(":hours:") && entry.substringBefore(":hours:") in subjectsWithMarks
                }
                val items = effective.ifEmpty { newAbsences.toList() }
                val firstSubject = items.first().substringBefore(':').ifBlank { "ЭИОС" }
                notices += EiosNotice.NewAbsences(items.size, firstSubject)
            }
        }
        if (includeDeadlines) {
            val newDeadlineIds = now.deadlineIds - previous.deadlineIds
            if (newDeadlineIds.isNotEmpty()) {
                val firstTitle = current.tasks.firstOrNull { it.id in newDeadlineIds }?.title ?: "Задание"
                notices += EiosNotice.NewDeadlines(newDeadlineIds.size, firstTitle)
            }
        }
        if (includeChat) {
            val unreadDelta = now.totalUnread - previous.totalUnread
            if (unreadDelta > 0) {
                notices += EiosNotice.UnreadMessages(unreadDelta)
            }
        }
        return notices
    }
}

object EiosUpdateScheduler {
    const val UNIQUE_WORK_NAME = "zifra_eios_updates_periodic"

    fun sync(context: Context, enabled: Boolean, intervalMinutes: Long = 30L) {
        val manager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            manager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<EiosUpdateWorker>(
            intervalMinutes.coerceAtLeast(15L),
            TimeUnit.MINUTES,
        )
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
    private val jsonParser = Json { ignoreUnknownKeys = true }

    override suspend fun doWork(): Result {
        val app = applicationContext as? ZifraApplication ?: return Result.success()
        val container = app.container
        val settings = container.settingsStore.settings.first()
        // Check for important app updates even when EIOS background polls are quiet.
        if (settings.autoUpdateEnabled && !(BuildConfig.DEBUG && settings.demoMode)) {
            val nowMs = System.currentTimeMillis()
            if (nowMs - settings.lastAutoUpdateCheckAtMs >= 6L * 3600L * 1000L) {
                container.settingsStore.setLastAutoUpdateCheckAtMs(nowMs)
                val check = runCatching {
                    container.appUpdater.checkLatestRelease(settings.updateChannel)
                }.getOrNull()
                if (check is ru.zifra42.app.core.update.UpdateCheckResult.UpdateAvailable &&
                    check.release.isImportant &&
                    check.release.tagName != settings.lastNotifiedUpdateTag
                ) {
                    container.settingsStore.setLastNotifiedUpdateTag(check.release.tagName)
                    ru.zifra42.app.core.update.AppUpdater.postImportantUpdateNotification(applicationContext, check.release)
                }
            }
        }
        val appDelivery = settings.deliveryMode != NotificationDeliveryMode.TELEGRAM_ONLY
        val wantsAny = settings.notifyChanges ||
            settings.notifyMarks ||
            settings.notifyAbsences ||
            settings.notifyDeadlines ||
            settings.notifyChat
        if (!appDelivery || !wantsAny || (BuildConfig.DEBUG && settings.demoMode)) {
            return Result.success()
        }

        val auth = container.authRepository
        val token = auth.ensureFreshSession()
            ?: auth.currentAccessToken()
            ?: auth.refreshAccessTokenSingleFlight(null)
            ?: return Result.success()

        // 1. Catch up any missed server push events first.
        val accountKey = auth.session.value.accountWatermarkKey()
        catchUpServerPush(app, token, accountKey, settings.lastPushEventIdFor(accountKey))
        if (auth.currentAccessToken() != token) return Result.success()

        // 2. Check today/tomorrow schedule diffs when notifyChanges is enabled.
        if (settings.notifyChanges && auth.session.value.mayReadScheduleGroup(settings.group)) {
            val today = ZonedDateTime.now(ZoneId.of("Asia/Novokuznetsk")).toLocalDate()
            for (date in listOf(today, today.plusDays(1))) {
                if (auth.currentAccessToken() != token) return Result.success()
                val previous = auth.withCurrentToken(token) {
                    if (auth.session.value.mayReadScheduleGroup(settings.group)) {
                        container.scheduleCache.getDay(settings.group, date, settings.subgroup)?.day
                    } else null
                }
                val res = container.remoteScheduleRepository.loadDay(settings.group, date, settings.subgroup, force = true)
                val current = (res as? LoadResult.Success)?.value ?: continue
                val diffs = ScheduleChangeDetector.diff(previous, current)
                if (diffs.isNotEmpty()) {
                    auth.withCurrentToken(token) {
                        if (auth.session.value.mayReadScheduleGroup(settings.group)) {
                            ScheduleChangeNotifier.notifyChanges(applicationContext, current, diffs)
                        }
                    }
                }
            }
        }

        // 3. Check EIOS updates filtered by user toggles.
        val wantsEios = settings.notifyMarks || settings.notifyAbsences || settings.notifyDeadlines || settings.notifyChat
        if (!wantsEios || auth.currentAccessToken() != token) return Result.success()

        val result = container.eiosRepository.loadSnapshot(force = false)
        val snapshot = when (result) {
            is EiosLoadResult.Success -> result.snapshot
            EiosLoadResult.NotAuthenticated -> return Result.success()
            is EiosLoadResult.Error -> return Result.retry()
        }
        if (!EiosUpdateDetector.canSeedBaseline(snapshot)) {
            // Partial snapshots must not replace the baseline with empty lists and then cause
            // false "new" notifications when unavailable endpoints recover.
            return Result.success()
        }

        auth.withCurrentToken(token) {
            val prefs = try {
                applicationContext.eiosNotifDataStore.data.first()
            } catch (_: IOException) {
                emptyPreferences()
            }
            val previous = EiosUpdateDetector.resolvePreviousFingerprint(
                storedAccountKey = prefs[accountKeyPref],
                currentAccountKey = accountKey,
                hasUnreadBaseline = prefs[unreadKey] != null,
                gradeKeysRaw = prefs[gradesKey],
                deadlineIdsRaw = prefs[deadlinesKey],
                totalUnread = prefs[unreadKey] ?: 0,
                absenceKeysRaw = prefs[absenceKeysPref],
            )

            val notices = EiosUpdateDetector.diff(
                previous = previous,
                current = snapshot,
                includeMarks = settings.notifyMarks,
                includeAbsences = settings.notifyAbsences,
                includeDeadlines = settings.notifyDeadlines,
                includeChat = settings.notifyChat,
            )
            val currentFp = EiosUpdateDetector.fingerprint(snapshot)
            applicationContext.eiosNotifDataStore.edit { store ->
                store[accountKeyPref] = accountKey.orEmpty()
                store[gradesKey] = currentFp.gradeKeys.joinToString("\n")
                store[absenceKeysPref] = currentFp.absenceKeys.joinToString("\n")
                store[deadlinesKey] = currentFp.deadlineIds.joinToString("\n")
                store[unreadKey] = currentFp.totalUnread
            }

            if (notices.isNotEmpty()) {
                postGroupedNotification(applicationContext, notices)
            }
        }
        return Result.success()
    }

    private suspend fun catchUpServerPush(app: ZifraApplication, token: String, accountKey: String?, lastId: Long) {
        val baseUrl = BuildConfig.API_BASE_URL.trimEnd('/')
        val req = Request.Builder()
            .url("$baseUrl/api/app-push/pending?after=$lastId")
            .header("X-Session-Token", token)
            .build()
        try {
            app.container.okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return
                val root = jsonParser.parseToJsonElement(resp.body.string()).jsonObject
                val events = root["events"]?.jsonArray.orEmpty()
                app.container.authRepository.withCurrentToken(token) {
                    val currentLastId = app.container.settingsStore.settings.first().lastPushEventIdFor(accountKey)
                    var maxId = currentLastId
                    events.forEach { elem ->
                        val parsed = PushNotificationDispatcher.parseEventObject(elem.jsonObject) ?: return@forEach
                        if (parsed.id > maxId) maxId = parsed.id
                        if (parsed.id > currentLastId) {
                            PushNotificationDispatcher.post(applicationContext, parsed)
                        }
                    }
                    val serverLast = root["last_id"]?.jsonPrimitive?.longOrNull ?: maxId
                    if (serverLast > currentLastId) {
                        app.container.settingsStore.setLastPushEventId(serverLast, accountKey)
                    }
                }
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Throwable) {
            // Silent catch-up retry on next cycle.
        }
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
            putExtra(ZifraScheduleWidgetProvider.EXTRA_TARGET, "eios")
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
        private const val NOTIFICATION_ID = 4291

        /** Called under the auth identity-transition lock, before a replacement is published. */
        internal suspend fun clearBaseline(context: Context) {
            context.eiosNotifDataStore.edit { it.clear() }
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}
