package ru.zifra42.app.core.data

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import ru.zifra42.app.core.model.BellsResponse
import ru.zifra42.app.core.model.GroupsResponse
import ru.zifra42.app.core.model.HealthResponse
import ru.zifra42.app.core.model.ScheduleDayDto
import ru.zifra42.app.core.model.WeekDto
import ru.zifra42.app.core.network.AppAuthResponse
import ru.zifra42.app.core.network.EiosLoginRequest
import ru.zifra42.app.core.network.RefreshRequest
import ru.zifra42.app.core.network.TelegramExchangeRequest
import ru.zifra42.app.core.network.ZifraApi
import ru.zifra42.app.core.telemetry.TelemetryBatchPayload

private class FakeEiosApi(
    private val dataResp: Response<JsonObject>,
    private val deadlinesResp: Response<JsonObject>,
    private val coursesResp: Response<JsonObject>,
    private val threadsResp: Response<JsonObject>,
) : ZifraApi {
    override suspend fun health(): HealthResponse = HealthResponse()
    override suspend fun groups(sessionToken: String): GroupsResponse = GroupsResponse()
    override suspend fun bells(sessionToken: String): BellsResponse = BellsResponse()
    override suspend fun scheduleDay(
        sessionToken: String,
        group: String,
        date: String,
        subgroup: Int,
        force: String,
    ): Response<ScheduleDayDto> = Response.error(404, "".toResponseBody())

    override suspend fun scheduleWeek(
        sessionToken: String,
        group: String,
        date: String,
        subgroup: Int,
        force: String,
    ): Response<WeekDto> = Response.error(404, "".toResponseBody())

    override suspend fun loginWithEios(request: EiosLoginRequest): Response<AppAuthResponse> =
        Response.error(404, "".toResponseBody())

    override suspend fun exchangeTelegramAuth(request: TelegramExchangeRequest): Response<AppAuthResponse> =
        Response.error(404, "".toResponseBody())

    override suspend fun refreshSession(request: RefreshRequest): Response<AppAuthResponse> =
        Response.error(404, "".toResponseBody())

    override suspend fun revokeSession(sessionToken: String): Response<Unit> = Response.success(Unit)
    override suspend fun sendTelemetry(payload: TelemetryBatchPayload): Response<Unit> = Response.success(Unit)
    override suspend fun eiosData(sessionToken: String, force: String): Response<JsonObject> = dataResp
    override suspend fun eiosDeadlines(sessionToken: String): Response<JsonObject> = deadlinesResp
    override suspend fun eiosCourses(sessionToken: String): Response<JsonObject> = coursesResp
    override suspend fun eiosChatThreads(sessionToken: String): Response<JsonObject> = threadsResp
}

class EiosRepositoryTest {
    private fun obj(raw: String): JsonObject = Json.parseToJsonElement(raw).jsonObject

    @Test
    fun `parseEiosDataJson maps stats and disciplines`() {
        val parsed = parseEiosDataJson(
            obj(
                """
                {
                  "linked": true,
                  "fullName": "Иванов Иван",
                  "group": "ИС-251",
                  "data": {
                    "stats": { "gpa": "4.65", "attendance_pct": 94, "missed_hours": 4 },
                    "disciplines": [
                      {
                        "name": "Базы данных",
                        "teacher": "Лебедев И.А.",
                        "gpa": "4.5",
                        "missed": 2,
                        "marks": [
                          { "grade": "4" },
                          { "grade": 5 }
                        ]
                      }
                    ]
                  }
                }
                """.trimIndent(),
            ),
        )
        assertTrue(parsed.linked)
        assertEquals("ИС-251", parsed.group)
        assertEquals("4,65", parsed.gpa)
        assertEquals(94, parsed.attendancePct)
        assertEquals(4, parsed.missedHours)
        assertEquals(1, parsed.grades.size)
        assertEquals("5", parsed.grades.first().latest)
        assertEquals(listOf("4", "5"), parsed.grades.first().history)
    }

