package com.yasliks.easy_hiddify_vpn.ui.screens.settings

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsDetailLayout
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.uikit.components.ItemsGroup
import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemRow
import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemTitle
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingsLink
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme

@Composable
internal fun BackgroundActivityScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var status by remember(context) { mutableStateOf(context.readBackgroundStatus()) }
    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        status = context.readBackgroundStatus()
    }

    SettingsDetailLayout(
        title = stringResource(id = R.string.settings_background_activity),
        onBack = onBack,
    ) { modifier, _ ->
        Column(modifier = modifier.verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
            ItemsGroup(title = stringResource(id = R.string.settings_background_activity)) {
                BackgroundStatusRow(
                    title = stringResource(id = R.string.settings_background_restriction),
                    value = stringResource(
                        id = when (status.restricted) {
                            true -> R.string.settings_background_restricted
                            false -> R.string.settings_background_not_restricted
                            null -> R.string.about_version_unknown
                        },
                    ),
                )
                BaseHorizontalDivider()
                BackgroundStatusRow(
                    title = stringResource(id = R.string.settings_battery_optimization),
                    value = stringResource(
                        id = if (status.optimized) R.string.settings_battery_optimization_on
                            else R.string.settings_battery_optimization_off,
                    ),
                )
                BaseHorizontalDivider()
                SettingsLink(
                    label = stringResource(id = R.string.settings_open_system_app_settings),
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            ),
                        )
                    },
                )
                BaseHorizontalDivider()
                Text(
                    text = stringResource(id = R.string.settings_background_activity_hint),
                    modifier = Modifier.padding(12.dp),
                    style = VpnTheme.typography.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BackgroundStatusRow(
    title: String,
    value: String,
) {
    ListItemRow(
        trailing = {
            Text(
                text = value,
                style = VpnTheme.typography.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        ListItemTitle(text = title)
    }
}

private data class BackgroundStatus(
    val restricted: Boolean?,
    val optimized: Boolean,
)

private fun Context.readBackgroundStatus() = BackgroundStatus(
    restricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        getSystemService(ActivityManager::class.java).isBackgroundRestricted
    } else {
        null
    },
    optimized = !getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName),
)
