package ru.zifra42.app.core.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import ru.zifra42.app.core.model.BellsResponse
import ru.zifra42.app.core.model.GroupsResponse
import ru.zifra42.app.core.model.HealthResponse
import ru.zifra42.app.core.model.ScheduleDayDto
import ru.zifra42.app.core.model.WeekDto
import ru.zifra42.app.core.telemetry.TelemetryBatchPayload

@Serializable
data class EiosLoginRequest(
    val username: String,
    val password: String,
    val device_name: String,
    val app_version: String,
    val turnstile_token: String? = null,
    val turnstile_ua: String? = null,
    val tunnel_ticket: String? = null,
)

@Serializable
data class TelegramExchangeRequest(
    val code: String,
    val state: String,
    val device_name: String,
    val app_version: String,
    val tunnel_ticket: String? = null,
)

@Serializable
data class RefreshRequest(
    val refresh_token: String,
    val device_id: String? = null,
)

@Serializable
data class EiosRenewRequest(
    val turnstile_token: String? = null,
    val turnstile_ua: String? = null,
    val tunnel_ticket: String? = null,
    val force: Boolean = false,
)

@Serializable
data class EiosRenewResponse(
    val status: String = "ok",
    val renewed: Boolean = false,
    val eios_session_expires_at: Long? = null,
)

@Serializable
data class AppAuthResponse(
    val access_token: String,
    val refresh_token: String? = null,
    val device_id: String? = null,
    val display_name: String? = null,
    val eios_login: String? = null,
    val telegram_username: String? = null,
    val eios_linked: Boolean = false,
    val telegram_linked: Boolean = false,
    val group: String? = null,
    val is_admin: Boolean = false,
    val group_locked: Boolean = false,
    val eios_session_expires_at: Long? = null,
)

@Serializable
data class EiosChatOpenRequest(
    val peerId: Long,
)

@Serializable
data class EiosChatSendRequest(
    val threadId: Long,
    val body: String,
    val fileIds: List<Long> = emptyList(),
)

@Serializable
data class EiosChatReadRequest(
    val threadId: Long,
)

@Serializable
data class EiosAnswerRequest(
    val postId: Long,
    val body: String,
    val fileIds: List<Long> = emptyList(),
)

@Serializable
data class EiosCourseProgressRequest(
    val courseId: Long,
    val itemId: Long,
    val done: Boolean,
)

@Serializable
data class ToggleNotificationRequest(
    val field: String,
)

@Serializable
data class DigestDaysRequest(
    val day: Int? = null,
    val action: String? = null,
)

@Serializable
data class TestNotificationRequest(
    val type: String,
)

@Serializable
data class NewsReactionRequest(
    val emoji: String? = null,
)

@Serializable
data class NewsCommentCreateRequest(
    val body: String,
    val request_id: String,
)

@Serializable
data class DeliveryModeRequest(
    val delivery_mode: String,
)

@Serializable
data class PushTokenRequest(
    val device_id: String,
    val token: String,
    val platform: String = "android",
)

/**
 * Контракт реальных HTTP-методов Zifra 42.
 *
 * Пути и имена полей взяты из `server_rs/src/main.rs`, обработчиков
 * расписания и черновика `APP_AUTH_DRAFT.md`. Личные методы требуют
 * проверенный сервером `X-Session-Token` (или Bearer после внедрения app-auth).
 * Android не подписывает Telegram initData самостоятельно.
 */
interface ZifraApi {
    @GET("api/health")
    suspend fun health(): HealthResponse

    @GET("api/groups")
    suspend fun groups(
        @Header("X-Session-Token") sessionToken: String,
    ): GroupsResponse

    @GET("api/bells")
    suspend fun bells(
        @Header("X-Session-Token") sessionToken: String,
    ): BellsResponse

    @GET("api/schedule")
    suspend fun scheduleDay(
        @Header("X-Session-Token") sessionToken: String,
        @Query("group") group: String,
        @Query("date") date: String,
        @Query("subgroup") subgroup: Int,
        @Query("force") force: String,
    ): Response<ScheduleDayDto>

    @GET("api/week")
    suspend fun scheduleWeek(
        @Header("X-Session-Token") sessionToken: String,
        @Query("group") group: String,
        @Query("date") date: String,
        @Query("subgroup") subgroup: Int,
        @Query("force") force: String,
    ): Response<WeekDto>

