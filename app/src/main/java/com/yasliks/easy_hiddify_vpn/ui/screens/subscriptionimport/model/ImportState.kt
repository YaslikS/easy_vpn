package com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.model

import com.yasliks.business.subscriptions.domain.ImportPreview
import com.yasliks.business.subscriptions.domain.ImportRequest
import com.yasliks.business.servers.LatencyStatus
import kotlinx.collections.immutable.PersistentMap

internal data class ImportState(
    val request: ImportRequest,
    val busy: Boolean = false,
    val canCancel: Boolean = false,
    val error: ImportError = ImportError.NONE,
    val preview: ImportPreview? = null,
    val latency: PersistentMap<String, Long>? = null,
    val isPinging: Boolean = false,
    val saveWorkingOnly: Boolean = false,
    val remainingImports: Int = 0,
) {
    val workingCount: Int get() = latency?.values?.count { it in workingLatency } ?: 0

    fun isWorking(config: String): Boolean = (latency?.get(config) ?: 0L) in workingLatency
}

private val workingLatency = 1L until LatencyStatus.WORKING_LIMIT_MS
