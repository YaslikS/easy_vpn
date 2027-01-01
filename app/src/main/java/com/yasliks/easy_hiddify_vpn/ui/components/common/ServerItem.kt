package com.yasliks.easy_hiddify_vpn.ui.components.common

import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemTitle

import androidx.compose.runtime.remember
import com.yasliks.business.servers.declaresInsecureTls

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yasliks.business.servers.SavedServer
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemRow
import com.yasliks.easy_hiddify_vpn.uikit.components.SwipeActionRow
import com.yasliks.business.servers.LatencyStatus
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme

internal data class ServerItemActions(
    val onConnect: () -> Unit,
    val onEdit: () -> Unit,
    val onCopy: () -> Unit,
    val onDelete: () -> Unit,
)

@Composable
internal fun ServerItem(
    server: SavedServer,
    actions: ServerItemActions? = null,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isCurrentConnected: Boolean = false,
    isVpnActive: Boolean = false,
    isPinging: Boolean = false,
    hideSettings: Boolean = false,
) {
    val displayName = remember(server.name, server.config, hideSettings) {
        if (hideSettings) {
            server.name.substringBefore("serverDescription=").trimEnd(' ', '\t', '\n', '?', '&')
                .takeUnless { it.isBlank() || it == server.config || "://" in it || it.startsWith('{') }
        } else {
            server.name
        }
    } ?: stringResource(id = R.string.server_unnamed)
    val colors = MaterialTheme.colorScheme
    val textColor by animateColorAsState(
        targetValue = if (isVpnActive) VpnTheme.colors.onConnectedSurface else colors.onSurface,
        animationSpec = tween(durationMillis = 1000),
        label = "serverTextColor",
    )
    val secondaryTextColor by animateColorAsState(
        targetValue = if (isVpnActive) VpnTheme.colors.onConnectedSurface.copy(alpha = 0.8f) else colors.onSurfaceVariant,
        animationSpec = tween(durationMillis = 1000),
        label = "serverSecondaryTextColor",
    )

    SwipeActionRow(
        isConnected = isVpnActive,
        primaryActionIcon = Icons.Outlined.Edit,
        onPrimaryAction = { actions?.onEdit?.invoke() },
        onDelete = { actions?.onDelete?.invoke() },
        deleteTitle = stringResource(id = R.string.delete_server_dialog_title),
        deleteMessage = stringResource(R.string.delete_server_dialog_desc, displayName),
        modifier = modifier,
        enabled = actions != null,
        primaryActionEnabled = !isCurrentConnected && !hideSettings,
        backgroundColor = when {
            isCurrentConnected && isVpnActive -> VpnTheme.colors.onConnectedSurface.copy(alpha = 0.18f)
            isCurrentConnected -> colors.primary.copy(alpha = 0.18f)
            isSelected && isVpnActive -> VpnTheme.colors.onConnectedSurface.copy(alpha = 0.1f)
            isSelected -> colors.primary.copy(alpha = 0.15f)
            else -> Color.Transparent
        },
    ) {
        ListItemRow(
            modifier = if (actions == null) Modifier else Modifier.clickable(onClick = actions.onConnect),
            leading = {
                ServerAvatar(
                    name = displayName,
                    isSelected = isSelected,
                    isCurrentConnected = isCurrentConnected,
                    isVpnActive = isVpnActive,
                )
            },
            trailingSpacing = 4.dp,
            trailing = if (actions == null || hideSettings) null else {
                {
                    IconButton(
                        onClick = actions.onCopy,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = textColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            },
        ) {
            Column {
                ServerItemTitle(
                    name = displayName,
                    isSelected = isSelected,
                    isCurrentConnected = isCurrentConnected,
                    isVpnActive = isVpnActive,
                    color = textColor,
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (remember(server.config) { declaresInsecureTls(config = server.config) }) {
                    Text(
                        text = stringResource(id = R.string.server_insecure_tls_warning),
                        style = VpnTheme.typography.captionCompact,
                        color = secondaryTextColor,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!hideSettings) Text(
                        text = server.config,
                        style = VpnTheme.typography.captionCompact,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    ServerLatencyIndicator(
                        latency = server.pingMs,
                        isPinging = isPinging,
                        isVpnActive = isVpnActive,
                        color = secondaryTextColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun ServerAvatar(
    name: String,
    isSelected: Boolean,
    isCurrentConnected: Boolean,
    isVpnActive: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val fallbackName = stringResource(id = R.string.server_name)
    val initials = remember(name, fallbackName) {
        name.trim().ifEmpty { fallbackName }.take(n = 2).uppercase()
    }
    Box(
        modifier = Modifier.size(38.dp)
            .clip(CircleShape)
            .background(
                when {
                    isCurrentConnected && isVpnActive -> VpnTheme.colors.onConnectedSurface
                    isCurrentConnected -> colors.primary
                    isSelected && isVpnActive -> VpnTheme.colors.onConnectedSurface.copy(alpha = 0.3f)
                    isSelected -> colors.primary
                    isVpnActive -> VpnTheme.colors.onConnectedSurface.copy(alpha = 0.15f)
                    else -> colors.secondaryContainer
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = VpnTheme.typography.itemTitle,

            color = when {
                isCurrentConnected && isVpnActive -> VpnTheme.colors.connectedSurface
                isCurrentConnected -> colors.onPrimary
                isSelected && isVpnActive -> VpnTheme.colors.onConnectedSurface
                isSelected -> colors.onPrimary
                isVpnActive -> VpnTheme.colors.onConnectedSurface.copy(alpha = 0.7f)
                else -> colors.onSecondaryContainer
            },
        )
    }
}

@Composable
private fun ServerItemTitle(
    name: String,
    isSelected: Boolean,
    isCurrentConnected: Boolean,
    isVpnActive: Boolean,
    color: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ListItemTitle(
            text = name,
            color = color,
            modifier = Modifier.weight(weight = 1f, fill = false),
        )
        if (isCurrentConnected || isSelected) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(id = if (isCurrentConnected) R.string.connected else R.string.selected_server),
                color = when {
                    isCurrentConnected && isVpnActive -> VpnTheme.colors.onConnectedSurface
                    isCurrentConnected -> MaterialTheme.colorScheme.primary
                    isVpnActive -> VpnTheme.colors.onConnectedSurface.copy(alpha = 0.9f)
                    else -> MaterialTheme.colorScheme.primary
                },
                style = VpnTheme.typography.statusLabel,
            )
        }
    }
}

@Composable
private fun ServerLatencyIndicator(
    latency: Long,
    isPinging: Boolean,
    isVpnActive: Boolean,
    color: Color,
) {
    if (isPinging) {
        CircularProgressIndicator(
            modifier = Modifier.size(14.dp),
            color = color,
            strokeWidth = 2.dp,
        )
    } else {
        Text(
            text = when (latency) {
                LatencyStatus.UNTESTED -> stringResource(id = R.string.ping_unknown)
                LatencyStatus.NO_RESPONSE -> stringResource(id = R.string.ping_timeout)
                LatencyStatus.FAILED -> stringResource(id = R.string.ping_failed)
                else -> stringResource(R.string.ping_ms, latency)
            },
            style = VpnTheme.typography.statusLabel,
            color = when (latency) {
                in 0..150 -> if (isVpnActive) VpnTheme.colors.connectedSuccess else VpnTheme.colors.success
                in 151..300 -> if (isVpnActive) VpnTheme.colors.connectedWarning else VpnTheme.colors.warning
                in 301..Long.MAX_VALUE -> if (isVpnActive) VpnTheme.colors.connectedSlow else VpnTheme.colors.slow
                else -> color
            },
        )
    }
}
