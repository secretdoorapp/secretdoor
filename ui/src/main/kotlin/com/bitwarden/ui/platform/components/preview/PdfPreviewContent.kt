package com.bitwarden.ui.platform.components.preview

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bitwarden.ui.platform.resource.BitwardenString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import androidx.compose.ui.graphics.Color as ComposeColor

private const val MAX_ZOOM_SCALE = 4f
private const val MIN_ZOOM_SCALE = 1f

/**
 * Pages are rendered wider than the screen so that they stay sharp when zoomed in.
 */
private const val RENDER_SCALE = 2
private const val MAX_PAGE_PIXELS = 2048

/**
 * Displays a preview of the PDF [file] as a scrollable list of pages that can be pinched to zoom.
 *
 * [onLoaded] is called once the file has been opened; it may be deleted from then on.
 */
@Composable
fun PdfPreviewContent(
    file: File,
    onMissingFile: () -> Unit,
    onLoaded: () -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var document by remember(file) { mutableStateOf<PdfDocument?>(null) }

    LaunchedEffect(file) {
        if (!file.exists()) {
            onMissingFile()
            return@LaunchedEffect
        }
        // Opening cannot be cancelled part way, so the document is always closed below.
        val openedDocument = withContext(NonCancellable + Dispatchers.IO) {
            PdfDocument.open(file)
        }
        try {
            onLoaded()
            if (openedDocument == null) {
                onError()
            } else {
                document = openedDocument
                awaitCancellation()
            }
        } finally {
            openedDocument?.close()
        }
    }

    document?.let {
        PdfPages(
            document = it,
            onError = onError,
            modifier = modifier,
        )
    }
}

@Composable
private fun PdfPages(
    document: PdfDocument,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var scale by remember { mutableFloatStateOf(MIN_ZOOM_SCALE) }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val renderWidth = minOf(constraints.maxWidth * RENDER_SCALE, MAX_PAGE_PIXELS)
        val viewportWidth = maxWidth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            // Pinches are taken before the lists see them; single finger
                            // drags are left alone so they keep scrolling.
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            if (event.changes.size > 1) {
                                scale = (scale * event.calculateZoom())
                                    .coerceIn(MIN_ZOOM_SCALE, MAX_ZOOM_SCALE)
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
                .horizontalScroll(state = rememberScrollState()),
        ) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .width(viewportWidth * scale)
                    .fillMaxHeight(),
            ) {
                items(count = document.aspectRatios.size) { index ->
                    PdfPage(
                        document = document,
                        index = index,
                        renderWidth = renderWidth,
                        onError = onError,
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfPage(
    document: PdfDocument,
    index: Int,
    renderWidth: Int,
    onError: () -> Unit,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, document, index, renderWidth) {
        value = try {
            withContext(Dispatchers.IO) { document.renderPage(index, renderWidth) }
        } catch (_: IllegalStateException) {
            onError()
            null
        } catch (_: IllegalArgumentException) {
            onError()
            null
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio = document.aspectRatios[index])
            .background(color = ComposeColor.White),
    ) {
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = stringResource(
                    id = BitwardenString.page_x_of_y,
                    index + 1,
                    document.aspectRatios.size,
                ),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * An open PDF file. [PdfRenderer] allows one open page at a time and must not be used after it is
 * closed, so every call is synchronized.
 */
private class PdfDocument(
    private val renderer: PdfRenderer,
) {
    private var isClosed = false

    /**
     * The width divided by the height of each page.
     */
    val aspectRatios: List<Float> = List(renderer.pageCount) { index ->
        renderer.openPage(index).use { it.width.toFloat() / it.height.coerceAtLeast(1) }
    }

    /**
     * Renders the page at [index] about [width] pixels wide, or `null` if already closed.
     */
    @Synchronized
    fun renderPage(index: Int, width: Int): Bitmap? {
        if (isClosed) return null
        return renderer.openPage(index).use { page ->
            val pageScale = minOf(
                width.toFloat() / page.width,
                // Very tall pages are limited by their height instead.
                MAX_PAGE_PIXELS * RENDER_SCALE / page.height.toFloat(),
            )
            val bitmap = Bitmap.createBitmap(
                (page.width * pageScale).toInt().coerceAtLeast(1),
                (page.height * pageScale).toInt().coerceAtLeast(1),
                Bitmap.Config.ARGB_8888,
            )
            // PDF pages have no background of their own.
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        }
    }

    /**
     * Closes the file.
     */
    @Synchronized
    fun close() {
        if (isClosed) return
        isClosed = true
        renderer.close()
    }

    companion object {
        /**
         * Opens [file], or returns `null` if it is damaged, password protected or has no pages.
         */
        fun open(file: File): PdfDocument? {
            var descriptor: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            val document = try {
                descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(descriptor)
                PdfDocument(renderer).takeIf { it.aspectRatios.isNotEmpty() }
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                // Password protected.
                null
            } catch (_: IllegalStateException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
            // The renderer owns the descriptor and closes it, once it has been created.
            if (document == null) renderer?.close() ?: descriptor?.close()
            return document
        }
    }
}
