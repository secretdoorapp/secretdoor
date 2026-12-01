package com.x8bit.bitwarden.ui.vault.feature.addedit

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
import com.bitwarden.ui.platform.components.button.BitwardenOutlinedButton
import com.bitwarden.ui.platform.components.header.BitwardenListHeaderText
import com.bitwarden.ui.platform.components.model.CardStyle
import com.bitwarden.ui.platform.resource.BitwardenString
import com.x8bit.bitwarden.ui.vault.feature.addedit.handlers.VaultAddEditCommonHandlers
import com.x8bit.bitwarden.ui.vault.feature.attachments.component.AttachmentRow

/**
 * The attachments section of the add/edit screen: the files already attached to the item and the
 * files picked to be attached. Adding and removing files takes effect when the item is saved.
 */
fun LazyListScope.vaultAddEditAttachments(
    commonState: VaultAddEditState.ViewState.Content.Common,
    commonTypeHandlers: VaultAddEditCommonHandlers,
) {
    val savedAttachments = commonState.savedAttachments
    val pendingAttachments = commonState.pendingAttachments

    attachmentsHeader()

    itemsIndexed(savedAttachments) { index, attachment ->
        AttachmentRow(
            fileName = attachment.fileName,
            sizeBytes = attachment.sizeBytes,
            onClick = { commonTypeHandlers.onSavedAttachmentClick(attachment) },
            onRemoveClick = { commonTypeHandlers.onRemoveSavedAttachmentClick(attachment) },
            cardStyle = if (index == 0) CardStyle.Top() else CardStyle.Middle(),
            modifier = Modifier
                .testTag(tag = "SavedAttachmentRow")
                .standardHorizontalMargin()
                .fillMaxWidth(),
        )
    }

    itemsIndexed(pendingAttachments) { index, attachment ->
        AttachmentRow(
            fileName = attachment.fileName,
            sizeBytes = attachment.sizeBytes,
            onClick = { commonTypeHandlers.onPendingAttachmentClick(attachment) },
            onRemoveClick = { commonTypeHandlers.onRemovePendingAttachmentClick(attachment) },
            cardStyle = if (index == 0 && savedAttachments.isEmpty()) {
                CardStyle.Top()
            } else {
                CardStyle.Middle()
            },
            modifier = Modifier
                .testTag(tag = "PendingAttachmentRow")
                .standardHorizontalMargin()
                .fillMaxWidth(),
        )
    }

    item {
        BitwardenOutlinedButton(
            label = stringResource(id = BitwardenString.add_file),
            onClick = commonTypeHandlers.onAddAttachmentClick,
            icon = null,
            cardStyle = if (savedAttachments.isEmpty() && pendingAttachments.isEmpty()) {
                CardStyle.Full
            } else {
                CardStyle.Bottom
            },
            modifier = Modifier
                .testTag(tag = "AddAttachmentButton")
                .standardHorizontalMargin()
                .fillMaxWidth(),
        )
    }
}

private fun LazyListScope.attachmentsHeader() {
    item {
        Spacer(modifier = Modifier.height(height = 16.dp))
        BitwardenListHeaderText(
            label = stringResource(id = BitwardenString.attachments),
            modifier = Modifier
                .fillMaxWidth()
                .standardHorizontalMargin()
                .padding(horizontal = 16.dp),
        )
        Spacer(modifier = Modifier.height(height = 8.dp))
    }
}
