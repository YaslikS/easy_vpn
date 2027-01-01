package com.yasliks.easy_hiddify_vpn.ui.model

internal data class AppUiState(
    val isConnected: Boolean,
    val simpleMode: Boolean = true,
    val showPermissionDialog: Boolean = false,
    val showEmptyServerDialog: Boolean = false,
)
