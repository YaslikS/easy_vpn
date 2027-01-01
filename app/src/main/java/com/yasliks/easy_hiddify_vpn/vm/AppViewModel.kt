package com.yasliks.easy_hiddify_vpn.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yasliks.easy_hiddify_vpn.ui.model.AppUiState
import com.yasliks.business.vpn.VpnConnection
import com.yasliks.business.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
internal class AppViewModel @Inject constructor(
    vpn: VpnConnection,
    settings: SettingsRepository,
) : ViewModel() {
    private val screenState = MutableStateFlow(AppUiState(isConnected = vpn.currentStatus().connected))
    val state = combine(
        screenState,
        vpn.status.map { it.connected }.distinctUntilChanged(),
        settings.settings.map { it.simpleSettingsMode }.distinctUntilChanged(),
    ) { screen, connected, simpleMode ->
        screen.copy(isConnected = connected, simpleMode = simpleMode)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = screenState.value,
    )

    fun setShowPermissionDialog(show: Boolean) {
        screenState.update { it.copy(showPermissionDialog = show) }
    }

    fun setShowEmptyServerDialog(show: Boolean) {
        screenState.update { it.copy(showEmptyServerDialog = show) }
    }
}
