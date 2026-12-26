package ru.zifra42.app.core.auth

import android.net.Uri
import android.os.Build
import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.network.AppAuthResponse
import retrofit2.Response
import ru.zifra42.app.core.network.ApiProblem
import ru.zifra42.app.core.network.EiosRenewRequest
import ru.zifra42.app.core.network.PHONE_OFFLINE_HINT
import ru.zifra42.app.core.network.PHONE_RESTRICTED_HINT
import ru.zifra42.app.core.network.apiProblem
import ru.zifra42.app.core.network.EiosLoginRequest
import ru.zifra42.app.core.network.RefreshRequest
import ru.zifra42.app.core.network.TelegramExchangeRequest
import ru.zifra42.app.core.network.ZifraApi
import ru.zifra42.app.core.notifications.PreloginTunnelHandle
import ru.zifra42.app.core.security.AuthMethod
import ru.zifra42.app.core.security.AuthSession
import ru.zifra42.app.core.security.SecureSessionStore
import java.io.IOException
import java.security.SecureRandom
import java.util.Base64

sealed interface AuthResult {
    data class Success(val session: AuthSession) : AuthResult
    data object ServerNotReady : AuthResult
    data class Error(val message: String) : AuthResult
}

/**
 * Переводит логин, случайно набранный в русской раскладке, в латиницу.
 * Портировано из Mini App EiosLoginForm.svelte. Пароль никогда не меняет.
 */
fun fixRussianLayout(input: String): String {
    val ru = "ёйцукенгшщзхъфывапролджэячсмитьбюЁЙЦУКЕНГШЩЗХЪФЫВАПРОЛДЖЭЯЧСМИТЬБЮ"
    val en = "`qwertyuiop[]asdfghjkl;'zxcvbnm,.~QWERTYUIOP{}ASDFGHJKL:\"ZXCVBNM<>"
    val out = StringBuilder(input.length)
    for (ch in input) {
        val idx = ru.indexOf(ch)
        out.append(if (idx >= 0 && idx < en.length) en[idx] else ch)
    }
    return out.toString()
}

fun hasCyrillic(input: String): Boolean = input.any { it in 'А'..'я' || it == 'ё' || it == 'Ё' }

/**
 * Гибридная авторизация Zifra 42:
 * 1) Подтверждение через Telegram-бота с deep-link callback `<scheme>://auth/callback?code=...&state=...`
 * 2) Прямой вход по логину и паролю ЭИОС (только HTTPS, пароль не сохраняется).
 *
 * Telegram initData не подделывается.
 */
