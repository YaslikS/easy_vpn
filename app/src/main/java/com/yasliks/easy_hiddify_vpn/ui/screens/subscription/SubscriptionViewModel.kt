package com.yasliks.easy_hiddify_vpn.ui.screens.subscription

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yasliks.business.servers.ServerRepository
import com.yasliks.business.servers.DeleteServer
import com.yasliks.business.servers.ServerPreferences
import com.yasliks.business.servers.SavedServer
import com.yasliks.business.subscriptions.domain.SubscriptionCleanup
import kotlinx.coroutines.flow.first
import com.yasliks.business.subscriptions.SubscriptionRepository
import com.yasliks.business.subscriptions.SubscriptionImport
import com.yasliks.business.subscriptions.domain.ImportKind
import com.yasliks.business.subscriptions.domain.ImportPreview
import com.yasliks.business.subscriptions.domain.ImportRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.yasliks.business.subscriptions.domain.SubscriptionSort
import com.yasliks.business.subscriptions.domain.SubscriptionRequestOptions
import com.yasliks.business.subscriptions.domain.SubscriptionAutoConnect
import com.yasliks.business.subscriptions.domain.SubscriptionWifiSwitch

@HiltViewModel
internal class SubscriptionViewModel @Inject constructor(
    private val subscriptions: SubscriptionRepository,
    private val subscriptionImport: SubscriptionImport,
    private val servers: ServerRepository,
    private val preferences: ServerPreferences,
    private val deleteServer: DeleteServer,
    private val scheduler: SubscriptionRefreshScheduler,
) : ViewModel() {
    private val openedSubscriptions = mutableSetOf<String>()

    fun setWifiDelay(
        url: String,
        minutes: Int,
    ) {
        viewModelScope.launch { subscriptions.setWifiDelay(url = url, minutes = minutes) }
    }

    fun setRoutingProfile(
        url: String,
        profile: String,
    ) {
        viewModelScope.launch { subscriptions.setRoutingProfile(url = url, profile = profile) }
    }

    fun setWifiSwitch(
        url: String,
        mode: SubscriptionWifiSwitch,
    ) {
        viewModelScope.launch { subscriptions.setWifiSwitch(url = url, mode = mode) }
    }

    fun updateOpeningBehavior(
        url: String,
        ping: Boolean? = null,
        connect: SubscriptionAutoConnect? = null,
        collapse: Boolean? = null,
    ) {
        viewModelScope.launch {
            subscriptions.updateOpeningBehavior(
                url = url,
                ping = ping,
                connect = connect,
                collapse = collapse,
            )
        }
    }

    fun setHideServerSettings(url: String, enabled: Boolean) {
        viewModelScope.launch { subscriptions.setHideServerSettings(url = url, enabled = enabled) }
    }

    fun setNotifyOnRefresh(url: String, enabled: Boolean) {
        viewModelScope.launch { subscriptions.setNotifyOnRefresh(url = url, enabled = enabled) }
    }
    private val mutablePreview = MutableStateFlow<ImportPreview?>(null)
    val preview = mutablePreview.asStateFlow()
    private val mutableLoading = MutableStateFlow(false)
    val loading = mutableLoading.asStateFlow()
    private val mutableLoadFailed = MutableStateFlow(false)
    val loadFailed = mutableLoadFailed.asStateFlow()
    val state = combine(subscriptions.observeSubscriptions(), servers.servers) { subscriptions, servers ->
        subscriptions to servers
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = kotlinx.collections.immutable.persistentListOf<com.yasliks.business.subscriptions.domain.Subscription>() to
            kotlinx.collections.immutable.persistentListOf<com.yasliks.business.servers.SavedServer>(),
    )

    fun rename(
        url: String,
        title: String,
    ) {
        viewModelScope.launch { subscriptions.rename(url = url, title = title) }
    }

    fun setSort(
        url: String,
        sort: SubscriptionSort,
    ) {
        viewModelScope.launch { subscriptions.setSort(url = url, sort = sort) }
    }

    fun setRefreshOnOpen(
        url: String,
        enabled: Boolean,
    ) {
        viewModelScope.launch { subscriptions.setRefreshOnOpen(url = url, enabled = enabled) }
    }

    fun setRequestOptions(
        url: String,
        options: SubscriptionRequestOptions,
    ) {
        viewModelScope.launch { subscriptions.setRequestOptions(url = url, options = options) }
    }

    fun setAutoRefreshHours(
        url: String,
        hours: Int,
    ) {
        viewModelScope.launch {
            subscriptions.setAutoRefreshHours(url = url, hours = hours)
            scheduler.schedule(url = url, hours = hours)
        }
    }

    fun openPendingPreview(
        url: String,
        onOpen: (ImportPreview) -> Boolean,
    ) {
        viewModelScope.launch {
            subscriptions.getPendingPreview(url = url)?.let { onOpen(it) }
        }
    }

    fun shouldRefreshOnOpen(
        url: String,
        enabled: Boolean,
    ): Boolean = enabled && openedSubscriptions.add(url)

    fun downloadPreview(url: String) {
        if (mutableLoading.value) return
        mutableLoading.value = true
        mutableLoadFailed.value = false
        mutablePreview.value = null
        viewModelScope.launch {
            try {
                mutablePreview.value = subscriptionImport.preview(
                    request = ImportRequest(input = url, kind = ImportKind.SUBSCRIPTION),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableLoadFailed.value = true
            } finally {
                mutableLoading.value = false
            }
        }
    }

    fun consumePreview() {
        mutablePreview.value = null
    }

    fun removeUnreachable(
        url: String,
        candidates: List<SavedServer>,
    ) {
        viewModelScope.launch {
            candidates.forEach { original ->
                val current = servers.getServer(id = original.id)
                if (current != null && current.subscriptionUrlNotNull == url &&
                    current.config == original.config && SubscriptionCleanup.matches(server = current)
                ) {
                    deleteServer(
                        server = current,
                        selectedServerId = preferences.selection.first().lastServerId,
                    )
                }
            }
        }
    }
}
