package com.yasliks.easy_hiddify_vpn

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hiddify.core.SetupOptions
import com.hiddify.core.close
import com.hiddify.core.setup
import com.hiddify.core.start
import com.hiddify.core.stop
import java.io.File
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ServerSocket
import java.net.URI
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HiddifyCoreMigrationTest {
    @Test
    fun nativeCoreStartsAndProxiesHttp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "hiddify-621-test").apply { mkdirs() }
        val proxyPort = ServerSocket(0).use { it.localPort }
        val executor = Executors.newSingleThreadExecutor()
        try {
            ServerSocket().use { origin ->
                origin.bind(InetSocketAddress("127.0.0.1", 0))
                origin.soTimeout = 5_000
                val originRequest = executor.submit {
                    origin.accept().use { socket ->
                        socket.soTimeout = 5_000
                        val reader = socket.getInputStream().bufferedReader()
                        while (!reader.readLine().isNullOrEmpty()) {
                            // Read through the HTTP request headers.
                        }
                        socket.getOutputStream().write(
                            "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nOK".toByteArray(),
                        )
                    }
                }
                setup(
                    options = SetupOptions(
                        basePath = directory.absolutePath,
                        workingDir = directory.absolutePath,
                        tempDir = directory.absolutePath,
                        listen = "",
                        secret = "",
                        debug = false,
                        mode = 0, // Native calls only; no gRPC listener.
                        fixAndroidStack = true,
                        memoryLimit = 0,
                        lowMemory = false,
                        appVersion = "",
                        appMarketingVersion = "",
                    ),
                )
                try {
                    start(
                        configPath = "",
                        configContent = """
                            {
                              "log": {"disabled": true},
                              "inbounds": [
                                {"type": "http", "tag": "test-in", "listen": "127.0.0.1", "listen_port": $proxyPort}
                              ],
                              "outbounds": [{"type": "direct", "tag": "direct"}],
                              "route": {"final": "direct"}
                            }
                        """.trimIndent(),
                    )
                    val url = URI.create("http://127.0.0.1:${origin.localPort}/").toURL()
                    val proxy = Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", proxyPort))
                    val connection = url.openConnection(proxy) as HttpURLConnection
                    try {
                        connection.connectTimeout = 5_000
                        connection.readTimeout = 5_000
                        assertEquals(200, connection.responseCode)
                        assertEquals("OK", connection.inputStream.bufferedReader().use { it.readText() })
                    } finally {
                        connection.disconnect()
                    }
                    originRequest.get(5, TimeUnit.SECONDS)
                } finally {
                    try {
                        stop()
                    } finally {
                        close(mode = 0)
                    }
                }
            }
        } finally {
            executor.shutdownNow()
        }
    }
}