    @POST("api/app-auth/eios/login")
    suspend fun loginWithEios(
        @Header("X-Session-Token") sessionToken: String? = null,
        @Body request: EiosLoginRequest,
    ): Response<AppAuthResponse>

    @POST("api/app-auth/telegram/exchange")
    suspend fun exchangeTelegramAuth(
        @Body request: TelegramExchangeRequest,
    ): Response<AppAuthResponse>

    @POST("api/app-auth/refresh")
    suspend fun refreshSession(
        @Body request: RefreshRequest,
    ): Response<AppAuthResponse>

    @POST("api/app-auth/eios/renew")
    suspend fun renewEiosSession(
        @Header("X-Session-Token") sessionToken: String,
        @Body request: EiosRenewRequest,
    ): Response<EiosRenewResponse>

    @POST("api/app-auth/revoke")
    suspend fun revokeSession(
        @Header("X-Session-Token") sessionToken: String,
    ): Response<Unit>

    @POST("api/app-telemetry")
    suspend fun sendTelemetry(
        @Body payload: TelemetryBatchPayload,
    ): Response<Unit>

    @GET("api/eios/data")
    suspend fun eiosData(
        @Header("X-Session-Token") sessionToken: String,
        @Query("force") force: String = "0",
    ): Response<JsonObject>

    @GET("api/eios/deadlines")
    suspend fun eiosDeadlines(
        @Header("X-Session-Token") sessionToken: String,
    ): Response<JsonObject>

    @GET("api/eios/courses")
    suspend fun eiosCourses(
        @Header("X-Session-Token") sessionToken: String,
    ): Response<JsonObject>

    @GET("api/eios/chat/threads")
    suspend fun eiosChatThreads(
        @Header("X-Session-Token") sessionToken: String,
        @Query("sync") sync: String? = null,
    ): Response<JsonObject>

    @GET("api/eios/chat/peers")
    suspend fun eiosChatPeers(
        @Header("X-Session-Token") sessionToken: String,
        @Query("q") query: String? = null,
    ): Response<JsonObject>

    @POST("api/eios/chat/open")
    suspend fun eiosChatOpen(
        @Header("X-Session-Token") sessionToken: String,
        @Body request: EiosChatOpenRequest,
    ): Response<JsonObject>

    @GET("api/eios/chat/messages")
    suspend fun eiosChatMessages(
        @Header("X-Session-Token") sessionToken: String,
        @Query("threadId") threadId: Long,
        @Query("after") after: Long? = null,
        @Query("before") before: Long? = null,
    ): Response<JsonObject>

    @POST("api/eios/chat/send")
    suspend fun eiosChatSend(
        @Header("X-Session-Token") sessionToken: String,
        @Body request: EiosChatSendRequest,
    ): Response<JsonObject>

    @Multipart
    @POST("api/eios/chat/upload")
    suspend fun eiosChatUploadFile(
        @Header("X-Session-Token") sessionToken: String,
        @Part("threadId") threadId: RequestBody,
        @Part file: MultipartBody.Part,
    ): Response<JsonObject>

    @POST("api/eios/chat/read")
    suspend fun eiosChatRead(
        @Header("X-Session-Token") sessionToken: String,
        @Body request: EiosChatReadRequest,
    ): Response<JsonObject>

    @POST("api/eios/answer")
    suspend fun eiosSubmitAnswer(
        @Header("X-Session-Token") sessionToken: String,
        @Body request: EiosAnswerRequest,
    ): Response<JsonObject>

    @Multipart
    @POST("api/eios/upload")
    suspend fun eiosUploadFile(
        @Header("X-Session-Token") sessionToken: String,
        @Part("room_id") roomId: RequestBody,
        @Part file: MultipartBody.Part,
    ): Response<JsonObject>

    @GET("api/eios/course_details")
    suspend fun eiosCourseDetails(
        @Header("X-Session-Token") sessionToken: String,
        @Query("course_id") courseId: Long,
        @Query("force") force: String = "0",
    ): Response<JsonObject>

    @POST("api/eios/course_progress")
    suspend fun eiosCourseProgress(
        @Header("X-Session-Token") sessionToken: String,
        @Body request: EiosCourseProgressRequest,
    ): Response<JsonObject>

    @GET("api/eios/rooms")
    suspend fun eiosRooms(
        @Header("X-Session-Token") sessionToken: String,
    ): Response<JsonObject>

