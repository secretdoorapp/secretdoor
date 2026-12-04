package com.x8bit.bitwarden.ui.platform.components.row

import androidx.annotation.DrawableRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.bitwarden.ui.platform.components.dialog.BitwardenSelectionDialog
import com.bitwarden.ui.platform.components.dialog.row.BitwardenSelectionRow
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.components.row.BitwardenTextRow
import com.bitwarden.ui.platform.resource.BitwardenString
import com.bitwarden.ui.platform.theme.BitwardenTheme
import com.bitwarden.ui.util.Text

/**
 * A one line setting, as on iPhone: icon and title, the selected value at the end, and a list of
 * the [options] when tapped.
 */
@Composable
fun <T> SettingsPickerRow(
    title: String,
    @DrawableRes iconRes: Int,
    options: List<T>,
    selectedOption: T,
    optionLabel: (T) -> Text,
    onOptionSelected: (T) -> Unit,
    cardStyle: CardStyle,
    modifier: Modifier = Modifier,
) {
    var isDialogShown by rememberSaveable { mutableStateOf(value = false) }
    BitwardenTextRow(
        text = title,
        onClick = { isDialogShown = true },
        cardStyle = cardStyle,
        leadingIconRes = iconRes,
        modifier = modifier,
    ) {
        Text(
            text = optionLabel(selectedOption)(),
            style = BitwardenTheme.typography.bodyMedium,
            color = BitwardenTheme.colorScheme.text.secondary,
        )
    }
    if (isDialogShown) {
        BitwardenSelectionDialog(
            title = title,
            onDismissRequest = { isDialogShown = false },
        ) {
            options.forEach { option ->
                BitwardenSelectionRow(
                    text = optionLabel(option),
                    isSelected = option == selectedOption,
                    onClick = {
                        isDialogShown = false
                        onOptionSelected(option)
                    },
                )
            }
        }
    }
}
