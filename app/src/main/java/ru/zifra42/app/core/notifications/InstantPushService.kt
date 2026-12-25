package ru.zifra42.app.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.Request
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.MainActivity
import ru.zifra42.app.R
import ru.zifra42.app.ZifraApplication
import ru.zifra42.app.core.security.accountWatermarkKey
import ru.zifra42.app.core.model.NotificationDeliveryMode
import ru.zifra42.app.core.security.AuthMethod
import ru.zifra42.app.feature.widget.ZifraScheduleWidgetProvider
import java.io.IOException
import java.util.concurrent.TimeUnit

data class PushEventRecord(
    val id: Long,
    val kind: String,
    val title: String,
    val body: String,
    val deepLink: String?,
)

object PushNotificationDispatcher {
    private val jsonParser = Json { ignoreUnknownKeys = true }

    fun parseEventJson(raw: String): PushEventRecord? {
        val obj = runCatching { jsonParser.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return null
        return parseEventObject(obj)
    }

    fun parseEventObject(obj: JsonObject): PushEventRecord? {
        val id = obj["id"]?.jsonPrimitive?.longOrNull ?: return null
        val kind = obj["kind"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "info" }
        val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "Цифра 42" }
        val body = obj["body"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val deepLink = obj["deep_link"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf(String::isNotBlank)
        return PushEventRecord(id = id, kind = kind, title = title, body = body, deepLink = deepLink)
    }

    fun channelFor(kind: String): String = when (kind) {
        "changes" -> ZifraNotificationChannels.CHANNEL_CHANGES
        "morning", "digest", "weekly" -> ZifraNotificationChannels.CHANNEL_MORNING_DIGEST
        "before_pair", "reminder", "test" -> ZifraNotificationChannels.CHANNEL_REMINDERS
        "marks", "assignments", "deadlines", "chat" -> ZifraNotificationChannels.CHANNEL_DEADLINES
        "news", "updates" -> ZifraNotificationChannels.CHANNEL_NEWS
        else -> ZifraNotificationChannels.CHANNEL_MORNING_DIGEST
    }

    fun priorityFor(kind: String): Int = when (kind) {
        "changes", "before_pair", "reminder", "test" -> NotificationCompat.PRIORITY_HIGH
        else -> NotificationCompat.PRIORITY_DEFAULT
    }

    fun defaultTargetFor(kind: String): String = when (kind) {
        "marks", "assignments", "deadlines", "chat" -> "eios"
        "news", "updates" -> "profile"
        else -> "today"
    }

    fun post(context: Context, event: PushEventRecord) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ZifraNotificationChannels.ensureCreated(context)
        val target = event.deepLink ?: defaultTargetFor(event.kind)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(ZifraScheduleWidgetProvider.EXTRA_TARGET, target)
        }
        val notifId = 5000 + ((event.id % 1000L).toInt().coerceAtLeast(0))
        val contentIntent = PendingIntent.getActivity(
            context,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, channelFor(event.kind))
            .setSmallIcon(R.drawable.ic_stat_zifra)
            .setColor(ZifraNotificationChannels.BRAND_ACCENT_COLOR)
            .setContentTitle(event.title)
            .setContentText(event.body.ifBlank { "Откройте Цифра 42, чтобы посмотреть подробности." })
            .setStyle(NotificationCompat.BigTextStyle().bigText(event.body))
            .setPriority(priorityFor(event.kind))
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        NotificationManagerCompat.from(context).notify(notifId, notification)
    }
}

object InstantPushController {
    @Volatile
    private var runningRequested = false

    fun sync(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        if (!enabled) {
            if (runningRequested) {
                runningRequested = false
                runCatching {
                    appContext.stopService(Intent(appContext, InstantPushService::class.java))
                }
            }
            return
        }
        val intent = Intent(appContext, InstantPushService::class.java)
        try {
            ContextCompat.startForegroundService(appContext, intent)
            runningRequested = true
        } catch (_: SecurityException) {
            runningRequested = false
        } catch (_: IllegalStateException) {
            // Also covers ForegroundServiceStartNotAllowedException on API 31+.
            runningRequested = false
        }
    }
}