    @GET("api/eios/posts")
    suspend fun eiosRoomPosts(
        @Header("X-Session-Token") sessionToken: String,
        @Query("roomId") roomId: Long,
    ): Response<JsonObject>

    @GET("api/app-push/pending")
    suspend fun appPushPending(
        @Header("X-Session-Token") sessionToken: String,
        @Query("after") after: Long = 0,
    ): Response<JsonObject>

    @POST("api/app-push/test")
    suspend fun appPushTest(
        @Header("X-Session-Token") sessionToken: String,
    ): Response<JsonObject>

    @POST("api/app-push/preferences")
    suspend fun appPushPreferences(
        @Header("X-Session-Token") sessionToken: String,
        @Body request: DeliveryModeRequest,
    ): Response<JsonObject>

    @POST("api/app-push/fcm-token")
    suspend fun appPushRegisterFcmToken(
        @Header("X-Session-Token") sessionToken: String,
        @Body request: PushTokenRequest,
    ): Response<JsonObject>

    @DELETE("api/app-push/fcm-token")
    suspend fun appPushDeleteFcmToken(
        @Header("X-Session-Token") sessionToken: String,
        @Query("device_id") deviceId: String? = null,
    ): Response<JsonObject>

    @GET("api/digest/summary")
    suspend fun digestSummary(
        @Header("X-Session-Token") sessionToken: String,
        @Query("group") group: String? = null,
        @Query("subgroup") subgroup: Int? = null,
    ): Response<JsonObject>

    @GET("api/user/profile")
    suspend fun userProfile(
        @Header("X-Session-Token") sessionToken: String,
        @Query("group") group: String? = null,
    ): Response<JsonObject>

    @POST("api/user/toggle_notification")
    suspend fun toggleNotification(
        @Header("X-Session-Token") sessionToken: String,
        @Body request: ToggleNotificationRequest,
    ): Response<JsonObject>

    @POST("api/user/digest_days")
    suspend fun updateDigestDays(
        @Header("X-Session-Token") sessionToken: String,
        @Body request: DigestDaysRequest,
    ): Response<JsonObject>

    @POST("api/user/test_notification")
    suspend fun testNotification(
        @Header("X-Session-Token") sessionToken: String,
        @Body request: TestNotificationRequest,
    ): Response<JsonObject>

    @GET("api/academic_calendar")
    suspend fun academicCalendar(
        @Header("X-Session-Token") sessionToken: String,
        @Query("group") group: String,
        @Query("date") date: String,
    ): Response<JsonObject>

    @GET("api/news/unread")
    suspend fun newsUnread(
        @Header("X-Session-Token") sessionToken: String,
    ): Response<JsonObject>

    @GET("api/news")
    suspend fun newsFeed(
        @Header("X-Session-Token") sessionToken: String,
        @Query("kind") kind: String,
        @Header("X-Zifra-News-Palette") palette: String = "extended",
    ): Response<JsonObject>

    @PUT("api/news/{postId}/read")
    suspend fun markNewsRead(
        @Header("X-Session-Token") sessionToken: String,
        @Path("postId") postId: String,
    ): Response<JsonObject>

    @PUT("api/news/{postId}/reaction")
    suspend fun setNewsReaction(
        @Header("X-Session-Token") sessionToken: String,
        @Path("postId") postId: String,
        @Body request: NewsReactionRequest,
        @Header("X-Zifra-News-Palette") palette: String = "extended",
    ): Response<JsonObject>

    @GET("api/news/{postId}/comments")
    suspend fun newsComments(
        @Header("X-Session-Token") sessionToken: String,
        @Path("postId") postId: String,
        @Header("X-Zifra-News-Palette") palette: String = "extended",
    ): Response<JsonObject>

    @POST("api/news/{postId}/comments")
    suspend fun postNewsComment(
        @Header("X-Session-Token") sessionToken: String,
        @Path("postId") postId: String,
        @Body request: NewsCommentCreateRequest,
        @Header("X-Zifra-News-Palette") palette: String = "extended",
    ): Response<JsonObject>

    @retrofit2.http.DELETE("api/news/{postId}/comments/{commentId}")
    suspend fun deleteNewsComment(
        @Header("X-Session-Token") sessionToken: String,
        @Path("postId") postId: String,
        @Path("commentId") commentId: String,
    ): Response<JsonObject>
}
