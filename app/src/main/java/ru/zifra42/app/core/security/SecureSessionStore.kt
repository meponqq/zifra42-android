package ru.zifra42.app.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zifra_auth_v1",
)

enum class AuthMethod {
    TELEGRAM_BOT,
    EIOS,
    DEMO,
}

/**
 * Активная сессия приложения. Access token живёт только в памяти; на диске
 * сохраняется лишь зашифрованный refresh token и несекретная метаинформация.
 */
data class AuthSession(
    val isAuthenticated: Boolean = false,
    val method: AuthMethod? = null,
    val displayName: String = "",
    val eiosLogin: String? = null,
    val telegramUsername: String? = null,
    val deviceId: String? = null,
    val eiosLinked: Boolean = false,
    val telegramLinked: Boolean = false,
    val accessToken: String? = null,
    val group: String? = null,
    val isAdmin: Boolean = false,
    val groupLocked: Boolean = false,
    val eiosSessionExpiresAt: Long? = null,
)

/**
 * Stable non-PII SHA-256 key identifying the signed-in account for local
 * notification watermarks. Returns `null` for guest/demo sessions.
 */
fun AuthSession.accountWatermarkKey(): String? {
    if (!isAuthenticated || method == null || method == AuthMethod.DEMO) return null
    val raw = listOf(
        method.name,
        eiosLogin.orEmpty().trim().lowercase(),
        telegramUsername.orEmpty().trim().lowercase(),
        deviceId.orEmpty().trim(),
    ).joinToString("|")
    val digest = java.security.MessageDigest.getInstance("SHA-256")
        .digest(raw.toByteArray(Charsets.UTF_8))
    return digest.take(8).joinToString("") { "%02x".format(it) }
}

/** Сохранённые данные для восстановления сессии между запусками. */
data class PersistedSessionData(
    val method: AuthMethod,
    val refreshToken: String?,
    val displayName: String,
    val eiosLogin: String?,
    val telegramUsername: String?,
    val deviceId: String?,
    val eiosLinked: Boolean,
    val telegramLinked: Boolean,
    val group: String? = null,
    val isAdmin: Boolean = false,
    val groupLocked: Boolean = false,
    val eiosSessionExpiresAt: Long? = null,
)

/** Абстракция шифрования, позволяющая тестировать хранилище в JVM-тестах. */
interface SessionCrypto {
    fun encrypt(plain: String): String
    fun decrypt(cipherText: String): String?
}

/** Реализация на Android Keystore (AES-256-GCM). */
class AndroidKeystoreCrypto(
    private val alias: String = "zifra42_session_key_v1",
) : SessionCrypto {
    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(alias, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    override fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    override fun decrypt(cipherText: String): String? = runCatching {
        val combined = Base64.decode(cipherText, Base64.NO_WRAP)
        if (combined.size <= GCM_IV_LENGTH) return null
        val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
        val payload = combined.copyOfRange(GCM_IV_LENGTH, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(payload), Charsets.UTF_8)
    }.getOrNull()

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
    }
}

/** Хранилище refresh-токена и метаданных сессии. */
interface SessionPersistence {
    suspend fun read(): PersistedSessionData?
    suspend fun write(data: PersistedSessionData)
    suspend fun clear()
    suspend fun writePendingTelegramState(state: String, expiresAtMillis: Long) = Unit
    suspend fun readPendingTelegramState(): Pair<String, Long>? = null
    suspend fun clearPendingTelegramState() = Unit
}

