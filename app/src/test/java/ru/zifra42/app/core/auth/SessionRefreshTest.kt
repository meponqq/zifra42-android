package ru.zifra42.app.core.auth

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import ru.zifra42.app.core.model.BellsResponse
import ru.zifra42.app.core.model.GroupsResponse
import ru.zifra42.app.core.model.HealthResponse
import ru.zifra42.app.core.model.ScheduleDayDto
import ru.zifra42.app.core.model.WeekDto
import ru.zifra42.app.core.network.AppAuthResponse
import ru.zifra42.app.core.network.DigestDaysRequest
import ru.zifra42.app.core.network.EiosAnswerRequest
import ru.zifra42.app.core.network.EiosChatOpenRequest
import ru.zifra42.app.core.network.EiosChatReadRequest
import ru.zifra42.app.core.network.EiosChatSendRequest
import ru.zifra42.app.core.network.EiosCourseProgressRequest
import ru.zifra42.app.core.network.EiosLoginRequest
import ru.zifra42.app.core.network.EiosRenewRequest
import ru.zifra42.app.core.network.EiosRenewResponse
import ru.zifra42.app.core.network.NewsReactionRequest
import ru.zifra42.app.core.network.RefreshRequest
import ru.zifra42.app.core.network.SessionRefreshInterceptor
import ru.zifra42.app.core.network.TelegramExchangeRequest
import ru.zifra42.app.core.network.TestNotificationRequest
import ru.zifra42.app.core.network.ToggleNotificationRequest
import ru.zifra42.app.core.network.ZifraApi
import ru.zifra42.app.core.security.AuthMethod
import ru.zifra42.app.core.security.AuthSession
import ru.zifra42.app.core.security.PersistedSessionData
import ru.zifra42.app.core.security.SecureSessionStore
import ru.zifra42.app.core.security.SessionPersistence
import ru.zifra42.app.core.telemetry.TelemetryBatchPayload
import java.util.concurrent.atomic.AtomicInteger

private class MemoryPersistence(initial: PersistedSessionData? = null) : SessionPersistence {
    var data: PersistedSessionData? = initial
    override suspend fun read(): PersistedSessionData? = data
    override suspend fun write(data: PersistedSessionData) { this.data = data }
    override suspend fun clear() { data = null }
}

