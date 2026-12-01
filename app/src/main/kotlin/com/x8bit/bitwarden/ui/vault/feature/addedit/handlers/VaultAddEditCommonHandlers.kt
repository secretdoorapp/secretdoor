package com.x8bit.bitwarden.ui.vault.feature.addedit.handlers

import com.x8bit.bitwarden.ui.vault.feature.addedit.VaultAddEditAction
import com.x8bit.bitwarden.ui.vault.feature.addedit.VaultAddEditState
import com.x8bit.bitwarden.ui.vault.feature.addedit.VaultAddEditViewModel
import com.x8bit.bitwarden.ui.vault.feature.addedit.model.CustomFieldAction
import com.x8bit.bitwarden.ui.vault.feature.addedit.model.CustomFieldType

/**
 * A collection of handler functions for managing actions common
 * within the context of adding items to a vault.
 *
 * @property onNameTextChange Handles the action when the name text is changed.
 * @property onSelectOrAddFolderForItem Handles the action when a folder is selected.
 * @property onToggleFavorite Handles the action when the favorite toggle is changed.
 * @property onToggleMasterPasswordReprompt Handles the action when the master password
 * reprompt toggle is changed.
 * @property onNotesTextChange Handles the action when the notes text is changed.
 * @property onTooltipClick Handles the action when the tooltip button is clicked.
 * @property onAddNewCustomFieldClick Handles the action when the add new custom field
 * button is clicked.
 * @property onCustomFieldValueChange Handles the action when the field's value changes.
 * @property onHiddenFieldVisibilityChange Handles the action when the hidden field visibility
 * @property onSelectOrAddFolderForItem Handles the action when a folder is selected.
 * @property onChangeToExistingFolder Handles the action when the folder is changed.
 * @property onOnAddFolder Handles the action when a new folder is added.
 * @property onDismissBottomSheet Handles when the current bottom sheet is dismissed.
 */
@Suppress("LongParameterList")
data class VaultAddEditCommonHandlers(
    val onNameTextChange: (String) -> Unit,
    val onToggleFavorite: (Boolean) -> Unit,
    val onToggleMasterPasswordReprompt: (Boolean) -> Unit,
    val onNotesTextChange: (String) -> Unit,
    val onTooltipClick: () -> Unit,
    val onAddNewCustomFieldClick: (CustomFieldType, String) -> Unit,
    val onCustomFieldValueChange: (VaultAddEditState.Custom) -> Unit,
    val onCustomFieldActionSelect: (CustomFieldAction, VaultAddEditState.Custom) -> Unit,
    val onHiddenFieldVisibilityChange: (Boolean) -> Unit,
    val onSelectOrAddFolderForItem: () -> Unit,
    val onChangeToExistingFolder: (String?) -> Unit,
    val onOnAddFolder: (String) -> Unit,
    val onDismissBottomSheet: () -> Unit,
    val onAddAttachmentClick: () -> Unit,
    val onRemovePendingAttachmentClick: (VaultAddEditState.PendingAttachment) -> Unit,
    val onPendingAttachmentClick: (VaultAddEditState.PendingAttachment) -> Unit,
    val onSavedAttachmentClick: (VaultAddEditState.SavedAttachment) -> Unit,
    val onRemoveSavedAttachmentClick: (VaultAddEditState.SavedAttachment) -> Unit,
) {
    @Suppress("UndocumentedPublicClass")
    companion object {

        /**
         * Creates an instance of [VaultAddEditCommonHandlers] by binding actions
         * to the provided [VaultAddEditViewModel].
         */
        @Suppress("LongMethod")
        fun create(viewModel: VaultAddEditViewModel): VaultAddEditCommonHandlers {
            return VaultAddEditCommonHandlers(
                onAddAttachmentClick = {
                    viewModel.trySendAction(VaultAddEditAction.Common.AddAttachmentClick)
                },
                onRemovePendingAttachmentClick = {
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.RemovePendingAttachmentClick(attachment = it),
                    )
                },
                onPendingAttachmentClick = {
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.PendingAttachmentClick(attachment = it),
                    )
                },
                onSavedAttachmentClick = {
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.SavedAttachmentClick(attachment = it),
                    )
                },
                onRemoveSavedAttachmentClick = {
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.RemoveSavedAttachmentClick(attachment = it),
                    )
                },
                onNameTextChange = { newName ->
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.NameTextChange(newName),
                    )
                },
                onSelectOrAddFolderForItem = {
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.SelectOrAddFolderForItem,
                    )
                },
                onToggleFavorite = { isFavorite ->
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.ToggleFavorite(isFavorite),
                    )
                },
                onToggleMasterPasswordReprompt = { isMasterPasswordReprompt ->
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.ToggleMasterPasswordReprompt(
                            isMasterPasswordReprompt,
                        ),
                    )
                },
                onNotesTextChange = { newNotes ->
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.NotesTextChange(newNotes),
                    )
                },
                onTooltipClick = {
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.TooltipClick,
                    )
                },
                onAddNewCustomFieldClick = { newCustomFieldType, name ->
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.AddNewCustomFieldClick(
                            newCustomFieldType,
                            name,
                        ),
                    )
                },
                onCustomFieldValueChange = { newValue ->
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.CustomFieldValueChange(
                            newValue,
                        ),
                    )
                },
                onCustomFieldActionSelect = { customFieldAction, field ->
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.CustomFieldActionSelect(
                            customFieldAction,
                            field,
                        ),
                    )
                },
                onHiddenFieldVisibilityChange = {
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.HiddenFieldVisibilityChange(isVisible = it),
                    )
                },
                onChangeToExistingFolder = {
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.FolderChange(
                            folderId = it,
                        ),
                    )
                },
                onOnAddFolder = {
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.AddNewFolder(
                            newFolderName = it,
                        ),
                    )
                },
                onDismissBottomSheet = {
                    viewModel.trySendAction(
                        VaultAddEditAction.Common.DismissBottomSheet,
                    )
                },
            )
        }
    }
}
