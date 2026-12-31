package com.yasliks.easy_hiddify_vpn

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.protobuf.CodedOutputStream
import com.hiddify.core.SetupOptions
import com.hiddify.core.addGrpcClientPublicKey
import com.hiddify.core.close
import com.hiddify.core.getServerPublicKey
import com.hiddify.core.setup
import com.hiddify.core.stop
import io.grpc.CallOptions
import io.grpc.MethodDescriptor
import io.grpc.okhttp.OkHttpChannelBuilder
import io.grpc.stub.ClientCalls
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.Principal
import java.security.PrivateKey
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509ExtendedKeyManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HiddifyRawConfigTest {
    @Test
    fun authenticatedRawConfigPreservesTheHttpInbound() {
        val directory = File(
            InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
            "hiddify-621-raw-test",
        ).apply { mkdirs() }
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore").apply {
            initialize(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_SIGN)
                    .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                    .setDigests(KeyProperties.DIGEST_NONE, KeyProperties.DIGEST_SHA256)
                    .build(),
            )
        }.generateKeyPair()
        val identity = keyStore.getEntry(KEY_ALIAS, null) as KeyStore.PrivateKeyEntry
        val apiPort = ServerSocket(0).use { it.localPort }
        val proxyPort = ServerSocket(0).use { it.localPort }
        try {
            setup(
                options = SetupOptions(
                    basePath = directory.absolutePath,
                    workingDir = directory.absolutePath,
                    tempDir = directory.absolutePath,
                    listen = "127.0.0.1:$apiPort",
                    secret = "",
                    debug = false,
                    mode = AUTHENTICATED_MODE,
                    fixAndroidStack = true,
                    memoryLimit = 0,
                    lowMemory = false,
                    appVersion = "",
                    appMarketingVersion = "",
                ),
            )
            try {
                val certificate = Base64.encodeToString(identity.certificate.encoded, Base64.NO_WRAP)
                addGrpcClientPublicKey(
                    clientPublicKey = "-----BEGIN CERTIFICATE-----\n$certificate\n-----END CERTIFICATE-----\n".toByteArray(),
                )
                val channel = OkHttpChannelBuilder.forAddress("127.0.0.1", apiPort)
                    .sslSocketFactory(clientContext(identity = identity).socketFactory)
                    .build()
                try {
                    ClientCalls.blockingUnaryCall(
                        channel,
                        rawStartMethod(),
                        CallOptions.DEFAULT.withDeadlineAfter(15, TimeUnit.SECONDS),
                        rawStartRequest(proxyPort = proxyPort),
                    )
                    awaitInbound(proxyPort = proxyPort)
                    checkForwarding(proxyPort = proxyPort)
                } finally {
                    channel.shutdownNow()
                }
            } finally {
                try {
                    stop()
                } finally {
                    close(mode = AUTHENTICATED_MODE)
                }
            }
        } finally {
            keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    private fun clientContext(identity: KeyStore.PrivateKeyEntry): SSLContext {
        val coreCertificate = CertificateFactory.getInstance("X.509")
            .generateCertificate(getServerPublicKey().inputStream())
        val trustedCore = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            setCertificateEntry("core", coreCertificate)
        }
        val trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply {
            init(trustedCore)
        }
        val clientKey = object : X509ExtendedKeyManager() {
            override fun chooseClientAlias(types: Array<out String>, issuers: Array<out Principal>?, socket: Socket?) =
                KEY_ALIAS.takeIf { "EC" in types }
            override fun getClientAliases(type: String, issuers: Array<out Principal>?) =
                arrayOf(KEY_ALIAS).takeIf { type == "EC" }
            override fun getCertificateChain(alias: String): Array<X509Certificate>? =
                arrayOf(identity.certificate as X509Certificate).takeIf { alias == KEY_ALIAS }
            override fun getPrivateKey(alias: String): PrivateKey? =
                identity.privateKey.takeIf { alias == KEY_ALIAS }
            override fun chooseServerAlias(type: String, issuers: Array<out Principal>?, socket: Socket?): String? = null
            override fun getServerAliases(type: String, issuers: Array<out Principal>?): Array<String>? = null
        }
        return SSLContext.getInstance("TLS").apply {
            init(arrayOf(clientKey), trust.trustManagers, null)
        }
    }

    private fun rawStartRequest(proxyPort: Int): ByteArray = ByteArrayOutputStream().let { bytes ->
        CodedOutputStream.newInstance(bytes).apply {
            // StartRequest.config_content and StartRequest.enable_raw_config in upstream hcore.proto.
            writeString(
                2,
                """
                {
                  "log": {"disabled": true},
                  "inbounds": [{"type": "http", "tag": "test-in", "listen": "127.0.0.1", "listen_port": $proxyPort}],
                  "outbounds": [{"type": "direct", "tag": "direct"}],
                  "route": {"final": "direct"}
                }
                """.trimIndent(),
            )
            writeBool(6, true)
            flush()
        }
        bytes.toByteArray()
    }

    private fun rawStartMethod(): MethodDescriptor<ByteArray, ByteArray> {
        val marshaller = object : MethodDescriptor.Marshaller<ByteArray> {
            override fun stream(value: ByteArray): InputStream = value.inputStream()
            override fun parse(stream: InputStream): ByteArray = stream.readBytes()
        }
        return MethodDescriptor.newBuilder<ByteArray, ByteArray>()
            .setType(MethodDescriptor.MethodType.UNARY)
            .setFullMethodName(MethodDescriptor.generateFullMethodName("hcore.Core", "StartService"))
            .setRequestMarshaller(marshaller)
            .setResponseMarshaller(marshaller)
            .build()
    }

    private fun checkForwarding(proxyPort: Int) {
        val executor = Executors.newSingleThreadExecutor()
        try {
            ServerSocket().use { origin ->
                origin.bind(InetSocketAddress("127.0.0.1", 0))
                origin.soTimeout = 5_000
                val request = executor.submit {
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
                request.get(5, TimeUnit.SECONDS)
            }
        } finally {
            executor.shutdownNow()
        }
    }

    private fun awaitInbound(proxyPort: Int) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (true) {
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress("127.0.0.1", proxyPort), 250)
                }
                return
            } catch (failure: ConnectException) {
                if (System.nanoTime() >= deadline) throw failure
                Thread.sleep(100)
            }
        }
    }

    private companion object {
        const val AUTHENTICATED_MODE = 2
        const val KEY_ALIAS = "easyvpn-hiddify-migration-test"
    }
}
