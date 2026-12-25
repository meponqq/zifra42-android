package ru.zifra42.app.core.data

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import ru.zifra42.app.core.network.DeviceTunnelApi

private class FakeTunnelApi(
    var stateResponse: () -> Response<JsonObject> = {
        Response.success(
            buildJsonObject {
                put("direct", true)
                put("online", true)
                put("disabled", false)
                put("last_seen_seconds", 3)
            },
        )
    },
) : DeviceTunnelApi {
    var stateCalls = 0

    override suspend fun state(sessionToken: String): Response<JsonObject> {
        stateCalls += 1
        return stateResponse()
    }
}

class DeviceTunnelRepositoryTest {
    @Test
    fun `state parses direct online disabled and last seen`() = runTest {
        val api = FakeTunnelApi()
        val repository = DeviceTunnelRepository(api) { "test-token" }

        val result = repository.loadState()

        assertTrue(result is DeviceTunnelResult.Success)
        val state = (result as DeviceTunnelResult.Success).state
        assertTrue(state.direct)
        assertTrue(state.online)
        assertFalse(state.disabled)
        assertEquals(3L, state.lastSeenSeconds)
        assertEquals(1, api.stateCalls)
    }

    @Test
    fun `missing token never calls the api`() = runTest {
        val api = FakeTunnelApi()
        val repository = DeviceTunnelRepository(api) { null }

        assertEquals(DeviceTunnelResult.NotAuthenticated, repository.loadState())
        assertEquals(0, api.stateCalls)
    }

    @Test
    fun `phone offline error message is surfaced`() = runTest {
        val api = FakeTunnelApi(stateResponse = {
            Response.error(
                503,
                "{\"status\":\"error\",\"code\":\"phone_offline\",\"message\":\"Телефон офлайн\"}".toResponseBody(),
            )
        })
        val repository = DeviceTunnelRepository(api) { "test-token" }

        val result = repository.loadState()

        assertEquals(DeviceTunnelResult.Error("Телефон офлайн"), result)
    }

    @Test
    fun `unauthorized state is not shown as offline`() = runTest {
        val api = FakeTunnelApi(stateResponse = { Response.error(401, "{}".toResponseBody()) })
        val repository = DeviceTunnelRepository(api) { "expired" }

        assertEquals(DeviceTunnelResult.NotAuthenticated, repository.loadState())
    }

    @Test
    fun `error code and state helpers tolerate missing fields`() {
        assertEquals("phone_offline", parseDeviceTunnelErrorCode("{\"code\":\"phone_offline\"}"))
        assertNull(parseDeviceTunnelErrorCode("not json"))
        val state = parseDeviceTunnelState(buildJsonObject { })
        assertFalse(state.direct)
        assertFalse(state.online)
        assertFalse(state.disabled)
        assertFalse(state.restricted)
        assertFalse(state.preLogin)
        assertTrue(state.pending)
    }
}
