package ru.zifra42.app.core.notifications

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.MainActivity
import ru.zifra42.app.R
import ru.zifra42.app.ZifraApplication
import ru.zifra42.app.core.security.AuthMethod
import java.io.IOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Security guard for phone-as-egress connections: permits only port 443 to
 * allowlisted college/API domains resolving solely to publicly routable IPs.
 */
internal object DeviceTunnelGuard {
    const val MAX_STREAMS = 48
    const val MAX_REPLY_QUEUE = 256

    private val ipLiteralRegex = Regex("^[0-9.]+$")

    fun isAllowedPort(port: Int): Boolean = port == 443

    fun isAllowedHost(host: String, apiHost: String?): Boolean {
        val clean = host.trim().trimEnd('.').lowercase(Locale.US)
        if (clean.isEmpty() || clean.length > 253) return false
        if (clean.any { it.isWhitespace() || it == '/' || it == '\\' || it == '@' || it == ':' }) return false
        if (ipLiteralRegex.matches(clean) || clean.contains('[')) return false
        val normalizedApi = apiHost?.trim()?.trimEnd('.')?.lowercase(Locale.US)?.takeIf(String::isNotBlank)
        if (normalizedApi != null && clean == normalizedApi) return true
        return clean == "j.zifra42.ru" ||
            clean == "eios.zifra42.ru" ||
            clean.endsWith(".zifra42.ru") ||
            clean == "challenges.cloudflare.com" ||
            clean.endsWith(".cloudflare.com")
    }

    fun isPublicRoutableAddress(addr: InetAddress): Boolean {
        if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress ||
            addr.isSiteLocalAddress || addr.isMulticastAddress
        ) {
            return false
        }
        return when (addr) {
            is Inet4Address -> {
                val b = addr.address
                val b0 = b[0].toInt() and 0xFF
                val b1 = b[1].toInt() and 0xFF
                val b2 = b[2].toInt() and 0xFF
                when {
                    b0 == 0 -> false // 0.0.0.0/8
                    b0 == 100 && (b1 and 0xC0) == 64 -> false // CGNAT 100.64.0.0/10
                    b0 == 169 && b1 == 254 -> false // link-local 169.254.0.0/16
                    b0 == 192 && b1 == 0 && b2 == 0 -> false // IETF protocol 192.0.0.0/24
                    b0 == 198 && (b1 == 18 || b1 == 19) -> false // benchmarking 198.18.0.0/15
                    b0 >= 240 -> false // reserved / broadcast
                    else -> true
                }
            }
            is Inet6Address -> {
                val b = addr.address
                val b0 = b[0].toInt() and 0xFF
                // ULA fc00::/7
                if ((b0 and 0xFE) == 0xFC) return false
                // IPv4-mapped IPv6 ::ffff:a.b.c.d
                val isV4Mapped = (0..9).all { b[it].toInt() == 0 } &&
                    (b[10].toInt() and 0xFF) == 0xFF &&
                    (b[11].toInt() and 0xFF) == 0xFF
                if (isV4Mapped) {
                    val v4 = InetAddress.getByAddress(b.copyOfRange(12, 16))
                    return isPublicRoutableAddress(v4)
                }
                true
            }
            else -> false
        }
    }
}

class PreloginTunnelHandle(
    val ticket: String,
    private val closeFn: () -> Unit,
) {
    fun close() = closeFn()
}

/**
 * Shared HTTP-CONNECT relay engine used by both the persistent foreground
 * [DeviceTunnelService] and the short-lived pre-EIOS login relay.
 */
