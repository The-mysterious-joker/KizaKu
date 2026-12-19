@file:Suppress("unused")

package eu.kanade.tachiyomi.network.interceptor

import android.annotation.SuppressLint
import android.content.Context
import android.net.http.SslError
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

class CloudflareInterceptor(
    private val context: Context,
    private val defaultUserAgentProvider: () -> String = { DEFAULT_UA },
) : Interceptor {

    private val handler = Handler(Looper.getMainLooper())
    private val webViewSemaphore = Semaphore(1)
    private val failedHosts = ConcurrentHashMap<String, Long>()

    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()
        val urlString = request.url.toString()

        // Reuse existing WebView/Cloudflare cookies on every outgoing request.
        val storedCookie = runCatching { CookieManager.getInstance().getCookie(urlString) }.getOrNull()
        if (!storedCookie.isNullOrBlank()) {
            request = request.newBuilder()
                .header("Cookie", mergeCookies(request.header("Cookie"), storedCookie))
                .build()
        }

        val response = chain.proceed(request)

        if (!isCloudflareChallenge(response)) {
            return response
        }

        response.close()

        val host = request.url.host
        val now = System.currentTimeMillis()
        val failedUntil = failedHosts[host]
        if (failedUntil != null && now < failedUntil) {
            throw IOException("Cloudflare cooldown active for $host")
        }

        if (!webViewSemaphore.tryAcquire(WEBVIEW_WAIT_SECONDS, TimeUnit.SECONDS)) {
            throw IOException("Cloudflare challenge queue busy for $host")
        }
        val solvedCookies = try {
            solveWithWebView(urlString, request.header("User-Agent") ?: defaultUserAgentProvider())
        } finally {
            webViewSemaphore.release()
        }

        if (solvedCookies == null) {
            failedHosts[host] = System.currentTimeMillis() + FAILED_HOST_COOLDOWN_MS
            throw IOException("Cloudflare protection blocked $host")
        }
        failedHosts.remove(host)

        val retryRequest = request.newBuilder()
            .header("Cookie", mergeCookies(request.header("Cookie"), solvedCookies))
            .build()
        return chain.proceed(retryRequest)
    }

    private fun isCloudflareChallenge(response: Response): Boolean {
        if (response.code != 403 && response.code != 503) return false
        if (response.header("cf-mitigated").equals("challenge", ignoreCase = true)) return true
        val server = response.header("Server").orEmpty()
        if (!server.startsWith("cloudflare", ignoreCase = true)) return false
        // Peek response body to avoid false-positives on ordinary Cloudflare-proxied 403/503 API errors.
        val snippet = runCatching {
            response.peekBody(8_192L).string()
        }.getOrDefault("")
        if (snippet.isBlank()) return true
        return CHALLENGE_MARKERS.any { marker -> snippet.contains(marker, ignoreCase = true) }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun solveWithWebView(url: String, userAgent: String): String? {
        val latch = CountDownLatch(1)
        val finished = AtomicBoolean(false)
        val resolvedCookie = AtomicReference<String?>(null)
        var webView: WebView? = null
        var pollRunnable: Runnable? = null

        fun complete(cookie: String?) {
            if (finished.compareAndSet(false, true)) {
                resolvedCookie.set(cookie)
                latch.countDown()
            }
        }

        handler.post {
            runCatching {
                val cm = CookieManager.getInstance()
                cm.setAcceptCookie(true)
                val wv = WebView(context.applicationContext)
                webView = wv
                cm.setAcceptThirdPartyCookies(wv, true)
                wv.settings.apply {
                    javaScriptEnabled = true
                    javaScriptCanOpenWindowsAutomatically = false
                    domStorageEnabled = true
                    databaseEnabled = true
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    cacheMode = WebSettings.LOAD_DEFAULT
                    userAgentString = userAgent
                }
                wv.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                        val cookie = cm.getCookie(finishedUrl ?: url).orEmpty()
                        if (cookie.contains("cf_clearance")) {
                            runCatching { cm.flush() }
                            complete(cookie)
                        }
                    }

                    override fun onReceivedSslError(
                        view: WebView?,
                        sslHandler: SslErrorHandler?,
                        error: SslError?
                    ) {
                        sslHandler?.cancel()
                        complete(null)
                    }
                }

                // Poll CookieManager periodically because JS challenges often set cf_clearance
                // asynchronously after onPageFinished fires.
                val poller = object : Runnable {
                    override fun run() {
                        if (finished.get()) return
                        val cookie = cm.getCookie(url).orEmpty()
                        if (cookie.contains("cf_clearance")) {
                            runCatching { cm.flush() }
                            complete(cookie)
                            return
                        }
                        handler.postDelayed(this, COOKIE_POLL_MS)
                    }
                }
                pollRunnable = poller
                handler.postDelayed(poller, COOKIE_POLL_MS)
                wv.loadUrl(url)
            }.onFailure {
                complete(null)
            }
        }

        latch.await(CHALLENGE_TIMEOUT_SECONDS, TimeUnit.SECONDS)

        handler.post {
            runCatching {
                pollRunnable?.let { handler.removeCallbacks(it) }
                val cm = CookieManager.getInstance()
                if (resolvedCookie.get() == null) {
                    resolvedCookie.set(cm.getCookie(url)?.takeIf { it.contains("cf_clearance") })
                }
                if (resolvedCookie.get() != null) {
                    cm.flush()
                }
                webView?.stopLoading()
                webView?.destroy()
            }
        }
        return resolvedCookie.get()
    }

    private fun mergeCookies(existing: String?, solved: String): String {
        val map = linkedMapOf<String, String>()
        listOfNotNull(existing, solved).forEach { header ->
            header.split(';').forEach { pair ->
                val trimmed = pair.trim()
                val eq = trimmed.indexOf('=')
                if (eq > 0) {
                    map[trimmed.substring(0, eq).trim()] = trimmed.substring(eq + 1).trim()
                }
            }
        }
        return map.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    companion object {
        private const val WEBVIEW_WAIT_SECONDS = 20L
        private const val CHALLENGE_TIMEOUT_SECONDS = 20L
        private const val COOKIE_POLL_MS = 400L
        private const val FAILED_HOST_COOLDOWN_MS = 15_000L
        private val CHALLENGE_MARKERS = listOf(
            "cf-browser-verification",
            "cf_chl_opt",
            "cf-turnstile",
            "challenge-platform",
            "Just a moment",
            "Checking your browser",
            "Enable JavaScript and cookies",
            "Attention Required! | Cloudflare"
        )
        private const val DEFAULT_UA =
            "Mozilla/5.0 (Linux; Android 14; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }
}
