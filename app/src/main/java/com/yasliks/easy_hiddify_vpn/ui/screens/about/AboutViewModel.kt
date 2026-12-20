package com.yasliks.easy_hiddify_vpn.ui.screens.about

import androidx.lifecycle.ViewModel
import com.yasliks.business.subscriptions.SubscriptionRepository
import com.yasliks.business.vpn.VpnCoreVersions
import com.yasliks.easy_hiddify_vpn.data.subscriptions.AndroidSubscriptionDeviceProvider
import com.yasliks.easy_hiddify_vpn.ui.screens.about.model.SubscriptionHwid
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.URI
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject

@HiltViewModel
internal class AboutViewModel @Inject constructor(
    val versions: VpnCoreVersions,
    subscriptions: SubscriptionRepository,
    deviceProvider: AndroidSubscriptionDeviceProvider,
) : ViewModel() {
    val subscriptionHwids = subscriptions.observeSubscriptions().map { entries ->
        entries.mapNotNull { subscription ->
            val source = runCatching { URI(subscription.url) }.getOrNull()
                ?.takeIf { it.host != null } ?: return@mapNotNull null
            val device = deviceProvider.forSubscription(source = source) ?: return@mapNotNull null
            SubscriptionHwid(
                server = if (source.port in -1..0 || source.port == 443) source.host else "${source.host}:${source.port}",
                value = device.id,
            )
        }.distinctBy { it.value }.toImmutableList()
    }.flowOn(context = Dispatchers.IO)
}
