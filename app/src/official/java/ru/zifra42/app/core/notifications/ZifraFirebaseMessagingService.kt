package ru.zifra42.app.core.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import ru.zifra42.app.ZifraApplication

/**
 * Privacy-preserving FCM wake-up receiver (`official` flavor only).
 * Google carries only a data-only sync signal; real notification text is pulled
 * directly from the Zifra 42 server over TLS.
 */
class ZifraFirebaseMessagingService : FirebaseMessagingService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        val app = application as? ZifraApplication ?: return
        val deviceId = PushTransportBridge.stableDeviceId(this)
        serviceScope.launch {
            withTimeoutOrNull(15_000L) {
                runCatching {
                    app.container.authRepository.restoreSession()
                    app.container.registerFcmToken(deviceId, token)
                }
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val app = application as? ZifraApplication ?: return
        // Keep FCM's wake-lock alive on the worker thread until TLS pull completes in Doze.
        runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(15_000L) {
                runCatching {
                    app.container.authRepository.restoreSession()
                    PushTransportBridge.pullPendingOverTls(app)
                    // A data-only FCM wake is also a chance to revive the relay
                    // if the system stopped its foreground service in Doze.
                    DeviceTunnelController.syncFromStoredAuth(app)
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
