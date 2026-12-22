package ru.zifra42.app.data.backend

import java.util.concurrent.CancellationException

class HomeRepository(private val api: ZifraApi) {
    /**
     * Keeps cancellation intact. A cancelled coroutine must not become a
     * generic network error in the UI.
     */
    suspend fun checkHealth(): Result<BackendHealth> = try {
        val response = api.health()
        if (response.status == "ok") {
            Result.success(
                BackendHealth(
                    engine = response.engine,
                    serverTime = response.time,
                ),
            )
        } else {
            Result.failure(IllegalStateException("Backend status is not ok"))
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
}

