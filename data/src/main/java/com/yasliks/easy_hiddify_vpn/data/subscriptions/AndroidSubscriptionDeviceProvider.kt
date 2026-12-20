package com.yasliks.easy_hiddify_vpn.data.subscriptions

import android.content.Context
import android.os.Build
import android.provider.Settings
import com.yasliks.business.subscriptions.SubscriptionDeviceProvider
import com.yasliks.business.subscriptions.data.SubscriptionDevice
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.URI
import java.security.MessageDigest
import java.util.Locale
import javax.inject.Inject

class AndroidSubscriptionDeviceProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : SubscriptionDeviceProvider {
    override fun forSubscription(source: URI): SubscriptionDevice? {
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            ?.takeIf { it.isNotBlank() } ?: return null
        val origin = "${source.host.lowercase(Locale.ROOT)}:${source.port.takeIf { it != -1 } ?: 443}"
        val id = MessageDigest.getInstance("SHA-256")
            .digest("EasyVPN subscription HWID\n$origin\n$androidId".toByteArray())
            .joinToString(separator = "") { "%02x".format(it) }
        return SubscriptionDevice(
            id = id,
            os = "Android",
            osVersion = Build.VERSION.RELEASE.toHeaderValue(),
            model = Build.MODEL.toHeaderValue(),
        )
    }

    private fun String.toHeaderValue(): String = filter { it in ' '..'~' }.trim()
        .ifEmpty { "Unknown" }
}
