package com.yasliks.easy_hiddify_vpn.ui.screens.settings

import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yasliks.business.settings.SettingsRepository
import com.yasliks.business.servers.ServerRepository
import com.yasliks.business.vpn.VpnConnection
import com.yasliks.business.settings.ServiceMode
import com.yasliks.business.settings.VpnSwitch
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.LanCredentialsState
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsEvent
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
internal class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    servers: ServerRepository,
    vpn: VpnConnection,
) : ViewModel() {
    private val credentials = MutableStateFlow<LanCredentialsState>(LanCredentialsState.Hidden)
    private var credentialsJob: Job? = null

    val state = combine(
        repository.settings,
        credentials,
        vpn.status,
        servers.servers,
    ) { settings, credentialsState, status, savedServers ->
        SettingsUiState(
            settings = settings,
            vpnCoreLocked = status.connected || status.phase.isTransitioning,
            credentials = if (settings.enableLocalProxy ||
                ((settings.serviceMode == ServiceMode.PROXY_ONLY || settings.proxyOptions.localEnabled) &&
                    settings.proxyOptions.requireLocalPassword)
            ) credentialsState else LanCredentialsState.Hidden,
            activeVlessReality = status.connected && savedServers
                .firstOrNull { it.id == status.activeServerId }
                ?.config?.trim()?.toUri()?.let { uri ->
                    uri.scheme.equals("vless", ignoreCase = true) &&
                        uri.isHierarchical && uri.getQueryParameter("security") == "reality"
                } == true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SettingsUiState(
            settings = repository.initialSettings,
            credentials = LanCredentialsState.Hidden,
            vpnCoreLocked = vpn.currentStatus().let { it.connected || it.phase.isTransitioning },
        ),
    )

    fun normalizeDns(input: String): String? = repository.normalizeDns(input = input)

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.Toggle -> setSwitch(setting = event.setting, enabled = event.enabled)
            is SettingsEvent.ChangeDns -> repository.setDns(settings = event.value)
            is SettingsEvent.ChangeVpnCore -> repository.setVpnCore(core = event.core)
            is SettingsEvent.ChangeTunnelIpMode -> repository.setTunnelIpMode(mode = event.mode)
            is SettingsEvent.ChangeTunStack -> repository.setTunStack(stack = event.stack)
            is SettingsEvent.ChangeTlsFragmentation -> repository.setTlsFragmentation(settings = event.settings)
            is SettingsEvent.ChangeTlsPadding -> repository.setTlsPadding(settings = event.settings)
            is SettingsEvent.ChangeServiceMode -> {
                hideLanCredentials()
                repository.setServiceMode(mode = event.mode)
            }
            is SettingsEvent.ChangeProxyOptions -> {
                if ((!event.options.requireLocalPassword ||
                        (!event.options.localEnabled && state.value.settings.serviceMode == ServiceMode.VPN)) &&
                    !state.value.settings.enableLocalProxy
                ) hideLanCredentials()
                repository.setProxyOptions(options = event.options)
            }
            is SettingsEvent.ChangeBalancerStrategy -> viewModelScope.launch {
                repository.setBalancerStrategy(strategy = event.strategy)
            }
            is SettingsEvent.ChangeSingBoxTuning -> viewModelScope.launch {
                repository.setSingBoxTuning(value = event.value)
            }
            is SettingsEvent.ChangePingSettings -> viewModelScope.launch {
                repository.setPingSettings(value = event.value)
            }
            is SettingsEvent.ChangeDefaultProxyMode -> viewModelScope.launch {
                repository.setDefaultProxyMode(mode = event.mode)
            }
            is SettingsEvent.ChangeMtu -> repository.setMtu(value = event.value)
            is SettingsEvent.ChangeExcludedRoutes -> repository.setExcludedRoutes(value = event.value)
            is SettingsEvent.ChangeDomains -> repository.setCustomDirectDomains(value = event.value)
            is SettingsEvent.ChangeLogLevel -> repository.setLogLevel(value = event.value)
            SettingsEvent.ToggleLanCredentials -> toggleLanCredentials()
        }
    }

    fun hideLanCredentials() {
        credentialsJob?.cancel()
        credentialsJob = null
        credentials.value = LanCredentialsState.Hidden
    }

    private fun setSwitch(
        setting: VpnSwitch,
        enabled: Boolean,
    ) {
        if (setting == VpnSwitch.LOCAL_PROXY && !enabled) hideLanCredentials()
        viewModelScope.launch {
            repository.setSwitch(
                setting = setting,
                enabled = enabled,
            )
        }
    }

    private fun toggleLanCredentials() {
        when (credentials.value) {
            LanCredentialsState.Loading -> return
            is LanCredentialsState.Visible -> hideLanCredentials()
            LanCredentialsState.Hidden, LanCredentialsState.Failed -> {
                credentials.value = LanCredentialsState.Loading
                credentialsJob = viewModelScope.launch {
                    credentials.value = try {
                        val entry = repository.getLanCredentials()
                        LanCredentialsState.Visible(
                            username = entry.username,
                            password = entry.password,
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        LanCredentialsState.Failed
                    }
                }
            }
        }
    }
}
