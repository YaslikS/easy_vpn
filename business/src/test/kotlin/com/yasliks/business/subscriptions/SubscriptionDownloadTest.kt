package com.yasliks.business.subscriptions

import com.yasliks.business.subscriptions.data.SubscriptionDevice
import com.yasliks.business.subscriptions.data.SubscriptionDownload
import com.yasliks.business.subscriptions.domain.SubscriptionRequestOptions
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Request
import okhttp3.Response
import okio.Timeout
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.URI
import java.util.concurrent.atomic.AtomicBoolean

class SubscriptionDownloadTest {
    private val source = URI("https://example.test/subscription")

    @Test
    fun deadlineCancelsTheCallAndReportsTimeout() {
        val call = PendingCall(request = Request.Builder().url(source.toString()).build())
        assertThrows(SocketTimeoutException::class.java) {
            runBlocking {
                SubscriptionDownload.fetch(
                    source = source,
                    callFactory = Call.Factory { call },
                    deadlineMillis = 250,
                )
            }
        }
        assertTrue(call.isCanceled())
    }

    @Test
    fun cancellingTheDownloadCancelsTheCall() = runBlocking {
        val created = CompletableDeferred<PendingCall>()
        val download = launch {
            SubscriptionDownload.fetch(
                source = source,
                callFactory = Call.Factory { request ->
                    PendingCall(request = request).also { created.complete(it) }
                },
                device = SubscriptionDevice(
                    id = "test-hwid",
                    os = "Android",
                    osVersion = "17",
                    model = "Test device",
                ),
            )
        }
        val call = withTimeout(timeMillis = 5_000) { created.await() }
        download.cancelAndJoin()
        assertTrue(call.isCanceled())
        val request = call.request()
        assertEquals("test-hwid", request.header("X-HWID"))
        assertEquals("Android", request.header("X-Device-OS"))
        assertEquals("17", request.header("X-Ver-OS"))
        assertEquals("Test device", request.header("X-Device-Model"))
        assertEquals("test-hwid", SubscriptionDownload.redirect(
            request = request,
            location = "/same-origin",
        ).header("X-HWID"))
        for (location in listOf("https://another.test/path", "https://example.test:444/path")) {
            val redirected = SubscriptionDownload.redirect(
                request = request,
                location = location,
            )
            for (name in listOf("X-HWID", "X-Device-OS", "X-Ver-OS", "X-Device-Model")) {
                assertNull(redirected.header(name))
            }
        }
    }

    @Test
    fun requestOptionsControlDeviceHeadersAndUserAgent() = runBlocking {
        val created = CompletableDeferred<PendingCall>()
        val download = launch {
            SubscriptionDownload.fetch(
                source = source,
                callFactory = Call.Factory { request ->
                    PendingCall(request = request).also { created.complete(it) }
                },
                device = SubscriptionDevice(
                    id = "test-hwid",
                    os = "Android",
                    osVersion = "17",
                    model = "Test device",
                ),
                options = SubscriptionRequestOptions(
                    sendDeviceInfo = false,
                    timeoutSeconds = 15,
                    userAgent = "EasyVPN/Test",
                ),
            )
        }
        val request = withTimeout(timeMillis = 5_000) { created.await() }.request()
        download.cancelAndJoin()
        assertNull(request.header("X-HWID"))
        assertNull(request.header("X-Device-OS"))
        assertNull(request.header("X-Ver-OS"))
        assertNull(request.header("X-Device-Model"))
        assertEquals("EasyVPN/Test", request.header("User-Agent"))
    }

    @Test
    fun requestOptionsRejectInvalidValues() {
        assertThrows(IllegalArgumentException::class.java) {
            SubscriptionRequestOptions(timeoutSeconds = 4)
        }
        assertThrows(IllegalArgumentException::class.java) {
            SubscriptionRequestOptions(userAgent = "invalid\r\nHeader: value")
        }
    }

    @Test
    fun hwidCookieIsOptionalAndRemovedOnCrossOriginRedirect() = runBlocking {
        val created = CompletableDeferred<PendingCall>()
        val download = launch {
            SubscriptionDownload.fetch(
                source = source,
                callFactory = Call.Factory { request ->
                    PendingCall(request = request).also { created.complete(it) }
                },
                device = SubscriptionDevice(
                    id = "test-hwid",
                    os = "Android",
                    osVersion = "17",
                    model = "Test device",
                ),
                options = SubscriptionRequestOptions(
                    sendDeviceInfo = false,
                    sendHwidCookie = true,
                ),
            )
        }
        val request = withTimeout(timeMillis = 5_000) { created.await() }.request()
        download.cancelAndJoin()
        assertNull(request.header("X-HWID"))
        assertEquals("hwid=test-hwid", request.header("Cookie"))
        assertEquals(
            "hwid=test-hwid",
            SubscriptionDownload.redirect(request = request, location = "/same").header("Cookie"),
        )
        assertNull(
            SubscriptionDownload.redirect(request = request, location = "https://other.test/").header("Cookie"),
        )
    }

    private class PendingCall(private val request: Request) : Call {
        private val cancelled = AtomicBoolean(false)
        override fun request(): Request = request
        override fun execute(): Response = error("Unexpected synchronous call")
        override fun enqueue(responseCallback: Callback) = Unit
        override fun cancel() {
            cancelled.set(true)
        }
        override fun isExecuted(): Boolean = true
        override fun isCanceled(): Boolean = cancelled.get()
        override fun timeout(): Timeout = Timeout.NONE
        override fun clone(): Call = PendingCall(request = request)
    }
}