internal class TunnelRelayEngine(
    private val baseUrl: String,
    okHttpClient: OkHttpClient,
    private val scope: CoroutineScope,
    private val authHeaderName: String,
    private val authHeaderProvider: suspend () -> String?,
    private val pollPath: String,
    private val replyPath: String,
    private val onRefreshUnauthorized: (suspend (String) -> Unit)? = null,
    private val onDisabled: () -> Unit = {},
) {
    // Dedicated dispatcher + pool so UI/EIOS API calls waiting on the server
    // can never starve `/poll` or `/reply` inside OkHttp's per-host limit.
    private val client: OkHttpClient = okHttpClient.newBuilder()
        .dispatcher(Dispatcher().apply {
            maxRequests = 64
            maxRequestsPerHost = 32
        })
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()
    private val replyQueue = LinkedBlockingQueue<JsonObject>(DeviceTunnelGuard.MAX_REPLY_QUEUE)
    private val streams = ConcurrentHashMap<Long, TunnelStream>()

    @Volatile
    private var running = true

    @Volatile
    private var currentPollCall: Call? = null

    private var mainJob: Job? = null

    private class TunnelStream(val socket: Socket) {
        val output = socket.getOutputStream()
    }

    fun start() {
        if (mainJob?.isActive == true) return
        mainJob = scope.launch { runLoop() }
    }

    fun cancelCurrentPoll() {
        runCatching { currentPollCall?.cancel() }
    }

    fun stop() {
        running = false
        cancelCurrentPoll()
        streams.values.forEach { runCatching { it.socket.close() } }
        streams.clear()
        mainJob?.cancel()
    }

    private fun jsonMedia() = "application/json".toMediaType()

    private fun enqueueReply(reply: JsonObject, streamId: Long? = null, waitForSpace: Boolean = false) {
        val queued = if (waitForSpace) {
            runCatching { replyQueue.offer(reply, 10, TimeUnit.SECONDS) }.getOrDefault(false)
        } else {
            replyQueue.offer(reply)
        }
        if (!queued && streamId != null) {
            closeStream(streamId)
        }
    }

    private suspend fun runLoop() {
        val senderJob = scope.launch { sendReplies() }
        try {
            while (running && scope.isActive) {
                val credential = authHeaderProvider()
                if (credential.isNullOrBlank()) {
                    delay(8_000)
                    continue
                }
                val request = Request.Builder()
                    .url("$baseUrl$pollPath")
                    .header(authHeaderName, credential)
                    .post("{}".toRequestBody(jsonMedia()))
                    .build()
                val call = client.newCall(request)
                currentPollCall = call
                try {
                    call.execute().use { response ->
                        val body = response.body.string()
                        when {
                            response.code == 401 -> {
                                onRefreshUnauthorized?.invoke(credential)
                                delay(1_000)
                            }
                            response.code == 409 -> {
                                if (DeviceTunnelProtocol.errorCode(body) == "phone_egress_disabled") {
                                    onDisabled()
                                    return
                                }
                                delay(30_000)
                            }
                            !response.isSuccessful -> delay(3_000)
                            else -> {
                                for (event in DeviceTunnelProtocol.parseEvents(body)) {
                                    handleEvent(event)
                                }
                            }
                        }
                    }
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: IOException) {
                    delay(2_000)
                } catch (_: Exception) {
                    delay(2_000)
                } finally {
                    if (currentPollCall === call) currentPollCall = null
                }
            }
        } finally {
            senderJob.cancel()
        }
    }

    private suspend fun sendReplies() {
        while (running && scope.isActive) {
            val first = runCatching { replyQueue.poll(500, TimeUnit.MILLISECONDS) }.getOrNull()
                ?: continue
            val body = DeviceTunnelProtocol.buildReplyBatch(first) { replyQueue.poll() }
            val credential = authHeaderProvider() ?: continue
            val request = Request.Builder()
                .url("$baseUrl$replyPath")
                .header(authHeaderName, credential)
                .post(body.toRequestBody(jsonMedia()))
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) delay(300)
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // Keep the queue moving; the next reply batch carries fresh state.
            }
        }
    }

    private fun handleEvent(event: TunnelEvent) {
        when (event.kind) {
            "connect" -> {
                if (event.host.isBlank() || event.port !in 1..65535) {
                    connectFailed(event.id, "bad_target")
                    return
                }
                scope.launch { openConnection(event.id, event.host, event.port) }
            }
            "data" -> {
                val stream = streams[event.id] ?: return
                val bytes = DeviceTunnelProtocol.decodeData(event.data) ?: return
                runCatching {
                    stream.output.write(bytes)
                    stream.output.flush()
                }.onFailure {
                    closeStream(event.id)
                }
            }
            "close" -> closeStream(event.id)
        }
    }

    private fun openConnection(id: Long, host: String, port: Int) {
        if (streams.size >= DeviceTunnelGuard.MAX_STREAMS) {
            connectFailed(id, "too_many_streams")
            return
        }
        val apiHost = BuildConfig.API_BASE_URL.toHttpUrlOrNull()?.host
        if (!DeviceTunnelGuard.isAllowedPort(port) || !DeviceTunnelGuard.isAllowedHost(host, apiHost)) {
            connectFailed(id, "blocked_target")
            return
        }
        try {
            val resolved = InetAddress.getAllByName(host)
            if (resolved.isEmpty() || resolved.any { !DeviceTunnelGuard.isPublicRoutableAddress(it) }) {
                connectFailed(id, "blocked_address")
                return
            }
            val candidates = resolved.sortedBy { if (it is Inet4Address) 0 else 1 }.take(3)
            var connectedSocket: Socket? = null
            var lastError: Exception? = null
            for (addr in candidates) {
                val candidate = Socket()
                try {
                    candidate.connect(InetSocketAddress(addr, port), 12_000)
                    candidate.tcpNoDelay = true
                    connectedSocket = candidate
                    break
                } catch (error: Exception) {
                    lastError = error
                    runCatching { candidate.close() }
                }
            }
            val socket = connectedSocket ?: throw (lastError ?: IOException("connect_failed"))
            streams[id] = TunnelStream(socket)
            enqueueReply(DeviceTunnelProtocol.reply("connected", id), id)
            scope.launch { readLoop(id, socket) }
        } catch (error: Exception) {
            connectFailed(id, error.javaClass.simpleName)
        }
    }

    private fun connectFailed(id: Long, reason: String) {
        enqueueReply(
            DeviceTunnelProtocol.reply(
                kind = "connect_error",
                id = id,
                error = reason.take(64),
            ),
        )
    }

    private fun readLoop(id: Long, socket: Socket) {
        val buffer = ByteArray(16 * 1024)
        try {
            val input = socket.getInputStream()
            while (running) {
                val read = input.read(buffer)
                if (read <= 0) break
                enqueueReply(
                    DeviceTunnelProtocol.reply(
                        kind = "data",
                        id = id,
                        data = DeviceTunnelProtocol.encodeData(buffer, read),
                    ),
                    streamId = id,
                    waitForSpace = true,
                )
            }
        } catch (_: Exception) {
            // Socket closed by server/network: report and clean up.
        } finally {
            streams.remove(id)
            runCatching { socket.close() }
            enqueueReply(DeviceTunnelProtocol.reply("closed", id))
        }
    }

    private fun closeStream(id: Long) {
        val stream = streams.remove(id) ?: return
        runCatching { stream.socket.close() }
    }
}

