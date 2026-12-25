package ru.zifra42.app.core.notifications

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.first
import ru.zifra42.app.ZifraApplication
import ru.zifra42.app.core.security.accountWatermarkKey
import java.util.UUID

/**
 * Flavor-aware bridge for optional zero-notification push delivery (FCM in `official`,
 * pure FOSS fallback in `community`/`dev`).
 */
object PushTransportBridge {
    private const val PREFS_NAME = "zifra_push_device"
    private const val KEY_DEVICE_ID = "device_id"

    fun isFcmActive(context: Context): Boolean = FlavorPushTransport.isFcmActive(context)

    fun stableDeviceId(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_DEVICE_ID, null)?.trim()
        if (!existing.isNullOrEmpty()) return existing
        val created = UUID.randomUUID().toString()
        prefs.edit { putString(KEY_DEVICE_ID, created) }
        return created
    }

    suspend fun syncToken(
        context: Context,
        register: suspend (deviceId: String, token: String) -> Unit,
    ) {
        if (!isFcmActive(context)) return
        val token = FlavorPushTransport.fetchToken(context) ?: return
        if (token.isBlank()) return
        runCatching {
            register(stableDeviceId(context), token)
        }
    }

    suspend fun clearToken(
        context: Context,
        unregister: suspend (deviceId: String) -> Unit,
    ) {
        if (!isFcmActive(context)) return
        runCatching {
            unregister(stableDeviceId(context))
        }
    }

    suspend fun pullPendingOverTls(app: ZifraApplication) {
        val container = app.container
        val accountKey = container.authRepository.session.value.accountWatermarkKey()
        val lastId = runCatching {
            container.settingsStore.settings.first().lastPushEventIdFor(accountKey)
        }.getOrDefault(0L)
        val events = container.fetchPendingPushEvents(lastId)
        if (events.isEmpty()) return
        var maxId = lastId
        for (ev in events) {
            if (ev.id > lastId) {
                PushNotificationDispatcher.post(app.applicationContext, ev)
                if (ev.id > maxId) maxId = ev.id
            }
        }
        if (maxId > lastId) {
            runCatching { container.settingsStore.setLastPushEventId(maxId, accountKey) }
        }
    }
}
