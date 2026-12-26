package com.yasliks.easy_hiddify_vpn.ui.screens.main.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import com.yasliks.easy_hiddify_vpn.uikit.components.useSideBySideLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.main.model.ServerEditorState
import com.yasliks.easy_hiddify_vpn.utils.ServerConfigLimits
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ServerBottomSheet(
    draft: ServerEditorState,
    onNameChange: (String) -> Unit,
    onConfigChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val isLandscape = useSideBySideLayout()

    val pasteConfig: () -> Unit = remember(clipboard, scope, context, onConfigChange) {
        {
            scope.launch {
                val clipText = clipboard.getClipEntry()?.clipData?.getItemAt(0)?.coerceToText(context)
                if (!clipText.isNullOrBlank()) onConfigChange(clipText.toString())
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fitsDatabase = remember(draft.name, draft.config) {
        ServerConfigLimits.fitsDatabase(
            name = draft.name,
            config = draft.config,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(
                    id = if (draft.serverIdNotNull != 0) R.string.edit_server else R.string.add_server,
                ),
                style = VpnTheme.typography.screenTitle,
            )

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = onNameChange,
                        label = { Text(stringResource(R.string.server_name)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = draft.config,
                        onValueChange = onConfigChange,
                        label = { Text(stringResource(R.string.config)) },
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        trailingIcon = {
                            IconButton(
                                onClick = pasteConfig,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentPaste,
                                    contentDescription = stringResource(id = R.string.cd_paste_config),
                                )
                            }
                        }
                    )
                }
            } else {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.server_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = draft.config,
                    onValueChange = onConfigChange,
                    label = { Text(stringResource(R.string.config)) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    trailingIcon = {
                        IconButton(
                            onClick = pasteConfig,
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = stringResource(id = R.string.cd_paste_config),
                            )
                        }
                    }
                )
            }

            DebugServerPresets { name, config ->
                if (draft.name.isBlank()) onNameChange(name)
                onConfigChange(config)
            }

            if (!fitsDatabase) {
                Text(
                    text = stringResource(id = R.string.server_config_too_large),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                enabled = fitsDatabase && draft.name.isNotBlank() && draft.config.isNotBlank(),
                onClick = onSave,
            ) {
                Text(stringResource(R.string.save))
            }
        }
    }
}
