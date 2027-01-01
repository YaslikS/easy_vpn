package com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.model

import com.yasliks.business.subscriptions.domain.ImportRequest

internal sealed interface ImportEvent {
    data class Open(val request: ImportRequest) : ImportEvent
    data class EditInput(val input: String) : ImportEvent
    data class EditName(val name: String) : ImportEvent
    data class Refresh(val url: String) : ImportEvent
    data class RefreshAll(val urls: List<String>) : ImportEvent
    data class Delete(val url: String) : ImportEvent
    data class DeleteFromMain(val url: String) : ImportEvent
    data object Close : ImportEvent
    data object Preview : ImportEvent
    data object CancelPreview : ImportEvent
    data object Save : ImportEvent
    data object Ping : ImportEvent
    data class SaveWorkingOnly(val enabled: Boolean) : ImportEvent
}
