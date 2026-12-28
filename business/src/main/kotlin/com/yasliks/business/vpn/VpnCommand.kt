package com.yasliks.business.vpn

import java.net.URI

enum class VpnCommand {
    CONNECT,
    DISCONNECT,
    TOGGLE;

    companion object {
        fun fromDeepLink(link: String?): VpnCommand? {
            val uri = link?.let { runCatching { URI(it) }.getOrNull() } ?: return null
            if (uri.scheme != "easyvpn" || uri.rawQuery != null || uri.rawFragment != null ||
                !uri.rawPath.isNullOrEmpty()
            ) return null
            return when (uri.rawAuthority) {
                "connect" -> CONNECT
                "disconnect" -> DISCONNECT
                "toggle" -> TOGGLE
                else -> null
            }
        }
    }
}
