package com.yasliks.easy_hiddify_vpn.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
    val editFragment = !singBox && settings.enabled && !activeVlessReality
    val editPadding = !singBox && tlsPadding.enabled && !activeVlessReality
    var sizeInput by rememberSaveable(settings.size.first, settings.size.last, editFragment) {
        mutableStateOf("${settings.size.first}-${settings.size.last}")
    }
    var delayInput by rememberSaveable(settings.delayMs.first, settings.delayMs.last, editFragment) {
        mutableStateOf("${settings.delayMs.first}-${settings.delayMs.last}")
    }
    var paddingInput by rememberSaveable(tlsPadding.size.first, tlsPadding.size.last, editPadding) {
        mutableStateOf("${tlsPadding.size.first}-${tlsPadding.size.last}")
    }
    val size = remember(sizeInput) { parseTlsRange(input = sizeInput, allowed = 1..1500) }
    val delay = remember(delayInput) { parseTlsRange(input = delayInput, allowed = 0..100) }
    val padding = remember(paddingInput) { parseTlsRange(input = paddingInput, allowed = 1..16000) }
    SettingsDetailLayout(
        title = stringResource(id = R.string.settings_tls),
        onBack = onBack,
        saveEnabled = (!editFragment || size != null && delay != null) && (!editPadding || padding != null) &&
            (editFragment && (size != settings.size || delay != settings.delayMs) ||
                editPadding && padding != tlsPadding.size),
        onSave = if (editFragment || editPadding) {
            {
                if (editFragment && size != null && delay != null && (size != settings.size || delay != settings.delayMs)) {
                    onChange(settings.copy(size = size, delayMs = delay))
                }
                if (editPadding && padding != null && padding != tlsPadding.size) {
                    onPaddingChange(tlsPadding.copy(size = padding))
                }
            }
        } else {
            null
        },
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
                if (editFragment) {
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
                        input = sizeInput,
                        allowed = 1..1500,
                        invalid = size == null,
                        onChange = { sizeInput = it },
                    )
                    TlsRangeField(
                        title = stringResource(id = R.string.settings_tls_fragment_delay),
                        input = delayInput,
                        allowed = 0..100,
                        invalid = delay == null,
                        onChange = { delayInput = it },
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
                if (editPadding) {
                    BaseHorizontalDivider()
                    TlsRangeField(
                        title = stringResource(id = R.string.settings_tls_padding_size),
                        input = paddingInput,
                        allowed = 1..16000,
                        invalid = padding == null,
                        onChange = { paddingInput = it },
                    )
                }
            }
        }
    }
}

@Composable
private fun TlsRangeField(
    title: String,
    input: String,
    allowed: IntRange,
    invalid: Boolean,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = input,
        onValueChange = { if (it.length <= 12) onChange(it) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        singleLine = true,
        label = { Text(text = title) },
        isError = invalid,
        supportingText = {
            Text(text = stringResource(R.string.settings_tls_fragment_range_hint, allowed.first, allowed.last))
        },
    )
}

private fun parseTlsRange(
    input: String,
    allowed: IntRange,
): IntRange? {
    val first = input.substringBefore('-').trim().toIntOrNull() ?: return null
    val last = input.substringAfter('-', missingDelimiterValue = input).trim().toIntOrNull() ?: return null
    return if (first in allowed && last in first..allowed.last) first..last else null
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
