package ru.zifra42.app.core.network

import kotlinx.serialization.json.JsonObject
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header

/** Small contract kept separate so app-auth fakes do not need tunnel methods. */
interface DeviceTunnelApi {
    @GET("api/device-tunnel/state")
    suspend fun state(
        @Header("X-Session-Token") sessionToken: String,
    ): Response<JsonObject>
}
