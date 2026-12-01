package com.x8bit.bitwarden.ui.vault.feature.attachments.component

import android.text.format.Formatter
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.base.util.cardStyle
import com.bitwarden.ui.platform.components.button.BitwardenStandardIconButton
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.components.util.rememberVectorPainter
import com.bitwarden.ui.platform.resource.BitwardenDrawable
import com.bitwarden.ui.platform.resource.BitwardenString
import com.bitwarden.ui.platform.theme.BitwardenTheme

/**
 * An attached file: its name and size. Clicking it opens the preview.
 *
 * @param fileName The name of the file.
 * @param sizeBytes The size of the file, if known.
 * @param onClick Called when the file is clicked.
 * @param cardStyle The card style of the row.
 * @param modifier The [Modifier] for the row.
 * @param onRemoveClick Called to remove the file; no remove button is shown if `null`.
 */
@Composable
fun AttachmentRow(
    fileName: String,
    sizeBytes: Long?,
    onClick: () -> Unit,
    cardStyle: CardStyle,
    modifier: Modifier = Modifier,
    onRemoveClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .defaultMinSize(minHeight = 60.dp)
            .cardStyle(
                cardStyle = cardStyle,
                onClick = onClick,
                paddingStart = 16.dp,
                paddingEnd = if (onRemoveClick == null) 16.dp else 4.dp,
            ),
    ) {
        Icon(
            painter = rememberVectorPainter(id = BitwardenDrawable.ic_paperclip),
            contentDescription = null,
            tint = BitwardenTheme.colorScheme.icon.primary,
        )
        Column(
            modifier = Modifier
                .weight(weight = 1f)
                .padding(start = 12.dp),
        ) {
            Text(
                text = fileName,
                style = BitwardenTheme.typography.bodyLarge,
                color = BitwardenTheme.colorScheme.text.primary,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
                modifier = Modifier.testTag(tag = "AttachmentNameLabel"),
            )
            sizeBytes?.let {
                Text(
                    text = Formatter.formatShortFileSize(context, it),
                    style = BitwardenTheme.typography.bodySmall,
                    color = BitwardenTheme.colorScheme.text.secondary,
                    modifier = Modifier.testTag(tag = "AttachmentSizeLabel"),
                )
            }
        }
        onRemoveClick?.let {
            BitwardenStandardIconButton(
                vectorIconRes = BitwardenDrawable.ic_close,
                contentDescription = stringResource(id = BitwardenString.remove),
                onClick = it,
                modifier = Modifier.testTag(tag = "RemoveAttachmentButton"),
            )
        }
    }
}
