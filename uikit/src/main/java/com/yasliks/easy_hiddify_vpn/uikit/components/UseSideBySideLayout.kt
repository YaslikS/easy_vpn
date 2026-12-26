package com.yasliks.easy_hiddify_vpn.uikit.components

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

private const val MEDIUM_WINDOW_WIDTH_DP = 600

@Composable
fun useSideBySideLayout(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp >= MEDIUM_WINDOW_WIDTH_DP
}
