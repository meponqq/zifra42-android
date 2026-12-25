package ru.zifra42.app.core.network

import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import ru.zifra42.app.withIndependentAuthDispatcher

class AuthDispatcherTest {
    private fun OkHttpClient.enqueueStatus(request: Request): CompletableFuture<Int> {
        val result = CompletableFuture<Int>()
        newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { result.completeExceptionally(e) }
            override fun onResponse(call: Call, response: Response) {
                response.use { result.complete(it.code) }
            }
        })
        return result
    }

    @Test fun expiredRequestCanRefreshWhileEveryOrdinaryDispatcherSlotIsOccupied() {
        val ordinaryQueue = Dispatcher().apply { maxRequests = 1; maxRequestsPerHost = 1 }
        lateinit var auth: OkHttpClient
        val refreshes = AtomicInteger()
        val dataCalls = AtomicInteger()
        val refreshRequest = Request.Builder().url("https://example.invalid/api/app-auth/refresh").build()
        val ordinary = OkHttpClient.Builder().dispatcher(ordinaryQueue)
            .addInterceptor(SessionRefreshInterceptor {
                // This executes on the one occupied ordinary slot, just like a Retrofit enqueue
                // from the suspended refresh callback in the real client. Bounded even on failure.
                if (auth.enqueueStatus(refreshRequest).get(5, TimeUnit.SECONDS) == 200) "new" else null
            })
            .addInterceptor { chain ->
                val request = chain.request()
                val status = if (request.url.encodedPath == "/api/app-auth/refresh") {
                    refreshes.incrementAndGet()
                    200
                } else {
                    dataCalls.incrementAndGet()
                    if (request.header(SessionRefreshInterceptor.SESSION_HEADER) == "new") 200 else 401
                }
                Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                    .code(status).message("fixture").body("".toResponseBody()).build()
            }.build()
        auth = ordinary.withIndependentAuthDispatcher()
        try {
            assertSame(ordinary.connectionPool, auth.connectionPool)
            val request = Request.Builder().url("https://example.invalid/api/groups")
                .header(SessionRefreshInterceptor.SESSION_HEADER, "old").build()
            assertEquals(200, ordinary.enqueueStatus(request).get(10, TimeUnit.SECONDS).toInt())
            assertEquals(1, refreshes.get())
            assertEquals(2, dataCalls.get())
        } finally {
            ordinary.dispatcher.executorService.shutdown()
            auth.dispatcher.executorService.shutdown()
        }
    }
}
