package ru.zifra42.app.core.network

import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import ru.zifra42.app.core.auth.AuthResult
import ru.zifra42.app.core.auth.toLoginFailure
import ru.zifra42.app.core.security.AuthMethod

class ApiProblemTest {
    private fun login(status: Int, code: String, edge: Boolean = false): String {
        val problem = ApiProblem(status, code, edge)
        return (problem.toLoginFailure(AuthMethod.EIOS) as AuthResult.Error).message
    }

    @Test fun loginSeparatesWrongCredentialsFromCaptchaBanAndOpaqueDenial() {
        assertTrue(login(401, "eios_credentials").contains("Неверный логин"))
        assertEquals(EIOS_CHECK_MESSAGE, login(403, "eios_captcha_required"))
        assertEquals(EDGE_CHECK_MESSAGE, login(403, "banned", edge = true))
        assertFalse(login(403, "banned").contains("пароль"))
        assertFalse(login(403, "").contains("проверк"))
        assertTrue(login(503, "phone_offline").contains("Телефон"))
    }

    @Test fun refreshOnlyClearsLocalDataOnRecognizedFinalRejection() {
        assertFalse(ApiProblem(403, null, false).invalidatesRefreshSession)
        assertFalse(ApiProblem(401, "session_revoked", true).invalidatesRefreshSession)
        assertFalse(ApiProblem(403, "eios_captcha_required", false).invalidatesRefreshSession)
        assertTrue(ApiProblem(401, null, false).invalidatesRefreshSession)
        assertFalse(ApiProblem(401, "eios_captcha_required", false).invalidatesRefreshSession)
        assertTrue(ApiProblem(401, "invalid_refresh_token", false).invalidatesRefreshSession)
        assertTrue(ApiProblem(401, "session_revoked", false).invalidatesRefreshSession)
        assertTrue(ApiProblem(403, "banned", false).invalidatesRefreshSession)
    }

    @Test fun parserInspectsOnlyBoundedStructuredFields() {
        fun read(body: String) = Response.error<Unit>(403, body.toResponseBody()).apiProblem()
        assertNull(read("<html>banned</html>").code)
        assertNull(read("""{"message":"eios_captcha_required"}""").code)
        assertNull(read(" ".repeat(8193) + """{"code":"banned"}""").code)
        assertEquals("group_forbidden", read("""{"status":"group_forbidden"}""").code)
        assertEquals("eios_captcha_required", read("""{"status":"error","code":"eios_captcha_required"}""").code)
    }

    @Test fun challengeDoesNotRefreshReplayOrParseHtmlEvenOnAnApparentSuccess() {
        for (status in listOf(200, 401, 403, 503)) {
            var requests = 0
            var refreshes = 0
            val client = OkHttpClient.Builder()
                .addInterceptor(SessionRefreshInterceptor { refreshes++; "unused" })
                .addInterceptor { chain ->
                    requests++
                    okhttp3.Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                        .code(status).message("fixture").header("cf-mitigated", "challenge")
                        .body("<html>challenge fixture</html>".toResponseBody()).build()
                }.build()
            val request = Request.Builder().url("https://example.invalid/api/eios/data")
                .header("X-Session-Token", "fixture").build()
            client.newCall(request).execute().use {
                assertFalse(it.isSuccessful)
                assertTrue(it.headers.isChallengePage())
                assertEquals("", it.body.string())
            }
            assertEquals(1, requests)
            assertEquals(0, refreshes)
        }
    }
}
