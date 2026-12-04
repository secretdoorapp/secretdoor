package com.bitwarden.ui.platform.theme.shape

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp

/**
 * The default [BitwardenShapes] for the app.
 */
val bitwardenShapes: BitwardenShapes = BitwardenShapes(
    actionCard = RoundedCornerShape(size = 22.dp),
    badge = RoundedCornerShape(size = 12.dp),
    bottomSheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    button = CircleShape,
    coachmark = RoundedCornerShape(size = 8.dp),
    content = RoundedCornerShape(size = 22.dp),
    contentBottom = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
    contentMiddle = RectangleShape,
    contentTop = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    dialog = RoundedCornerShape(size = 28.dp),
    fab = CircleShape,
    fabItem = RoundedCornerShape(size = 12.dp),
    infoCallout = RoundedCornerShape(size = 18.dp),
    menu = RoundedCornerShape(size = 14.dp),
    progressIndicator = CircleShape,
    row = RectangleShape,
    segmentedControl = CircleShape,
    snackbar = RoundedCornerShape(size = 16.dp),
    favicon = RoundedCornerShape(size = 6.dp),
)
