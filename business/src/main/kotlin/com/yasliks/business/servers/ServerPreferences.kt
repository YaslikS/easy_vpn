package com.yasliks.business.servers

import kotlinx.coroutines.flow.Flow

interface ServerPreferences {
    val selection: Flow<ServerSelection>
    suspend fun updateSelectedServer(transform: suspend (Int) -> Int)
    suspend fun toggleGroup(key: String)
    suspend fun updateManualSettings(transform: (ManualServerSettings) -> ManualServerSettings)
}
