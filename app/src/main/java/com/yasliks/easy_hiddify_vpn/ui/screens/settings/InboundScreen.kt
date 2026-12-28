package com.yasliks.easy_hiddify_vpn.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.business.settings.TunStack
import com.yasliks.business.settings.ServiceMode
import com.yasliks.business.settings.VpnSwitch
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsOptionPicker
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.LanProxyCredentialsSection
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsValueRow
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsEvent
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsUiState
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.uikit.components.ItemsGroup
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsDetailLayout
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingSwitchItem
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme

@Composable
internal fun InboundRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lanPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.onEvent(SettingsEvent.Toggle(setting = VpnSwitch.LOCAL_PROXY, enabled = true))
    }
    DisposableEffect(viewModel) {
        onDispose { viewModel.hideLanCredentials() }
    }
    InboundContent(
        state = state,
        onEvent = { event ->
            if (event is SettingsEvent.Toggle && event.setting == VpnSwitch.LOCAL_PROXY && event.enabled &&
                Build.VERSION.SDK_INT >= 37 &&
                context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
            ) {
                lanPermission.launch(input = Manifest.permission.ACCESS_LOCAL_NETWORK)
            } else {
                viewModel.onEvent(event)
            }
        },
        onBack = onBack,
    )
}

@Composable
private fun InboundContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
) {
    val proxy = state.settings.proxyOptions
    val showLocalPort = state.settings.serviceMode == ServiceMode.PROXY_ONLY || proxy.localEnabled
    val showLanPort = state.settings.enableLocalProxy
    var localInput by rememberSaveable(proxy.localPort, showLocalPort) { mutableStateOf(proxy.localPort.toString()) }
    var lanInput by rememberSaveable(proxy.lanPort, showLanPort) { mutableStateOf(proxy.lanPort.toString()) }
    val localPort = localInput.toIntOrNull()?.takeIf { it in 1024..65535 }
    val lanPort = lanInput.toIntOrNull()?.takeIf { it in 1024..65535 }
    SettingsDetailLayout(
        title = stringResource(id = R.string.settings_inbound),
        onBack = onBack,
        saveEnabled = localPort != null && lanPort != null && localPort != lanPort &&
            (localPort != proxy.localPort || lanPort != proxy.lanPort),
        onSave = if (showLocalPort || showLanPort) {
            {
                if (localPort != null && lanPort != null && localPort != lanPort) {
                    onEvent(SettingsEvent.ChangeProxyOptions(options = proxy.copy(
                        localPort = localPort,
                        lanPort = lanPort,
                    )))
                }
            }
        } else {
            null
        },
    ) { contentModifier, _ ->
        Column(
            modifier = contentModifier.verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(id = R.string.settings_reconnect_warning),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                style = VpnTheme.typography.caption,
                color = MaterialTheme.colorScheme.error,
            )
            ItemsGroup(title = stringResource(id = R.string.settings_service_mode)) {
                SettingsOptionPicker(
                    title = stringResource(id = R.string.settings_service_mode),
                    selected = state.settings.serviceMode,
                    options = ServiceMode.entries,
                    label = {
                        when (it) {
                            ServiceMode.VPN -> R.string.settings_service_vpn
                            ServiceMode.PROXY_ONLY -> R.string.settings_service_proxy_only
                        }
                    },
                    onChange = { onEvent(SettingsEvent.ChangeServiceMode(mode = it)) },
                )
                if (state.settings.serviceMode == ServiceMode.VPN) {
                    BaseHorizontalDivider()
                    TunnelMtuField(
                        mtu = state.settings.mtu,
                        onChange = { onEvent(SettingsEvent.ChangeMtu(value = it)) },
                    )
                    BaseHorizontalDivider()
                    SettingSwitchItem(
                        title = stringResource(id = R.string.settings_strict_route_title),
                        subtitle = stringResource(id = if (state.settings.vpnCore.isSingBox) {
                            R.string.settings_singbox_strict_route_subtitle
                        } else {
                            R.string.settings_strict_route_subtitle
                        }),
                        checked = state.settings.strictRoute,
                        onCheckedChange = { enabled ->
                            onEvent(SettingsEvent.Toggle(
                                setting = VpnSwitch.STRICT_ROUTE,
                                enabled = enabled,
                            ))
                        },
                    )
                    if (!state.settings.vpnCore.isSingBox) {
                        BaseHorizontalDivider()
                        SettingsOptionPicker(
                            title = stringResource(id = R.string.settings_tun_stack),
                            selected = state.settings.tunStack,
                            options = TunStack.entries,
                            label = { it.label },
                            onChange = { onEvent(SettingsEvent.ChangeTunStack(stack = it)) },
                        )
                    }
                }
            }
            ItemsGroup(title = stringResource(id = R.string.settings_loopback_proxy)) {
                if (state.settings.serviceMode == ServiceMode.VPN) {
                    SettingSwitchItem(
                        title = stringResource(id = R.string.settings_loopback_proxy_in_vpn),
                        subtitle = stringResource(id = R.string.settings_loopback_proxy_description),
                        checked = state.settings.proxyOptions.localEnabled,
                        onCheckedChange = { enabled ->
                            onEvent(SettingsEvent.ChangeProxyOptions(
                                options = state.settings.proxyOptions.copy(localEnabled = enabled),
                            ))
                        },
                    )
                } else {
                    Text(
                        text = stringResource(id = R.string.settings_loopback_proxy_description),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        style = VpnTheme.typography.caption,
                    )
                }
                if (showLocalPort) {
                    BaseHorizontalDivider()
                    ProxyPortField(
                        input = localInput,
                        otherPort = lanPort,
                        onChange = { localInput = it },
                    )
                    BaseHorizontalDivider()
                    SettingSwitchItem(
                        title = stringResource(id = R.string.settings_proxy_require_password),
                        subtitle = stringResource(id = R.string.settings_proxy_password_description),
                        checked = state.settings.proxyOptions.requireLocalPassword,
                        onCheckedChange = { enabled ->
                            onEvent(SettingsEvent.ChangeProxyOptions(
                                options = state.settings.proxyOptions.copy(requireLocalPassword = enabled),
                            ))
                        },
                    )
                    if (state.settings.proxyOptions.requireLocalPassword && !state.settings.enableLocalProxy) {
                        BaseHorizontalDivider()
                        LanProxyCredentialsSection(
                            state = state.credentials,
                            onToggle = { onEvent(SettingsEvent.ToggleLanCredentials) },
                        )
                    }
                }
            }
            ItemsGroup(title = stringResource(id = R.string.settings_allow_lan_title)) {
                SettingSwitchItem(
                    title = stringResource(id = R.string.settings_allow_lan_title),
                    subtitle = stringResource(R.string.settings_allow_lan_subtitle, state.settings.proxyOptions.lanPort),
                    checked = state.settings.enableLocalProxy,
                    onCheckedChange = { enabled ->
                        onEvent(SettingsEvent.Toggle(
                            setting = VpnSwitch.LOCAL_PROXY,
                            enabled = enabled,
                        ))
                    },
                )
                if (showLanPort) {
                    BaseHorizontalDivider()
                    ProxyPortField(
                        input = lanInput,
                        otherPort = localPort,
                        onChange = { lanInput = it },
                    )
                    BaseHorizontalDivider()
                    LanProxyCredentialsSection(
                        state = state.credentials,
                        onToggle = { onEvent(SettingsEvent.ToggleLanCredentials) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TunnelMtuField(
    mtu: Int,
    onChange: (Int) -> Unit,
) {
    var input by rememberSaveable(mtu) { mutableStateOf(mtu.toString()) }
    val valid = input.toIntOrNull()?.let { it in 576..9000 } == true
    OutlinedTextField(
        value = input,
        onValueChange = {
            input = it
            it.toIntOrNull()?.takeIf { value -> value in 576..9000 }?.let(onChange)
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        label = { Text(text = stringResource(id = R.string.settings_mtu_label)) },
        supportingText = { Text(text = stringResource(id = if (valid) R.string.settings_mtu_hint else R.string.settings_mtu_error)) },
        isError = !valid,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
    )
}

@Composable
private fun ProxyPortField(
    input: String,
    otherPort: Int?,
    onChange: (String) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf(input) }
    SettingsValueRow(
        title = stringResource(id = R.string.settings_proxy_port),
        value = input,
        onClick = {
            draft = input
            editing = true
        },
    )
    if (editing) {
        val port = draft.toIntOrNull()
        val valid = port in 1024..65535 && port != otherPort
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(text = stringResource(id = R.string.settings_proxy_port)) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { value ->
                        if (value.length <= 5 && value.all { it in '0'..'9' }) draft = value
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = !valid,
                    supportingText = { Text(text = stringResource(id = R.string.settings_proxy_port_hint)) },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = valid,
                    shape = CircleShape,
                    onClick = {
                        onChange(draft)
                        editing = false
                    },
                ) { Text(text = stringResource(id = android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(
                    shape = CircleShape,
                    onClick = { editing = false },
                ) { Text(text = stringResource(id = R.string.cancel)) }
            },
        )
    }
}

private val TunStack.label: Int
    get() = when (this) {
        TunStack.CORE_DEFAULT -> R.string.settings_tun_stack_default
        TunStack.MIXED -> R.string.settings_tun_stack_mixed
        TunStack.SYSTEM -> R.string.settings_tun_stack_system
        TunStack.GVISOR -> R.string.settings_tun_stack_gvisor
    }
