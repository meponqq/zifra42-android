package ru.zifra42.app.core.data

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
    private val dayResponse: () -> Response<ScheduleDayDto> = {
        Response.success(ScheduleDayDto(date = "2026-12-23", data_available = true))
    },
    private val weekResponse: () -> Response<WeekDto> = {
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
    override suspend fun loginWithEios(request: EiosLoginRequest): Response<AppAuthResponse> =
        Response.error(404, "".toResponseBody())
    override suspend fun exchangeTelegramAuth(request: TelegramExchangeRequest): Response<AppAuthResponse> =
        Response.error(404, "".toResponseBody())
    override suspend fun refreshSession(request: RefreshRequest): Response<AppAuthResponse> =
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
    override suspend fun eiosChatMessages(sessionToken: String, threadId: Long, after: Long?): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosChatSend(sessionToken: String, request: EiosChatSendRequest): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosChatRead(sessionToken: String, request: EiosChatReadRequest): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosSubmitAnswer(sessionToken: String, request: EiosAnswerRequest): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosUploadFile(sessionToken: String, roomId: okhttp3.RequestBody, file: okhttp3.MultipartBody.Part): Response<JsonObject> =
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

private class FakeScheduleCache : ScheduleCache {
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
            403 to LoadFailureKind.EIOS_REQUIRED,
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
}
