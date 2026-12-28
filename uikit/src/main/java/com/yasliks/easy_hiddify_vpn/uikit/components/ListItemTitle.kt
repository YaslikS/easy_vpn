package com.yasliks.easy_hiddify_vpn.uikit.components

import androidx.compose.foundation.basicMarquee
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme

@Composable
fun ListItemTitle(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = VpnTheme.typography.sectionTitle,
    color: Color = Color.Unspecified,
) {
    Text(
        text = text,
        modifier = if (text.length < 30) modifier.basicMarquee(iterations = Int.MAX_VALUE) else modifier,
        style = style,
        color = color,
        softWrap = text.length >= 30,
        maxLines = if (text.length < 30) 1 else Int.MAX_VALUE,
    )
}
