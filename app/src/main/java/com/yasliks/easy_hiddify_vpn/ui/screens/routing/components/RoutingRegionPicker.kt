package com.yasliks.easy_hiddify_vpn.ui.screens.routing.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.yasliks.business.routing.RoutingRegion
import com.yasliks.easy_hiddify_vpn.R
import java.util.Locale

@Composable
internal fun RoutingRegionPicker(
    region: RoutingRegion,
    onRegionChange: (RoutingRegion) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val names = remember(locale) {
        RoutingRegion.entries.filterNot { it == RoutingRegion.NONE }.associateWith {
            Locale.Builder().setRegion(it.name).build().getDisplayCountry(locale)
        }
    }

    Box {
        TextButton(
            onClick = { expanded = true },
            shape = CircleShape,
        ) {
            Text(text = stringResource(id = R.string.routing_region))
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            RoutingRegion.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(text = names[option] ?: stringResource(id = R.string.routing_region_none))
                    },
                    trailingIcon = {
                        if (region == option) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onRegionChange(option)
                    },
                )
            }
        }
    }
}
