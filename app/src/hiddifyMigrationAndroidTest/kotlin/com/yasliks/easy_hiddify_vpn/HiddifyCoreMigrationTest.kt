package com.yasliks.easy_hiddify_vpn

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hiddify.core.GoException
import com.hiddify.core.SetupOptions
import com.hiddify.core.close
import com.hiddify.core.formatBytes
import com.hiddify.core.setup
import com.hiddify.core.start
import com.hiddify.core.stop
import java.io.File
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HiddifyCoreMigrationTest {
    @Test
    fun nativeCoreLoadsAndDirectStartUsesTheProfileParser() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "hiddify-621-test").apply { mkdirs() }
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
            assertTrue(formatBytes(length = 1_024).isNotBlank())
            val error = assertThrows(GoException::class.java) {
                start(
                    configPath = "",
                    configContent = """
                        {
                          "outbounds": [{"type": "direct", "tag": "direct"}],
                          "route": {"final": "direct"}
                        }
                    """.trimIndent(),
                )
            }
            assertTrue(error.message.orEmpty().contains("profile has no usable outbound"))
        } finally {
            try {
                stop()
            } finally {
                close(mode = 0)
            }
        }
    }
}