/**
 * Keeps a single low-overhead SSE connection to `/api/app-push/stream` for
 * sub-second delivery of schedule changes, digests, marks, and assignments
 * without relying on third-party push relays.
 */
class InstantPushService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var streamJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ZifraNotificationChannels.ensureCreated(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!startSilentForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (streamJob?.isActive != true) {
            streamJob = serviceScope.launch { runStreamLoop() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        streamJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startSilentForeground(): Boolean {
        val openIntent = PendingIntent.getActivity(
            this,
            SERVICE_NOTIF_ID,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, ZifraNotificationChannels.CHANNEL_PUSH_SERVICE)
            .setSmallIcon(R.drawable.ic_stat_zifra)
            .setContentTitle("Фоновая доставка")
            .setContentText("Мгновенные уведомления активны")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_DEFERRED)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setContentIntent(openIntent)
            .build()
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(SERVICE_NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            } else {
                startForeground(SERVICE_NOTIF_ID, notification)
            }
            true
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            // Also covers ForegroundServiceStartNotAllowedException on API 31+.
            false
        }
    }

    private suspend fun runStreamLoop() {
        val app = application as? ZifraApplication ?: return
        consumePushStream(
            app = app,
            shouldContinue = { serviceScope.isActive },
            checkSettingsAllowed = { settings ->
                settings.instantPushEnabled &&
                    settings.deliveryMode != NotificationDeliveryMode.TELEGRAM_ONLY &&
                    !(BuildConfig.DEBUG && settings.demoMode)
            },
            onStopped = { stopSelf() },
        )
    }

    companion object {
        private const val SERVICE_NOTIF_ID = 4201
    }
}

/**
 * Shared low-overhead SSE consumer used both by [InstantPushService] (background FGS)
 * and by in-process foreground monitoring (zero persistent shade notification).
 */
