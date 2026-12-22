package ru.zifra42.app.data.backend

import kotlinx.serialization.Serializable
import retrofit2.http.GET

@Serializable
data class HealthResponse(
    val status: String,
    val engine: String = "",
    val time: String = "",
)

data class BackendHealth(
    val engine: String,
    val serverTime: String,
)

interface ZifraApi {
    @GET("api/health")
    suspend fun health(): HealthResponse
}

