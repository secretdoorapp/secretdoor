package com.bitwarden.ui.platform.components.row

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.components.util.rememberVectorPainter
import com.bitwarden.ui.platform.theme.BitwardenTheme

/**
 * The icon in front of the title of a settings row; it draws nothing without an [iconRes].
 */
@Composable
fun LeadingRowIcon(
    @DrawableRes iconRes: Int?,
) {
    iconRes ?: return
    Icon(
        painter = rememberVectorPainter(id = iconRes),
        contentDescription = null,
        tint = BitwardenTheme.colorScheme.icon.secondary,
        modifier = Modifier.size(size = 24.dp),
    )
    Spacer(modifier = Modifier.width(width = 12.dp))
}