internal suspend fun consumePushStream(
    app: ZifraApplication,
    shouldContinue: () -> Boolean,
    checkSettingsAllowed: (ru.zifra42.app.core.model.UserSettings) -> Boolean,
    onStopped: () -> Unit = {},
) {
    val container = app.container
    val sseClient = container.okHttpClient.newBuilder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()
    val backoffSteps = longArrayOf(3_000L, 10_000L, 30_000L, 60_000L)
    var attempt = 0

    while (shouldContinue()) {
        val settings = container.settingsStore.settings.first()
        if (!checkSettingsAllowed(settings)) {
            onStopped()
            return
        }
        val token = container.authRepository.currentAccessToken()
            ?: container.authRepository.refreshAccessTokenSingleFlight(null)
        if (token.isNullOrBlank()) {
            delay(15_000L)
            continue
        }
        val baseUrl = BuildConfig.API_BASE_URL.trimEnd('/')
        val accountKey = container.authRepository.session.value.accountWatermarkKey()
        val lastId = settings.lastPushEventIdFor(accountKey)
        val req = Request.Builder()
            .url("$baseUrl/api/app-push/stream?after=$lastId")
            .header("Accept", "text/event-stream")
            .header("X-Session-Token", token)
            .header("Last-Event-ID", lastId.toString())
            .build()

        var gotUnauthorized = false
        val call = sseClient.newCall(req)
        val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
            if (cause != null) call.cancel()
        }
        try {
            call.execute().use { resp ->
                if (resp.code == 401 || resp.code == 403) {
                    gotUnauthorized = true
                    return@use
                }
                if (!resp.isSuccessful) {
                    return@use
                }
                attempt = 0
                val source = resp.body.source()
                var currentEvent = ""
                val dataBuf = StringBuilder()
                while (shouldContinue() &&
                    container.authRepository.currentAccessToken() == token && !source.exhausted()
                ) {
                    val line = source.readUtf8Line() ?: break
                    when {
                        line.isEmpty() -> {
                            if (currentEvent == "push" && dataBuf.isNotEmpty()) {
                                val ev = PushNotificationDispatcher.parseEventJson(dataBuf.toString())
                                if (ev != null) {
                                    // A session switch may happen while the SSE socket is reading.
                                    // Keep the watermark and notification publication in the same
                                    // local, identity-guarded operation. A stale stream must reconnect.
                                    val current = container.authRepository.withCurrentToken(token) {
                                        val activeAccountKey = container.authRepository.session.value.accountWatermarkKey()
                                        if (ev.id > container.settingsStore.settings.first().lastPushEventIdFor(activeAccountKey)) {
                                            container.settingsStore.setLastPushEventId(ev.id, activeAccountKey)
                                            PushNotificationDispatcher.post(app.applicationContext, ev)
                                        }
                                        true
                                    }
                                    if (current != true) return@use
                                }
                            }
                            currentEvent = ""
                            dataBuf.setLength(0)
                        }
                        line.startsWith(":") -> Unit
                        line.startsWith("event:") -> currentEvent = line.removePrefix("event:").trim()
                        line.startsWith("data:") -> {
                            if (dataBuf.isNotEmpty()) dataBuf.append('\n')
                            dataBuf.append(line.removePrefix("data:").trim())
                        }
                    }
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: IOException) {
            // Transient network drop; reconnect with bounded backoff.
        } catch (_: Throwable) {
            // Keep stream alive cleanly on malformed frames.
        } finally {
            cancelHandle?.dispose()
            call.cancel()
        }

        if (gotUnauthorized) {
            container.authRepository.refreshAccessTokenSingleFlight(token)
        }
        val waitMs = backoffSteps[attempt.coerceAtMost(backoffSteps.lastIndex)]
        attempt = (attempt + 1).coerceAtMost(backoffSteps.lastIndex)
        delay(waitMs)
    }
}

/**
 * Keeps SSE push delivery active in-process while the app is open, without
 * displaying a persistent foreground service notification in the shade.
 */
object ForegroundPushMonitor {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    fun sync(context: Context, enabled: Boolean) {
        if (!enabled) {
            job?.cancel()
            job = null
            return
        }
        if (job?.isActive == true) return
        val app = context.applicationContext as? ZifraApplication ?: return
        job = scope.launch {
            consumePushStream(
                app = app,
                shouldContinue = { job?.isActive == true },
                checkSettingsAllowed = { settings ->
                    settings.deliveryMode != NotificationDeliveryMode.TELEGRAM_ONLY &&
                        !(BuildConfig.DEBUG && settings.demoMode)
                },
            )
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val app = context.applicationContext as? ZifraApplication ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.authRepository.restoreSession()
                val settings = app.container.settingsStore.settings.first()
                val session = app.container.authRepository.session.value
                val authed = session.isAuthenticated && session.method != AuthMethod.DEMO
                // Restore the phone-egress foreground service after reboot or
                // package update when the user has it enabled.
                DeviceTunnelController.syncFromStoredAuth(context)
                val appDelivery = settings.deliveryMode != NotificationDeliveryMode.TELEGRAM_ONLY
                MorningDigestScheduler.syncMorning(
                    context = context,
                    enabled = settings.notifyMorningDigest && appDelivery && settings.group.isNotBlank(),
                    digestDays = settings.morningDigestDays,
                )
                MorningDigestScheduler.syncWeekly(
                    context = context,
                    enabled = settings.notifyWeeklyDigest && appDelivery && settings.group.isNotBlank(),
                )
                val fcmActive = PushTransportBridge.isFcmActive(context)
                EiosUpdateScheduler.sync(
                    context = context,
                    enabled = authed && appDelivery && (
                        settings.notifyChanges || settings.notifyMarks || settings.notifyDeadlines || settings.notifyChat
                        ),
                    intervalMinutes = when {
                        fcmActive -> 180L
                        settings.instantPushEnabled -> 30L
                        else -> 15L
                    },
                )
                if (authed && appDelivery && fcmActive) {
                    InstantPushController.sync(context = context, enabled = false)
                    PushTransportBridge.syncToken(context) { id, tok ->
                        app.container.registerFcmToken(id, tok)
                    }
                } else {
                    InstantPushController.sync(
                        context = context,
                        enabled = authed && appDelivery && settings.instantPushEnabled,
                    )
                }
            } finally {
                pending.finish()
            }
        }
    }
}
