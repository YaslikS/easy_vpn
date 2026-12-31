package com.yasliks.business.apps

import kotlinx.collections.immutable.ImmutableList

data class AppRoutingSelection(
    val mode: AppRoutingMode,
    val apps: ImmutableList<InstalledApp>,
    val simpleMode: Boolean = false,
)
