package ru.zifra42.app.core.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import ru.zifra42.app.core.model.BellsResponse
import ru.zifra42.app.core.model.GroupsResponse
import ru.zifra42.app.core.model.HealthResponse
import ru.zifra42.app.core.model.ScheduleDayDto
import ru.zifra42.app.core.model.ScheduleLessonDto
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
import ru.zifra42.app.core.network.TelegramExchangeRequest
import ru.zifra42.app.core.network.TestNotificationRequest
import ru.zifra42.app.core.network.ToggleNotificationRequest
import ru.zifra42.app.core.network.ZifraApi
import ru.zifra42.app.core.telemetry.TelemetryBatchPayload
import java.io.IOException
import java.time.LocalDate

private class FakeApi(
    private val dayResponse: suspend () -> Response<ScheduleDayDto> = {
        Response.success(ScheduleDayDto(date = "2026-12-23", data_available = true))
    },
    private val weekResponse: suspend () -> Response<WeekDto> = {
        Response.success(WeekDto(monday = "2026-12-21", days = emptyList()))
    },
) : ZifraApi {
    var scheduleCalls = 0
    override suspend fun health(): HealthResponse = HealthResponse()
    override suspend fun groups(sessionToken: String): GroupsResponse =
        GroupsResponse(all_groups = listOf("ИС-251"))
    override suspend fun bells(sessionToken: String): BellsResponse = BellsResponse()
    override suspend fun scheduleDay(
        sessionToken: String,
        group: String,
        date: String,
        subgroup: Int,
        force: String,
    ): Response<ScheduleDayDto> {
        scheduleCalls += 1
        return dayResponse()
    }
    override suspend fun scheduleWeek(
        sessionToken: String,
        group: String,
        date: String,
        subgroup: Int,
        force: String,
    ): Response<WeekDto> = weekResponse()
    override suspend fun loginWithEios(sessionToken: String?, request: EiosLoginRequest): Response<AppAuthResponse> =
        Response.error(404, "".toResponseBody())
    override suspend fun exchangeTelegramAuth(request: TelegramExchangeRequest): Response<AppAuthResponse> =
        Response.error(404, "".toResponseBody())
    override suspend fun refreshSession(request: RefreshRequest): Response<AppAuthResponse> =
        Response.error(404, "".toResponseBody())
    override suspend fun renewEiosSession(sessionToken: String, request: EiosRenewRequest): Response<EiosRenewResponse> =
        Response.error(404, "".toResponseBody())
    override suspend fun revokeSession(sessionToken: String): Response<Unit> = Response.success(Unit)
    override suspend fun sendTelemetry(payload: TelemetryBatchPayload): Response<Unit> = Response.success(Unit)
    override suspend fun eiosData(sessionToken: String, force: String): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosDeadlines(sessionToken: String): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosCourses(sessionToken: String): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosChatThreads(sessionToken: String, sync: String?): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosChatPeers(sessionToken: String, query: String?): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosChatOpen(sessionToken: String, request: EiosChatOpenRequest): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosChatMessages(sessionToken: String, threadId: Long, after: Long?, before: Long?): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosChatSend(sessionToken: String, request: EiosChatSendRequest): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosChatRead(sessionToken: String, request: EiosChatReadRequest): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosSubmitAnswer(sessionToken: String, request: EiosAnswerRequest): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosUploadFile(sessionToken: String, roomId: okhttp3.RequestBody, file: okhttp3.MultipartBody.Part): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosChatUploadFile(sessionToken: String, threadId: okhttp3.RequestBody, file: okhttp3.MultipartBody.Part): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosCourseDetails(sessionToken: String, courseId: Long, force: String): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosCourseProgress(sessionToken: String, request: EiosCourseProgressRequest): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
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

private open class FakeScheduleCache : ScheduleCache {
    val days = mutableMapOf<String, CachedScheduleDay>()
    val weeks = mutableMapOf<String, CachedScheduleWeek>()

    override suspend fun getDay(group: String, date: LocalDate, subgroup: Int): CachedScheduleDay? =
        days[dayCacheKey(group, date, subgroup)]

    override suspend fun putDay(group: String, date: LocalDate, subgroup: Int, day: ru.zifra42.app.core.model.ScheduleDay, savedAtMillis: Long) {
        days[dayCacheKey(group, date, subgroup)] = CachedScheduleDay(day, savedAtMillis)
    }

    override suspend fun getWeek(group: String, monday: LocalDate, subgroup: Int): CachedScheduleWeek? =
        weeks[weekCacheKey(group, monday, subgroup)]

    override suspend fun putWeek(group: String, monday: LocalDate, subgroup: Int, week: ru.zifra42.app.core.model.ScheduleWeek, savedAtMillis: Long) {
        weeks[weekCacheKey(group, monday, subgroup)] = CachedScheduleWeek(week, savedAtMillis)
    }

    override suspend fun clear() {
        days.clear()
        weeks.clear()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteScheduleRepositoryTest {
    private val date = LocalDate.of(2026, 12, 23)

    @Test
    fun `missing session returns unauthenticated without network call`() = runTest {
        val api = FakeApi()
        val repository = RemoteScheduleRepository(api) { null }

        val result = repository.loadDay("ИС-251", date, 0, false)

        assertTrue(result is LoadResult.Failure && result.kind == LoadFailureKind.NOT_AUTHENTICATED)
        assertEquals(0, api.scheduleCalls)
    }

    @Test
    fun `restricted day preserves retry delay without reporting a free day`() = runTest {
        val api = FakeApi(dayResponse = {
            Response.success(ScheduleDayDto(eios_restricted = true, retry_after = 120, cooldown_seconds = 10))
        })
        val repository = RemoteScheduleRepository(api, nowMillis = { 1000L }) { "test-only" }
        val result = repository.loadDay("ИС-251", date, 0, true)
        assertTrue(result is LoadResult.Failure && result.kind == LoadFailureKind.RATE_LIMITED)
        assertEquals(121000L, repository.refreshAfterMillis)
    }

    @Test
    fun `successful response maps real field names`() = runTest {
        val api = FakeApi(dayResponse = {
            Response.success(
                ScheduleDayDto(
                    group = "ИС-251",
                    date = "2026-12-23",
                    data_available = true,
                    items = listOf(ScheduleLessonDto(pair = 2, discipline = "Базы данных", room = "каб. 410")),
                ),
            )
        })
        val repository = RemoteScheduleRepository(api) { "test-only-token" }

        val result = repository.loadDay("ИС-251", date, 0, false)

        assertTrue(result is LoadResult.Success)
        val day = (result as LoadResult.Success).value
        assertEquals(1, day.lessons.size)
        assertEquals("Базы данных", day.lessons.first().discipline)
        assertEquals(1, api.scheduleCalls)
    }

    @Test
    fun `eios requirement is its own state even on http 200`() = runTest {
        val api = FakeApi(dayResponse = {
            Response.success(ScheduleDayDto(date = "2026-12-23", eios_required = true))
        })
        val repository = RemoteScheduleRepository(api) { "test-only-token" }

        val result = repository.loadDay("ИС-251", date, 0, false)

        assertTrue(result is LoadResult.Failure && result.kind == LoadFailureKind.EIOS_REQUIRED)
    }

    @Test
    fun `http statuses map to distinct failures`() = runTest {
        val cases = listOf(
            401 to LoadFailureKind.NOT_AUTHENTICATED,
            403 to LoadFailureKind.ACCESS_DENIED,
            429 to LoadFailureKind.RATE_LIMITED,
            503 to LoadFailureKind.SERVER,
        )
        for ((code, kind) in cases) {
            val api = FakeApi(dayResponse = { Response.error(code, "{}".toResponseBody()) })
            val repository = RemoteScheduleRepository(api) { "test-only-token" }
            val result = repository.loadDay("ИС-251", date, 0, false)
            assertTrue("status $code", result is LoadResult.Failure && result.kind == kind)
        }
    }

    @Test
    fun `forbidden schedule response uses its real reason on day and week`() = runTest {
        for ((key, kind) in listOf(
            "group_forbidden" to LoadFailureKind.GROUP_FORBIDDEN,
            "eios_required" to LoadFailureKind.EIOS_REQUIRED,
            "eios_captcha_required" to LoadFailureKind.EIOS_CHECK_REQUIRED,
        )) {
            val body = """{"status":"$key"}"""
            val api = FakeApi(dayResponse = { Response.error(403, body.toResponseBody()) },
                weekResponse = { Response.error(403, body.toResponseBody()) })
            val repo = RemoteScheduleRepository(api) { "fixture" }
            assertEquals(kind, (repo.loadDay("A", date, 0, false) as LoadResult.Failure).kind)
            assertEquals(kind, (repo.loadWeek("A", date, 0, false) as LoadResult.Failure).kind)
        }
    }

    @Test
    fun `week rate limit respects retry after header`() = runTest {
        val raw = okhttp3.Response.Builder().request(okhttp3.Request.Builder().url("https://example.invalid/").build())
            .protocol(okhttp3.Protocol.HTTP_1_1).code(429).message("fixture").header("Retry-After", "90").build()
        val api = FakeApi(weekResponse = { Response.error("{}".toResponseBody(), raw) })
        val repo = RemoteScheduleRepository(api, nowMillis = { 1000L }) { "fixture" }
        assertEquals(LoadFailureKind.RATE_LIMITED, (repo.loadWeek("A", date, 0, false) as LoadResult.Failure).kind)
        assertEquals(91000L, repo.refreshAfterMillis)
    }

    @Test
    fun `pending confirmation is data with a flag not an error`() = runTest {
        val api = FakeApi(dayResponse = {
            Response.success(
                ScheduleDayDto(
                    date = "2026-12-23",
                    data_available = false,
                    pending_confirmation = true,
                ),
            )
        })
        val repository = RemoteScheduleRepository(api) { "test-only-token" }

        val result = repository.loadDay("ИС-251", date, 0, false)

        assertTrue(result is LoadResult.Success)
        assertTrue((result as LoadResult.Success).value.pendingConfirmation)
    }

    @Test
    fun `successful day is stored with fetch timestamp`() = runTest {
        val cache = FakeScheduleCache()
        val repository = RemoteScheduleRepository(
            api = FakeApi(),
            cache = cache,
            nowMillis = { 5_000L },
            tokenProvider = { "token" },
        )

        val result = repository.loadDay("ИС-251", date, 0, false)

        assertTrue(result is LoadResult.Success)
        val stored = cache.getDay("ИС-251", date, 0)
        assertNotNull(stored)
        assertEquals(5_000L, stored?.savedAtMillis)
    }

    @Test
    fun `network error returns fresh cached day marked offline`() = runTest {
        val cache = FakeScheduleCache()
        val cached = DemoData.day("ИС-251", date, 0)
        cache.putDay("ИС-251", date, 0, cached, savedAtMillis = 5_000L)
        val repository = RemoteScheduleRepository(
            api = FakeApi(dayResponse = { throw IOException("offline") }),
            tokenProvider = { "token" },
            cache = cache,
            nowMillis = { 10_000L },
        )

        val result = repository.loadDay("ИС-251", date, 0, false)

        assertTrue(result is LoadResult.Failure)
        val failure = result as LoadResult.Failure
        assertEquals(LoadFailureKind.NETWORK, failure.kind)
        assertNotNull(failure.cached)
        assertTrue(failure.cached?.isOffline == true)
        assertEquals(cached.lessons.size, failure.cached?.lessons?.size)
    }

    @Test
    fun `stale cache is not returned`() = runTest {
        val cache = FakeScheduleCache()
        cache.putDay("ИС-251", date, 0, DemoData.day("ИС-251", date, 0), savedAtMillis = 0L)
        val repository = RemoteScheduleRepository(
            api = FakeApi(dayResponse = { throw IOException("offline") }),
            tokenProvider = { "token" },
            cache = cache,
            nowMillis = { 31L * 24 * 60 * 60 * 1000 },
        )

        val result = repository.loadDay("ИС-251", date, 0, false)

        assertTrue(result is LoadResult.Failure)
        assertNull((result as LoadResult.Failure).cached)
    }

    @Test
    fun `network error returns cached week with offline days`() = runTest {
        val cache = FakeScheduleCache()
        val week = DemoData.week("ИС-251", date, 0)
        cache.putWeek("ИС-251", week.monday, 0, week, savedAtMillis = 5_000L)
        val repository = RemoteScheduleRepository(
            api = FakeApi(weekResponse = { throw IOException("offline") }),
            tokenProvider = { "token" },
            cache = cache,
            nowMillis = { 10_000L },
        )

        val result = repository.loadWeek("ИС-251", date, 0, false)

        assertTrue(result is LoadResult.Failure)
        val failure = result as LoadResult.Failure
        assertEquals(LoadFailureKind.NETWORK, failure.kind)
        assertNotNull(failure.cachedWeek)
        assertEquals(week.days.size, failure.cachedWeek?.days?.size)
        assertFalse(failure.cachedWeek?.days?.any { !it.isOffline } ?: true)
    }

    @Test
    fun `phone offline response maps to dedicated failure and keeps cache`() = runTest {
        val cache = FakeScheduleCache()
        val cached = DemoData.day("ИС-251", date, 0)
        cache.putDay("ИС-251", date, 0, cached, savedAtMillis = 5_000L)
        val api = FakeApi(dayResponse = {
            Response.error(
                503,
                "{\"status\":\"error\",\"code\":\"phone_offline\",\"message\":\"phone\"}".toResponseBody(),
            )
        })
        val repository = RemoteScheduleRepository(
            api = api,
            cache = cache,
            tokenProvider = { "test-only-token" },
            nowMillis = { 10_000L },
        )

        val result = repository.loadDay("ИС-251", date, 0, false)

        assertTrue(result is LoadResult.Failure)
        val failure = result as LoadResult.Failure
        assertEquals(LoadFailureKind.PHONE_OFFLINE, failure.kind)
        assertNotNull(failure.cached)
        assertEquals(cached.lessons.size, failure.cached?.lessons?.size)
    }

    @Test
    fun `phone offline flag on an empty day is a dedicated failure`() = runTest {
        val api = FakeApi(dayResponse = {
            Response.success(
                ScheduleDayDto(
                    date = "2026-12-23",
                    data_available = false,
                    phone_offline = true,
                ),
            )
        })
        val repository = RemoteScheduleRepository(api) { "test-only-token" }

        val result = repository.loadDay("ИС-251", date, 0, false)

        assertTrue(result is LoadResult.Failure && result.kind == LoadFailureKind.PHONE_OFFLINE)
        assertTrue(LoadFailureKind.PHONE_OFFLINE.userMessage().contains("Телефон"))
    }

    @Test
    fun `late day and week responses cannot refill cache after identity clear even if token is reused`() = runTest {
        val dayReply = CompletableDeferred<Response<ScheduleDayDto>>()
        val weekReply = CompletableDeferred<Response<WeekDto>>()
        val cache = FakeScheduleCache()
        val repository = RemoteScheduleRepository(
            FakeApi(dayResponse = { dayReply.await() }, weekResponse = { weekReply.await() }),
            cache = cache,
        ) { "fixture-reused" }
        val day = async { repository.loadDay("ИС-251", date, 0, false) }
        val week = async { repository.loadWeek("ИС-251", date, 0, false) }
        runCurrent()

        repository.clearSessionCache()
        val dto = ScheduleDayDto(group = "ИС-251", date = date.toString(), data_available = true)
        dayReply.complete(Response.success(dto))
        weekReply.complete(Response.success(WeekDto(group = "ИС-251", days = listOf(dto))))

        assertEquals(LoadFailureKind.NOT_AUTHENTICATED, (day.await() as LoadResult.Failure).kind)
        assertEquals(LoadFailureKind.NOT_AUTHENTICATED, (week.await() as LoadResult.Failure).kind)
        assertTrue(cache.days.isEmpty())
        assertTrue(cache.weeks.isEmpty())
    }

    @Test
    fun `old failed request cannot read replacement accounts current cache`() = runTest {
        val reply = CompletableDeferred<Response<ScheduleDayDto>>()
        val cache = FakeScheduleCache()
        var token = "fixture-account-A"
        val repository = RemoteScheduleRepository(
            FakeApi(dayResponse = { reply.await() }), cache = cache, nowMillis = { 10_000L },
        ) { token }
        val old = async { repository.loadDay("ИС-251", date, 0, false) }
        runCurrent()
        repository.clearSessionCache()
        token = "fixture-account-B"
        cache.putDay("ИС-251", date, 0, DemoData.day("ИС-251", date, 0), 9_000L)
        reply.completeExceptionally(IOException("offline"))
        val failure = old.await() as LoadResult.Failure
        assertEquals(LoadFailureKind.NOT_AUTHENTICATED, failure.kind)
        assertNull(failure.cached)
        assertNotNull(cache.getDay("ИС-251", date, 0))
    }

    @Test
    fun `identity clear waits for in-flight cache write and removes it`() = runTest {
        val allowWrite = CompletableDeferred<Unit>()
        val startedWrite = CompletableDeferred<Unit>()
        val cache = object : FakeScheduleCache() {
            override suspend fun putDay(group: String, date: LocalDate, subgroup: Int,
                day: ru.zifra42.app.core.model.ScheduleDay, savedAtMillis: Long) {
                startedWrite.complete(Unit)
                allowWrite.await()
                super.putDay(group, date, subgroup, day, savedAtMillis)
            }
        }
        var token: String? = "fixture-account-A"
        val repository = RemoteScheduleRepository(FakeApi(), cache = cache) { token }
        val loading = async { repository.loadDay("ИС-251", date, 0, false) }
        startedWrite.await()

        token = null
        val clear = async { repository.clearSessionCache() }
        runCurrent()
        assertFalse(clear.isCompleted)
        allowWrite.complete(Unit)
        assertEquals(LoadFailureKind.NOT_AUTHENTICATED, (loading.await() as LoadResult.Failure).kind)
        clear.await()
        assertTrue(cache.days.isEmpty())
    }

    @Test
    fun `known group restriction refuses cached schedule without any day request`() = runTest {
        val cache = FakeScheduleCache()
        cache.putDay("ИС-251", date, 0, DemoData.day("ИС-251", date, 0), 9_000L)
        val storedWeek = DemoData.week("ИС-251", date, 0)
        cache.putWeek("ИС-251", storedWeek.monday, 0, storedWeek, 9_000L)
        val api = FakeApi(dayResponse = { throw IOException("offline") })
        val repository = RemoteScheduleRepository(api, cache = cache, nowMillis = { 10_000L },
            mayReadGroup = { it == "ПИ-241" }) { "fixture" }
        val day = repository.loadDay("ИС-251", date, 0, false) as LoadResult.Failure
        val week = repository.loadWeek("ИС-251", date, 0, false) as LoadResult.Failure
        assertEquals(LoadFailureKind.GROUP_FORBIDDEN, day.kind)
        assertEquals(LoadFailureKind.GROUP_FORBIDDEN, week.kind)
        assertNull(day.cached)
        assertNull(week.cachedWeek)
        assertEquals(0, api.scheduleCalls)
        assertTrue(repository.availableGroups().isEmpty())
    }

    @Test
    fun `explicit access denial purges stored day and week and invalidates concurrent replies`() = runTest {
        val cache = FakeScheduleCache()
        val storedWeek = DemoData.week("ИС-251", date, 0)
        cache.putDay("ИС-251", date, 0, DemoData.day("ИС-251", date, 0), 9_000L)
        cache.putWeek("ИС-251", storedWeek.monday, 0, storedWeek, 9_000L)
        val delayed = CompletableDeferred<Response<WeekDto>>()
        val repository = RemoteScheduleRepository(
            FakeApi(dayResponse = { Response.error(403, """{"code":"group_forbidden"}""".toResponseBody()) },
                weekResponse = { delayed.await() }), cache = cache,
        ) { "fixture" }
        val week = async { repository.loadWeek("ИС-251", date, 0, false) }
        runCurrent()
        assertEquals(LoadFailureKind.GROUP_FORBIDDEN,
            (repository.loadDay("ИС-251", date, 0, false) as LoadResult.Failure).kind)
        assertTrue(cache.days.isEmpty())
        assertTrue(cache.weeks.isEmpty())
        delayed.complete(Response.success(WeekDto(days = listOf(ScheduleDayDto(data_available = true)))))
        assertEquals(LoadFailureKind.NOT_AUTHENTICATED, (week.await() as LoadResult.Failure).kind)
        assertTrue(cache.weeks.isEmpty())
    }

    @Test
    fun `identified security checks keep existing schedule cache without reporting fresh data`() = runTest {
        val cache = FakeScheduleCache()
        cache.putDay("ИС-251", date, 0, DemoData.day("ИС-251", date, 0), 9_000L)
        val raw = okhttp3.Response.Builder().request(okhttp3.Request.Builder().url("https://example.invalid/").build())
            .protocol(okhttp3.Protocol.HTTP_1_1).code(403).message("fixture")
            .header("cf-mitigated", "challenge").build()
        val repository = RemoteScheduleRepository(
            FakeApi(dayResponse = { Response.error("<html>challenge</html>".toResponseBody(), raw) },
                weekResponse = { Response.error(403, """{"code":"eios_captcha_required"}""".toResponseBody()) }),
            cache = cache,
        ) { "fixture" }
        assertEquals(LoadFailureKind.EDGE_CHECK_REQUIRED,
            (repository.loadDay("ИС-251", date, 0, false) as LoadResult.Failure).kind)
        assertEquals(LoadFailureKind.EIOS_CHECK_REQUIRED,
            (repository.loadWeek("ИС-251", date, 0, false) as LoadResult.Failure).kind)
        assertNotNull(cache.getDay("ИС-251", date, 0))
    }
}
