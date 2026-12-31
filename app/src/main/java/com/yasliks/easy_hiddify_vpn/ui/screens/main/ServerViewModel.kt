package com.yasliks.easy_hiddify_vpn.ui.screens.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yasliks.business.servers.DeleteServer
import com.yasliks.business.servers.MeasureServerLatency
import com.yasliks.business.servers.SavedServer
import com.yasliks.business.servers.ServerPreferences
import com.yasliks.business.servers.ServerRepository
import com.yasliks.business.servers.resolveSelectedServerId
import com.yasliks.business.settings.SettingsRepository
import com.yasliks.business.subscriptions.SubscriptionImport
import com.yasliks.business.subscriptions.domain.SubscriptionAutoConnect
import com.yasliks.business.servers.declaresInsecureTls
import com.yasliks.business.vpn.StartVpnResult
import com.yasliks.business.vpn.StartSubscriptionServer
import com.yasliks.business.vpn.VpnConnection
import com.yasliks.business.vpn.VpnStatus
import com.yasliks.easy_hiddify_vpn.ui.screens.main.model.MainAction
import com.yasliks.easy_hiddify_vpn.ui.screens.main.model.MainEvent
import com.yasliks.easy_hiddify_vpn.ui.screens.main.model.MainUiState
import com.yasliks.easy_hiddify_vpn.ui.screens.main.model.ServerEditorState
import com.yasliks.easy_hiddify_vpn.utils.ServerConfigLimits
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ServerViewModel @Inject constructor(
    private val serverRepo: ServerRepository,
    private val preferences: ServerPreferences,
    private val vpn: VpnConnection,
    private val deleteSavedServer: DeleteServer,
    private val measureLatency: MeasureServerLatency,
    private val startSubscriptionServer: StartSubscriptionServer,
    private val subscriptionImport: SubscriptionImport,
    settings: SettingsRepository,
) : ViewModel() {

    private val startFeedback = Channel<StartVpnResult>(capacity = Channel.BUFFERED)
    internal val startResults = startFeedback.receiveAsFlow()
    private val autoConnectFeedback = Channel<MainAction>(capacity = Channel.BUFFERED)
    internal val autoConnectActions = autoConnectFeedback.receiveAsFlow()

    fun requiresVpnPermission(): Boolean = vpn.requiresVpnPermission()

    fun startAfterPermission(
        serverId: Int,
        disconnectText: String,
        manual: Boolean,
    ) {
        viewModelScope.launch {
            val server = serverRepo.getServer(id = serverId) ?: return@launch
            val result = if (manual) {
                startSubscriptionServer(
                    server = server,
                    disconnectText = disconnectText,
                )
            } else {
                vpn.start(
                    server = server,
                    disconnectText = disconnectText,
                )
            }
            startFeedback.send(result)
        }
    }

    private val isPinging = MutableStateFlow(false)
    private val pingingServerIds = MutableStateFlow<PersistentSet<Int>>(persistentSetOf())
    private var pingJob: Job? = null
    private val editor = MutableStateFlow<ServerEditorState?>(null)
    private val initialTraffic = vpn.currentTraffic()

    internal val state = combine(
        vpn.status,
        serverRepo.servers,
        preferences.selection,
        combine(isPinging, pingingServerIds, ::Pair),
        editor,
    ) { status, servers, selection, (pinging, pingingIds), draft ->
        status.toUiState().copy(
            servers = servers,
            selectedServerId = servers.resolveSelectedServerId(preferredId = selection.lastServerId),
            collapsedGroups = selection.collapsedGroups,
            manualSettings = selection.manualSettings,
            pingingServerIds = pingingIds,
            isPinging = pinging,
            editor = draft,
        )
    }.combine(
        flow = subscriptionImport.subscriptions.onStart { emit(persistentListOf()) },
    ) { mainState, subscriptions ->
        mainState.copy(subscriptions = subscriptions)
    }.combine(flow = vpn.traffic) { mainState, traffic ->
        mainState.copy(traffic = traffic)
    }.combine(
        flow = settings.settings.map { it.simpleSettingsMode }.distinctUntilChanged(),
    ) { mainState, simpleMode ->
        mainState.copy(simpleMode = simpleMode)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = vpn.currentStatus().toUiState(),
    )

    internal suspend fun selectServer(serverId: Int) {
        preferences.updateSelectedServer { serverId }
    }

    private fun VpnStatus.toUiState() = MainUiState(
        connected = connected,
        connectionState = phase,
        serviceActiveServerId = activeServerId,
        serviceActiveServerName = activeServerName,
        traffic = initialTraffic,
    )

    internal fun onEvent(event: MainEvent): MainAction? {
        when (event) {
            MainEvent.ToggleVpn -> {
                if (autoSelecting) pingJob?.cancel()
                return toggleVpn()
            }
            MainEvent.ToggleLatencyTest -> pingAllServers()
            MainEvent.PingManualServers -> {
                if (!vpn.currentStatus().phase.isTransitioning) pingServers(manualOnly = true)
            }
            MainEvent.Import -> return MainAction.OpenImport
            MainEvent.CloseEditor -> closeEditor()
            MainEvent.SaveEditor -> saveEditor()
            is MainEvent.Connect -> {
                if (autoSelecting) pingJob?.cancel()
                return requestConnection(
                    serverId = event.server.id,
                    manual = true,
                    canSwitchSameServer = event.server.subscriptionUrlNotNull.isNotEmpty(),
                )
            }
            is MainEvent.ConnectFastest -> connectFastest(subscriptionUrl = event.subscriptionUrl)
            is MainEvent.Edit -> openEditor(server = event.server)
            is MainEvent.Copy -> return MainAction.Copy(server = event.server)
            is MainEvent.Delete -> deleteServer(server = event.server)
            is MainEvent.ToggleGroup -> toggleServerGroup(key = event.key)
            is MainEvent.RefreshSubscription -> return MainAction.RefreshSubscription(url = event.url)
            is MainEvent.OpenSubscription -> return MainAction.OpenSubscription(url = event.url)
            is MainEvent.DeleteSubscription -> return MainAction.DeleteSubscription(url = event.url)
            is MainEvent.EditorName -> changeEditorName(name = event.value)
            is MainEvent.EditorConfig -> changeEditorConfig(config = event.value)
        }
        return null
    }

    private fun toggleVpn(): MainAction? {
        val status = vpn.currentStatus()
        if (status.phase.isTransitioning) return null
        if (status.connected) {
            vpn.stop()
            return null
        }
        val selectedId = state.value.selectedServerId
        if (selectedId == 0) return MainAction.ShowEmptyServers
        return requestConnection(serverId = selectedId)
    }

    private fun requestConnection(
        serverId: Int,
        manual: Boolean = false,
        canSwitchSameServer: Boolean = false,
    ): MainAction? {
        val status = vpn.currentStatus()
        if (status.phase.isTransitioning) return null
        if (!canSwitchSameServer && status.connected &&
            serverId == (status.activeServerId ?: state.value.selectedServerId)
        ) return null
        viewModelScope.launch { preferences.updateSelectedServer { serverId } }
        return MainAction.RequestConnection(
            serverId = serverId,
            manual = manual,
        )
    }

    private fun toggleServerGroup(key: String) {
        viewModelScope.launch { preferences.toggleGroup(key = key) }
    }

    suspend fun getServer(id: Int): SavedServer? = serverRepo.getServer(id = id)

    private fun openEditor(server: SavedServer?) {
        editor.value = ServerEditorState(
            serverId = server?.id,
            name = server?.name.orEmpty(),
            config = server?.config.orEmpty(),
        )
    }

    private fun changeEditorName(name: String) {
        editor.update { it?.copy(name = name) }
    }

    private fun changeEditorConfig(config: String) {
        editor.update { it?.copy(config = config) }
    }

    private fun closeEditor() {
        editor.value = null
    }

    private fun saveEditor() {
        val draft = editor.value ?: return
        if (draft.name.isBlank() || draft.config.isBlank()) return
        if (!ServerConfigLimits.fitsDatabase(
                name = draft.name,
                config = draft.config,
            )
        ) return
        closeEditor()
        viewModelScope.launch {
            serverRepo.save(
                server = SavedServer(
                    id = draft.serverIdNotNull,
                    config = draft.config.trim(),
                    name = draft.name.trim(),
                ),
            )
        }
    }

    private fun deleteServer(server: SavedServer) {
        viewModelScope.launch {
            deleteSavedServer(
                server = server,
                selectedServerId = state.value.selectedServerId,
            )
        }
    }

    private var autoSelecting = false
    private var openingBehaviorStarted = false

    fun updateManualSettings(
        transform: (com.yasliks.business.servers.ManualServerSettings) -> com.yasliks.business.servers.ManualServerSettings,
    ) {
        viewModelScope.launch { preferences.updateManualSettings(transform = transform) }
    }

    fun deleteUnresponsiveManualServers(candidates: List<SavedServer>) {
        viewModelScope.launch {
            for (candidate in candidates) {
                val current = serverRepo.getServer(id = candidate.id) ?: continue
                if (current.subscriptionUrlNotNull.isEmpty() && current.config == candidate.config &&
                    com.yasliks.business.servers.LatencyStatus.isUnresponsive(pingMs = current.pingMs)
                ) {
                    deleteSavedServer(
                        server = current,
                        selectedServerId = preferences.selection.first().lastServerId,
                    )
                }
            }
        }
    }

    fun applySubscriptionOpeningBehavior() {
        if (openingBehaviorStarted || pingJob?.isActive == true) return
        openingBehaviorStarted = true
        pingJob = viewModelScope.launch {
            val subscriptions = subscriptionImport.subscriptions.first()
            val saved = serverRepo.getAll()
            val selection = preferences.selection.first()
            val selected = selection.lastServerId
            val eligible = subscriptions.filter { it.autoConnect != SubscriptionAutoConnect.DISABLED }
            val target = eligible.firstOrNull { entry ->
                saved.any { it.id == selected && it.subscriptionUrl == entry.url }
            } ?: eligible.firstOrNull { entry -> saved.any { it.subscriptionUrl == entry.url } }
            isPinging.value = true
            try {
                if (selection.manualSettings.pingOnOpen) {
                    measureLatency.measureManualServers { pending -> pingingServerIds.value = pending }
                }
                var fastest: SavedServer? = null
                for (entry in subscriptions) {
                    if (entry.pingOnOpen || (entry.url == target?.url &&
                            entry.autoConnect == SubscriptionAutoConnect.LOWEST_DELAY)
                    ) {
                        val measured = measureLatency.fastestInSubscription(subscriptionUrl = entry.url) { pending ->
                            pingingServerIds.value = pending
                        }
                        if (entry.url == target?.url) fastest = measured
                    }
                }
                if (target == null || vpn.currentStatus().connected || vpn.currentStatus().phase.isTransitioning ||
                    preferences.selection.first().lastServerId != selected
                ) return@launch
                val candidates = serverRepo.getAll().filter {
                    it.subscriptionUrl == target.url && !declaresInsecureTls(config = it.config)
                }
                val server = when (target.autoConnect) {
                    SubscriptionAutoConnect.DISABLED -> null
                    SubscriptionAutoConnect.LAST_USED -> candidates.firstOrNull { it.id == selected }
                        ?: candidates.minByOrNull { it.id }
                    SubscriptionAutoConnect.LOWEST_DELAY -> candidates.firstOrNull { it.id == fastest?.id }
                        ?: candidates.filter { it.pingMs > 0 }.minByOrNull { it.pingMs }
                    SubscriptionAutoConnect.RANDOM -> candidates.randomOrNull()
                }
                if (server == null) {
                    autoConnectFeedback.send(MainAction.ShowNoResponsiveServers)
                } else {
                    requestConnection(serverId = server.id, manual = true)?.let { autoConnectFeedback.send(it) }
                }
            } finally {
                isPinging.value = false
            }
        }
    }

    private fun connectFastest(subscriptionUrl: String) {
        if (pingJob?.isCompleted == false || vpn.currentStatus().phase.isTransitioning) return
        autoSelecting = true
        pingJob = viewModelScope.launch {
            isPinging.value = true
            try {
                val fastest = measureLatency.fastestInSubscription(subscriptionUrl = subscriptionUrl) { pending ->
                    pingingServerIds.value = pending
                }
                ensureActive()
                if (fastest == null) {
                    autoConnectFeedback.send(MainAction.ShowNoResponsiveServers)
                } else {
                    requestConnection(
                        serverId = fastest.id,
                        manual = true,
                    )?.let { autoConnectFeedback.send(it) }
                }
            } finally {
                autoSelecting = false
                isPinging.value = false
            }
        }
    }

    private fun pingAllServers() {
        pingJob?.takeIf { !it.isCompleted }?.let {
            it.cancel()
            return
        }
        pingServers(manualOnly = false)
    }

    private fun pingServers(manualOnly: Boolean) {
        if (pingJob?.isCompleted == false) return
        pingJob = viewModelScope.launch {
            isPinging.value = true
            try {
                if (manualOnly) {
                    measureLatency.measureManualServers { pending -> pingingServerIds.value = pending }
                } else {
                    measureLatency { pending -> pingingServerIds.value = pending }
                }
            } finally {
                isPinging.value = false
            }
        }
    }
}
