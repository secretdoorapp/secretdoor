package com.x8bit.bitwarden.ui.vault.feature.attachments.preview

import android.os.Parcelable
import androidx.annotation.DrawableRes
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.bitwarden.core.data.util.asFailure
import com.bitwarden.data.manager.file.FileManager
import com.bitwarden.ui.platform.base.BaseViewModel
import com.bitwarden.ui.platform.resource.BitwardenDrawable
import com.bitwarden.ui.platform.resource.BitwardenString
import com.bitwarden.ui.util.Text
import com.bitwarden.ui.util.asText
import com.x8bit.bitwarden.data.vault.manager.model.GetCipherResult
import com.x8bit.bitwarden.data.vault.repository.VaultRepository
import com.x8bit.bitwarden.data.vault.repository.model.DownloadAttachmentResult
import com.x8bit.bitwarden.ui.vault.feature.attachments.util.PreviewFileType
import com.x8bit.bitwarden.ui.vault.feature.attachments.util.toPreviewFileType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import java.io.File
import javax.inject.Inject

private const val KEY_STATE = "state"

/**
 * ViewModel responsible for previewing an attachment. The file is decrypted (or, for a file not
 * saved yet, copied) to cache and deleted again as soon as the screen has read it.
 */
@HiltViewModel
class PreviewAttachmentViewModel @Inject constructor(
    private val fileManager: FileManager,
    private val vaultRepository: VaultRepository,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<PreviewAttachmentState, PreviewAttachmentEvent, PreviewAttachmentAction>(
    // We load the state from the savedStateHandle for testing purposes.
    initialState = savedStateHandle[KEY_STATE] ?: run {
        val args = savedStateHandle.toPreviewAttachmentArgs()
        PreviewAttachmentState(
            fileName = args.fileName,
            source = args.fileUri
                ?.let { PreviewAttachmentState.Source.PickedFile(uri = it) }
                ?: PreviewAttachmentState.Source.SavedAttachment(
                    cipherId = requireNotNull(args.cipherId),
                    attachmentId = requireNotNull(args.attachmentId),
                ),
            viewState = if (args.fileName.toPreviewFileType() == null) {
                PreviewAttachmentState.ViewState.Error(
                    message = BitwardenString
                        .preview_not_available_for_files
                        .asText(args.fileName.fileExtension),
                )
            } else {
                PreviewAttachmentState.ViewState.Loading
            },
        )
    },
) {
    init {
        if (state.viewState is PreviewAttachmentState.ViewState.Loading) {
            loadFile()
        }
    }

    override fun onCleared() {
        // Normally already deleted once displayed; this covers leaving the screen before that.
        (state.viewState as? PreviewAttachmentState.ViewState.Content)?.file?.delete()
        super.onCleared()
    }

    override fun handleAction(action: PreviewAttachmentAction) {
        when (action) {
            PreviewAttachmentAction.BackClick -> handleBackClick()
            PreviewAttachmentAction.RenderComplete -> handleRenderComplete()
            PreviewAttachmentAction.RenderError -> handleRenderError()
            PreviewAttachmentAction.FileMissing -> handleFileMissing()
            is PreviewAttachmentAction.Internal.FileReceive -> handleFileReceive(action)
        }
    }

    private fun handleBackClick() {
        sendEvent(PreviewAttachmentEvent.NavigateBack)
    }

    private fun handleRenderComplete() {
        onContent { content ->
            viewModelScope.launch { fileManager.delete(content.file) }
        }
    }

    private fun handleRenderError() {
        mutableStateFlow.update {
            it.copy(
                viewState = PreviewAttachmentState.ViewState.Error(
                    message = BitwardenString.preview_unavailable_for_this_file.asText(),
                    illustrationRes = BitwardenDrawable.ill_data_breach,
                ),
            )
        }
    }

    private fun handleFileMissing() {
        // The screen was recreated after the file had been deleted, so get it again.
        onContent {
            mutableStateFlow.update {
                it.copy(viewState = PreviewAttachmentState.ViewState.Loading)
            }
            loadFile()
        }
    }

    private fun handleFileReceive(action: PreviewAttachmentAction.Internal.FileReceive) {
        val fileType = state.fileName.toPreviewFileType() ?: return
        mutableStateFlow.update {
            it.copy(
                viewState = action.result.fold(
                    onSuccess = { file ->
                        PreviewAttachmentState.ViewState.Content(
                            file = file,
                            fileType = fileType,
                        )
                    },
                    onFailure = {
                        PreviewAttachmentState.ViewState.Error(
                            message = BitwardenString.generic_error_message.asText(),
                        )
                    },
                ),
            )
        }
    }

    private fun loadFile() {
        viewModelScope.launch {
            val result = when (val source = state.source) {
                is PreviewAttachmentState.Source.PickedFile -> {
                    fileManager.uriToCache(uri = source.uri.toUri())
                }

                is PreviewAttachmentState.Source.SavedAttachment -> decryptAttachment(source)
            }
            sendAction(PreviewAttachmentAction.Internal.FileReceive(result = result))
        }
    }

    private suspend fun decryptAttachment(
        source: PreviewAttachmentState.Source.SavedAttachment,
    ): Result<File> {
        val cipherView = (vaultRepository.getCipher(source.cipherId) as? GetCipherResult.Success)
            ?.cipherView
            ?: return IllegalStateException("The item could not be read").asFailure()
        return when (
            val result = vaultRepository.downloadAttachment(
                cipherView = cipherView,
                attachmentId = source.attachmentId,
            )
        ) {
            is DownloadAttachmentResult.Success -> Result.success(result.file)
            is DownloadAttachmentResult.Failure -> result.error.asFailure()
        }
    }

    private inline fun onContent(
        crossinline block: (PreviewAttachmentState.ViewState.Content) -> Unit,
    ) {
        (state.viewState as? PreviewAttachmentState.ViewState.Content)?.let(block)
    }
}

/**
 * Represents the state for previewing an attachment.
 */
@Parcelize
data class PreviewAttachmentState(
    val fileName: String,
    val source: Source,
    val viewState: ViewState,
) : Parcelable {
    /**
     * Where the previewed file comes from.
     */
    sealed class Source : Parcelable {
        /**
         * An attachment of a saved item.
         */
        @Parcelize
        data class SavedAttachment(
            val cipherId: String,
            val attachmentId: String,
        ) : Source()

        /**
         * A file picked on the add/edit screen that has not been saved yet.
         */
        @Parcelize
        data class PickedFile(val uri: String) : Source()
    }

    /**
     * Represents the specific view states for the [PreviewAttachmentScreen].
     */
    sealed class ViewState : Parcelable {
        /**
         * Represents an error state for the [PreviewAttachmentScreen].
         */
        @Parcelize
        data class Error(
            val message: Text,
            @field:DrawableRes val illustrationRes: Int = BitwardenDrawable.ill_file_not_found,
        ) : ViewState()

        /**
         * Loading state for the [PreviewAttachmentScreen], signifying that the content is being
         * processed.
         */
        @Parcelize
        data object Loading : ViewState()

        /**
         * Represents a loaded content state for the [PreviewAttachmentScreen].
         */
        @Parcelize
        data class Content(
            val file: File,
            val fileType: PreviewFileType,
        ) : ViewState()
    }
}

/**
 * Represents a set of events related previewing an attachment.
 */
sealed class PreviewAttachmentEvent {
    /**
     * Navigates back.
     */
    data object NavigateBack : PreviewAttachmentEvent()
}

/**
 * Represents a set of actions related to previewing an attachment.
 */
sealed class PreviewAttachmentAction {
    /**
     * User clicked the back button.
     */
    data object BackClick : PreviewAttachmentAction()

    /**
     * The file has been read for display.
     */
    data object RenderComplete : PreviewAttachmentAction()

    /**
     * There was an error during rendering.
     */
    data object RenderError : PreviewAttachmentAction()

    /**
     * The file no linger exists.
     */
    data object FileMissing : PreviewAttachmentAction()

    /**
     * Internal ViewModel actions.
     */
    sealed class Internal : PreviewAttachmentAction() {
        /**
         * The file to display has been prepared.
         */
        data class FileReceive(val result: Result<File>) : Internal()
    }
}

private val String.fileExtension: String
    get() = this.substringAfterLast(delimiter = '.').uppercase()