private class RefreshFakeApi(
    private val loginHandler: suspend (EiosLoginRequest) -> Response<AppAuthResponse> = {
        Response.error(404, "".toResponseBody())
    },
    private val renewHandler: suspend (String, EiosRenewRequest) -> Response<EiosRenewResponse> = { _, _ ->
        Response.error(404, "".toResponseBody())
    },
    private val refreshHandler: suspend (RefreshRequest) -> Response<AppAuthResponse>,
) : ZifraApi {
    val refreshCalls = AtomicInteger(0)
    val renewCalls = AtomicInteger(0)
    override suspend fun health(): HealthResponse = HealthResponse()
    override suspend fun groups(sessionToken: String): GroupsResponse = GroupsResponse()
    override suspend fun bells(sessionToken: String): BellsResponse = BellsResponse()
    override suspend fun scheduleDay(sessionToken: String, group: String, date: String, subgroup: Int, force: String): Response<ScheduleDayDto> =
        Response.error(404, "".toResponseBody())
    override suspend fun scheduleWeek(sessionToken: String, group: String, date: String, subgroup: Int, force: String): Response<WeekDto> =
        Response.error(404, "".toResponseBody())
    override suspend fun loginWithEios(sessionToken: String?, request: EiosLoginRequest): Response<AppAuthResponse> = loginHandler(request)
    override suspend fun exchangeTelegramAuth(request: TelegramExchangeRequest): Response<AppAuthResponse> =
        Response.error(404, "".toResponseBody())
    override suspend fun refreshSession(request: RefreshRequest): Response<AppAuthResponse> {
        refreshCalls.incrementAndGet()
        return refreshHandler(request)
    }
    override suspend fun renewEiosSession(sessionToken: String, request: EiosRenewRequest): Response<EiosRenewResponse> {
        renewCalls.incrementAndGet()
        return renewHandler(sessionToken, request)
    }
    override suspend fun revokeSession(sessionToken: String): Response<Unit> = Response.success(Unit)
    override suspend fun sendTelemetry(payload: TelemetryBatchPayload): Response<Unit> = Response.success(Unit)
    override suspend fun eiosData(sessionToken: String, force: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosDeadlines(sessionToken: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosCourses(sessionToken: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatThreads(sessionToken: String, sync: String?): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatPeers(sessionToken: String, query: String?): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatOpen(sessionToken: String, request: EiosChatOpenRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatMessages(sessionToken: String, threadId: Long, after: Long?, before: Long?): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatSend(sessionToken: String, request: EiosChatSendRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatRead(sessionToken: String, request: EiosChatReadRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosSubmitAnswer(sessionToken: String, request: EiosAnswerRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosUploadFile(sessionToken: String, roomId: okhttp3.RequestBody, file: okhttp3.MultipartBody.Part): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatUploadFile(sessionToken: String, threadId: okhttp3.RequestBody, file: okhttp3.MultipartBody.Part): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosCourseDetails(sessionToken: String, courseId: Long, force: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosCourseProgress(sessionToken: String, request: EiosCourseProgressRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun userProfile(sessionToken: String, group: String?): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun toggleNotification(sessionToken: String, request: ToggleNotificationRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun updateDigestDays(sessionToken: String, request: DigestDaysRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun testNotification(sessionToken: String, request: TestNotificationRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun academicCalendar(sessionToken: String, group: String, date: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun newsUnread(sessionToken: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun newsFeed(sessionToken: String, kind: String, palette: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun markNewsRead(sessionToken: String, postId: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun setNewsReaction(sessionToken: String, postId: String, request: NewsReactionRequest, palette: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosRooms(sessionToken: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosRoomPosts(sessionToken: String, roomId: Long): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun appPushPending(sessionToken: String, after: Long): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun appPushTest(sessionToken: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun appPushPreferences(sessionToken: String, request: ru.zifra42.app.core.network.DeliveryModeRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun appPushRegisterFcmToken(sessionToken: String, request: ru.zifra42.app.core.network.PushTokenRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun appPushDeleteFcmToken(sessionToken: String, deviceId: String?): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun digestSummary(sessionToken: String, group: String?, subgroup: Int?): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun newsComments(sessionToken: String, postId: String, palette: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun postNewsComment(sessionToken: String, postId: String, request: ru.zifra42.app.core.network.NewsCommentCreateRequest, palette: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun deleteNewsComment(sessionToken: String, postId: String, commentId: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
}

class SessionRefreshTest {
    @Test
    fun forbiddenAndEdgeChallengePreservePersistedSessionOnRefreshAndRestore() = runTest {
        for ((status, challenge) in listOf(403 to false, 403 to true, 401 to true)) {
            for (coldStart in listOf(false, true)) {
                val raw = okhttp3.Response.Builder()
                    .request(Request.Builder().url("https://example.invalid/api/app-auth/refresh").build())
                    .protocol(Protocol.HTTP_1_1).code(status).message("fixture").apply {
                        if (challenge) header("cf-mitigated", "challenge")
                    }.build()
                val api = RefreshFakeApi {
                    Response.error("<html>challenge fixture</html>".toResponseBody(), raw)
                }
                val persistence = MemoryPersistence()
                val initialStore = SecureSessionStore(persistence)
                initialStore.save(
                    AuthSession(
                        isAuthenticated = true,
                        method = AuthMethod.EIOS,
                        displayName = "Test",
                        deviceId = "dev-1",
                        eiosLinked = true,
                        accessToken = "stale-token",
                    ),
                    refreshToken = "stored-fixture",
                )
                val before = persistence.data
                val store = if (coldStart) SecureSessionStore(persistence) else initialStore
                var cleared = 0
                val repo = AuthRepository(api, store, onClearCache = { cleared++ })
                if (coldStart) {
                    repo.restoreSession()
                    assertFalse(repo.session.value.isAuthenticated)
                    assertNull(repo.session.value.accessToken)
                } else {
                    assertNull(repo.refreshAccessTokenSingleFlight("stale-token"))
                    assertEquals("stale-token", store.currentAccessToken())
                }
                assertEquals(1, api.refreshCalls.get())
                assertEquals(before, persistence.data)
                assertEquals(0, cleared)
            }
        }
    }

    @Test
    fun bannedRefreshRevokesPersistedSessionAndClearsCache() = runTest {
        val api = RefreshFakeApi { Response.error(403, """{"code":"banned"}""".toResponseBody()) }
        val persistence = MemoryPersistence()
        val store = SecureSessionStore(persistence)
        store.save(AuthSession(isAuthenticated = true, method = AuthMethod.EIOS, accessToken = "old"),
            refreshToken = "revoked")
        var clears = 0
        val repo = AuthRepository(api, store, onClearCache = { clears++ })
        assertNull(repo.refreshAccessTokenSingleFlight("old"))
        assertNull(store.currentAccessToken())
        assertNull(persistence.data)
        assertEquals(1, clears)
        assertFalse(repo.session.value.isAuthenticated)
    }

    @Test
    fun singleFlightMutexDeduplicatesConcurrentRefreshes() = runTest {
        val api = RefreshFakeApi {
            delay(50)
            Response.success(
                AppAuthResponse(
                    access_token = "fresh-jwt",
                    refresh_token = "refresh-2",
                    device_id = "dev-1",
                    group = "ИС-251",
                ),
            )
        }
        val persistence = MemoryPersistence()
        val store = SecureSessionStore(persistence)
        store.save(
            AuthSession(
                isAuthenticated = true,
                method = AuthMethod.EIOS,
                displayName = "Test",
                deviceId = "dev-1",
                eiosLinked = true,
                accessToken = "stale-jwt",
            ),
            refreshToken = "refresh-1",
        )
        val repo = AuthRepository(api, store)

        val d1 = async { repo.refreshAccessTokenSingleFlight("stale-jwt") }
        val d2 = async { repo.refreshAccessTokenSingleFlight("stale-jwt") }
        assertEquals("fresh-jwt", d1.await())
        assertEquals("fresh-jwt", d2.await())
        assertEquals(1, api.refreshCalls.get())
        assertEquals("ИС-251", repo.session.value.group)
        assertEquals("refresh-2", persistence.data?.refreshToken)
    }

    @Test
    fun unauthorizedOnRefreshClearsSession() = runTest {
        val api = RefreshFakeApi { Response.error(401, "{}".toResponseBody()) }
        val persistence = MemoryPersistence()
        val store = SecureSessionStore(persistence)
        store.save(
            AuthSession(
                isAuthenticated = true,
                method = AuthMethod.TELEGRAM_BOT,
                displayName = "Test",
                deviceId = "dev-1",
                telegramLinked = true,
                accessToken = "stale-jwt",
            ),
            refreshToken = "revoked-refresh",
        )
        val repo = AuthRepository(api, store)

        val fresh = repo.refreshAccessTokenSingleFlight("stale-jwt")
        assertNull(fresh)
        assertNull(persistence.data)
        assertFalse(repo.session.value.isAuthenticated)
    }

    @Test
    fun onlyPredecessorFromSameLoginCanReuseRotatedToken() = runTest {
        val store = SecureSessionStore(MemoryPersistence())
        store.save(AuthSession(isAuthenticated = true, method = AuthMethod.EIOS, accessToken = "old-A"), "refresh-A")
        val api = RefreshFakeApi(loginHandler = {
            Response.success(AppAuthResponse(access_token = "B", refresh_token = "refresh-B"))
        }) { Response.success(AppAuthResponse(access_token = "rotated-A")) }
        val repo = AuthRepository(api, store)
        assertEquals("rotated-A", repo.refreshAccessTokenSingleFlight("old-A"))
        assertEquals("rotated-A", repo.refreshAccessTokenSingleFlight("old-A"))
        assertNull(repo.refreshAccessTokenSingleFlight("unrelated"))
        assertTrue(repo.loginWithEios("fixture-B", "fixture") is AuthResult.Success)
        assertNull(repo.refreshAccessTokenSingleFlight("old-A"))
        assertNull(repo.refreshAccessTokenSingleFlight("rotated-A"))
        assertEquals("B", repo.refreshAccessTokenSingleFlight(null))
        assertEquals(1, api.refreshCalls.get())
    }

    @Test
    fun lateRefreshCannotRestoreLogoutOrChangeReplacementLogin() = runTest {
        for (cold in listOf(false, true)) {
            for (replace in listOf(false, true)) {
                for (success in listOf(false, true)) {
                    val started = CompletableDeferred<Unit>()
                    val deliver = CompletableDeferred<Unit>()
                    val disk = MemoryPersistence()
                    val original = SecureSessionStore(disk)
                    original.save(AuthSession(isAuthenticated = true, method = AuthMethod.EIOS,
                        accessToken = "old-A"), "refresh-A")
                    val store = if (cold) SecureSessionStore(disk) else original
                    val api = RefreshFakeApi(loginHandler = {
                        Response.success(AppAuthResponse(access_token = "B", refresh_token = "refresh-B"))
                    }) {
                        started.complete(Unit)
                        deliver.await()
                        if (success) Response.success(AppAuthResponse(access_token = "rotated-A", refresh_token = "rA2"))
                        else Response.error(401, "{}".toResponseBody())
                    }
                    val repo = AuthRepository(api, store)
                    val late = async {
                        if (cold) { repo.restoreSession(); null }
                        else repo.refreshAccessTokenSingleFlight("old-A")
                    }
                    started.await()
                    repo.logout()
                    if (replace) assertTrue(repo.loginWithEios("fixture-B", "fixture") is AuthResult.Success)
                    deliver.complete(Unit)
                    assertNull(late.await())
                    assertEquals(if (replace) "B" else null, repo.currentAccessToken())
                    assertEquals(if (replace) "refresh-B" else null, disk.data?.refreshToken)
                    assertEquals(replace, repo.session.value.isAuthenticated)
                    assertEquals(if (replace) "B" else null, repo.session.value.accessToken)
                    assertEquals(1, api.refreshCalls.get())
                }
            }
        }
    }

    @Test
    fun staleLoginCannotUndoLogout() = runTest {
        val started = CompletableDeferred<Unit>()
        val deliver = CompletableDeferred<Unit>()
        val disk = MemoryPersistence()
        val api = RefreshFakeApi(loginHandler = {
            started.complete(Unit)
            deliver.await()
            Response.success(AppAuthResponse(access_token = "late-login", refresh_token = "late-refresh"))
        }) { error("unexpected refresh") }
        val repo = AuthRepository(api, SecureSessionStore(disk))
        val late = async { repo.loginWithEios("fixture", "fixture") }
        started.await()
        repo.logout()
        deliver.complete(Unit)
        assertTrue(late.await() is AuthResult.Error)
        assertNull(repo.currentAccessToken())
        assertNull(disk.data)
        assertFalse(repo.session.value.isAuthenticated)
    }

    @Test
    fun diskFailureNeverPublishesNewIdentityOrResurrectsLoggedOutOne() = runTest {
        val disk = MemoryPersistence()
        var failWrites = false
        var failClear = false
        val persistence = object : SessionPersistence by disk {
            override suspend fun write(data: PersistedSessionData) {
                if (failWrites) throw java.io.IOException("fixture")
                disk.write(data)
            }
            override suspend fun clear() {
                if (failClear) throw java.io.IOException("fixture")
                disk.clear()
            }
        }
        val store = SecureSessionStore(persistence)
        store.save(AuthSession(isAuthenticated = true, method = AuthMethod.EIOS, accessToken = "A"), "refresh-A")
        val api = RefreshFakeApi(loginHandler = {
            Response.success(AppAuthResponse(access_token = "B", refresh_token = "refresh-B"))
        }) { Response.success(AppAuthResponse(access_token = "new-A", refresh_token = "new-rA")) }
        val repo = AuthRepository(api, store)
        repo.restoreSession()
        failWrites = true
        assertTrue(repo.loginWithEios("fixture-B", "fixture") is AuthResult.Error)
        assertNull(repo.refreshAccessTokenSingleFlight("A"))
        assertEquals("A", repo.currentAccessToken())
        assertEquals("A", repo.session.value.accessToken)
        assertEquals("refresh-A", disk.data?.refreshToken)
        failClear = true
        repo.logout()
        assertNull(repo.currentAccessToken())
        repo.restoreSession()
        assertFalse(repo.session.value.isAuthenticated)
        assertNull(repo.refreshAccessTokenSingleFlight(null))
        assertEquals(1, api.refreshCalls.get())
    }

    @Test
    fun expiredFormerSessionDoesNotCancelNewerPendingLogin() = runTest {
        val pendingLogin = CompletableDeferred<Unit>()
        val finishLogin = CompletableDeferred<Unit>()
        val store = SecureSessionStore(MemoryPersistence())
        store.save(AuthSession(isAuthenticated = true, method = AuthMethod.EIOS, accessToken = "A"), "rA")
        val api = RefreshFakeApi(loginHandler = {
            pendingLogin.complete(Unit)
            finishLogin.await()
            Response.success(AppAuthResponse(access_token = "B", refresh_token = "rB"))
        }) { Response.error(401, "{}".toResponseBody()) }
        val repo = AuthRepository(api, store)
        val newLogin = async { repo.loginWithEios("fixture-B", "fixture") }
        pendingLogin.await()
        assertNull(repo.refreshAccessTokenSingleFlight("A"))
        finishLogin.complete(Unit)
        assertTrue(newLogin.await() is AuthResult.Success)
        assertEquals("B", repo.currentAccessToken())
    }

    @Test
    fun rejectedWriteIsNotReplayedWithReplacementAccount() = runTest {
        val store = SecureSessionStore(MemoryPersistence())
        store.save(AuthSession(isAuthenticated = true, method = AuthMethod.EIOS, accessToken = "A"), "rA")
        val api = RefreshFakeApi(loginHandler = {
            Response.success(AppAuthResponse(access_token = "B", refresh_token = "rB"))
        }) { error("unexpected refresh") }
        val repo = AuthRepository(api, store)
        val observed = mutableListOf<String?>()
        val client = OkHttpClient.Builder()
            .addInterceptor(SessionRefreshInterceptor(repo::refreshAccessTokenSingleFlight))
            .addInterceptor { chain ->
                observed += chain.request().header(SessionRefreshInterceptor.SESSION_HEADER)
                kotlinx.coroutines.runBlocking {
                    assertTrue(repo.loginWithEios("fixture-B", "fixture") is AuthResult.Success)
                }
                okhttp3.Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(401).message("fixture").body("{}".toResponseBody()).build()
            }.build()
        val req = Request.Builder().url("https://example.invalid/api/fixture")
            .post(okhttp3.FormBody.Builder().add("field", "fixture").build())
            .header(SessionRefreshInterceptor.SESSION_HEADER, "A").build()
        client.newCall(req).execute().use { assertEquals(401, it.code) }
        assertEquals(listOf("A"), observed)
        assertEquals("B", repo.currentAccessToken())
        assertEquals(0, api.refreshCalls.get())
    }

    @Test
    fun replacementHidesCredentialsWhileOldProjectionsAreCleared() = runTest {
        val store = SecureSessionStore(MemoryPersistence())
        store.save(AuthSession(isAuthenticated = true, method = AuthMethod.EIOS, accessToken = "A"), "rA")
        val clearing = CompletableDeferred<Unit>()
        val finishClear = CompletableDeferred<Unit>()
        val api = RefreshFakeApi(loginHandler = {
            Response.success(AppAuthResponse(access_token = "B", refresh_token = "rB"))
        }) { error("unexpected refresh") }
        val repo = AuthRepository(api, store, onClearCache = {
            clearing.complete(Unit)
            finishClear.await()
        })
        val login = async { repo.loginWithEios("fixture-B", "fixture") }
        clearing.await()
        assertNull(repo.currentAccessToken())
        finishClear.complete(Unit)
        assertTrue(login.await() is AuthResult.Success)
        assertEquals("B", repo.currentAccessToken())
    }

    @Test
    fun backgroundLocalsGuardColdRestoreAndRejectFormerTokens() = runTest {
        val disk = MemoryPersistence()
        SecureSessionStore(disk).save(AuthSession(isAuthenticated = true, method = AuthMethod.EIOS,
            accessToken = "A"), "rA")
        val store = SecureSessionStore(disk)
        val api = RefreshFakeApi(loginHandler = {
            Response.success(AppAuthResponse(access_token = "B", refresh_token = "rB"))
        }) { error("unexpected refresh") }
        val repo = AuthRepository(api, store)
        // The persisted account is still usable for offline widgets/notifications after process death.
        assertEquals(AuthMethod.EIOS, repo.withStoredSession { it.method })
        assertNull(repo.withCurrentToken<String>("A") { error("cold process has no access token") })
        assertTrue(repo.loginWithEios("fixture-B", "fixture") is AuthResult.Success)
        assertNull(repo.withCurrentToken<String>("A") { error("former token") })
        assertEquals("published", repo.withCurrentToken("B") { "published" })
        repo.logout()
        assertNull(repo.withStoredSession<String> { error("signed-out data") })
        assertNull(repo.withCurrentToken<String>("B") { error("signed-out token") })
    }

    @Test
    fun interceptorRetriesOnceOn401WithNewToken() {
        val attempts = AtomicInteger(0)
        val refreshes = AtomicInteger(0)
        val client = OkHttpClient.Builder()
            .addInterceptor(
                SessionRefreshInterceptor { stale ->
                    assertEquals("old-token", stale)
                    refreshes.incrementAndGet()
                    "new-token"
                },
            )
            .addInterceptor { chain ->
                val attempt = attempts.incrementAndGet()
                val token = chain.request().header("X-Session-Token")
                val code = if (token == "new-token" && attempt == 2) 200 else 401
                okhttp3.Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message(if (code == 200) "OK" else "Unauthorized")
                    .body("{}".toResponseBody())
                    .build()
            }
            .build()

        val resp = client.newCall(
            Request.Builder()
                .url("https://zifra42.dpdns.org/api/eios/data")
                .header("X-Session-Token", "old-token")
                .build(),
        ).execute()
        assertTrue(resp.isSuccessful)
        assertEquals(2, attempts.get())
        assertEquals(1, refreshes.get())
        resp.close()
    }

    @Test
    fun interceptorNeverRetriesAppAuthEndpoints() {
        val refreshes = AtomicInteger(0)
        val client = OkHttpClient.Builder()
            .addInterceptor(
                SessionRefreshInterceptor {
                    refreshes.incrementAndGet()
                    "new-token"
                },
            )
            .addInterceptor { chain ->
                okhttp3.Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(401)
                    .message("Unauthorized")
                    .body("{}".toResponseBody())
                    .build()
            }
            .build()

        val resp = client.newCall(
            Request.Builder()
                .url("https://zifra42.dpdns.org/api/app-auth/refresh")
                .header("X-Session-Token", "old-token")
                .build(),
        ).execute()
        assertEquals(401, resp.code)
        assertEquals(0, refreshes.get())
        resp.close()
    }

    private fun testJwt(expSecs: Long): String {
        val header = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val payload = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"sub":42,"aud":"eios","exp":$expSecs}""".toByteArray())
        return "$header.$payload.sig"
    }

    @Test
    fun ensureFreshSessionRefreshesExpiringJwtProactivelyAndSkipsFreshJwt() = runTest {
        val now = 1_700_000_000L
        val expiringJwt = testJwt(now + 600L)
        val freshJwt = testJwt(now + 7200L)
        val api = RefreshFakeApi(
            loginHandler = {
                Response.success(
                    AppAuthResponse(
                        access_token = expiringJwt,
                        refresh_token = "ref-init",
                        device_id = "dev-1",
                        display_name = "Студент",
                        eios_linked = true,
                        eios_session_expires_at = now + 20L * 86400L,
                    ),
                )
            },
            refreshHandler = {
                Response.success(
                    AppAuthResponse(
                        access_token = freshJwt,
                        refresh_token = "ref-next",
                        device_id = "dev-1",
                        eios_linked = true,
                        eios_session_expires_at = now + 20L * 86400L,
                    ),
                )
            },
        )
        val repo = AuthRepository(api, SecureSessionStore(MemoryPersistence()))
        assertTrue(repo.loginWithEios("student42", "pass") is AuthResult.Success)
        val refreshed = repo.ensureFreshSession(nowSeconds = now)
        assertEquals(freshJwt, refreshed)
        assertEquals(1, api.refreshCalls.get())

        val second = repo.ensureFreshSession(nowSeconds = now)
        assertEquals(freshJwt, second)
        assertEquals(1, api.refreshCalls.get())
    }

    @Test
    fun ensureFreshSessionRenewsNearExpiry30DayEiosSession() = runTest {
        val now = 1_700_000_000L
        val freshJwt = testJwt(now + 7200L)
        val nearExpiry = now + 3L * 86400L
        val renewedExpiry = now + 30L * 86400L
        val api = RefreshFakeApi(
            loginHandler = {
                Response.success(
                    AppAuthResponse(
                        access_token = freshJwt,
                        refresh_token = "ref-init",
                        device_id = "dev-1",
                        display_name = "Студент",
                        eios_linked = true,
                        eios_session_expires_at = nearExpiry,
                    ),
                )
            },
            renewHandler = { _, _ ->
                Response.success(
                    EiosRenewResponse(
                        status = "ok",
                        renewed = true,
                        eios_session_expires_at = renewedExpiry,
                    ),
                )
            },
            refreshHandler = { Response.error(500, "".toResponseBody()) },
        )
        val repo = AuthRepository(api, SecureSessionStore(MemoryPersistence()))
        assertTrue(repo.loginWithEios("student42", "pass") is AuthResult.Success)
        repo.ensureFreshSession(nowSeconds = now)
        assertEquals(1, api.renewCalls.get())
        assertEquals(renewedExpiry, repo.session.value.eiosSessionExpiresAt)
    }
}
