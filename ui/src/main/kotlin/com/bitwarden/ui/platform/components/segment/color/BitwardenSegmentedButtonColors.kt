package com.bitwarden.ui.platform.components.segment.color

import androidx.compose.material3.SegmentedButtonColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.bitwarden.ui.platform.theme.BitwardenTheme

/**
 * Provides a default set of Bitwarden-styled colors for segmented buttons.
 */
@Composable
fun bitwardenSegmentedButtonColors(): SegmentedButtonColors = SegmentedButtonColors(
    activeContainerColor = BitwardenTheme.colorScheme.background.secondary,
    activeContentColor = BitwardenTheme.colorScheme.text.primary,
    activeBorderColor = Color.Transparent,
    inactiveContainerColor = BitwardenTheme.colorScheme.background.tertiary,
    inactiveContentColor = BitwardenTheme.colorScheme.text.primary,
    inactiveBorderColor = Color.Transparent,
    disabledActiveContainerColor = BitwardenTheme.colorScheme.background.primary,
    disabledActiveContentColor = BitwardenTheme.colorScheme.filledButton.foregroundDisabled,
    disabledActiveBorderColor = Color.Transparent,
    disabledInactiveContainerColor = BitwardenTheme.colorScheme.background.primary,
    disabledInactiveContentColor = BitwardenTheme.colorScheme.stroke.divider,
    disabledInactiveBorderColor = Color.Transparent,
)
