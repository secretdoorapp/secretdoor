package com.bitwarden.ui.platform.components.preview

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import com.bitwarden.ui.platform.resource.BitwardenString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val MAX_ZOOM_SCALE = 5f
private const val MIN_ZOOM_SCALE = 1f
private const val TARGET_BITMAP_SIZE = 2048

/**
 * Displays a preview of the [file] if it's an image.
 */
@Composable
fun ImagePreviewContent(
    file: File,
    onMissingFile: () -> Unit,
    onLoaded: () -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var scale by remember { mutableFloatStateOf(MIN_ZOOM_SCALE) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var painter by remember { mutableStateOf<BitmapPainter?>(null) }

    LaunchedEffect(file) {
        val attachmentFile = file.takeIf { it.exists() } ?: run {
            onMissingFile()
            return@LaunchedEffect
        }
        val bitmap = withContext(Dispatchers.IO) {
            try {
                decodeDownsampledBitmap(file = attachmentFile)
            } finally {
                onLoaded()
            }
        }

        bitmap
            ?.let { painter = BitmapPainter(it.asImageBitmap()) }
            ?: onError()
    }

    painter?.let {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = it,
                contentDescription = stringResource(id = BitwardenString.preview),
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(MIN_ZOOM_SCALE, MAX_ZOOM_SCALE)
                            offset = if (scale > MIN_ZOOM_SCALE) offset + pan else Offset.Zero
                        }
                    }
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y,
                    ),
            )
        }
    }
}

/**
 * Decodes the image in [file], scaled down if it is much larger than the screen needs. Unlike
 * [android.graphics.BitmapFactory], this applies the EXIF orientation, so camera photos are shown
 * the right way up. Returns `null` if the file is not an image that can be decoded.
 */
private fun decodeDownsampledBitmap(
    file: File,
    reqSize: Int = TARGET_BITMAP_SIZE,
): Bitmap? =
    try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            decoder.setTargetSampleSize(
                calculateSampleSize(
                    width = info.size.width,
                    height = info.size.height,
                    reqSize = reqSize,
                ),
            )
        }
    } catch (_: IOException) {
        null
    }

private fun calculateSampleSize(width: Int, height: Int, reqSize: Int): Int {
    var sampleSize = 1
    while (maxOf(width, height) / (sampleSize * 2) >= reqSize) {
        sampleSize *= 2
    }
    return sampleSize
}
