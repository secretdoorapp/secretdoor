package com.x8bit.bitwarden.ui.vault.feature.item.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.base.util.standardHorizontalMargin
import com.bitwarden.ui.platform.base.util.toListItemCardStyle
import com.bitwarden.ui.platform.components.button.BitwardenOutlinedButton
import com.bitwarden.ui.platform.components.header.BitwardenListHeaderText
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.resource.BitwardenString
import com.x8bit.bitwarden.ui.vault.feature.attachments.component.AttachmentRow
import com.x8bit.bitwarden.ui.vault.feature.item.VaultItemState
import com.x8bit.bitwarden.ui.vault.feature.item.handlers.VaultCommonItemTypeHandlers
import kotlinx.collections.immutable.ImmutableList

/**
 * Displays the common attachment items for the vault item screen.
 *
 * @param attachments The attachments to display.
 * @param canEditAttachments Whether files can be added to and deleted from the item here.
 * @param vaultCommonItemTypeHandlers Provides the handlers required for each attachment.
 */
fun LazyListScope.vaultItemAttachments(
    attachments: ImmutableList<VaultItemState.ViewState.Content.Common.AttachmentItem>,
    canEditAttachments: Boolean,
    vaultCommonItemTypeHandlers: VaultCommonItemTypeHandlers,
) {
    if (attachments.isEmpty() && !canEditAttachments) return
    item(key = "attachmentsHeader") {
        Spacer(modifier = Modifier.height(height = 16.dp))
        BitwardenListHeaderText(
            label = stringResource(id = BitwardenString.attachments),
            modifier = Modifier
                .fillMaxWidth()
                .standardHorizontalMargin()
                .padding(horizontal = 16.dp)
                .animateItem(),
        )
        Spacer(modifier = Modifier.height(height = 8.dp))
    }
    itemsIndexed(
        items = attachments,
        key = { index, _ -> "attachment_$index" },
    ) { index, attachmentItem ->
        AttachmentRow(
            fileName = attachmentItem.title,
            sizeBytes = attachmentItem.sizeBytes,
            onClick = {
                vaultCommonItemTypeHandlers.onAttachmentPreviewClick(attachmentItem)
            },
            onRemoveClick = if (canEditAttachments) {
                { vaultCommonItemTypeHandlers.onAttachmentDeleteClick(attachmentItem) }
            } else {
                null
            },
            cardStyle = if (canEditAttachments) {
                if (index == 0) CardStyle.Top() else CardStyle.Middle()
            } else {
                attachments.toListItemCardStyle(index = index)
            },
            modifier = Modifier
                .testTag(tag = "CipherAttachment")
                .fillMaxWidth()
                .standardHorizontalMargin()
                .animateItem(),
        )
    }
    if (canEditAttachments) {
        item(key = "addAttachment") {
            BitwardenOutlinedButton(
                label = stringResource(id = BitwardenString.add_file),
                onClick = vaultCommonItemTypeHandlers.onAddAttachmentClick,
                icon = null,
                cardStyle = if (attachments.isEmpty()) CardStyle.Full else CardStyle.Bottom,
                modifier = Modifier
                    .testTag(tag = "AddAttachmentButton")
                    .fillMaxWidth()
                    .standardHorizontalMargin()
                    .animateItem(),
            )
        }
    }
}
