package com.yasliks.business.subscriptions.data

import com.yasliks.business.subscriptions.domain.ImportParser
import com.yasliks.business.subscriptions.domain.Subscription
import com.yasliks.business.subscriptions.domain.SubscriptionTitle
import com.yasliks.business.subscriptions.domain.SubscriptionTraffic
import com.yasliks.business.subscriptions.domain.SubscriptionRequestOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.ProtocolException
import java.net.SocketTimeoutException
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resumeWithException

internal object SubscriptionDownload {
    private const val IO_TIMEOUT_SECONDS = 10L
    private const val DEADLINE_MS = 20_000L
    private const val MAX_REQUESTS = 6
    private val redirects = setOf(301, 302, 303, 307, 308)
    private val deviceHeaders = listOf("X-HWID", "X-Device-OS", "X-Ver-OS", "X-Device-Model")
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(false)
            .connectTimeout(IO_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(IO_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                var request = chain.request()
                repeat(times = MAX_REQUESTS) {
                    val response = chain.proceed(request)
                    if (response.code !in redirects) return@addInterceptor response
                    request = response.use {
                        try {
                            val location = checkNotNull(response.header("Location"))
                            redirect(
                                request = request,
                                location = location,
                            )
                        } catch (error: Exception) {
                            throw ProtocolException("Invalid subscription redirect.").apply { initCause(error) }
                        }
                    }
                }
                throw ProtocolException("Too many subscription redirects.")
            }
            .build()
    }

    internal fun redirect(
        request: Request,
        location: String,
    ): Request {
        val previous = request.url
        val next = parseUrl(input = previous.toUri().resolve(location).toString())
        return request.newBuilder().url(next.toString()).apply {
            if (!previous.host.equals(next.host, ignoreCase = true) ||
                previous.port != (next.port.takeIf { it != -1 } ?: 443)
            ) {
                deviceHeaders.forEach { removeHeader(it) }
                removeHeader("Cookie")
            }
        }.build()
    }

    internal fun parseExpiry(header: String?): Long? = header?.split(';')
        ?.firstOrNull { it.substringBefore('=').trim().equals("expire", ignoreCase = true) }
        ?.substringAfter('=', "")?.trim()?.toLongOrNull()
        ?.takeIf { it in 1..253402300799L }

    internal fun parseTraffic(header: String?): SubscriptionTraffic? {
        if (header == null) return null
        val values = header.split(';').mapNotNull { item ->
            val parts = item.split('=', limit = 2)
            if (parts.size != 2) return@mapNotNull null
            val value = parts[1].trim().toLongOrNull()?.takeIf { it >= 0 } ?: return@mapNotNull null
            parts[0].trim().lowercase(java.util.Locale.ROOT) to value
        }.toMap()
        if ("upload" !in values && "download" !in values && "total" !in values) return null
        return SubscriptionTraffic(
            uploadBytes = values["upload"] ?: 0,
            downloadBytes = values["download"] ?: 0,
            totalBytes = values["total"]?.takeIf { it > 0 },
        )
    }

    fun parseUrl(input: String): URI = URI(input.trim().also { require(it.length <= 8_192) }).also {
        require(it.scheme.equals("https", ignoreCase = true) && it.host != null)
        require(it.rawUserInfo == null && it.rawFragment == null)
        require(it.port == -1 || it.port in 1..65_535)
    }.normalize()

    suspend fun fetch(
        source: URI,
        callFactory: Call.Factory? = null,
        deadlineMillis: Long = DEADLINE_MS,
        device: SubscriptionDevice? = null,
        options: SubscriptionRequestOptions = SubscriptionRequestOptions(),
    ): SubscriptionContent = withTimeoutOrNull(timeMillis = deadlineMillis) {
        val factory = callFactory ?: withContext(context = Dispatchers.IO) {
            httpClient.newBuilder()
                .connectTimeout(options.timeoutSeconds.toLong(), TimeUnit.SECONDS)
                .readTimeout(options.timeoutSeconds.toLong(), TimeUnit.SECONDS)
                .build()
        }
        suspendCancellableCoroutine { continuation ->
            val request = Request.Builder().url(source.toString()).apply {
                options.userAgent?.takeIf { it.isNotBlank() }?.let { header("User-Agent", it) }
                if (device != null && options.sendDeviceInfo) {
                    header("X-HWID", device.id)
                    header("X-Device-OS", device.os)
                    header("X-Ver-OS", device.osVersion)
                    header("X-Device-Model", device.model)
                }
                if (device != null && options.sendHwidCookie) {
                    require(device.id.matches(Regex("[A-Za-z0-9._~-]+")))
                    header("Cookie", "hwid=${device.id}")
                }
            }.build()
            val call = factory.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    continuation.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    continuation.resumeWith(runCatching {
                        response.use {
                            if (response.code != 200) throw IOException("Subscription download failed.")
                            SubscriptionContent(
                                text = response.readSubscriptionBody(),
                                subscription = Subscription(
                                    url = source.toString(),
                                    expiresAt = parseExpiry(header = response.header("Subscription-Userinfo")),
                                    title = SubscriptionTitle.parse(header = response.header("Profile-Title")),
                                    traffic = parseTraffic(header = response.header("Subscription-Userinfo")),
                                ),
                            )
                        }
                    })
                }
            })
        }
    } ?: throw SocketTimeoutException("Subscription download deadline exceeded.")

    private fun Response.readSubscriptionBody(): String {
        val body = checkNotNull(body)
        require(body.contentLength() <= ImportParser.MAX_BYTES)
        return body.byteStream().use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(size = 8192)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                require(output.size() + read <= ImportParser.MAX_BYTES)
                output.write(buffer, 0, read)
            }
            output.toByteArray().decodeToString(throwOnInvalidSequence = true)
        }
    }
}
