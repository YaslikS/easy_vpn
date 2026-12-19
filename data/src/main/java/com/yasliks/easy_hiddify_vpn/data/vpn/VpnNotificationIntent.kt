package com.yasliks.easy_hiddify_vpn.data.vpn

import android.content.Intent
import com.yasliks.hiddify_library_lib.prefs.HiddifyPrefs
import com.yasliks.singbox.SingBox

fun Intent.isOpenedFromVpnNotification(): Boolean =
    getBooleanExtra(HiddifyPrefs.EXTRA_OPENED_FROM_VPN_NOTIFICATION, false) ||
        SingBox.isOpenedFromVpnNotification(intent = this)