    @Test
    fun `parseEiosDataJson handles unlinked state`() {
        val parsed = parseEiosDataJson(obj("""{"status":"ok","linked":false}"""))
        assertFalse(parsed.linked)
        assertTrue(parsed.grades.isEmpty())
    }

    @Test
    fun `parseEiosDeadlinesJson classifies active soon and overdue`() {
        val now = 1_760_000_000L
        val tasks = parseEiosDeadlinesJson(
            obj(
                """
                {
                  "linked": true,
                  "deadlines": [
                    { "id": "1", "discipline": "Сети", "title": "Лаба 1", "deadline_ts": ${now - 3600} },
                    { "id": "2", "discipline": "БД", "title": "Практика 2", "deadline_ts": ${now + 86400} },
                    { "id": "3", "discipline": "Математика", "title": "Тест", "deadline_ts": ${now + 10 * 86400} }
                  ]
                }
                """.trimIndent(),
            ),
            nowEpochSec = now,
        )
        assertEquals(3, tasks.size)
        assertEquals(EiosTaskBucket.OVERDUE, tasks[0].bucket)
        assertEquals(EiosTaskBucket.SOON, tasks[1].bucket)
        assertEquals(EiosTaskBucket.ACTIVE, tasks[2].bucket)
    }

    @Test
    fun `parseEiosCoursesJson normalizes percentage and fractional progress`() {
        val courses = parseEiosCoursesJson(
            obj(
                """
                {
                  "linked": true,
                  "data": {
                    "courses": [
                      { "id": "1", "title": "Курс А", "progress": 75, "materials_count": 10, "sections_count": 3 },
                      { "id": "2", "title": "Курс Б", "progress": 0.4, "teacher": "Волкова" }
                    ]
                  }
                }
                """.trimIndent(),
            ),
        )
        assertEquals(2, courses.size)
        assertEquals(0.75f, courses[0].progress, 0.001f)
        assertTrue(courses[0].meta.contains("10 матер."))
        assertEquals(0.4f, courses[1].progress, 0.001f)
        assertEquals("Волкова", courses[1].meta)
    }

    @Test
    fun `parseEiosChatThreadsJson extracts preview and unread count`() {
        val threads = parseEiosChatThreadsJson(
            obj(
                """
                {
                  "linked": true,
                  "threads": [
                    {
                      "id": 12,
                      "title": "ИС-251",
                      "unread": 3,
                      "lastMessage": { "body": "Завтра пара", "authorName": "Староста", "mine": false, "createdAt": 1760000000 }
                    }
                  ]
                }
                """.trimIndent(),
            ),
        )
        assertEquals(1, threads.size)
        assertEquals("ИС-251", threads.first().title)
        assertEquals("Староста: Завтра пара", threads.first().preview)
        assertEquals(3, threads.first().unread)
    }

    @Test
    fun `loadSnapshot tolerates partial secondary endpoint failures`() = runTest {
        val api = FakeEiosApi(
            dataResp = Response.success(
                obj("""{"linked":true,"data":{"stats":{"gpa":"4.8","attendance_pct":96},"disciplines":[{"name":"Алгебра","gpa":"4.8","grades":["5"]}]}}"""),
            ),
            deadlinesResp = Response.error(503, "{}".toResponseBody()),
            coursesResp = Response.success(obj("""{"linked":true,"data":[{"title":"Курс 1","progress":0.5}]}""")),
            threadsResp = Response.error(502, "{}".toResponseBody()),
        )
        val repo = EiosRepository(api) { "jwt-token" }
        val result = repo.loadSnapshot()
        assertTrue(result is EiosLoadResult.Success)
        val snap = (result as EiosLoadResult.Success).snapshot
        assertTrue(snap.linked)
        assertEquals(1, snap.grades.size)
        assertFalse(snap.tasksAvailable)
        assertTrue(snap.coursesAvailable)
        assertFalse(snap.chatAvailable)
        assertEquals(1, snap.courses.size)
    }
}
