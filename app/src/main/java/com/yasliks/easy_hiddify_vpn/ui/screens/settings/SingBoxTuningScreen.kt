package com.yasliks.easy_hiddify_vpn.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yasliks.business.settings.SingBoxTuning
import com.yasliks.easy_hiddify_vpn.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.MultiplexSwitch
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsDetailLayout
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsEvent

@Composable
internal fun SingBoxTuningRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SingBoxTuningContent(
        value = state.settings.singBoxTuning,
        multiplex = state.settings.enableMux,
        onEvent = viewModel::onEvent,
        onBack = onBack,
    )
}

@Composable
private fun SingBoxTuningContent(
    value: SingBoxTuning,
    multiplex: Boolean,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
) {
    var draft by remember(value) { mutableStateOf(value) }
    SettingsDetailLayout(
        title = stringResource(id = R.string.singbox_tuning),
        onBack = onBack,
        actions = {
            TextButton(
                enabled = draft.isValid && draft != value,
                onClick = { onEvent(SettingsEvent.ChangeSingBoxTuning(value = draft)) },
            ) {
                Text(text = stringResource(id = R.string.save))
            }
        },
    ) { modifier, _ ->
        Column(
            modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = stringResource(id = R.string.settings_reconnect_warning), style = MaterialTheme.typography.bodySmall)
            MultiplexSwitch(checked = multiplex, onEvent = onEvent)
            Text(text = stringResource(id = R.string.singbox_mux_protocol), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SingBoxTuning.MUX_PROTOCOLS.forEach { protocol ->
                    FilterChip(
                        selected = protocol == draft.muxProtocol,
                        onClick = { draft = draft.copy(muxProtocol = protocol) },
                        label = { Text(text = protocol) },
                    )
                }
            }
            TuningNumberField(
                label = stringResource(id = R.string.singbox_max_connections),
                value = draft.maxConnections,
                onChange = { draft = draft.copy(maxConnections = it) },
            )
            TuningNumberField(
                label = stringResource(id = R.string.singbox_min_streams),
                value = draft.minStreams,
                onChange = { draft = draft.copy(minStreams = it) },
            )
            TuningNumberField(
                label = stringResource(id = R.string.singbox_max_streams),
                value = draft.maxStreams,
                onChange = { draft = draft.copy(maxStreams = it) },
            )
            Text(text = stringResource(id = R.string.singbox_mux_limits_hint), style = MaterialTheme.typography.bodySmall)
            TlsVersionPicker(
                label = stringResource(id = R.string.singbox_min_tls),
                selected = draft.minTlsVersion,
                onChange = { draft = draft.copy(minTlsVersion = it) },
            )
            TlsVersionPicker(
                label = stringResource(id = R.string.singbox_max_tls),
                selected = draft.maxTlsVersion,
                onChange = { draft = draft.copy(maxTlsVersion = it) },
            )
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = draft.cipherSuites,
                onValueChange = { draft = draft.copy(cipherSuites = it) },
                label = { Text(text = stringResource(id = R.string.singbox_tls_ciphers)) },
                supportingText = { Text(text = stringResource(id = R.string.singbox_tls_ciphers_hint)) },
            )
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = draft.probeUrl,
                onValueChange = { draft = draft.copy(probeUrl = it) },
                label = { Text(text = stringResource(id = R.string.singbox_probe_url)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                singleLine = true,
            )
            TuningNumberField(
                label = stringResource(id = R.string.singbox_probe_interval),
                value = draft.probeIntervalSeconds,
                onChange = { draft = draft.copy(probeIntervalSeconds = it) },
            )
            Text(text = stringResource(id = R.string.singbox_probe_interval_hint), style = MaterialTheme.typography.bodySmall)
            if (!draft.isValid) {
                Text(
                    text = stringResource(id = R.string.singbox_tuning_invalid),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun TuningNumberField(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
) {
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = if (value < 0) "" else value.toString(),
        onValueChange = { input ->
            if (input.length <= 4 && input.all { it in '0'..'9' }) onChange(input.toIntOrNull() ?: -1)
        },
        label = { Text(text = label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
    )
}

@Composable
private fun TlsVersionPicker(
    label: String,
    selected: String,
    onChange: (String) -> Unit,
) {
    Text(text = label, style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SingBoxTuning.TLS_VERSIONS.forEach { version ->
            FilterChip(
                selected = version == selected,
                onClick = { onChange(version) },
                label = { Text(text = version.ifEmpty { stringResource(id = R.string.singbox_tls_default) }) },
            )
        }
    }
}