class DataStoreSessionPersistence(
    context: Context,
    private val crypto: SessionCrypto = AndroidKeystoreCrypto(),
) : SessionPersistence {
    private val store = context.applicationContext.authDataStore
    private val methodKey = stringPreferencesKey("auth_method")
    private val refreshKey = stringPreferencesKey("refresh_cipher")
    private val nameKey = stringPreferencesKey("display_name")
    private val eiosKey = stringPreferencesKey("eios_login")
    private val tgKey = stringPreferencesKey("telegram_username")
    private val deviceKey = stringPreferencesKey("device_id")
    private val eiosLinkedKey = stringPreferencesKey("eios_linked")
    private val tgLinkedKey = stringPreferencesKey("tg_linked")
    private val groupKey = stringPreferencesKey("student_group")
    private val isAdminKey = stringPreferencesKey("is_admin")
    private val groupLockedKey = stringPreferencesKey("group_locked")
    private val eiosSessionExpiresKey = longPreferencesKey("eios_session_expires_at")
    private val pendingTgStateKey = stringPreferencesKey("pending_tg_state")
    private val pendingTgExpiryKey = longPreferencesKey("pending_tg_expiry")

    override suspend fun read(): PersistedSessionData? {
        val prefs = try {
            store.data.first()
        } catch (_: IOException) {
            emptyPreferences()
        }
        val methodRaw = prefs[methodKey] ?: return null
        val method = AuthMethod.entries.firstOrNull { it.name == methodRaw } ?: return null
        val refresh = prefs[refreshKey]?.let { cipher ->
            withContext(Dispatchers.IO) { crypto.decrypt(cipher) }
        }
        return PersistedSessionData(
            method = method,
            refreshToken = refresh,
            displayName = prefs[nameKey].orEmpty(),
            eiosLogin = prefs[eiosKey],
            telegramUsername = prefs[tgKey],
            deviceId = prefs[deviceKey],
            eiosLinked = prefs[eiosLinkedKey] == "true",
            telegramLinked = prefs[tgLinkedKey] == "true",
            group = prefs[groupKey],
            isAdmin = prefs[isAdminKey] == "true",
            groupLocked = prefs[groupLockedKey] == "true",
            eiosSessionExpiresAt = prefs[eiosSessionExpiresKey],
        )
    }

    override suspend fun write(data: PersistedSessionData) {
        val encryptedRefresh = if (!data.refreshToken.isNullOrBlank()) {
            withContext(Dispatchers.IO) { crypto.encrypt(data.refreshToken) }
        } else {
            null
        }
        store.edit { prefs ->
            prefs[methodKey] = data.method.name
            if (encryptedRefresh != null) {
                prefs[refreshKey] = encryptedRefresh
            } else {
                prefs.remove(refreshKey)
            }
            prefs[nameKey] = data.displayName
            if (!data.eiosLogin.isNullOrBlank()) prefs[eiosKey] = data.eiosLogin else prefs.remove(eiosKey)
            if (!data.telegramUsername.isNullOrBlank()) prefs[tgKey] = data.telegramUsername else prefs.remove(tgKey)
            if (!data.deviceId.isNullOrBlank()) prefs[deviceKey] = data.deviceId else prefs.remove(deviceKey)
            prefs[eiosLinkedKey] = data.eiosLinked.toString()
            prefs[tgLinkedKey] = data.telegramLinked.toString()
            if (!data.group.isNullOrBlank()) prefs[groupKey] = data.group else prefs.remove(groupKey)
            prefs[isAdminKey] = data.isAdmin.toString()
            prefs[groupLockedKey] = data.groupLocked.toString()
            if (data.eiosSessionExpiresAt != null) {
                prefs[eiosSessionExpiresKey] = data.eiosSessionExpiresAt
            } else {
                prefs.remove(eiosSessionExpiresKey)
            }
        }
    }

    override suspend fun clear() {
        store.edit { it.clear() }
    }

    override suspend fun writePendingTelegramState(state: String, expiresAtMillis: Long) {
        store.edit { prefs ->
            prefs[pendingTgStateKey] = state
            prefs[pendingTgExpiryKey] = expiresAtMillis
        }
    }

    override suspend fun readPendingTelegramState(): Pair<String, Long>? {
        val prefs = try {
            store.data.first()
        } catch (_: IOException) {
            return null
        }
        val state = prefs[pendingTgStateKey]?.takeIf(String::isNotBlank) ?: return null
        val expiry = prefs[pendingTgExpiryKey] ?: return null
        return state to expiry
    }

    override suspend fun clearPendingTelegramState() {
        store.edit { prefs ->
            prefs.remove(pendingTgStateKey)
            prefs.remove(pendingTgExpiryKey)
        }
    }
}

/**
 * Координатор текущей сессии: access token хранится исключительно в памяти,
 * refresh token шифруется через [SessionPersistence] + Keystore.
 */
class SecureSessionStore(
    private val persistence: SessionPersistence,
) {
    @Volatile
    private var memoryAccessToken: String? = null

    fun currentAccessToken(): String? = memoryAccessToken

    suspend fun restore(): AuthSession {
        val stored = persistence.read() ?: return AuthSession()
        return AuthSession(
            isAuthenticated = stored.method == AuthMethod.DEMO || !stored.refreshToken.isNullOrBlank(),
            method = stored.method,
            displayName = stored.displayName,
            eiosLogin = stored.eiosLogin,
            telegramUsername = stored.telegramUsername,
            deviceId = stored.deviceId,
            eiosLinked = stored.eiosLinked,
            telegramLinked = stored.telegramLinked,
            accessToken = memoryAccessToken,
            group = stored.group,
            isAdmin = stored.isAdmin,
            groupLocked = stored.groupLocked,
            eiosSessionExpiresAt = stored.eiosSessionExpiresAt,
        )
    }

    suspend fun save(session: AuthSession, refreshToken: String?) {
        val method = session.method ?: return
        persistence.write(
            PersistedSessionData(
                method = method,
                refreshToken = refreshToken,
                displayName = session.displayName,
                eiosLogin = session.eiosLogin,
                telegramUsername = session.telegramUsername,
                deviceId = session.deviceId,
                eiosLinked = session.eiosLinked,
                telegramLinked = session.telegramLinked,
                group = session.group,
                isAdmin = session.isAdmin,
                groupLocked = session.groupLocked,
                eiosSessionExpiresAt = session.eiosSessionExpiresAt,
            ),
        )
        // Never expose a replacement or rotated token that failed to persist.
        memoryAccessToken = session.accessToken
    }

    suspend fun storedRefreshToken(): Pair<String?, String?> {
        val stored = persistence.read()
        return stored?.refreshToken to stored?.deviceId
    }

    suspend fun savePendingTelegramState(state: String, expiresAtMillis: Long) {
        persistence.writePendingTelegramState(state, expiresAtMillis)
    }

    suspend fun consumePendingTelegramState(nowMillis: Long = System.currentTimeMillis()): String? {
        val pending = persistence.readPendingTelegramState() ?: return null
        persistence.clearPendingTelegramState()
        return pending.first.takeIf { nowMillis <= pending.second }
    }

    suspend fun clearPendingTelegramState() {
        persistence.clearPendingTelegramState()
    }

    suspend fun clear() {
        memoryAccessToken = null
        persistence.clear()
    }
}
