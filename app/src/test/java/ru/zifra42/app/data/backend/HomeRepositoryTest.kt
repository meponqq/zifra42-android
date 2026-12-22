package ru.zifra42.app.data.backend

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeZifraApi(
    private val response: () -> HealthResponse,
) : ZifraApi {
    override suspend fun health(): HealthResponse = response()
}

class HomeRepositoryTest {
    @Test
    fun `ok health becomes domain model`() = runTest {
        val repository = HomeRepository(
            FakeZifraApi {
                HealthResponse(
                    status = "ok",
                    engine = "rust_axum_v1",
                    time = "2026-12-23T06:22:37+07:00",
                )
            },
        )

        val result = repository.checkHealth()

        assertTrue(result.isSuccess)
        assertEquals("rust_axum_v1", result.getOrThrow().engine)
        assertEquals("2026-12-23T06:22:37+07:00", result.getOrThrow().serverTime)
    }

    @Test
    fun `non-ok status is a failure not empty success`() = runTest {
        val repository = HomeRepository(FakeZifraApi { HealthResponse(status = "degraded") })

        val result = repository.checkHealth()

        assertTrue(result.isFailure)
        assertNotNull(result.exceptionOrNull())
    }

    @Test
    fun `network exception is a failure`() = runTest {
        val repository = HomeRepository(
            FakeZifraApi { throw IllegalStateException("network down") },
        )

        val result = repository.checkHealth()

        assertTrue(result.isFailure)
        assertEquals("network down", result.exceptionOrNull()?.message)
    }
}

