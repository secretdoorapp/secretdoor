package com.x8bit.bitwarden.ui.vault.feature.attachments.util

/**
 * The kinds of files that can be attached, all of which can be previewed.
 */
enum class PreviewFileType {
    IMAGE,
    PDF,
}

/**
 * The MIME types offered when picking a file to attach.
 */
val ATTACHMENT_MIME_TYPES: List<String> = listOf(
    "image/png",
    "image/jpeg",
    "image/gif",
    "image/webp",
    "image/bmp",
    "image/x-ms-bmp",
    "image/heic",
    "image/heif",
    "application/pdf",
)

private val IMAGE_EXTENSIONS: Set<String> =
    setOf("png", "jpg", "jpeg", "gif", "webp", "bmp", "heic", "heif")

/**
 * The type of the file with this name, based on its extension, or `null` if it is neither a
 * supported picture nor a PDF.
 */
fun String.toPreviewFileType(): PreviewFileType? =
    when (this.substringAfterLast(delimiter = '.', missingDelimiterValue = "").lowercase()) {
        "pdf" -> PreviewFileType.PDF
        in IMAGE_EXTENSIONS -> PreviewFileType.IMAGE
        else -> null
    }
