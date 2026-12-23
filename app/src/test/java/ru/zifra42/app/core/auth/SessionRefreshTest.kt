package ru.zifra42.app.core.auth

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
    private val refreshHandler: suspend (RefreshRequest) -> Response<AppAuthResponse>,
) : ZifraApi {
    val refreshCalls = AtomicInteger(0)
    override suspend fun health(): HealthResponse = HealthResponse()
    override suspend fun groups(sessionToken: String): GroupsResponse = GroupsResponse()
    override suspend fun bells(sessionToken: String): BellsResponse = BellsResponse()
    override suspend fun scheduleDay(sessionToken: String, group: String, date: String, subgroup: Int, force: String): Response<ScheduleDayDto> =
        Response.error(404, "".toResponseBody())
    override suspend fun scheduleWeek(sessionToken: String, group: String, date: String, subgroup: Int, force: String): Response<WeekDto> =
        Response.error(404, "".toResponseBody())
    override suspend fun loginWithEios(request: EiosLoginRequest): Response<AppAuthResponse> =
        Response.error(404, "".toResponseBody())
    override suspend fun exchangeTelegramAuth(request: TelegramExchangeRequest): Response<AppAuthResponse> =
        Response.error(404, "".toResponseBody())
    override suspend fun refreshSession(request: RefreshRequest): Response<AppAuthResponse> {
        refreshCalls.incrementAndGet()
        return refreshHandler(request)
    }
    override suspend fun revokeSession(sessionToken: String): Response<Unit> = Response.success(Unit)
    override suspend fun sendTelemetry(payload: TelemetryBatchPayload): Response<Unit> = Response.success(Unit)
    override suspend fun eiosData(sessionToken: String, force: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosDeadlines(sessionToken: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosCourses(sessionToken: String): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatThreads(sessionToken: String, sync: String?): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatPeers(sessionToken: String, query: String?): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatOpen(sessionToken: String, request: EiosChatOpenRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatMessages(sessionToken: String, threadId: Long, after: Long?): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatSend(sessionToken: String, request: EiosChatSendRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatRead(sessionToken: String, request: EiosChatReadRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosSubmitAnswer(sessionToken: String, request: EiosAnswerRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosUploadFile(sessionToken: String, roomId: okhttp3.RequestBody, file: okhttp3.MultipartBody.Part): Response<JsonObject> = Response.error(404, "".toResponseBody())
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
}
