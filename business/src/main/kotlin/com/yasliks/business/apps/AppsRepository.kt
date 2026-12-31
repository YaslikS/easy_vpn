package com.yasliks.business.apps

import kotlinx.coroutines.flow.Flow

interface AppsRepository {
    val routingSelection: Flow<AppRoutingSelection>
    val selectionLocked: Flow<Boolean>
    fun isSelectionLocked(): Boolean
    suspend fun setRoutingMode(mode: AppRoutingMode)
    suspend fun toggleApp(
        id: Int,
        mode: AppRoutingMode,
    )
    suspend fun toggleAll(
        mode: AppRoutingMode,
        includeSystem: Boolean = true,
    )
}
