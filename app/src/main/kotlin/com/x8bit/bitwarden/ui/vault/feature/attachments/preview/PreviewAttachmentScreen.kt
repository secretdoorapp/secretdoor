package com.x8bit.bitwarden.ui.vault.feature.attachments.preview

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bitwarden.ui.platform.base.util.EventsEffect
import com.bitwarden.ui.platform.components.appbar.BitwardenTopAppBar
import com.bitwarden.ui.platform.components.appbar.NavigationIcon
import com.bitwarden.ui.platform.components.content.BitwardenErrorContent
import com.bitwarden.ui.platform.components.content.BitwardenLoadingContent
import com.bitwarden.ui.platform.components.icon.model.IconData
import com.bitwarden.ui.platform.components.preview.ImagePreviewContent
import com.bitwarden.ui.platform.components.preview.PdfPreviewContent
import com.bitwarden.ui.platform.components.scaffold.BitwardenScaffold
import com.bitwarden.ui.platform.components.util.rememberVectorPainter
import com.bitwarden.ui.platform.resource.BitwardenDrawable
import com.bitwarden.ui.platform.resource.BitwardenString
import com.x8bit.bitwarden.ui.vault.feature.attachments.util.PreviewFileType

/**
 * Displays the preview attachment screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewAttachmentScreen(
    viewModel: PreviewAttachmentViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    EventsEffect(viewModel = viewModel) { event ->
        when (event) {
            PreviewAttachmentEvent.NavigateBack -> onNavigateBack()
        }
    }

    BitwardenScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BitwardenTopAppBar(
                title = state.fileName,
                scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(),
                navigationIcon = NavigationIcon(
                    navigationIcon = rememberVectorPainter(id = BitwardenDrawable.ic_back),
                    navigationIconContentDescription = stringResource(id = BitwardenString.back),
                    onNavigationIconClick = {
                        viewModel.trySendAction(PreviewAttachmentAction.BackClick)
                    },
                ),
            )
        },
    ) {
        when (val viewState = state.viewState) {
            is PreviewAttachmentState.ViewState.Content -> {
                PreviewFileContent(
                    content = viewState,
                    onAction = { viewModel.trySendAction(it) },
                )
            }

            is PreviewAttachmentState.ViewState.Error -> BitwardenErrorContent(
                message = viewState.message(),
                illustrationData = IconData.Local(iconRes = viewState.illustrationRes),
                modifier = Modifier.fillMaxSize(),
            )

            PreviewAttachmentState.ViewState.Loading -> BitwardenLoadingContent(
                text = stringResource(id = BitwardenString.loading),
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun PreviewFileContent(
    content: PreviewAttachmentState.ViewState.Content,
    onAction: (PreviewAttachmentAction) -> Unit,
) {
    when (content.fileType) {
        PreviewFileType.IMAGE -> ImagePreviewContent(
            file = content.file,
            onMissingFile = { onAction(PreviewAttachmentAction.FileMissing) },
            onLoaded = { onAction(PreviewAttachmentAction.RenderComplete) },
            onError = { onAction(PreviewAttachmentAction.RenderError) },
        )

        PreviewFileType.PDF -> PdfPreviewContent(
            file = content.file,
            onMissingFile = { onAction(PreviewAttachmentAction.FileMissing) },
            onLoaded = { onAction(PreviewAttachmentAction.RenderComplete) },
            onError = { onAction(PreviewAttachmentAction.RenderError) },
        )
    }
}
