package ru.zifra42.app.core.security

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryPersistence(
    private val crypto: SessionCrypto,
) : SessionPersistence {
    private var storedMethod: AuthMethod? = null
    private var encryptedRefresh: String? = null
    private var storedName: String = ""
    private var storedEios: String? = null
    private var storedTg: String? = null
    private var storedDevice: String? = null
    private var eiosLinked: Boolean = false
    private var tgLinked: Boolean = false

    fun rawCipher(): String? = encryptedRefresh

    override suspend fun read(): PersistedSessionData? {
        val method = storedMethod ?: return null
        return PersistedSessionData(
            method = method,
            refreshToken = encryptedRefresh?.let(crypto::decrypt),
            displayName = storedName,
            eiosLogin = storedEios,
            telegramUsername = storedTg,
            deviceId = storedDevice,
            eiosLinked = eiosLinked,
            telegramLinked = tgLinked,
        )
    }

    override suspend fun write(data: PersistedSessionData) {
        storedMethod = data.method
        encryptedRefresh = data.refreshToken?.let(crypto::encrypt)
        storedName = data.displayName
        storedEios = data.eiosLogin
        storedTg = data.telegramUsername
        storedDevice = data.deviceId
        eiosLinked = data.eiosLinked
        tgLinked = data.telegramLinked
    }

    override suspend fun clear() {
        storedMethod = null
        encryptedRefresh = null
        storedName = ""
        storedEios = null
        storedTg = null
        storedDevice = null
        eiosLinked = false
        tgLinked = false
    }
}

private class ReverseCrypto : SessionCrypto {
    override fun encrypt(plain: String): String = "enc:" + plain.reversed()
    override fun decrypt(cipherText: String): String? =
        if (cipherText.startsWith("enc:")) cipherText.removePrefix("enc:").reversed() else null
}

class SecureSessionStoreTest {
    @Test
    fun encryptsRefreshAndKeepsAccessOnlyInMemory() = runTest {
        val persistence = InMemoryPersistence(ReverseCrypto())
        val store = SecureSessionStore(persistence)
        val session = AuthSession(
            isAuthenticated = true,
            method = AuthMethod.EIOS,
            displayName = "Иван Петров",
            eiosLogin = "i.petrov",
            deviceId = "dev-1",
            eiosLinked = true,
            accessToken = "mem-access-token",
        )

        store.save(session, refreshToken = "secret-refresh-123")

        assertEquals("mem-access-token", store.currentAccessToken())
        assertEquals("enc:321-hserfer-terces", persistence.rawCipher())
        assertEquals("secret-refresh-123" to "dev-1", store.storedRefreshToken())

        // Симулируем перезапуск процесса: access token в памяти отсутствует.
        val restarted = SecureSessionStore(persistence)
        val restored = restarted.restore()
        assertTrue(restored.isAuthenticated)
        assertEquals("Иван Петров", restored.displayName)
        assertNull(restarted.currentAccessToken())
        assertEquals("secret-refresh-123" to "dev-1", restarted.storedRefreshToken())
    }

    @Test
    fun clearWipesMemoryAndPersistence() = runTest {
        val persistence = InMemoryPersistence(ReverseCrypto())
        val store = SecureSessionStore(persistence)
        store.save(
            AuthSession(
                isAuthenticated = true,
                method = AuthMethod.TELEGRAM_BOT,
                displayName = "@student",
                telegramLinked = true,
                accessToken = "abc",
            ),
            refreshToken = "xyz",
        )

        store.clear()

        assertNull(store.currentAccessToken())
        assertNull(persistence.rawCipher())
        assertFalse(store.restore().isAuthenticated)
    }
}
