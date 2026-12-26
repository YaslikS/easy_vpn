package com.yasliks.easy_hiddify_vpn.extensions

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import com.yasliks.easy_hiddify_vpn.uikit.components.useSideBySideLayout
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme

@Composable
fun SystemBarsManager(isMainScreen: Boolean, isConnected: Boolean) {
    val view = LocalView.current
    val isDarkTheme = VpnTheme.colors.isDark
    val isWideLayout = useSideBySideLayout()

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val insetsController = WindowCompat.getInsetsController(window, view)

            val useDarkIcons = if (isMainScreen && isConnected) false else !isDarkTheme
            insetsController.isAppearanceLightStatusBars = useDarkIcons
            insetsController.isAppearanceLightNavigationBars = !isDarkTheme &&
                (!isConnected || isWideLayout && !isMainScreen)
        }
    }
}
