package com.yasliks.easy_hiddify_vpn.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.business.settings.FragmentPackets
import com.yasliks.business.settings.TlsFragmentation
import com.yasliks.business.settings.TlsPadding
import com.yasliks.business.settings.VpnSwitch
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsOptionPicker
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsEvent
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.uikit.components.ItemsGroup
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsDetailLayout
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingSwitchItem
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme

@Composable
internal fun TlsRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TlsContent(
        settings = state.settings.tlsFragmentation,
        singBox = state.settings.vpnCore.isSingBox,
        mixedCaseSni = state.settings.mixedCaseSni,
        activeVlessReality = state.activeVlessReality,
        tlsPadding = state.settings.tlsPadding,
        onPaddingChange = { viewModel.onEvent(SettingsEvent.ChangeTlsPadding(settings = it)) },
        onChange = { viewModel.onEvent(SettingsEvent.ChangeTlsFragmentation(settings = it)) },
        onMixedCaseSniChange = { enabled ->
            viewModel.onEvent(SettingsEvent.Toggle(
                setting = VpnSwitch.MIXED_CASE_SNI,
                enabled = enabled,
            ))
        },
        onBack = onBack,
    )
}

@Composable
private fun TlsContent(
    settings: TlsFragmentation,
    singBox: Boolean,
    mixedCaseSni: Boolean,
    activeVlessReality: Boolean,
    tlsPadding: TlsPadding,
    onPaddingChange: (TlsPadding) -> Unit,
    onChange: (TlsFragmentation) -> Unit,
    onMixedCaseSniChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    SettingsDetailLayout(
        title = stringResource(id = R.string.settings_tls),
        onBack = onBack,
    ) { contentModifier, _ ->
        Column(modifier = contentModifier.verticalScroll(rememberScrollState())) {
            Text(
                text = stringResource(id = R.string.settings_reconnect_warning),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                style = VpnTheme.typography.caption,
            )
            ItemsGroup(title = stringResource(id = R.string.settings_tls_fragmentation)) {
                SettingSwitchItem(
                    title = stringResource(id = R.string.settings_tls_fragment_enable),
                    subtitle = stringResource(id = when {
                        activeVlessReality -> R.string.settings_tls_inactive_reality
                        singBox -> R.string.settings_singbox_tls_fragment_description
                        else -> R.string.settings_tls_fragment_description
                    }),
                    checked = settings.enabled,
                    onCheckedChange = { onChange(settings.copy(enabled = it)) },
                    enabled = !activeVlessReality,
                )
                if (!singBox && settings.enabled && !activeVlessReality) {
                    BaseHorizontalDivider()
                    SettingsOptionPicker(
                        title = stringResource(id = R.string.settings_tls_fragment_packets),
                        selected = settings.packets,
                        options = FragmentPackets.entries,
                        label = { it.label },
                        onChange = { onChange(settings.copy(packets = it)) },
                    )
                    TlsRangeField(
                        title = stringResource(id = R.string.settings_tls_fragment_size),
                        value = settings.size,
                        allowed = 1..1500,
                        onSave = { onChange(settings.copy(size = it)) },
                    )
                    TlsRangeField(
                        title = stringResource(id = R.string.settings_tls_fragment_delay),
                        value = settings.delayMs,
                        allowed = 0..100,
                        onSave = { onChange(settings.copy(delayMs = it)) },
                    )
                }
            }
            if (singBox) return@Column
            ItemsGroup(title = stringResource(id = R.string.settings_tls_sni_group)) {
                SettingSwitchItem(
                    title = stringResource(id = R.string.settings_tls_mixed_case_sni),
                    subtitle = stringResource(id = if (activeVlessReality) {
                        R.string.settings_tls_inactive_reality
                    } else {
                        R.string.settings_tls_mixed_case_description
                    }),
                    checked = mixedCaseSni,
                    onCheckedChange = onMixedCaseSniChange,
                    enabled = !activeVlessReality,
                )
            }
            ItemsGroup(title = stringResource(id = R.string.settings_tls_padding)) {
                SettingSwitchItem(
                    title = stringResource(id = R.string.settings_tls_padding_enable),
                    subtitle = stringResource(id = if (activeVlessReality) {
                        R.string.settings_tls_inactive_reality
                    } else {
                        R.string.settings_tls_padding_description
                    }),
                    checked = tlsPadding.enabled,
                    onCheckedChange = { onPaddingChange(tlsPadding.copy(enabled = it)) },
                    enabled = !activeVlessReality,
                )
                if (tlsPadding.enabled && !activeVlessReality) {
                    BaseHorizontalDivider()
                    TlsRangeField(
                        title = stringResource(id = R.string.settings_tls_padding_size),
                        value = tlsPadding.size,
                        allowed = 1..16000,
                        onSave = { onPaddingChange(tlsPadding.copy(size = it)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TlsRangeField(
    title: String,
    value: IntRange,
    allowed: IntRange,
    onSave: (IntRange) -> Unit,
) {
    var input by rememberSaveable(value.first, value.last) { mutableStateOf("${value.first}-${value.last}") }
    val parsed = remember(input, allowed.first, allowed.last) {
        val first = input.substringBefore('-').trim().toIntOrNull()
        val last = input.substringAfter('-', missingDelimiterValue = input).trim().toIntOrNull()
        if (first != null && last != null && first in allowed && last in first..allowed.last) {
            first..last
        } else {
            null
        }
    }
    OutlinedTextField(
        value = input,
        onValueChange = { if (it.length <= 12) input = it },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        singleLine = true,
        label = { Text(text = title) },
        isError = parsed == null,
        supportingText = {
            Text(text = stringResource(R.string.settings_tls_fragment_range_hint, allowed.first, allowed.last))
        },
        trailingIcon = {
            TextButton(
                enabled = parsed != null && parsed != value,
                onClick = { parsed?.let(onSave) },
            ) { Text(text = stringResource(id = R.string.save)) }
        },
    )
}

private val FragmentPackets.label: Int
    get() = when (this) {
        FragmentPackets.TLS_HELLO -> R.string.settings_tls_packets_hello
        FragmentPackets.FIRST -> R.string.settings_tls_packets_first
        FragmentPackets.FIRST_TWO -> R.string.settings_tls_packets_first_two
        FragmentPackets.FIRST_THREE -> R.string.settings_tls_packets_first_three
        FragmentPackets.FIRST_FOUR -> R.string.settings_tls_packets_first_four
        FragmentPackets.FIRST_FIVE -> R.string.settings_tls_packets_first_five
    }
