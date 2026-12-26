package ru.zifra42.app.core.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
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
import ru.zifra42.app.core.network.TelegramExchangeRequest
import ru.zifra42.app.core.network.TestNotificationRequest
import ru.zifra42.app.core.network.ToggleNotificationRequest
import ru.zifra42.app.core.network.ZifraApi
import ru.zifra42.app.core.telemetry.TelemetryBatchPayload

private class FakeEiosApi(
    private val dataResp: Response<JsonObject> = Response.error(404, "".toResponseBody()),
    private val deadlinesResp: Response<JsonObject> = Response.error(404, "".toResponseBody()),
    private val coursesResp: Response<JsonObject> = Response.error(404, "".toResponseBody()),
    private val threadsResp: Response<JsonObject> = Response.error(404, "".toResponseBody()),
    private val sendResp: Response<JsonObject> = Response.success(Json.parseToJsonElement("""{"status":"ok"}""").jsonObject),
    private val answerResp: Response<JsonObject> = Response.success(Json.parseToJsonElement("""{"status":"ok"}""").jsonObject),
    private val progressResp: Response<JsonObject> = Response.success(Json.parseToJsonElement("""{"status":"ok"}""").jsonObject),
    private val uploadResp: Response<JsonObject> = Response.success(Json.parseToJsonElement("""{"status":"ok","file":{"id":77,"name":"report.pdf"}}""").jsonObject),
    private val roomPostsResp: suspend (String, Long) -> Response<JsonObject> = { _, _ -> Response.error(404, "".toResponseBody()) },
    private val gradesProducer: suspend (String) -> Response<JsonObject> = { dataResp },
    private val deadlinesProducer: suspend (String) -> Response<JsonObject> = { deadlinesResp },
    private val peersProducer: suspend (String) -> Response<JsonObject> = { Response.error(404, "".toResponseBody()) },
    private val chatMessagesProducer: suspend (String, Long, Long?, Long?) -> Response<JsonObject> =
        { _, _, _, _ -> Response.error(404, "".toResponseBody()) },
) : ZifraApi {
    var lastChatSend: EiosChatSendRequest? = null
    var lastAnswer: EiosAnswerRequest? = null
    var lastProgress: EiosCourseProgressRequest? = null
    var uploadCalls: Int = 0
    var chatUploadCalls: Int = 0
    var deadlineCalls = 0
    var roomPostsCalls = 0
    var peerCalls = 0
    var chatReadCalls = 0

    override suspend fun health(): HealthResponse = HealthResponse()
    override suspend fun groups(sessionToken: String): GroupsResponse = GroupsResponse()
    override suspend fun bells(sessionToken: String): BellsResponse = BellsResponse()
    override suspend fun scheduleDay(sessionToken: String, group: String, date: String, subgroup: Int, force: String): Response<ScheduleDayDto> =
        Response.error(404, "".toResponseBody())
    override suspend fun scheduleWeek(sessionToken: String, group: String, date: String, subgroup: Int, force: String): Response<WeekDto> =
        Response.error(404, "".toResponseBody())
    override suspend fun loginWithEios(sessionToken: String?, request: EiosLoginRequest): Response<AppAuthResponse> = Response.error(404, "".toResponseBody())
    override suspend fun exchangeTelegramAuth(request: TelegramExchangeRequest): Response<AppAuthResponse> = Response.error(404, "".toResponseBody())
    override suspend fun refreshSession(request: RefreshRequest): Response<AppAuthResponse> = Response.error(404, "".toResponseBody())
    override suspend fun renewEiosSession(sessionToken: String, request: EiosRenewRequest): Response<EiosRenewResponse> = Response.error(404, "".toResponseBody())
    override suspend fun revokeSession(sessionToken: String): Response<Unit> = Response.success(Unit)
    override suspend fun sendTelemetry(payload: TelemetryBatchPayload): Response<Unit> = Response.success(Unit)
    override suspend fun eiosData(sessionToken: String, force: String): Response<JsonObject> = gradesProducer(sessionToken)
    override suspend fun eiosDeadlines(sessionToken: String): Response<JsonObject> {
        deadlineCalls++
        return deadlinesProducer(sessionToken)
    }
    override suspend fun eiosCourses(sessionToken: String): Response<JsonObject> = coursesResp
    override suspend fun eiosChatThreads(sessionToken: String, sync: String?): Response<JsonObject> = threadsResp
    override suspend fun eiosChatPeers(sessionToken: String, query: String?): Response<JsonObject> {
        peerCalls++
        return peersProducer(sessionToken)
    }
    override suspend fun eiosChatOpen(sessionToken: String, request: EiosChatOpenRequest): Response<JsonObject> = Response.error(404, "".toResponseBody())
    override suspend fun eiosChatMessages(sessionToken: String, threadId: Long, after: Long?, before: Long?): Response<JsonObject> =
        chatMessagesProducer(sessionToken, threadId, after, before)
    override suspend fun eiosChatSend(sessionToken: String, request: EiosChatSendRequest): Response<JsonObject> {
        lastChatSend = request
        return sendResp
    }
    override suspend fun eiosChatRead(sessionToken: String, request: EiosChatReadRequest): Response<JsonObject> {
        chatReadCalls++
        return Response.success(Json.parseToJsonElement("""{"status":"ok"}""").jsonObject)
    }
    override suspend fun eiosSubmitAnswer(sessionToken: String, request: EiosAnswerRequest): Response<JsonObject> {
        lastAnswer = request
        return answerResp
    }
    override suspend fun eiosUploadFile(sessionToken: String, roomId: okhttp3.RequestBody, file: okhttp3.MultipartBody.Part): Response<JsonObject> {
        uploadCalls += 1
        return uploadResp
    }
    override suspend fun eiosChatUploadFile(sessionToken: String, threadId: okhttp3.RequestBody, file: okhttp3.MultipartBody.Part): Response<JsonObject> {
        chatUploadCalls += 1
        return uploadResp
    }
    override suspend fun eiosCourseDetails(sessionToken: String, courseId: Long, force: String): Response<JsonObject> =
        Response.error(404, "".toResponseBody())
    override suspend fun eiosCourseProgress(sessionToken: String, request: EiosCourseProgressRequest): Response<JsonObject> {
        lastProgress = request
        return progressResp
    }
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
    override suspend fun eiosRoomPosts(sessionToken: String, roomId: Long): Response<JsonObject> {
        roomPostsCalls++
        return roomPostsResp(sessionToken, roomId)
    }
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
    fun `parseEiosDeadlinesJson classifies tasks and parses attachments`() {
        val now = 1_760_000_000L
        val tasks = parseEiosDeadlinesJson(
            obj(
                """
                {
                  "linked": true,
                  "deadlines": [
                    { "id": "1", "post_id": 42, "discipline": "Сети", "title": "Лаба 1", "body": "Описание", "deadline_ts": ${now - 3600}, "files": [{ "id": 9, "name": "lab.pdf", "mime": "application/pdf" }] },
                    { "id": "2", "discipline": "БД", "title": "Практика 2", "deadline_ts": ${now + 86400} },
                    { "id": "3", "discipline": "Математика", "title": "Тест", "deadline_ts": ${now + 10 * 86400} }
                  ]
                }
                """.trimIndent(),
            ),
            nowEpochSec = now,
            apiBaseUrl = "https://zifra42.dpdns.org/",
        )
        assertEquals(3, tasks.size)
        assertEquals(EiosTaskBucket.OVERDUE, tasks[0].bucket)
        assertEquals(42L, tasks[0].postId)
        assertEquals("Описание", tasks[0].description)
        assertEquals(1, tasks[0].files.size)
        assertTrue(tasks[0].files.first().url.startsWith("https://zifra42.dpdns.org/api/eios/download?"))
        assertEquals(EiosTaskBucket.SOON, tasks[1].bucket)
        assertEquals(EiosTaskBucket.ACTIVE, tasks[2].bucket)
    }

    @Test
    fun `truncateAtWordBoundary never slices mid-word`() {
        val text = "Задание 1. Добавьте гоночную трассу на страницу. Добавьте миниатюру машины на трассу."
        val short = truncateAtWordBoundary(text, maxChars = 64)
        assertFalse("Should not cut mid-word: $short", short.endsWith("на тр..."))
        assertTrue(short.length <= 68)
    }

    @Test
    fun `resolveReadableTaskTitle replaces bare date with description`() {
        assertEquals(
            "Подготовить отчёт по лабораторной работе 4",
            resolveReadableTaskTitle(
                title = "21.12.26",
                description = "Подготовить отчёт по лабораторной работе 4",
                subject = "Базы данных",
            ),
        )
        assertEquals(
            "Практическая работа 2",
            resolveReadableTaskTitle("Практическая работа 2", "Описание", "Сети"),
        )
    }

    @Test
    fun `parseEiosRoomsJson and parseEiosRoomPostsJson parse catalog and answers`() {
        val rooms = parseEiosRoomsJson(
            obj("""{"rooms":[{"id":12,"subject":"Базы данных","teachers":"Иванов И.И.","postsCount":4,"lastPostAt":1760000100}]}"""),
        )
        assertEquals(1, rooms.size)
        assertEquals(12L, rooms[0].id)
        assertEquals("Базы данных", rooms[0].subject)
        assertEquals(4, rooms[0].postsCount)

        val posts = parseEiosRoomPostsJson(
            obj(
                """
                {"posts":[{
                  "id": 99,
                  "body": "Выполнить задание по SQL",
                  "authorName": "Иванов И.И.",
                  "lessonDate": "2026-12-20",
                  "deadlineAt": 1766500000,
                  "files": [{"id": 5, "name": "task.pdf", "mime": "application/pdf"}],
                  "answer": {"id": "a1", "body": "Готово", "mark": "5"}
                }]}
                """.trimIndent(),
            ),
            roomId = 12L,
            apiBaseUrl = "https://zifra42.dpdns.org/",
        )
        assertEquals(1, posts.size)
        assertTrue(posts[0].isGraded)
        assertEquals("5", posts[0].answer?.mark)
        assertEquals(1, posts[0].files.size)
    }

    @Test
    fun `parseEiosCoursesJson normalizes real server fields and progress`() {
        val courses = parseEiosCoursesJson(
            obj(
                """
                {
                  "linked": true,
                  "data": {
                    "courses": [
                      { "id": 10, "title": "Курс А", "progress_pct": 75, "items_total": 12, "progress_count": 9, "tests": [{ "id": 1 }, { "id": 2 }] },
                      { "id": 20, "title": "Курс Б", "progress": 0.4, "teacher": "Волкова" }
                    ]
                  }
                }
                """.trimIndent(),
            ),
        )
        assertEquals(2, courses.size)
        assertEquals(10L, courses[0].numericId)
        assertEquals(0.75f, courses[0].progress, 0.001f)
        assertTrue(courses[0].meta.contains("9 из 12 матер."))
        assertTrue(courses[0].meta.contains("2 теста"))
        assertEquals(0.4f, courses[1].progress, 0.001f)
        assertEquals("Волкова", courses[1].meta)
    }

    @Test
    fun `parseEiosCourseDetailsJson unwraps data course and progress_items`() {
        val details = parseEiosCourseDetailsJson(
            obj(
                """
                {
                  "data": {
                    "course": {
                      "title": "Базы данных",
                      "progress_items": { "101": true },
                      "sections": [
                        {
                          "title": "Раздел 1",
                          "items": [
                            { "id": 101, "title": "Лекция 1", "kind": "pdf", "files": [{ "id": 5, "name": "l1.pdf" }] }
                          ]
                        }
                      ],
                      "tests": [
                        { "id": 9, "title": "Итоговый тест", "grade": "5", "completed": true }
                      ]
                    }
                  }
                }
                """.trimIndent(),
            ),
            courseId = 77L,
            apiBaseUrl = "https://zifra42.dpdns.org/",
        )
        assertEquals(77L, details.courseId)
        assertEquals(2, details.sections.size)
        assertTrue(details.sections[0].items.first().done)
        assertTrue(details.sections[0].items.first().files.first().url.contains("course_id=77"))
        assertEquals("Тесты курса", details.sections[1].title)
    }

    @Test
    fun `parseEiosChatThreadsJson handles group initials and attachment-only preview`() {
        val threads = parseEiosChatThreadsJson(
            obj(
                """
                {
                  "linked": true,
                  "threads": [
                    {
                      "id": 12,
                      "title": "ИИ-251",
                      "unread": 3,
                      "lastMessage": { "body": "", "authorName": "Головина Алена Валерьевна", "mine": false, "createdAt": 1760000000 }
                    }
                  ]
                }
                """.trimIndent(),
            ),
        )
        assertEquals(1, threads.size)
        assertEquals(12L, threads.first().numericId)
        assertEquals("ИИ", threads.first().initials)
        assertEquals("Головина Алена Валерьевна: Вложение", threads.first().preview)
        assertEquals(3, threads.first().unread)
    }

    @Test
    fun `parseEiosChatMessagesJson parses messages and attachments`() {
        val messages = parseEiosChatMessagesJson(
            obj(
                """
                {
                  "messages": [
                    { "id": 1, "senderName": "Куратор", "body": "Привет", "mine": false, "createdAt": 1760000000, "files": [{ "id": 8, "name": "plan.pdf" }] },
                    { "id": 2, "body": "Принял", "mine": true, "deleted": false, "createdAt": 1760000100 }
                  ]
                }
                """.trimIndent(),
            ),
            apiBaseUrl = "https://zifra42.dpdns.org/",
        )
        assertEquals(2, messages.size)
        assertEquals("Куратор", messages[0].senderName)
        assertEquals(1, messages[0].files.size)
        assertTrue(messages[0].files.first().url.contains("api/eios/chat/file?fileId=8"))
        assertTrue(messages[1].isMine)
    }

    @Test
    fun `chat history reads a before cursor and nested page metadata without marking read`() = runTest {
        val requests = mutableListOf<Triple<Long, Long?, Long?>>()
        val api = FakeEiosApi(chatMessagesProducer = { _, thread, after, before ->
            requests += Triple(thread, after, before)
            Response.success(if (before == null) obj(
                """{"status":"ok","linked":true,"data":{"hasMore":true,"messages":[{"id":"20","body":"Новый"}, {"id":21,"body":"Файл","files":[{"id":7,"name":"plan.pdf"}]}],"pinned":{"id":12,"body":"Закреплённое сообщение"}}}""",
            ) else obj(
                """{"status":"ok","linked":true,"data":{"hasMore":false,"messages":[{"id":10,"body":"Ранний"},{"id":20,"body":"Повтор"}]}}""",
            ))
        })
        val repository = EiosRepository(api, tokenProvider = { "test-jwt" })
        val newest = (repository.loadChatPage(5) as EiosActionResult.Success).value
        val older = (repository.loadChatPage(5, before = newest.messages.first().id) as EiosActionResult.Success).value
        assertEquals(listOf(Triple(5L, null, null), Triple(5L, null, 20L)), requests)
        assertTrue(newest.hasMore)
        assertEquals(12L, newest.pinned?.id)
        assertTrue(newest.messages.last().files.single().url.contains("api/eios/chat/file?fileId=7"))
        assertEquals(listOf(10L, 20L), older.messages.map { it.id })
        assertFalse(older.hasMore)
        assertEquals(0, api.chatReadCalls)
    }

    @Test
    fun `chat page rejects fabricated cursors and malformed envelopes`() {
        val page = parseEiosChatPageJson(obj(
            """{"data":{"hasMore":true,"messages":[{"body":"no id"},{"id":0},{"id":-3},{"id":8,"deleted":true,"files":[{"id":1}]}],"pinned":{"id":0}}}""",
        ))!!
        assertEquals(listOf(8L), page.messages.map { it.id })
        assertTrue(page.messages.single().files.isEmpty())
        assertNull(page.pinned)
        assertNull(parseEiosChatPageJson(obj("""{"status":"error","message":"not ready"}""")))
        assertNull(parseEiosChatPageJson(obj("""{"status":"ok","data":{}}""")))
    }

    @Test
    fun `late chat history is rejected after account changes`() = runTest {
        var token = "old-test-session"
        val api = FakeEiosApi(chatMessagesProducer = { _, _, _, _ ->
            token = "new-test-session"
            Response.success(obj("""{"data":{"messages":[{"id":8,"body":"Старый аккаунт"}]}}"""))
        })
        val repo = EiosRepository(api, tokenProvider = { token })
        assertTrue(repo.loadChatPage(9, before = 20) is EiosActionResult.Error)
    }

    @Test
    fun `primary EIOS verification failure is not a logout or a secondary fetch`() = runTest {
        val api = FakeEiosApi(dataResp = Response.error(403, """{"code":"eios_captcha_required"}""".toResponseBody()))
        val repo = EiosRepository(api, { "fixture" }, "https://example.invalid/")
        for (res in listOf(repo.loadGradesStage(), repo.loadSnapshot())) {
            assertTrue(res is EiosLoadResult.Error)
            assertTrue((res as EiosLoadResult.Error).message.contains("официальным сайтом"))
        }
        assertEquals(0, api.deadlineCalls)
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
        val repo = EiosRepository(api, { "jwt-token" }, "https://zifra42.dpdns.org/")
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

    @Test
    fun `mutations send expected payloads to api`() = runTest {
        val ok = Response.success(obj("""{"status":"ok"}"""))
        val api = FakeEiosApi(ok, ok, ok, ok)
        val repo = EiosRepository(api, { "jwt-token" }, "https://zifra42.dpdns.org/")

        assertTrue(repo.sendChatMessage(12L, "Добрый день") is EiosActionResult.Success)
        assertEquals(12L, api.lastChatSend?.threadId)
        assertEquals("Добрый день", api.lastChatSend?.body)

        assertTrue(repo.submitTaskAnswer(42L, "Готово") is EiosActionResult.Success)
        assertEquals(42L, api.lastAnswer?.postId)

        assertTrue(repo.setCourseItemDone(77L, 101L, true) is EiosActionResult.Success)
        assertEquals(77L, api.lastProgress?.courseId)
        assertEquals(101L, api.lastProgress?.itemId)
        assertEquals(true, api.lastProgress?.done)
    }

    @Test
    fun `parseEiosDataJson filters zero marks, computes fallback GPA, and parses Russian dates and debts`() {
        val parsed = parseEiosDataJson(
            obj(
                """
                {
                  "linked": true,
                  "data": {
                    "stats": { "gpa": "4.38", "attendance_pct": 57, "missed_hours": 232 },
                    "rating": { "rank": 5, "total": 24 },
                    "disciplines": [
                      {
                        "name": "Информатика",
                        "teacher": "Иванова О.П.",
                        "missed_hours": 4,
                        "marks": [
                          { "date": "8 сентября 2026 г.", "grade": "0", "attendance": "нб", "task": "Лекция 1" },
                          { "date": "15 сентября 2026 г.", "grade": "5", "task": "Практика 1" },
                          { "date": "22 сентября 2026 г.", "grade": "4", "task": "Практика 2" }
                        ]
                      }
                    ],
                    "recent_grades": [
                      { "disc": "Информатика", "type": "Оценка", "grade": "0", "date": "8 сентября 2026 г." },
                      { "disc": "Информатика", "type": "Практика 2", "grade": "4", "date": "22 сентября 2026 г.", "is_new": true }
                    ],
                    "debts": [
                      { "discipline": "Физика", "title": "Лабораторная 3", "reason": "Не сдана" }
                    ]
                  }
                }
                """.trimIndent(),
            ),
        )
        assertEquals(1, parsed.grades.size)
        val inf = parsed.grades[0]
        assertEquals(listOf("5", "4"), inf.history)
        assertEquals("4", inf.latest)
        assertEquals("4,50", inf.average)
        assertEquals(3, inf.marks.size)
        assertTrue(inf.marks[0].absent)
        assertEquals("2026-09-08", inf.marks[0].isoDate)
        assertEquals(null, inf.marks[0].grade)
        assertEquals(1, parsed.recentGrades.size)
        assertEquals("22 сен", parsed.recentGrades[0].dateShort)
        assertEquals("4", parsed.recentGrades[0].grade)
        assertTrue(parsed.recentGrades[0].isNew)
        assertEquals(1, parsed.debts.size)
        assertEquals("Физика", parsed.debts[0].subject)
        assertEquals(5, parsed.groupRank)
        assertEquals(24, parsed.groupTotal)
    }

    @Test
    fun `uploadTaskFile parses uploaded id and submit sends fileIds`() = runTest {
        val api = FakeEiosApi()
        val repo = EiosRepository(api = api, tokenProvider = { "test-jwt" })
        val uploaded = repo.uploadTaskFile(
            roomId = 15L,
            fileName = "dir/report.pdf",
            bytes = "hello".toByteArray(),
            mimeType = "application/pdf",
        )
        assertTrue(uploaded is EiosActionResult.Success)
        val file = (uploaded as EiosActionResult.Success).value
        assertEquals(77L, file.id)
        assertEquals("report.pdf", file.name)
        assertEquals(1, api.uploadCalls)

        val submitted = repo.submitTaskAnswer(postId = 42L, bodyText = "", fileIds = listOf(file.id, file.id))
        assertTrue(submitted is EiosActionResult.Success)
        assertEquals(listOf(77L), api.lastAnswer?.fileIds)
    }

    @Test
    fun `late grades from previous session cannot replace current journal`() = runTest {
        var token: String? = "test-alpha"
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val api = FakeEiosApi(gradesProducer = { current ->
            if (current == "test-alpha") {
                started.complete(Unit)
                release.await()
            }
            val name = if (current == "test-alpha") "Account A" else "Account B"
            Response.success(obj("""{"linked":true,"fullName":"$name"}"""))
        })
        val repo = EiosRepository(api, { token })
        val stale = async { repo.loadGradesStage() }
        started.await()
        token = "test-beta"
        val current = repo.loadGradesStage() as EiosLoadResult.Success
        assertEquals("Account B", current.snapshot.fullName)
        release.complete(Unit)
        assertTrue(stale.await() is EiosLoadResult.Error)
        assertEquals("Account B", repo.cachedSnapshotOrNull()?.fullName)
        token = null
        assertEquals(null, repo.cachedSnapshotOrNull())
    }

    @Test
    fun `explicit cache clear invalidates in flight grades under same token`() = runTest {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val api = FakeEiosApi(gradesProducer = {
            started.complete(Unit)
            release.await()
            Response.success(obj("""{"linked":true,"fullName":"Old data"}"""))
        })
        val repo = EiosRepository(api, { "test-alpha" })
        val stale = async { repo.loadGradesStage() }
        started.await()
        repo.clearSessionCache()
        release.complete(Unit)
        assertTrue(stale.await() is EiosLoadResult.Error)
        assertEquals(null, repo.cachedSnapshotOrNull())
    }

    @Test
    fun `obsolete task stage cannot merge into new account grades`() = runTest {
        var token: String? = "test-alpha"
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val api = FakeEiosApi(
            gradesProducer = { current ->
                val name = if (current == "test-alpha") "Account A" else "Account B"
                Response.success(obj("""{"linked":true,"fullName":"$name"}"""))
            },
            deadlinesProducer = {
                started.complete(Unit)
                release.await()
                Response.success(obj("""{"deadlines":[{"id":11,"title":"Old task"}]}"""))
            },
        )
        val repo = EiosRepository(api, { token })
        assertTrue(repo.loadGradesStage() is EiosLoadResult.Success)
        val stale = async { repo.loadTasksAndRoomsStage() }
        started.await()
        token = "test-beta"
        val current = repo.loadGradesStage() as EiosLoadResult.Success
        assertEquals("Account B", current.snapshot.fullName)
        release.complete(Unit)
        assertEquals(null, stale.await())
        assertEquals("Account B", repo.cachedSnapshotOrNull()?.fullName)
        assertTrue(repo.cachedSnapshotOrNull()?.tasks.orEmpty().isEmpty())
    }

    @Test
    fun `obsolete full journal primary cannot fan out additional requests`() = runTest {
        var token: String? = "test-alpha"
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val api = FakeEiosApi(gradesProducer = {
            started.complete(Unit)
            release.await()
            Response.success(obj("""{"linked":true,"fullName":"Account A"}"""))
        })
        val repo = EiosRepository(api, { token })
        val stale = async { repo.loadSnapshot() }
        started.await()
        token = "test-beta"
        release.complete(Unit)
        assertTrue(stale.await() is EiosLoadResult.Error)
        assertEquals(0, api.deadlineCalls)
    }

    @Test
    fun `late private peer cache result cannot replace new session peers`() = runTest {
        var token: String? = "test-alpha"
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val api = FakeEiosApi(peersProducer = { current ->
            if (current == "test-alpha") {
                started.complete(Unit)
                release.await()
            }
            val name = if (current == "test-alpha") "Peer A" else "Peer B"
            Response.success(obj("""{"peers":[{"id":5,"name":"$name"}]}"""))
        })
        val repo = EiosRepository(api, { token })
        val stale = async { repo.loadChatPeers() }
        started.await()
        token = "test-beta"
        val current = repo.loadChatPeers() as EiosActionResult.Success
        assertEquals("Peer B", current.value.peers.single().name)
        release.complete(Unit)
        assertTrue(stale.await() is EiosActionResult.Error)
        val cached = repo.loadChatPeers() as EiosActionResult.Success
        assertEquals("Peer B", cached.value.peers.single().name)
        assertEquals(2, api.peerCalls)
    }

    @Test
    fun `room posts cache is reused for same session but requires current authentication`() = runTest {
        var token: String? = "test-alpha"
        val api = FakeEiosApi(roomPostsResp = { _, _ ->
            Response.success(obj("""{"posts":[{"id":11,"title":"Account A data"}]}"""))
        })
        val repo = EiosRepository(api, { token })
        assertTrue(repo.loadRoomPosts(42L) is EiosActionResult.Success)
        assertTrue(repo.loadRoomPosts(42L) is EiosActionResult.Success)
        assertEquals(1, api.roomPostsCalls)
        token = null
        assertTrue(repo.loadRoomPosts(42L) is EiosActionResult.Error)
        assertEquals(1, api.roomPostsCalls)
        token = "test-alpha"
        assertTrue(repo.loadRoomPosts(42L) is EiosActionResult.Success)
        assertEquals(2, api.roomPostsCalls)
    }

    @Test
    fun `room posts belonging to another session are not served from cache`() = runTest {
        var token: String? = "test-alpha"
        val api = FakeEiosApi(roomPostsResp = { current, _ ->
            val title = if (current == "test-alpha") "Account A data" else "Account B data"
            Response.success(obj("""{"posts":[{"id":11,"title":"$title"}]}"""))
        })
        val repo = EiosRepository(api, { token })
        val first = repo.loadRoomPosts(42L) as EiosActionResult.Success
        assertEquals("Account A data", first.value.single().title)
        token = "test-beta"
        val second = repo.loadRoomPosts(42L) as EiosActionResult.Success
        assertEquals("Account B data", second.value.single().title)
        assertEquals(2, api.roomPostsCalls)
    }

    @Test
    fun `room posts response from a previous session is discarded`() = runTest {
        var token: String? = "test-alpha"
        val requestStarted = CompletableDeferred<Unit>()
        val finishOldRequest = CompletableDeferred<Unit>()
        val api = FakeEiosApi(roomPostsResp = { current, _ ->
            if (current == "test-alpha") {
                requestStarted.complete(Unit)
                finishOldRequest.await()
            }
            val title = if (current == "test-alpha") "Account A data" else "Account B data"
            Response.success(obj("""{"posts":[{"id":11,"title":"$title"}]}"""))
        })
        val repo = EiosRepository(api, { token })
        val stale = async { repo.loadRoomPosts(42L) }
        requestStarted.await()
        token = "test-beta"
        val current = repo.loadRoomPosts(42L) as EiosActionResult.Success
        assertEquals("Account B data", current.value.single().title)
        finishOldRequest.complete(Unit)
        assertTrue(stale.await() is EiosActionResult.Error)
        val cached = repo.loadRoomPosts(42L) as EiosActionResult.Success
        assertEquals("Account B data", cached.value.single().title)
        assertEquals(2, api.roomPostsCalls)
    }

    @Test
    fun `clearing room posts cache invalidates in flight response even with unchanged token`() = runTest {
        val requestStarted = CompletableDeferred<Unit>()
        val finishOldRequest = CompletableDeferred<Unit>()
        val api = FakeEiosApi(roomPostsResp = { _, _ ->
            requestStarted.complete(Unit)
            finishOldRequest.await()
            Response.success(obj("""{"posts":[{"id":11,"title":"Test data"}]}"""))
        })
        val repo = EiosRepository(api, { "test-alpha" })
        val stale = async { repo.loadRoomPosts(42L) }
        requestStarted.await()
        repo.clearSessionCache()
        finishOldRequest.complete(Unit)
        assertTrue(stale.await() is EiosActionResult.Error)
        assertTrue(repo.loadRoomPosts(42L) is EiosActionResult.Success)
        assertEquals(2, api.roomPostsCalls)
    }

    @Test
    fun `uploadTaskFile rejects oversized payload before network`() = runTest {
        val api = FakeEiosApi()
        val repo = EiosRepository(api = api, tokenProvider = { "test-jwt" })
        val huge = ByteArray(20 * 1024 * 1024 + 1)
        val res = repo.uploadTaskFile(roomId = 15L, fileName = "big.bin", bytes = huge)
        assertTrue(res is EiosActionResult.Error)
        assertEquals(0, api.uploadCalls)
    }

    @Test
    fun `attachment media classifiers decode UTF8 names and distinguish images and videos`() {
        val photo = EiosAttachment(
            id = "1",
            name = "%D0%A4%D0%BE%D1%82%D0%BE%20%D0%B8%D0%B7%20%D1%87%D0%B0%D1%82%D0%B0.PNG",
            mime = null,
            sizeBytes = null,
            url = "https://zifra42.dpdns.org/api/eios/chat/file?id=1",
        )
        val video = EiosAttachment(
            id = "2",
            name = "lecture.mp4",
            mime = "video/mp4",
            sizeBytes = null,
            url = "https://zifra42.dpdns.org/api/eios/chat/file?id=2",
            kind = "video",
        )
        val doc = EiosAttachment(
            id = "3",
            name = "report.pdf",
            mime = "application/pdf",
            sizeBytes = null,
            url = "https://zifra42.dpdns.org/api/eios/chat/file?id=3",
        )
        assertEquals("png", attachmentExtension(photo.name))
        assertTrue(isImageAttachment(photo))
        assertFalse(isVideoAttachment(photo))
        assertTrue(isVideoAttachment(video))
        assertFalse(isImageAttachment(video))
        assertFalse(isImageAttachment(doc))
        assertFalse(isVideoAttachment(doc))
        assertEquals("1,5 МБ", formatAttachmentBytes(1_572_864L))
    }

    @Test
    fun `uploadChatFile and sendChatMessage forward uploaded file ids`() = runTest {
        val api = FakeEiosApi(
            uploadResp = Response.success(obj("""{"file":{"id":777,"name":"photo.jpg"}}""")),
            sendResp = Response.success(obj("""{"status":"ok"}""")),
        )
        val repo = EiosRepository(api = api, tokenProvider = { "test-jwt" })
        val uploaded = repo.uploadChatFile(threadId = 42L, fileName = "photo.jpg", bytes = byteArrayOf(1, 2, 3), mimeType = "image/jpeg")
        assertTrue(uploaded is EiosActionResult.Success)
        uploaded as EiosActionResult.Success
        assertEquals(777L, uploaded.value.id)
        assertEquals(1, api.chatUploadCalls)

        val sent = repo.sendChatMessage(threadId = 42L, bodyText = "", fileIds = listOf(777L, 777L))
        assertTrue(sent is EiosActionResult.Success)
        assertEquals(listOf(777L), api.lastChatSend?.fileIds)
    }
}
