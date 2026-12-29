package com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.model

import com.yasliks.business.subscriptions.domain.Subscription
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

internal data class ImportUiState(
    val draft: ImportState? = null,
    val subscriptions: ImmutableList<Subscription> = persistentListOf(),
) {
    val isSubscriptionUpdate: Boolean
        get() = draft?.preview?.subscription?.url?.let { url ->
            subscriptions.any { it.url == url }
        } == true
}