/**
 * Keeps the phone as the EIOS egress for this account.
 *
 * The server long-polls `/api/device-tunnel/poll`, asks the phone to open TCP
 * connections and relays HTTP bytes. Every EIOS request for the account (data,
 * chat, schedule, background notification polling, re-login) therefore leaves
 * through this phone's IP instead of the server pool. If the phone is offline
 * the server refuses to fall back to the pool.
 */
object DeviceTunnelController {
    fun sync(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        if (!enabled) {
            runCatching {
                appContext.stopService(Intent(appContext, DeviceTunnelService::class.java))
            }
            return
        }
        val intent = Intent(appContext, DeviceTunnelService::class.java)
        try {
            ContextCompat.startForegroundService(appContext, intent)
        } catch (_: SecurityException) {
            // No notification permission / background FGS restriction: the UI
            // will report the phone offline and the next app foreground retries.
        } catch (_: IllegalStateException) {
            // Same as above; never crash a receiver or the UI over a denied start.
        }
    }

    /** Used by BootCompletedReceiver and FCM wake to restore the relay headlessly. */
    suspend fun syncFromStoredAuth(context: Context) {
        val app = context.applicationContext as? ZifraApplication ?: return
        val session = app.container.authRepository.session.value
        val authed = session.isAuthenticated && session.method != AuthMethod.DEMO
        sync(context, authed)
    }

