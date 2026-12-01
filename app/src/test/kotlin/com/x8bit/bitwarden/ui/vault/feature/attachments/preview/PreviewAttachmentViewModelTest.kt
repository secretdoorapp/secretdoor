package com.x8bit.bitwarden.ui.vault.feature.attachments.preview

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.bitwarden.core.data.util.asSuccess
import com.bitwarden.data.manager.file.FileManager
import com.bitwarden.ui.platform.base.BaseViewModelTest
import com.bitwarden.ui.platform.resource.BitwardenDrawable
import com.bitwarden.ui.platform.resource.BitwardenString
import com.bitwarden.ui.util.asText
import com.x8bit.bitwarden.data.vault.datasource.sdk.model.createMockCipherView
import com.x8bit.bitwarden.data.vault.manager.model.GetCipherResult
import com.x8bit.bitwarden.data.vault.repository.VaultRepository
import com.x8bit.bitwarden.data.vault.repository.model.DownloadAttachmentResult
import com.x8bit.bitwarden.ui.vault.feature.attachments.util.PreviewFileType
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File

class PreviewAttachmentViewModelTest : BaseViewModelTest() {
    private val cipherView = createMockCipherView(number = 1)
    private val mockFile: File = mockk(relaxed = true)
    private val vaultRepository: VaultRepository = mockk {
        coEvery { getCipher("cipherId") } returns GetCipherResult.Success(cipherView)
        coEvery {
            downloadAttachment(cipherView = cipherView, attachmentId = "attachmentId")
        } returns DownloadAttachmentResult.Success(mockFile)
    }
    private val fileManager: FileManager = mockk {
        coJustRun { delete(*anyVararg()) }
    }

    @BeforeEach
    fun setup() {
        mockkStatic(SavedStateHandle::toPreviewAttachmentArgs)
        mockkStatic(Uri::parse)
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic(SavedStateHandle::toPreviewAttachmentArgs)
        unmockkStatic(Uri::parse)
    }

    @ParameterizedTest
    @CsvSource(
        "scan.png,IMAGE",
        "Photo.JPG,IMAGE",
        "photo.jpeg,IMAGE",
        "photo.heic,IMAGE",
        "passport.pdf,PDF",
        "PASSPORT.PDF,PDF",
    )
    fun `a saved picture or PDF should be decrypted and displayed`(
        fileName: String,
        fileType: PreviewFileType,
    ) {
        val viewModel = createViewModel(fileName = fileName)

        assertEquals(
            createState(
                fileName = fileName,
                viewState = PreviewAttachmentState.ViewState.Content(
                    file = mockFile,
                    fileType = fileType,
                ),
            ),
            viewModel.stateFlow.value,
        )
    }

    @Test
    fun `a picked file should be copied to cache and displayed`() {
        val uri: Uri = mockk()
        every { Uri.parse("content://scan") } returns uri
        coEvery { fileManager.uriToCache(uri) } returns mockFile.asSuccess()

        val viewModel = createViewModel(fileName = "scan.png", fileUri = "content://scan")

        assertEquals(
            PreviewAttachmentState.ViewState.Content(
                file = mockFile,
                fileType = PreviewFileType.IMAGE,
            ),
            viewModel.stateFlow.value.viewState,
        )
        coVerify(exactly = 0) { vaultRepository.downloadAttachment(any(), any()) }
    }

    @ParameterizedTest
    @CsvSource("notes.docx,DOCX", "archive.zip,ZIP", "pdf,PDF")
    fun `other files should show that there is no preview without reading them`(
        fileName: String,
        extension: String,
    ) {
        val viewModel = createViewModel(fileName = fileName)

        assertEquals(
            PreviewAttachmentState.ViewState.Error(
                message = BitwardenString.preview_not_available_for_files.asText(extension),
            ),
            viewModel.stateFlow.value.viewState,
        )
        coVerify(exactly = 0) { vaultRepository.getCipher(any()) }
    }

    @Test
    fun `an item that cannot be read should show an error`() {
        coEvery { vaultRepository.getCipher("cipherId") } returns GetCipherResult.CipherNotFound

        val viewModel = createViewModel()

        assertEquals(
            PreviewAttachmentState.ViewState.Error(
                message = BitwardenString.generic_error_message.asText(),
            ),
            viewModel.stateFlow.value.viewState,
        )
    }

    @Test
    fun `a failed decryption should show an error`() {
        coEvery {
            vaultRepository.downloadAttachment(cipherView = cipherView, attachmentId = any())
        } returns DownloadAttachmentResult.Failure(error = IllegalStateException("Missing"))

        val viewModel = createViewModel()

        assertEquals(
            PreviewAttachmentState.ViewState.Error(
                message = BitwardenString.generic_error_message.asText(),
            ),
            viewModel.stateFlow.value.viewState,
        )
    }

    @Test
    fun `BackClick should emit NavigateBack`() = runTest {
        val viewModel = createViewModel()
        viewModel.eventFlow.test {
            viewModel.trySendAction(PreviewAttachmentAction.BackClick)
            assertEquals(PreviewAttachmentEvent.NavigateBack, awaitItem())
        }
    }

    @Test
    fun `RenderComplete should delete the displayed file`() {
        val viewModel = createViewModel()

        viewModel.trySendAction(PreviewAttachmentAction.RenderComplete)

        coVerify(exactly = 1) { fileManager.delete(mockFile) }
    }

    @Test
    fun `RenderError should show an error`() {
        val viewModel = createViewModel()

        viewModel.trySendAction(PreviewAttachmentAction.RenderError)

        assertEquals(
            PreviewAttachmentState.ViewState.Error(
                message = BitwardenString.preview_unavailable_for_this_file.asText(),
                illustrationRes = BitwardenDrawable.ill_data_breach,
            ),
            viewModel.stateFlow.value.viewState,
        )
    }

    @Test
    fun `FileMissing should decrypt the file again`() {
        val viewModel = createViewModel()

        viewModel.trySendAction(PreviewAttachmentAction.FileMissing)

        assertEquals(
            PreviewAttachmentState.ViewState.Content(
                file = mockFile,
                fileType = PreviewFileType.IMAGE,
            ),
            viewModel.stateFlow.value.viewState,
        )
        coVerify(exactly = 2) {
            vaultRepository.downloadAttachment(cipherView = cipherView, attachmentId = any())
        }
    }

    private fun createState(
        fileName: String,
        viewState: PreviewAttachmentState.ViewState,
    ): PreviewAttachmentState =
        PreviewAttachmentState(
            fileName = fileName,
            source = PreviewAttachmentState.Source.SavedAttachment(
                cipherId = "cipherId",
                attachmentId = "attachmentId",
            ),
            viewState = viewState,
        )

    private fun createViewModel(
        fileName: String = "scan.png",
        fileUri: String? = null,
    ): PreviewAttachmentViewModel =
        PreviewAttachmentViewModel(
            fileManager = fileManager,
            vaultRepository = vaultRepository,
            savedStateHandle = SavedStateHandle().apply {
                every { toPreviewAttachmentArgs() } returns PreviewAttachmentArgs(
                    fileName = fileName,
                    cipherId = "cipherId".takeIf { fileUri == null },
                    attachmentId = "attachmentId".takeIf { fileUri == null },
                    fileUri = fileUri,
                )
            },
        )
}
