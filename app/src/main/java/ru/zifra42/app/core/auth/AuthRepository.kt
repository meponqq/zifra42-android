package ru.zifra42.app.core.auth

import android.net.Uri
import android.os.Build
import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.network.AppAuthResponse
import ru.zifra42.app.core.network.EiosLoginRequest
import ru.zifra42.app.core.network.RefreshRequest
import ru.zifra42.app.core.network.TelegramExchangeRequest
import ru.zifra42.app.core.network.ZifraApi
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
) {
    private val _session = MutableStateFlow(AuthSession())
    val session: StateFlow<AuthSession> = _session.asStateFlow()

    private val _pendingTelegramState = MutableStateFlow<String?>(null)
    val waitingForTelegram: StateFlow<String?> = _pendingTelegramState.asStateFlow()

    private val _authEvents = MutableSharedFlow<AuthResult>(extraBufferCapacity = 1)
    val authEvents: SharedFlow<AuthResult> = _authEvents.asSharedFlow()

    private val random = SecureRandom()
    private val refreshMutex = Mutex()

    fun currentAccessToken(): String? = sessionStore.currentAccessToken()

    /**
     * Single-flight refresh safe to call concurrently from OkHttp interceptors.
     * Reuses a freshly refreshed token if another caller already rotated it.
     */
    suspend fun refreshAccessTokenSingleFlight(staleToken: String?): String? = refreshMutex.withLock {
        val current = currentAccessToken()
        if (!current.isNullOrBlank() && current != staleToken) {
            return@withLock current
        }
        val (refresh, deviceId) = sessionStore.storedRefreshToken()
        if (refresh.isNullOrBlank()) return@withLock null

        val restored = _session.value.takeIf { it.method != null } ?: sessionStore.restore()
        if (restored.method == null || restored.method == AuthMethod.DEMO) return@withLock null

        return@withLock try {
            val response = api.refreshSession(
                RefreshRequest(refresh_token = refresh, device_id = deviceId),
            )
            when {
                response.code() == 401 || response.code() == 403 -> {
                    sessionStore.clear()
                    runCatching { onClearCache() }
                    _session.value = AuthSession()
                    null
                }
                response.isSuccessful -> {
                    val body = response.body()
                    if (body != null && body.access_token.isNotBlank()) {
                        val refreshed = AuthSession(
                            isAuthenticated = true,
                            method = restored.method,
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
                        )
                        sessionStore.save(refreshed, refreshToken = body.refresh_token ?: refresh)
                        _session.value = refreshed
                        body.access_token
                    } else {
                        null
                    }
                }
                else -> null
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun restoreSession() = refreshMutex.withLock {
        val restored = sessionStore.restore()
        if (restored.method != null &&
            restored.method != AuthMethod.DEMO &&
            restored.accessToken.isNullOrBlank()
        ) {
            val existingToken = currentAccessToken()
            if (!existingToken.isNullOrBlank()) {
                _session.value = restored.copy(isAuthenticated = true, accessToken = existingToken)
                return@withLock
            }
            val (refresh, deviceId) = sessionStore.storedRefreshToken()
            if (!refresh.isNullOrBlank()) {
                try {
                    val response = api.refreshSession(
                        RefreshRequest(refresh_token = refresh, device_id = deviceId),
                    )
                    when {
                        response.code() == 401 || response.code() == 403 -> {
                            sessionStore.clear()
                            runCatching { onClearCache() }
                            _session.value = AuthSession()
                            return@withLock
                        }
                        response.isSuccessful -> {
                            val body = response.body()
                            if (body != null && body.access_token.isNotBlank()) {
                                val refreshed = AuthSession(
                                    isAuthenticated = true,
                                    method = restored.method,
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
                                )
                                sessionStore.save(refreshed, refreshToken = body.refresh_token ?: refresh)
                                _session.value = refreshed
                                return@withLock
                            }
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Throwable) {
                    // Offline or app-auth not deployed yet: avoid leaving a fake authenticated tokenless session.
                }
                _session.value = restored.copy(isAuthenticated = false, accessToken = null)
                return@withLock
            }
        }
        _session.value = restored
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
        val memoryState = _pendingTelegramState.value
        _pendingTelegramState.value = null
        val persistedState = sessionStore.consumePendingTelegramState()
        val expectedState = memoryState ?: persistedState
        val safeTokenRegex = Regex("^[A-Za-z0-9._~-]{8,256}$")

        if (!safeTokenRegex.matches(code) ||
            !safeTokenRegex.matches(state) ||
            expectedState.isNullOrBlank() ||
            state != expectedState
        ) {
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
            mapAuthResponse(response.code(), response.body(), AuthMethod.TELEGRAM_BOT, fallbackLogin = null)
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
        return try {
            val response = api.loginWithEios(
                EiosLoginRequest(
                    username = cleanLogin,
                    password = password,
                    device_name = deviceLabel(),
                    app_version = BuildConfig.VERSION_NAME,
                ),
            )
            mapAuthResponse(response.code(), response.body(), AuthMethod.EIOS, fallbackLogin = cleanLogin)
        } catch (error: CancellationException) {
            throw error
        } catch (_: IOException) {
            AuthResult.Error("Нет соединения с сервером. Проверьте интернет и повторите.")
        } catch (_: Throwable) {
            AuthResult.Error("Не удалось выполнить вход. Попробуйте ещё раз.")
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
        sessionStore.save(demoSession, refreshToken = null)
        _session.value = demoSession
        return AuthResult.Success(demoSession)
    }

    suspend fun logout() {
        val token = currentAccessToken()
        if (!token.isNullOrBlank()) {
            runCatching { api.revokeSession(token) }
        }
        _pendingTelegramState.value = null
        sessionStore.clearPendingTelegramState()
        sessionStore.clear()
        runCatching { onClearCache() }
        _session.value = AuthSession()
    }

    private suspend fun mapAuthResponse(
        code: Int,
        body: AppAuthResponse?,
        method: AuthMethod,
        fallbackLogin: String?,
    ): AuthResult = when {
        code == 404 || code == 501 -> AuthResult.ServerNotReady
        code == 401 || code == 403 -> AuthResult.Error("Неверный логин или пароль. Проверьте данные и повторите.")
        code == 429 -> AuthResult.Error("Слишком много попыток входа. Подождите пару минут.")
        code !in 200..299 || body == null || body.access_token.isBlank() ->
            AuthResult.Error("Сервер временно недоступен (код $code). Попробуйте позже.")
        else -> {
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
            )
            sessionStore.save(newSession, refreshToken = body.refresh_token)
            _session.value = newSession
            AuthResult.Success(newSession)
        }
    }

    private fun deviceLabel(): String =
        listOfNotNull(
            Build.MANUFACTURER?.takeIf(String::isNotBlank)?.replaceFirstChar(Char::titlecase),
            Build.MODEL?.takeIf(String::isNotBlank),
        ).joinToString(" ").ifBlank { "Android" }

    companion object {
        private const val TELEGRAM_STATE_TTL_MS = 10 * 60 * 1000L
    }
}