    /**
     * Opens a short-lived pre-EIOS tunnel so even the very first EIOS login
     * without an existing Telegram session leaves through the phone's IP.
     */
    suspend fun startPreloginTunnel(okHttpClient: OkHttpClient): PreloginTunnelHandle? =
        withContext(Dispatchers.IO) {
            val base = BuildConfig.API_BASE_URL.trimEnd('/')
            val req = Request.Builder()
                .url("$base/api/device-tunnel/prelogin/ticket")
                .post("{}".toRequestBody("application/json".toMediaType()))
                .build()
            val ticket = runCatching {
                okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        android.util.Log.w("DeviceTunnel", "prelogin ticket failed: HTTP ${resp.code}")
                        return@use null
                    }
                    val body = resp.body.string()
                    Json.parseToJsonElement(body).jsonObject["ticket"]?.jsonPrimitive?.content
                        ?.trim()?.takeIf { it.isNotEmpty() }
                }
            }.onFailure { err ->
                android.util.Log.w("DeviceTunnel", "prelogin ticket error: ${err.javaClass.simpleName}")
            }.getOrNull() ?: return@withContext null

            val relayScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            val engine = TunnelRelayEngine(
                baseUrl = base,
                okHttpClient = okHttpClient,
                scope = relayScope,
                authHeaderName = "X-Tunnel-Ticket",
                authHeaderProvider = { ticket },
                pollPath = "/api/device-tunnel/prelogin/poll",
                replyPath = "/api/device-tunnel/prelogin/reply",
            )
            engine.start()
            delay(350)
            PreloginTunnelHandle(ticket) {
                engine.stop()
                relayScope.cancel()
            }
        }
}

class DeviceTunnelService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var engine: TunnelRelayEngine? = null

    private var connectivityManager: ConnectivityManager? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            // Drop a long-poll stuck on the old network so the next loop starts
            // immediately over the new route instead of waiting for its timeout.
            engine?.cancelCurrentPoll()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ZifraNotificationChannels.ensureCreated(this)
        connectivityManager = runCatching { getSystemService(ConnectivityManager::class.java) }.getOrNull()
        runCatching { connectivityManager?.registerDefaultNetworkCallback(networkCallback) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!startForegroundNotification()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (engine == null) {
            val app = application as? ZifraApplication
            if (app == null) {
                stopSelf()
                return START_NOT_STICKY
            }
            val base = BuildConfig.API_BASE_URL.trimEnd('/')
            engine = TunnelRelayEngine(
                baseUrl = base,
                okHttpClient = app.container.okHttpClient,
                scope = serviceScope,
                authHeaderName = "X-Session-Token",
                authHeaderProvider = {
                    app.container.authRepository.currentAccessToken()
                        ?: app.container.authRepository.refreshAccessTokenSingleFlight(null)
                },
                pollPath = "/api/device-tunnel/poll",
                replyPath = "/api/device-tunnel/reply",
                onRefreshUnauthorized = { stale ->
                    app.container.authRepository.refreshAccessTokenSingleFlight(stale)
                },
                onDisabled = { stopSelf() },
            ).also { it.start() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
        engine?.stop()
        engine = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundNotification(): Boolean {
        val openIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, ZifraNotificationChannels.CHANNEL_PUSH_SERVICE)
            .setSmallIcon(R.drawable.ic_stat_zifra)
            .setContentTitle("Связь с ЭИОС через этот телефон")
            .setContentText("Запросы и уведомления идут с вашего IP")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_DEFERRED)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setContentIntent(openIntent)
            .build()
        return try {
            when {
                // dataSync is capped to 6 hours per day on Android 15+. A
                // user-visible, explicitly enabled relay must stay connected
                // through the night, so API 34+ uses the special-use type.
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                    )
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                    )
                }
                else -> startForeground(NOTIFICATION_ID, notification)
            }
            true
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 4202
    }
}
