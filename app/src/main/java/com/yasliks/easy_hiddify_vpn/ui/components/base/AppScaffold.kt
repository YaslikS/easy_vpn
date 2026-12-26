package com.yasliks.easy_hiddify_vpn.ui.components.base

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yasliks.easy_hiddify_vpn.uikit.components.useSideBySideLayout
import com.yasliks.easy_hiddify_vpn.ui.navigation.AppRoute

@Composable
internal fun AppScaffold(
    activeTab: AppRoute,
    isConnected: Boolean,
    onNavigate: (AppRoute) -> Unit,
    content: @Composable () -> Unit,
) {
    val showRail = useSideBySideLayout()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!showRail) {
                AppNavigation(
                    activeTab = activeTab,
                    isConnected = isConnected,
                    showRail = false,
                    onNavigate = onNavigate,
                )
            }
        },
    ) { padding ->
        Row(modifier = Modifier.fillMaxSize()) {
            if (showRail) {
                AppNavigation(
                    activeTab = activeTab,
                    isConnected = isConnected,
                    showRail = true,
                    onNavigate = onNavigate,
                )
            }
            Box(
                modifier = Modifier.weight(1f).then(
                    if (showRail) {
                        Modifier.windowInsetsPadding(
                            insets = WindowInsets.systemBars.only(
                                sides = WindowInsetsSides.End + WindowInsetsSides.Bottom,
                            ),
                        )
                    } else {
                        Modifier.padding(bottom = padding.calculateBottomPadding())
                            .consumeWindowInsets(paddingValues = PaddingValues(bottom = padding.calculateBottomPadding()))
                    },
                ),
            ) { content() }
        }
    }
}
