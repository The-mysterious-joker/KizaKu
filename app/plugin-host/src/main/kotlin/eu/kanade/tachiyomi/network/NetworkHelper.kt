@file:Suppress("unused")

package eu.kanade.tachiyomi.network

import android.content.Context
import android.webkit.WebSettings
import com.kestrel.core.network.KestrelCookieJar
import eu.kanade.tachiyomi.network.interceptor.CloudflareInterceptor
import eu.kanade.tachiyomi.network.interceptor.UncaughtExceptionInterceptor
import eu.kanade.tachiyomi.network.interceptor.UserAgentInterceptor
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import java.io.EOFException
import java.io.IOException
import java.net.ProtocolException
import java.util.concurrent.TimeUnit

class NetworkHelper(context: Context) {
    private val appContext: Context = context.applicationContext

    private val http1FallbackClient: OkHttpClient by lazy {
        val base = hostClient?.newBuilder() ?: OkHttpClient.Builder()
            .cookieJar(KestrelCookieJar)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(2, TimeUnit.MINUTES)
        base.cookieJar(KestrelCookieJar)
            .protocols(listOf(Protocol.HTTP_1_1))
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    init {
        runCatching {
            val realUa = WebSettings.getDefaultUserAgent(appContext)
            if (!realUa.isNullOrBlank()) {
                KestrelCookieJar.defaultWebViewUserAgent = realUa
            }
        }
    }

    val client: OkHttpClient by lazy {
        val builder = hostClient?.newBuilder() ?: OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(2, TimeUnit.MINUTES)

        // Ensure cookie jar is always synchronized with WebView & KestrelCookieJar
        builder.cookieJar(KestrelCookieJar)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)

        // Strip conflicting/legacy interceptors and enforce Mihon's expected default pipeline
        val blockedNames = setOf(
            "UncaughtExceptionInterceptor",
            "UserAgentInterceptor",
            "CloudflareInterceptor",
            "BrotliInterceptor",
            "IgnoreGzipInterceptor",
            "AcceptEncodingSanitizerInterceptor",
            "Http1EofRetryInterceptor",
        )
        val preserved = builder.interceptors().filter { it.javaClass.simpleName !in blockedNames }
        builder.interceptors().clear()
        builder.networkInterceptors().removeAll {
            it.javaClass.simpleName == "BrotliInterceptor" ||
                it.javaClass.simpleName == "IgnoreGzipInterceptor"
        }

        builder
            .addInterceptor(UncaughtExceptionInterceptor())
            .addInterceptor(UserAgentInterceptor(::defaultUserAgentProvider))
            .addInterceptor(AcceptEncodingSanitizerInterceptor())
            .addInterceptor(Http1EofRetryInterceptor(http1FallbackClient))
            .addInterceptor(CloudflareInterceptor(appContext, ::defaultUserAgentProvider))
        preserved.forEach { builder.addInterceptor(it) }

        builder.build()
    }

    @Deprecated("The regular client handles Cloudflare by default")
    val cloudflareClient: OkHttpClient
        get() = client

    fun defaultUserAgentProvider(): String =
        KestrelCookieJar.getEffectiveUserAgent()

    companion object {
        @Volatile
        private var hostClient: OkHttpClient? = null

        fun create(context: Context, okHttpClient: OkHttpClient?): NetworkHelper {
            if (okHttpClient != null) {
                hostClient = okHttpClient
            }
            return NetworkHelper(context)
        }
    }
}

/**
 * Strips unsupported `br`/`zstd` tokens from extension-supplied `Accept-Encoding` headers when no
 * Brotli/Zstd decoder interceptor is registered so OkHttp and CloudflareInterceptor always read
 * cleanly decompressed responses instead of raw compressed bytes.
 */
internal class AcceptEncodingSanitizerInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        val enc = req.header("Accept-Encoding") ?: return chain.proceed(req)
        val lower = enc.lowercase()
        if ("br" in lower || "zstd" in lower) {
            val cleaned = req.newBuilder()
                .removeHeader("Accept-Encoding")
                .build()
            return chain.proceed(cleaned)
        }
        return chain.proceed(req)
    }
}

/**
 * Retries HTTP/2 stream truncation / unexpected EOF errors once over plain HTTP/1.1 with
 * `Connection: close` and `Accept-Encoding: identity` (fixes flaky novel/manga hosts).
 */
internal class Http1EofRetryInterceptor(
    private val http1Client: OkHttpClient
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        return try {
            chain.proceed(req)
        } catch (io: IOException) {
            val msg = io.message.orEmpty().lowercase()
            val retryable = io is EOFException ||
                io is ProtocolException ||
                "unexpected end of stream" in msg ||
                "stream was reset" in msg ||
                "connection reset" in msg ||
                "broken pipe" in msg
            if (!retryable) throw io
            val retryReq = req.newBuilder()
                .header("Connection", "close")
                .header("Accept-Encoding", "identity")
                .build()
            http1Client.newCall(retryReq).execute()
        }
    }
}
