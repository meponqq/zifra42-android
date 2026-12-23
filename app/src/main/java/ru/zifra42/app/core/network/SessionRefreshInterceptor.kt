package ru.zifra42.app.core.network

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Single-retry OkHttp interceptor that refreshes an expired `X-Session-Token`
 * once on HTTP 401 via [onRefreshToken] and replays the original request.
 * Never retries auth endpoints themselves or requests without a session token.
 */
class SessionRefreshInterceptor(
    private val onRefreshToken: suspend (staleToken: String?) -> String?,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val staleToken = original.header(SESSION_HEADER)
        val alreadyRetried = original.header(RETRY_MARKER_HEADER) != null
        val sanitizedRequest = if (alreadyRetried) {
            original.newBuilder().removeHeader(RETRY_MARKER_HEADER).build()
        } else {
            original
        }
        val response = chain.proceed(sanitizedRequest)
        if (response.code != 401 ||
            alreadyRetried ||
            staleToken.isNullOrBlank() ||
            sanitizedRequest.url.encodedPath.contains("/api/app-auth/")
        ) {
            return response
        }

        val freshToken = runCatching {
            runBlocking { onRefreshToken(staleToken) }
        }.getOrNull()?.takeIf { it.isNotBlank() && it != staleToken }
            ?: return response

        response.close()
        val retryRequest = sanitizedRequest.newBuilder()
            .header(SESSION_HEADER, freshToken)
            .build()
        return chain.proceed(retryRequest)
    }

    companion object {
        const val SESSION_HEADER = "X-Session-Token"
        const val RETRY_MARKER_HEADER = "X-Zifra-Retry-Attempt"
    }
}
