package com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

import android.content.res.Configuration
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.business.servers.SavedServer
import com.yasliks.business.servers.LatencyStatus
import com.yasliks.business.subscriptions.domain.ImportKind
import com.yasliks.easy_hiddify_vpn.ui.components.common.ServerItem
import com.yasliks.easy_hiddify_vpn.uikit.components.dividedItems
import com.yasliks.easy_hiddify_vpn.uikit.components.listPanel
import com.yasliks.easy_hiddify_vpn.uikit.components.listPanelColor
import com.yasliks.easy_hiddify_vpn.ui.components.common.rememberSubscriptionTime
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.components.SubscriptionExpiry
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.model.ImportError
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.model.ImportEvent
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.model.ImportUiState
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme
import kotlinx.coroutines.launch

@Composable
internal fun ImportRoute(
    viewModel: ImportViewModel,
    simpleMode: Boolean,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle, context) {
        lifecycle.repeatOnLifecycle(state = Lifecycle.State.STARTED) {
            viewModel.deleteFailures.collect {
                Toast.makeText(
                    context,
                    R.string.subscription_delete_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    ImportSheet(
        state = state,
        simpleMode = simpleMode,
        onEvent = viewModel::onEvent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportSheet(
    state: ImportUiState,
    simpleMode: Boolean,
    onEvent: (ImportEvent) -> Unit,
) {
    if (state.draft == null) return
    val currentState by rememberUpdatedState(newValue = state)
    val inlineWorkingSwitch = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val splitPreview = LocalConfiguration.current.let { configuration ->
        state.draft.preview != null &&
            configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
            configuration.smallestScreenWidthDp in 1 until 600
    }

    ModalBottomSheet(
        onDismissRequest = { onEvent(ImportEvent.Close) },
        sheetGesturesEnabled = state.draft.preview == null && !state.draft.busy,
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { currentState.draft?.busy != true || it != SheetValue.Hidden },
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().imePadding()
                .then(if (state.draft.preview != null) Modifier.fillMaxHeight(0.9f) else Modifier)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ImportControls(
                state = state,
                simpleMode = simpleMode,
                splitPreview = splitPreview,
                inlineWorkingSwitch = inlineWorkingSwitch,
                onEvent = onEvent,
                modifier = if (state.draft.preview != null) {
                    Modifier.weight(1f).fillMaxHeight()
                } else {
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                },
            )
            if (splitPreview) {
                ImportPreviewList(
                    state = state,
                    simpleMode = simpleMode,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun ImportControls(
    state: ImportUiState,
    simpleMode: Boolean,
    splitPreview: Boolean,
    inlineWorkingSwitch: Boolean,
    onEvent: (ImportEvent) -> Unit,
    modifier: Modifier,
) {
    if (state.draft == null) return
    val now by rememberSubscriptionTime()
    val focusManager = LocalFocusManager.current
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
            Column(
                modifier = if (splitPreview) {
                    Modifier.weight(1f).verticalScroll(rememberScrollState())
                } else {
                    Modifier
                },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = if (state.draft.preview == null &&
                        state.draft.request.kind == ImportKind.AUTO
                    ) R.string.add_server else R.string.import_servers),
                    modifier = Modifier.weight(1f),
                    style = VpnTheme.typography.screenTitle,
                )
                if (state.draft.preview?.subscription != null) {
                    IconButton(
                        onClick = {
                            onEvent(if (state.draft.isPinging) ImportEvent.CancelPreview else ImportEvent.Ping)
                        },
                        enabled = !state.draft.busy || state.draft.isPinging,
                        shape = CircleShape,
                    ) {
                        if (state.draft.isPinging) {
                            val cancelLabel = stringResource(id = R.string.import_cancel_ping)
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp).semantics { contentDescription = cancelLabel },
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = stringResource(id = R.string.import_ping_servers),
                            )
                        }
                    }
                }
            }
            if (state.draft.remainingImports > 0) {
                Text(text = stringResource(R.string.import_remaining_subscriptions, state.draft.remainingImports))
            }
            if (state.draft.preview == null) {
                if (state.draft.request.kind == ImportKind.AUTO) {
                    OutlinedTextField(
                        value = state.draft.request.name,
                        onValueChange = { onEvent(ImportEvent.EditName(name = it.take(200))) },
                        label = { Text(text = stringResource(id = R.string.import_optional_name)) },
                        supportingText = { Text(text = stringResource(id = R.string.import_optional_name_hint)) },
                        enabled = !state.draft.busy,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = state.draft.request.input,
                    onValueChange = { onEvent(ImportEvent.EditInput(input = it)) },
                    label = { Text(text = stringResource(id = R.string.import_input)) },
                    enabled = !state.draft.busy,
                    maxLines = 4,
                    trailingIcon = {
                        IconButton(
                            enabled = !state.draft.busy,
                            onClick = {
                                scope.launch {
                                    val input = clipboard.getClipEntry()?.clipData?.getItemAt(0)?.coerceToText(context)
                                    if (!input.isNullOrBlank()) onEvent(ImportEvent.EditInput(input = input.toString()))
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = stringResource(id = R.string.import_paste),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text(text = stringResource(R.string.import_summary, state.draft.preview.servers.size, state.draft.preview.skipped))
                if (state.isSubscriptionUpdate) {
                    Text(
                        text = stringResource(id = R.string.import_existing_subscription),
                        style = VpnTheme.typography.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                state.draft.preview.subscription?.let {
                    SubscriptionExpiry(
                        expiresAt = it.expiresAtNotNull,
                        now = now,
                    )
                }
            }
            }
            if (state.draft.preview != null && !splitPreview) {
                ImportPreviewList(
                    state = state,
                    simpleMode = simpleMode,
                    modifier = Modifier.weight(1f),
                )
            }
            if (state.draft.isPinging) {
                Text(
                    text = stringResource(
                        R.string.import_pinging_progress,
                        state.draft.latency?.size ?: 0,
                        state.draft.preview?.servers?.size ?: 0,
                    ),
                )
            } else if (state.draft.busy) {
                Text(text = stringResource(id = R.string.import_working))
            }
            if (state.draft.error != ImportError.NONE) {
                Text(
                    text = stringResource(
                        id = if (state.draft.error == ImportError.TIMEOUT) R.string.import_timeout else R.string.import_error,
                    ),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (state.draft.latency != null && !state.draft.isPinging && !inlineWorkingSwitch) {
                SaveWorkingSwitch(
                    count = state.draft.workingCount,
                    checked = state.draft.saveWorkingOnly,
                    enabled = !state.draft.busy,
                    onCheckedChange = { onEvent(ImportEvent.SaveWorkingOnly(enabled = it)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    shape = CircleShape,
                    onClick = {
                        onEvent(if (state.draft.canCancel) ImportEvent.CancelPreview else ImportEvent.Close)
                    },
                    enabled = !state.draft.busy || state.draft.canCancel,
                ) {
                    Text(text = stringResource(id = if (state.draft.canCancel) R.string.cancel else R.string.import_close))
                }
                if (state.draft.latency != null && !state.draft.isPinging && inlineWorkingSwitch) {
                    SaveWorkingSwitch(
                        count = state.draft.workingCount,
                        checked = state.draft.saveWorkingOnly,
                        enabled = !state.draft.busy,
                        onCheckedChange = { onEvent(ImportEvent.SaveWorkingOnly(enabled = it)) },
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                TextButton(
                    shape = CircleShape,
                    onClick = {
                        focusManager.clearFocus()
                        onEvent(if (state.draft.preview == null) ImportEvent.Preview else ImportEvent.Save)
                    },
                    enabled = !state.draft.busy && state.draft.request.input.isNotBlank() &&
                        (!state.draft.saveWorkingOnly || state.draft.workingCount > 0),
                ) {
                    Text(
                        text = stringResource(
                            id = when {
                                state.draft.preview == null -> R.string.import_preview
                                state.isSubscriptionUpdate -> R.string.import_refresh
                                else -> R.string.save
                            },
                        ),
                    )
                }
            }
    }
}

@Composable
private fun ImportPreviewList(
    state: ImportUiState,
    simpleMode: Boolean,
    modifier: Modifier,
) {
    val draft = state.draft ?: return
    val preview = draft.preview ?: return
    LazyColumn(
        modifier = modifier.fillMaxWidth().listPanel(color = MaterialTheme.colorScheme.listPanelColor),
    ) {
        dividedItems(
            items = preview.servers,
            key = { it.config },
        ) { server ->
            ServerItem(
                hideSettings = simpleMode || state.subscriptions.any {
                    it.url == preview.subscription?.url && it.hideServerSettings
                },
                server = SavedServer(
                    name = server.name,
                    config = server.config,
                    pingMs = draft.latency?.get(server.config) ?: LatencyStatus.UNTESTED,
                ),
            )
        }
    }
}

@Composable
private fun SaveWorkingSwitch(
    count: Int,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.clip(CircleShape).toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ).padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.import_save_working_only, count),
            modifier = Modifier.weight(1f, fill = false),
        )
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
        )
    }
}