class AuthRepository(
    private val api: ZifraApi,
    private val sessionStore: SecureSessionStore,
    private val onClearCache: suspend () -> Unit = {},
    private val turnstileProvider: (suspend () -> ClientTurnstileProof?)? = null,
    private val preloginTunnelStarter: (suspend () -> PreloginTunnelHandle?)? = null,
    private val onSessionInstalled: (() -> Unit)? = null,
) {
    private val _session = MutableStateFlow(AuthSession())
    val session: StateFlow<AuthSession> = _session.asStateFlow()

    private val _pendingTelegramState = MutableStateFlow<String?>(null)
    val waitingForTelegram: StateFlow<String?> = _pendingTelegramState.asStateFlow()

    private val _authEvents = MutableSharedFlow<AuthResult>(extraBufferCapacity = 1)
    val authEvents: SharedFlow<AuthResult> = _authEvents.asSharedFlow()

    private val random = SecureRandom()
    private val refreshMutex = Mutex()

    // Refreshes are single-flight. Never hold the session lock while waiting for the network:
    // a local logout or replacement must win immediately over an in-flight response.
    private val sessionMutex = Mutex()
    private var generation = 0L
    private var loginAttempt = 0L
    // Fail closed in-process even when the preferences file cannot be cleared.
    private var signedOut = false
    private var previousRotatedToken: String? = null
    private val eiosRenewMutex = Mutex()
    @Volatile
    private var lastEiosRenewAttemptAtMs: Long = 0L
    private val jwtJson = Json { ignoreUnknownKeys = true }

    private class RefreshPlan(
        val generation: Long,
        val accessToken: String?,
        val refresh: String,
        val deviceId: String?,
        val restored: AuthSession,
    )

    @Volatile private var identityTransition = false

    // Synchronous request producers must not acquire either identity between cache purge and
    // durable commit. Old requests already in flight still need per-repository response guards.
    fun currentAccessToken(): String? = if (identityTransition) null else sessionStore.currentAccessToken()

    /** Local-only work; no network, auth re-entry or asynchronous publication from the block. */
    internal suspend fun <T> withStoredSession(block: suspend (AuthSession) -> T): T? =
        sessionMutex.withLock {
            if (signedOut || identityTransition) return@withLock null
            val stored = sessionStore.restore()
            if (!stored.isAuthenticated || stored.method == null || stored.method == AuthMethod.DEMO) {
                return@withLock null
            }
            block(stored)
        }

    /** Local-only final publish for an already fetched result; no external I/O or auth re-entry. */
    internal suspend fun <T> withCurrentToken(expected: String, block: suspend () -> T): T? =
        sessionMutex.withLock {
            if (signedOut || identityTransition || expected.isBlank() || currentAccessToken() != expected) {
                return@withLock null
            }
            block()
        }

    // All *Locked methods are called under sessionMutex.
    private fun replaceIdentityLocked(cancelLogin: Boolean = true) {
        generation++
        if (cancelLogin) loginAttempt++
        previousRotatedToken = null
    }

    private suspend fun clearSessionLocked(explicitLogout: Boolean): Unit = withContext(NonCancellable) {
        identityTransition = true
        try {
            replaceIdentityLocked(cancelLogin = explicitLogout)
            signedOut = true
            // clear() drops the in-memory credential before persistence. Do not recover the
            // revoked account from disk if storage is unavailable; notify without logging secrets.
            val removed = runCatching { sessionStore.clear() }.isSuccess
            _session.value = AuthSession()
            val purged = runCatching { onClearCache() }.isSuccess
            if (!removed || !purged) {
                _authEvents.tryEmit(AuthResult.Error("Не удалось полностью очистить локальные данные. Проверьте свободное место и повторите."))
            }
        } finally {
            identityTransition = false
        }
    }

    private suspend fun prepareRefreshLocked(restored: AuthSession): RefreshPlan? {
        if (signedOut || restored.method == null || restored.method == AuthMethod.DEMO) return null
        val (refresh, deviceId) = sessionStore.storedRefreshToken()
        if (refresh.isNullOrBlank()) return null
        return RefreshPlan(generation, currentAccessToken(), refresh, deviceId, restored)
    }

    private fun isCurrentLocked(plan: RefreshPlan): Boolean =
        generation == plan.generation && currentAccessToken() == plan.accessToken

    /** Null requests the current session; a non-null token only belongs to its own lineage. */
    suspend fun refreshAccessTokenSingleFlight(staleToken: String?): String? {
        return refreshMutex.withLock {
            val plan = sessionMutex.withLock {
                if (signedOut) return null
                val current = currentAccessToken()
                if (staleToken != current) {
                    // A different token could be another account, not a rotation. Only the single
                    // known predecessor is reusable, and replacement/logout discards that lineage.
                    return current?.takeIf { staleToken == null || staleToken == previousRotatedToken }
                }
                prepareRefreshLocked(_session.value.takeIf { it.method != null } ?: sessionStore.restore())
            } ?: return null
            executeRefresh(plan, restoring = false)
        }
    }

    suspend fun restoreSession() {
        refreshMutex.withLock {
            val plan = sessionMutex.withLock {
                if (signedOut) return
                val restored = sessionStore.restore()
                if (restored.method == null ||
                    restored.method == AuthMethod.DEMO ||
                    (!restored.accessToken.isNullOrBlank() && !isAccessTokenExpiringSoon(restored.accessToken))
                ) {
                    _session.value = restored
                    return
                }
                prepareRefreshLocked(restored) ?: run {
                    _session.value = restored.copy(isAuthenticated = false, accessToken = null)
                    return
                }
            }
            executeRefresh(plan, restoring = true)
        }
    }

    /**
     * Ensures the short-lived app JWT and the 30-day EIOS session stay alive
     * when approaching expiry while the student is actively using the app.
     */
    suspend fun ensureFreshSession(nowSeconds: Long = System.currentTimeMillis() / 1000L): String? {
        val current = sessionMutex.withLock {
            if (signedOut) return null
            val active = _session.value
            if (!active.isAuthenticated || active.method == null || active.method == AuthMethod.DEMO) {
                return null
            }
            currentAccessToken()
        }
        val freshToken = if (!current.isNullOrBlank() && !isAccessTokenExpiringSoon(current, nowSeconds = nowSeconds)) {
            current
        } else {
            refreshAccessTokenSingleFlight(current) ?: current?.takeUnless { isAccessTokenExpiringSoon(it, leewaySeconds = 0L, nowSeconds = nowSeconds) }
        }
        if (!freshToken.isNullOrBlank()) {
            renewEiosSessionIfApproachingExpiry(freshToken, nowSeconds = nowSeconds)
        }
        return freshToken
    }

    internal fun isAccessTokenExpiringSoon(
        token: String?,
        leewaySeconds: Long = ACCESS_TOKEN_RENEW_LEEWAY_SECS,
        nowSeconds: Long = System.currentTimeMillis() / 1000L,
    ): Boolean {
        if (token.isNullOrBlank()) return true
        val exp = readJwtExpirySeconds(token) ?: return false
        return exp - nowSeconds <= leewaySeconds
    }

    private fun readJwtExpirySeconds(token: String): Long? = runCatching {
        val parts = token.split('.')
        if (parts.size != 3 || parts[1].isBlank()) return@runCatching null
        val payloadBytes = Base64.getUrlDecoder().decode(parts[1])
        val payloadJson = String(payloadBytes, Charsets.UTF_8)
        jwtJson.parseToJsonElement(payloadJson).jsonObject["exp"]?.jsonPrimitive?.longOrNull
    }.getOrNull()

    internal suspend fun renewEiosSessionIfApproachingExpiry(
        token: String,
        nowSeconds: Long = System.currentTimeMillis() / 1000L,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val currentSession = sessionMutex.withLock { _session.value }
        if (!currentSession.isAuthenticated ||
            currentSession.method == AuthMethod.DEMO ||
            !currentSession.eiosLinked
        ) {
            return
        }
        val expiresAt = currentSession.eiosSessionExpiresAt ?: return
        if (expiresAt - nowSeconds > EIOS_RENEW_LEEWAY_SECS) {
            return
        }
        eiosRenewMutex.withLock {
            if (nowMs - lastEiosRenewAttemptAtMs < EIOS_RENEW_RETRY_THROTTLE_MS) {
                return
            }
            lastEiosRenewAttemptAtMs = nowMs
            val turnstile = runCatching { turnstileProvider?.invoke() }.getOrNull()
            val preloginHandle = runCatching { preloginTunnelStarter?.invoke() }.getOrNull()
            try {
                val resp = api.renewEiosSession(
                    sessionToken = token,
                    request = EiosRenewRequest(
                        turnstile_token = turnstile?.token,
                        turnstile_ua = turnstile?.userAgent,
                        tunnel_ticket = preloginHandle?.ticket,
                        force = false,
                    ),
                )
                val body = resp.takeIf { it.isSuccessful }?.body() ?: return
                val updatedExpiry = body.eios_session_expires_at ?: return
                sessionMutex.withLock {
                    if (signedOut || currentAccessToken() != token) return@withLock
                    val latest = _session.value
                    val updated = latest.copy(eiosSessionExpiresAt = updatedExpiry)
                    val (refresh, _) = sessionStore.storedRefreshToken()
                    runCatching { sessionStore.save(updated, refreshToken = refresh) }
                    _session.value = updated
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // Keep active session untouched; next foreground/background tick will retry.
            } finally {
                runCatching { preloginHandle?.close() }
            }
        }
    }

    private suspend fun executeRefresh(plan: RefreshPlan, restoring: Boolean): String? {
        val response = try {
            api.refreshSession(RefreshRequest(refresh_token = plan.refresh, device_id = plan.deviceId))
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
        return sessionMutex.withLock {
            if (!isCurrentLocked(plan)) return@withLock null
            if (response != null && !response.isSuccessful && response.apiProblem().invalidatesRefreshSession) {
                clearSessionLocked(explicitLogout = false)
                return@withLock null
            }
            val body = response?.takeIf { it.isSuccessful }?.body()?.takeIf { it.access_token.isNotBlank() }
            if (body == null) {
                if (restoring) _session.value = plan.restored.copy(isAuthenticated = false, accessToken = null)
                return@withLock null
            }
            val restored = plan.restored
            val refreshed = restored.copy(
                isAuthenticated = true,
                displayName = body.display_name?.takeIf(String::isNotBlank) ?: restored.displayName,
                eiosLogin = body.eios_login ?: restored.eiosLogin,
                telegramUsername = body.telegram_username ?: restored.telegramUsername,
                deviceId = body.device_id ?: restored.deviceId,
                eiosLinked = body.eios_linked || restored.eiosLinked,
                telegramLinked = body.telegram_linked || restored.telegramLinked,
                accessToken = body.access_token,
                group = body.group?.takeIf(String::isNotBlank) ?: restored.group,
                isAdmin = body.is_admin,
                groupLocked = body.group_locked,
                eiosSessionExpiresAt = body.eios_session_expires_at ?: restored.eiosSessionExpiresAt,
            )
            withContext(NonCancellable) {
                try {
                    sessionStore.save(refreshed, refreshToken = body.refresh_token ?: plan.refresh)
                    previousRotatedToken = plan.accessToken
                    _session.value = refreshed
                    body.access_token
                } catch (_: IOException) {
                    // The disk write failed, so the former token is still active in memory.
                    null
                }
            }
        }
    }

    /** Генерирует безопасный одноразовый state и ссылку на вход через Telegram-бота. */
    fun createTelegramBotAuthUri(): Uri {
        val bytes = ByteArray(18)
        random.nextBytes(bytes)
        val state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        _pendingTelegramState.value = state
        return "https://t.me/${BuildConfig.TELEGRAM_BOT_USERNAME}?start=android_auth_$state".toUri()
    }

    /** Версия с сохранением state в DataStore на случай убийства процесса во время перехода в Telegram. */
    suspend fun createAndPersistTelegramBotAuthUri(): Uri {
        val uri = createTelegramBotAuthUri()
        val state = _pendingTelegramState.value
        if (!state.isNullOrBlank()) {
            sessionStore.savePendingTelegramState(state, System.currentTimeMillis() + TELEGRAM_STATE_TTL_MS)
        }
        return uri
    }

    fun cancelTelegramWait() {
        _pendingTelegramState.value = null
    }

    suspend fun cancelTelegramWaitAndClear() {
        _pendingTelegramState.value = null
        sessionStore.clearPendingTelegramState()
    }

    suspend fun handleDeepLink(uri: Uri): AuthResult? {
        val expectedHost = runCatching { java.net.URI(BuildConfig.API_BASE_URL).host }.getOrNull()
        val isCustomScheme = uri.scheme.equals(BuildConfig.DEEP_LINK_SCHEME, ignoreCase = true) &&
            uri.host.equals("auth", ignoreCase = true)
        val isHttpsCallback = uri.scheme.equals("https", ignoreCase = true) &&
            !expectedHost.isNullOrBlank() &&
            uri.host.equals(expectedHost, ignoreCase = true) &&
            uri.path?.startsWith("/app-auth/callback") == true
        if (!isCustomScheme && !isHttpsCallback) return null

        val code = uri.getQueryParameter("code").orEmpty().trim()
        val state = uri.getQueryParameter("state").orEmpty().trim()
        val safeTokenRegex = Regex("^[A-Za-z0-9._~-]{8,256}$")
        val attempt = sessionMutex.withLock {
            if (!safeTokenRegex.matches(code) || !safeTokenRegex.matches(state)) return@withLock null
            val memoryState = _pendingTelegramState.value
            if (memoryState != null && memoryState != state) return@withLock null
            val persistedState = sessionStore.consumePendingTelegramState()
            if ((memoryState ?: persistedState) != state) return@withLock null
            _pendingTelegramState.value = null
            ++loginAttempt
        }
        if (attempt == null) {
            val result = AuthResult.Error("Сессия входа через Telegram устарела или не совпала. Попробуйте снова.")
            _authEvents.emit(result)
            return result
        }

        val result = try {
            val response = api.exchangeTelegramAuth(
                TelegramExchangeRequest(
                    code = code,
                    state = state,
                    device_name = deviceLabel(),
                    app_version = BuildConfig.VERSION_NAME,
                ),
            )
            mapAuthResponse(response, AuthMethod.TELEGRAM_BOT, fallbackLogin = null, attempt = attempt)
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            AuthResult.Error("Нет соединения с сервером. Проверьте интернет и повторите.")
        } catch (_: Throwable) {
            AuthResult.Error("Не удалось завершить вход через Telegram.")
        }
        _authEvents.emit(result)
        return result
    }

    suspend fun loginWithEios(username: String, password: String): AuthResult {
        val cleanLogin = username.trim()
        if (cleanLogin.isBlank() || password.isBlank()) {
            return AuthResult.Error("Введите логин и пароль от ЭИОС.")
        }
        val existingToken = currentAccessToken()?.takeIf {
            it.isNotBlank() && _session.value.method != AuthMethod.DEMO
        }
        val attempt = sessionMutex.withLock { ++loginAttempt }
        var preloginHandle: PreloginTunnelHandle? = null
        return try {
            preloginHandle = runCatching { preloginTunnelStarter?.invoke() }.getOrNull()
            val turnstile = runCatching { turnstileProvider?.invoke() }.getOrNull()
            val response = api.loginWithEios(
                sessionToken = existingToken,
                request = EiosLoginRequest(
                    username = cleanLogin,
                    password = password,
                    device_name = deviceLabel(),
                    app_version = BuildConfig.VERSION_NAME,
                    turnstile_token = turnstile?.token,
                    turnstile_ua = turnstile?.userAgent,
                    tunnel_ticket = preloginHandle?.ticket,
                ),
            )
            mapAuthResponse(response, AuthMethod.EIOS, fallbackLogin = cleanLogin, attempt = attempt)
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            AuthResult.Error("Нет соединения с сервером. Проверьте интернет и повторите.")
        } catch (_: Throwable) {
            AuthResult.Error("Не удалось выполнить вход. Попробуйте ещё раз.")
        } finally {
            runCatching { preloginHandle?.close() }
        }
    }

    /** Локальный демо-вход (только BuildConfig.DEBUG) для проверки UX аккаунта. */
    suspend fun signInDemo(): AuthResult {
        if (!BuildConfig.DEBUG) {
            return AuthResult.Error("Демо-вход доступен только в отладочной сборке.")
        }
        val demoSession = AuthSession(
            isAuthenticated = true,
            method = AuthMethod.DEMO,
            displayName = "Демо-студент",
            eiosLogin = "demo_student",
            telegramUsername = "zifra_demo",
            deviceId = "local-debug",
            eiosLinked = true,
            telegramLinked = true,
            accessToken = null,
        )
        return sessionMutex.withLock { installSessionLocked(demoSession, null) }
    }

    private suspend fun installSessionLocked(newSession: AuthSession, refreshToken: String?): AuthResult =
        withContext(NonCancellable) {
            // Clear before publishing the replacement, even after a process restart or failed
            // logout cleanup. If clearing or persistence fails, never expose the new identity.
            identityTransition = true
            try {
                onClearCache()
                sessionStore.save(newSession, refreshToken = refreshToken)
                replaceIdentityLocked()
                signedOut = false
                // The first collector of the authenticated state must already see its token
                // and have the foreground egress relay polling before UI fetches start.
                identityTransition = false
                if (newSession.isAuthenticated && newSession.method != AuthMethod.DEMO) {
                    runCatching { onSessionInstalled?.invoke() }
                    delay(400)
                }
                _session.value = newSession
                AuthResult.Success(newSession)
            } catch (_: Exception) {
                AuthResult.Error("Не удалось сохранить вход. Проверьте свободное место и повторите.")
            } finally {
                identityTransition = false
            }
        }

    suspend fun logout() {
        val token = sessionMutex.withLock {
            val oldToken = currentAccessToken()
            _pendingTelegramState.value = null
            // The production persistence clears pending Telegram state along with credentials.
            clearSessionLocked(explicitLogout = true)
            oldToken
        }
        if (!token.isNullOrBlank()) {
            try {
                api.revokeSession(token)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) { /* Local sign-out already completed. */ }
        }
    }

    private suspend fun mapAuthResponse(
        response: Response<AppAuthResponse>,
        method: AuthMethod,
        fallbackLogin: String?,
        attempt: Long,
    ): AuthResult {
        if (!response.isSuccessful) return response.apiProblem().toLoginFailure(method)
        val body = response.body()
        if (body == null || body.access_token.isBlank()) return AuthResult.Error("Сервер вернул неполный ответ входа.")
        val newSession = AuthSession(
            isAuthenticated = true,
            method = method,
            displayName = body.display_name?.takeIf(String::isNotBlank)
                ?: body.eios_login?.takeIf(String::isNotBlank)
                ?: body.telegram_username?.let { "@$it" }
                ?: fallbackLogin.orEmpty().ifBlank { "Студент Zifra 42" },
            eiosLogin = body.eios_login ?: fallbackLogin,
            telegramUsername = body.telegram_username,
            deviceId = body.device_id,
            eiosLinked = body.eios_linked || method == AuthMethod.EIOS,
            telegramLinked = body.telegram_linked || method == AuthMethod.TELEGRAM_BOT,
            accessToken = body.access_token,
            group = body.group?.takeIf(String::isNotBlank),
            isAdmin = body.is_admin,
            groupLocked = body.group_locked,
            eiosSessionExpiresAt = body.eios_session_expires_at,
        )
        return sessionMutex.withLock {
            if (attempt != loginAttempt) AuthResult.Error("Попытка входа устарела. Начните вход заново.")
            else installSessionLocked(newSession, body.refresh_token)
        }
    }

    private fun deviceLabel(): String =
        listOfNotNull(
            Build.MANUFACTURER?.takeIf(String::isNotBlank)?.replaceFirstChar(Char::titlecase),
            Build.MODEL?.takeIf(String::isNotBlank),
        ).joinToString(" ").ifBlank { "Android" }

    companion object {
        private const val TELEGRAM_STATE_TTL_MS = 10 * 60 * 1000L
        private const val ACCESS_TOKEN_RENEW_LEEWAY_SECS = 25 * 60L
        private const val EIOS_RENEW_LEEWAY_SECS = 7L * 24L * 3600L
        private const val EIOS_RENEW_RETRY_THROTTLE_MS = 30L * 60L * 1000L
    }
}

internal fun ApiProblem.toLoginFailure(method: AuthMethod): AuthResult {
    checkMessage?.let { return AuthResult.Error(it) }
    return when {
        status == 404 || status == 501 -> AuthResult.ServerNotReady
        status == 401 && method == AuthMethod.EIOS && code == "eios_credentials" ->
            AuthResult.Error("Неверный логин или пароль ЭИОС. Проверьте данные.")
        status == 401 && method == AuthMethod.TELEGRAM_BOT ->
            AuthResult.Error("Подтверждение Telegram не принято. Начните вход заново.")
        status == 401 -> AuthResult.Error("Сервис не подтвердил вход.")
        status == 403 -> AuthResult.Error("Доступ запрещён. Уточните причину у администратора.")
        status == 429 && code == "login_cooldown" ->
            AuthResult.Error("Слишком частые попытки входа. Подождите 1-2 минуты.")
        status == 429 -> AuthResult.Error("Слишком много попыток входа. Попробуйте позже.")
        code == "phone_offline" -> AuthResult.Error(PHONE_OFFLINE_HINT)
        code == "phone_restricted" -> AuthResult.Error(PHONE_RESTRICTED_HINT)
        else -> AuthResult.Error("Сервис входа временно недоступен (код $status). Попробуйте позже.")
    }
}
