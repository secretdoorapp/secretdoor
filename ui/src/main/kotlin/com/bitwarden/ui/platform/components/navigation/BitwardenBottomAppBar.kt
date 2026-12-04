package com.bitwarden.ui.platform.components.navigation

import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.bitwarden.ui.platform.components.navigation.model.NavigationItem
import com.bitwarden.ui.platform.theme.BitwardenTheme
import kotlinx.collections.immutable.ImmutableList

/**
 * A custom Bitwarden-themed bottom app bar.
 */
@Composable
fun BitwardenBottomAppBar(
    navigationItems: ImmutableList<NavigationItem>,
    selectedItem: NavigationItem?,
    onClick: (NavigationItem) -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = BottomAppBarDefaults.windowInsets,
) {
    // A floating pill, like the tab bar of the iPhone app.
    BottomAppBar(
        containerColor = BitwardenTheme.colorScheme.background.secondary,
        contentColor = Color.Unspecified,
        windowInsets = WindowInsets(left = 0, top = 0, right = 0, bottom = 0),
        contentPadding = PaddingValues(horizontal = 8.dp),
        modifier = modifier
            .windowInsetsPadding(insets = windowInsets)
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .height(height = 72.dp)
            .shadow(elevation = 8.dp, shape = CircleShape)
            .clip(shape = CircleShape),
    ) {
        navigationItems.forEach { navigationItem ->
            BitwardenNavigationBarItem(
                labelRes = navigationItem.labelRes,
                iconRes = navigationItem.iconRes,
                notificationCount = navigationItem.notificationCount,
                isSelected = selectedItem == navigationItem,
                onClick = { onClick(navigationItem) },
                modifier = Modifier.testTag(tag = navigationItem.testTag),
            )
        }
    }
}
