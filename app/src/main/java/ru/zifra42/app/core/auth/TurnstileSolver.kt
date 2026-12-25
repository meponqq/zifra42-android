package ru.zifra42.app.core.auth

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import ru.zifra42.app.core.network.ZifraApi

data class ClientTurnstileProof(
    val token: String,
    val userAgent: String,
)

/**
 * Solves the invisible Cloudflare Turnstile challenge offscreen using the
 * phone's real WebView fingerprint and IP, without ever loading or showing
 * the college portal UI. Only a minimal explicit-render widget stub is loaded
 * under the `https://j.zifra42.ru/robots.txt` origin.
 */
object TurnstileSolver {
    private const val ORIGIN = "https://j.zifra42.ru"
    private const val BOOTSTRAP_URL = "$ORIGIN/robots.txt"
    private const val LOGIN_OPTIONS_URL = "$ORIGIN/dist/api/auth/login_options.php"
    private const val TURNSTILE_SCRIPT =
        "https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit"
    private const val SOLVE_TIMEOUT_MS = 14_000L

    suspend fun tryMint(
        context: Context,
        okHttpClient: OkHttpClient,
    ): ClientTurnstileProof? = withTimeoutOrNull(SOLVE_TIMEOUT_MS) {
        val ua = withContext(Dispatchers.Main) {
            runCatching { WebSettings.getDefaultUserAgent(context) }.getOrNull()
        }?.takeIf { it.isNotBlank() } ?: return@withTimeoutOrNull null

        val siteKey = withContext(Dispatchers.IO) {
            fetchSiteKey(okHttpClient, ua)
        } ?: return@withTimeoutOrNull null

        mintWithHiddenWebView(context, siteKey, ua)
    }

    private fun fetchSiteKey(client: OkHttpClient, userAgent: String): String? {
        val req = Request.Builder()
            .url(LOGIN_OPTIONS_URL)
            .header("User-Agent", userAgent)
            .header("Accept", "application/json")
            .header("Referer", "$ORIGIN/dist/")
            .header("Origin", ORIGIN)
            .get()
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body.string()
                val json = Json.parseToJsonElement(body).jsonObject
                json["siteKey"]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotEmpty() }
            }
        }.getOrNull()
    }

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    private suspend fun mintWithHiddenWebView(
        context: Context,
        siteKey: String,
        userAgent: String,
    ): ClientTurnstileProof? = withContext(Dispatchers.Main) {
        val deferred = CompletableDeferred<String?>()
        val webView = runCatching { WebView(context.applicationContext) }.getOrNull()
            ?: return@withContext null
        try {
            webView.visibility = View.INVISIBLE
            webView.alpha = 0f
            webView.layoutParams = ViewGroup.LayoutParams(1, 1)
            webView.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                this.userAgentString = userAgent
                cacheMode = WebSettings.LOAD_NO_CACHE
            }
            val bridge = object {
                @JavascriptInterface
                fun onToken(token: String?) {
                    if (!token.isNullOrBlank()) {
                        deferred.complete(token.trim())
                    } else {
                        deferred.complete(null)
                    }
                }

                @JavascriptInterface
                fun onError(@Suppress("UNUSED_PARAMETER") code: String?) {
                    deferred.complete(null)
                }
            }
            webView.addJavascriptInterface(bridge, "ZifraTsBridge")
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    val escaped = siteKey
                        .replace("\\", "\\\\")
                        .replace("'", "\\'")
                    view?.evaluateJavascript(
                        """
                        (function() {
                          var started = Date.now();
                          function tryRender() {
                            if (window.turnstile && typeof window.turnstile.render === 'function') {
                              try {
                                window.turnstile.render('#zifra-ts-host', {
                                  sitekey: '$escaped',
                                  action: 'eios_login',
                                  language: 'ru',
                                  retry: 'never',
                                  'response-field': false,
                                  callback: function(tok) { ZifraTsBridge.onToken(tok || ''); },
                                  'error-callback': function(code) { ZifraTsBridge.onError(String(code || 'err')); },
                                  'expired-callback': function() { ZifraTsBridge.onError('expired'); },
                                  'timeout-callback': function() { ZifraTsBridge.onError('timeout'); }
                                });
                              } catch (e) { ZifraTsBridge.onError('exc'); }
                              return;
                            }
                            if (Date.now() - started > 9000) { ZifraTsBridge.onError('script_timeout'); return; }
                            setTimeout(tryRender, 120);
                          }
                          tryRender();
                        })();
                        """.trimIndent(),
                        null,
                    )
                }
            }
            val html = """
                <!doctype html>
                <html><head><meta charset="utf-8"></head>
                <body>
                  <div id="zifra-ts-host" style="width:300px;height:80px"></div>
                  <script src="$TURNSTILE_SCRIPT" onerror="ZifraTsBridge.onError('load')"></script>
                </body></html>
            """.trimIndent()
            webView.loadDataWithBaseURL(BOOTSTRAP_URL, html, "text/html", "utf-8", null)
            val token = withTimeoutOrNull(SOLVE_TIMEOUT_MS - 1_000L) { deferred.await() }
                ?.takeIf { it.isNotBlank() }
            token?.let { ClientTurnstileProof(token = it, userAgent = userAgent) }
        } finally {
            runCatching {
                webView.stopLoading()
                webView.removeJavascriptInterface("ZifraTsBridge")
                webView.destroy()
            }
        }
    }
}
