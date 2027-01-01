package com.yasliks.business.subscriptions

import com.yasliks.business.subscriptions.domain.ImportParser
import com.yasliks.business.subscriptions.data.SubscriptionDownload
import com.yasliks.business.subscriptions.domain.SubscriptionTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.Base64

class ImportParserTest {
    @Test
    fun importsRawJsonAsOneServerWithoutRewritingIt() {
        val config = """
            {
                "remarks": "Test server",
                "outbounds": [{"type": "direct"}]
            }
        """.trimIndent()

        val preview = ImportParser.parse(input = config)

        assertEquals("Test server", preview.servers.single().name)
        assertEquals(config, preview.servers.single().config)
        assertEquals(0, preview.skipped)
    }

    @Test
    fun rejectsMalformedJsonAndJsonWithoutServerOutbounds() {
        listOf("{", """{"error":"Unknown client"}""", """{"outbounds":[{}]}""").forEach { input ->
            val preview = ImportParser.parse(input = input)
            assertEquals(0, preview.servers.size)
            assertEquals(1, preview.skipped)
        }
    }

    @Test
    fun readsSubscriptionTitleAndFallsBackWithoutQueryParameters() {
        val title = "My subscription 🌐"
        val encoded = Base64.getEncoder().encodeToString(title.toByteArray())

        assertEquals(title, SubscriptionTitle.parse(header = "base64:$encoded"))
        assertEquals("Servers", SubscriptionTitle.parse(header = " Servers "))
        assertEquals(null, SubscriptionTitle.parse(header = "base64:!"))
        assertEquals("Servers", SubscriptionTitle.fromUrl(url = "https://example.org/Servers.txt?token=x"))
        assertEquals("example.org", SubscriptionTitle.fromUrl(url = "https://example.org/token"))
    }

    @Test
    fun readsOnlyValidExpirationFromSubscriptionHeader() {
        assertEquals(1_900_000_000L, SubscriptionDownload.parseExpiry(header = "upload=0; Expire = 1900000000"))
        assertEquals(null, SubscriptionDownload.parseExpiry(header = "expire=0"))
        assertEquals(null, SubscriptionDownload.parseExpiry(header = "expire=invalid"))
        assertEquals(null, SubscriptionDownload.parseExpiry(header = null))
    }

    @Test
    fun readsTrafficAndHandlesUnlimitedOrInvalidValues() {
        val traffic = requireNotNull(SubscriptionDownload.parseTraffic("upload=25; download=75; total=200"))
        assertEquals(100L, traffic.usedBytes)
        assertEquals(0.5f, requireNotNull(traffic.progress), 0.001f)
        assertEquals(null, SubscriptionDownload.parseTraffic("upload=0; download=0; total=0")?.progress)
        assertEquals(null, SubscriptionDownload.parseTraffic("upload=invalid; total=-1"))
        assertEquals(Long.MAX_VALUE, requireNotNull(
            SubscriptionDownload.parseTraffic("upload=9223372036854775807; download=1"),
        ).usedBytes)
    }

    @Test
    fun parsesMixedListAndSkipsDuplicatesAndUnsupportedProtocols() {
        val preview = ImportParser.parse(input = """
            # Header
            vless://id@vpn.example:443#First server
            vless://id@vpn.example:443#Duplicate
            trojan://pass@vpn.example:443#Trojan
            vmess://unsupported
            hy2://pass@vpn.example:443?sni=vpn.example#HY2
            hysteria2://vpn.example#Missing-password
        """.trimIndent())

        assertEquals(listOf("First server", "Trojan", "HY2"), preview.servers.map { it.name })
        assertEquals(3, preview.skipped)
    }

    @Test
    fun parsesWrappedBase64AndUrlSafeBase64() {
        val text = "\uFEFFss://YWVzOnBhc3M@vpn.example:443#🇷🇺"
        val plain = ImportParser.parse(input = text)
        val wrapped = Base64.getEncoder().encodeToString(text.toByteArray()).chunked(12).joinToString("\r\n")
        val urlSafe = Base64.getUrlEncoder().withoutPadding().encodeToString(text.toByteArray())

        assertEquals(1, plain.servers.size)
        assertEquals(plain, ImportParser.parse(input = wrapped))
        assertEquals(plain, ImportParser.parse(input = urlSafe))
    }

    @Test
    fun acceptsDecoratedProfileNamesWithoutRelaxingEndpointValidation() {
        val preview = ImportParser.parse(input = """
            vless://id@vpn.example:443#🇫🇮 Finland | [01] # A+B
            hysteria2://pass@vpn.example:443#%F0%9F%8C%90%20Speed%20%7C%2099%25
            ss://YWVzOnBhc3M@vpn.example:443#100% free | test
            vless://id@bad host:443#Bad endpoint
        """.trimIndent())

        assertEquals(
            listOf("🇫🇮 Finland | [01] # A+B", "🌐 Speed | 99%", "100% free | test"),
            preview.servers.map { it.name },
        )
        assertEquals(1, preview.skipped)
        assertEquals(preview.servers, preview.servers.map { ImportParser.parse(input = it.config).servers.single() })
    }

    @Test
    fun subscriptionRequiresHttpsAndRejectsCredentials() {
        assertThrows(IllegalArgumentException::class.java) {
            SubscriptionDownload.parseUrl(input = "http://vpn.example/list")
        }
        assertThrows(IllegalArgumentException::class.java) {
            SubscriptionDownload.parseUrl(input = "https://user:password@vpn.example/list")
        }
        assertEquals("vpn.example", SubscriptionDownload.parseUrl(input = "https://vpn.example/list").host)
    }

    @Test
    fun skipsAnOversizedServerWithoutDiscardingOtherServers() {
        val preview = ImportParser.parse(
            input = "vless://id@vpn.example:443?note=${"a".repeat(n = 1_500_000)}\n" +
                "trojan://pass@vpn.example:443#Keep",
        )
        assertEquals(1, preview.skipped)
        assertEquals("Keep", preview.servers.single().name)
    }
}
