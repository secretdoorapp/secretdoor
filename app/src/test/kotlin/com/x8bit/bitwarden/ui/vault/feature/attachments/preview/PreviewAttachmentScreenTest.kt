package com.x8bit.bitwarden.ui.vault.feature.attachments.preview

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.bitwarden.core.data.repository.util.bufferedMutableSharedFlow
import com.bitwarden.ui.util.asText
import com.bitwarden.ui.util.isProgressBar
import com.x8bit.bitwarden.ui.platform.base.BitwardenComposeTest
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PreviewAttachmentScreenTest : BitwardenComposeTest() {
    private var onNavigateBackCalled = false

    private val mutableStateFlow = MutableStateFlow(DEFAULT_STATE)
    private val mutableEventFlow = bufferedMutableSharedFlow<PreviewAttachmentEvent>()
    private val viewModel: PreviewAttachmentViewModel = mockk {
        every { stateFlow } returns mutableStateFlow
        every { eventFlow } returns mutableEventFlow
        every { trySendAction(any()) } just runs
    }

    @Before
    fun setup() {
        setContent {
            PreviewAttachmentScreen(
                viewModel = viewModel,
                onNavigateBack = { onNavigateBackCalled = true },
            )
        }
    }

    @Test
    fun `NavigateBack event should call onNavigateBack`() {
        mutableEventFlow.tryEmit(PreviewAttachmentEvent.NavigateBack)
        assertTrue(onNavigateBackCalled)
    }

    @Test
    fun `back button click should send BackClick`() {
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        verify(exactly = 1) {
            viewModel.trySendAction(PreviewAttachmentAction.BackClick)
        }
    }

    @Test
    fun `file name should be displayed in top app bar`() {
        composeTestRule.onNodeWithText(DEFAULT_FILE_NAME).assertIsDisplayed()
    }

    @Test
    fun `there should be no way to download the file`() {
        mutableStateFlow.update {
            it.copy(viewState = PreviewAttachmentState.ViewState.Error("Error".asText()))
        }
        composeTestRule
            .onNodeWithContentDescription("Download", substring = true)
            .assertDoesNotExist()
        composeTestRule
            .onNodeWithText("Download", substring = true)
            .assertDoesNotExist()
    }

    @Test
    fun `progress bar should be displayed according to state`() {
        composeTestRule.onNode(isProgressBar).assertIsDisplayed()

        mutableStateFlow.update {
            it.copy(viewState = PreviewAttachmentState.ViewState.Error("Error".asText()))
        }
        composeTestRule.onNode(isProgressBar).assertDoesNotExist()
    }

    @Test
    fun `error state should display error message`() {
        val errorMessage = "Preview not available"
        mutableStateFlow.update {
            it.copy(
                viewState = PreviewAttachmentState.ViewState.Error(errorMessage.asText()),
            )
        }
        composeTestRule.onNodeWithText(errorMessage).assertIsDisplayed()
    }
}

private const val DEFAULT_FILE_NAME = "test.png"

private val DEFAULT_STATE = PreviewAttachmentState(
    fileName = DEFAULT_FILE_NAME,
    source = PreviewAttachmentState.Source.SavedAttachment(
        cipherId = "mockCipherId",
        attachmentId = "mockAttachmentId",
    ),
    viewState = PreviewAttachmentState.ViewState.Loading,
)
