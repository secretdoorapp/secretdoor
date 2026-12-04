package com.bitwarden.ui.platform.theme.color

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * The default [BitwardenColorScheme] for dark mode.
 */
val darkBitwardenColorScheme: BitwardenColorScheme = BitwardenColorScheme(
    isDarkTheme = true,
    isDynamicTheme = false,
    text = BitwardenColorScheme.TextColors(
        primary = ApplePalette.darkLabel,
        secondary = ApplePalette.darkSecondaryLabel,
        interaction = ApplePalette.accent,
        reversed = PrimitiveColors.gray1200,
        codePink = PrimitiveColors.pink200,
        codeBlue = ApplePalette.blue,
    ),
    background = BitwardenColorScheme.BackgroundColors(
        primary = ApplePalette.darkGroupedBackground,
        secondary = ApplePalette.darkCard,
        tertiary = ApplePalette.darkFill,
        alert = PrimitiveColors.gray300,
        scrim = PrimitiveColors.gray1400.copy(alpha = 0.4f),
        pressed = PrimitiveColors.gray500,
    ),
    stroke = BitwardenColorScheme.StrokeColors(
        divider = ApplePalette.darkSeparator,
        border = ApplePalette.accent,
        segmentedNav = ApplePalette.darkSeparator,
    ),
    icon = BitwardenColorScheme.IconColors(
        primary = ApplePalette.darkLabel,
        secondary = ApplePalette.accent,
        reversed = PrimitiveColors.gray1100,
        badgeBackground = ApplePalette.red,
        badgeForeground = ApplePalette.white,
    ),
    filledButton = BitwardenColorScheme.FilledButtonColors(
        background = ApplePalette.accent,
        backgroundDisabled = ApplePalette.darkFill,
        backgroundReversed = ApplePalette.darkCard,
        foreground = ApplePalette.white,
        foregroundDisabled = ApplePalette.darkDisabled,
        foregroundReversed = ApplePalette.accent,
    ),
    outlineButton = BitwardenColorScheme.OutlineButtonColors(
        border = ApplePalette.accent,
        borderDisabled = ApplePalette.darkDisabled,
        borderReversed = PrimitiveColors.gray1100,
        foreground = ApplePalette.accent,
        foregroundDisabled = ApplePalette.darkDisabled,
        foregroundReversed = PrimitiveColors.gray1100,
    ),
    toggleButton = BitwardenColorScheme.ToggleButtonColors(
        backgroundOn = ApplePalette.darkGreen,
        backgroundOff = ApplePalette.darkSwitchOff,
        switch = ApplePalette.white,
    ),
    sliderButton = BitwardenColorScheme.SliderButtonColors(
        knobBackground = ApplePalette.accent,
        knobLabel = ApplePalette.white,
        filled = ApplePalette.accent,
        unfilled = ApplePalette.darkFill,
    ),
    status = BitwardenColorScheme.StatusColors(
        strong = PrimitiveColors.green200,
        good = PrimitiveColors.blue400,
        weak1 = PrimitiveColors.red200,
        weak2 = PrimitiveColors.yellow200,
        error = PrimitiveColors.red200,
    ),
    statusBadge = BitwardenColorScheme.StatusBadgeColors(
        success = BitwardenColorScheme.StatusBadgeVariantColors(
            border = PrimitiveColors.green800,
            background = PrimitiveColors.green950,
            text = PrimitiveColors.green150,
        ),
        error = BitwardenColorScheme.StatusBadgeVariantColors(
            border = PrimitiveColors.red800,
            background = PrimitiveColors.red950,
            text = PrimitiveColors.red150,
        ),
        warning = BitwardenColorScheme.StatusBadgeVariantColors(
            border = PrimitiveColors.orange800,
            background = PrimitiveColors.orange950,
            text = PrimitiveColors.orange200,
        ),
        primary = BitwardenColorScheme.StatusBadgeVariantColors(
            border = PrimitiveColors.blue600,
            background = PrimitiveColors.blue700,
            text = PrimitiveColors.blue150,
        ),
    ),
    illustration = BitwardenColorScheme.IllustrationColors(
        stroke = ApplePalette.darkLabel,
        fillPrimary = ApplePalette.darkCard,
        fillSecondary = ApplePalette.accent,
        fillTertiary = ApplePalette.darkFill,
        fillAccent = ApplePalette.accent,
        logo = ApplePalette.accent,
    ),
)

/**
 * The default [BitwardenColorScheme] for light mode.
 */
val lightBitwardenColorScheme: BitwardenColorScheme = BitwardenColorScheme(
    isDarkTheme = false,
    isDynamicTheme = false,
    text = BitwardenColorScheme.TextColors(
        primary = ApplePalette.lightLabel,
        secondary = ApplePalette.lightSecondaryLabel,
        interaction = ApplePalette.accent,
        reversed = PrimitiveColors.gray100,
        codePink = PrimitiveColors.pink100,
        codeBlue = ApplePalette.blue,
    ),
    background = BitwardenColorScheme.BackgroundColors(
        primary = ApplePalette.lightGroupedBackground,
        secondary = ApplePalette.lightCard,
        tertiary = ApplePalette.lightFill,
        alert = PrimitiveColors.blue700,
        scrim = PrimitiveColors.gray1400.copy(alpha = 0.4f),
        pressed = PrimitiveColors.gray1000,
    ),
    stroke = BitwardenColorScheme.StrokeColors(
        divider = ApplePalette.lightSeparator,
        border = ApplePalette.accent,
        segmentedNav = ApplePalette.lightSeparator,
    ),
    icon = BitwardenColorScheme.IconColors(
        primary = ApplePalette.lightLabel,
        secondary = ApplePalette.accent,
        reversed = PrimitiveColors.gray100,
        badgeBackground = ApplePalette.red,
        badgeForeground = ApplePalette.white,
    ),
    filledButton = BitwardenColorScheme.FilledButtonColors(
        background = ApplePalette.accent,
        backgroundDisabled = ApplePalette.lightFill,
        backgroundReversed = ApplePalette.lightCard,
        foreground = ApplePalette.white,
        foregroundDisabled = ApplePalette.lightDisabled,
        foregroundReversed = ApplePalette.accent,
    ),
    outlineButton = BitwardenColorScheme.OutlineButtonColors(
        border = ApplePalette.accent,
        borderDisabled = ApplePalette.lightDisabled,
        borderReversed = PrimitiveColors.gray100,
        foreground = ApplePalette.accent,
        foregroundDisabled = ApplePalette.lightDisabled,
        foregroundReversed = PrimitiveColors.gray100,
    ),
    toggleButton = BitwardenColorScheme.ToggleButtonColors(
        backgroundOn = ApplePalette.lightGreen,
        backgroundOff = ApplePalette.lightSwitchOff,
        switch = ApplePalette.white,
    ),
    sliderButton = BitwardenColorScheme.SliderButtonColors(
        knobBackground = ApplePalette.accent,
        knobLabel = ApplePalette.white,
        filled = ApplePalette.accent,
        unfilled = ApplePalette.lightFill,
    ),
    status = BitwardenColorScheme.StatusColors(
        strong = PrimitiveColors.green300,
        good = PrimitiveColors.blue500,
        weak1 = PrimitiveColors.red300,
        weak2 = PrimitiveColors.yellow300,
        error = PrimitiveColors.red300,
    ),
    statusBadge = BitwardenColorScheme.StatusBadgeColors(
        success = BitwardenColorScheme.StatusBadgeVariantColors(
            border = PrimitiveColors.green150,
            background = PrimitiveColors.green050,
            text = PrimitiveColors.green400,
        ),
        error = BitwardenColorScheme.StatusBadgeVariantColors(
            border = PrimitiveColors.red150,
            background = PrimitiveColors.red050,
            text = PrimitiveColors.red400,
        ),
        warning = BitwardenColorScheme.StatusBadgeVariantColors(
            border = PrimitiveColors.orange200,
            background = PrimitiveColors.orange050,
            text = PrimitiveColors.orange700,
        ),

        primary = BitwardenColorScheme.StatusBadgeVariantColors(
            border = PrimitiveColors.blue150,
            background = PrimitiveColors.blue050,
            text = PrimitiveColors.blue600,
        ),
    ),
    illustration = BitwardenColorScheme.IllustrationColors(
        stroke = ApplePalette.lightLabel,
        fillPrimary = ApplePalette.lightCard,
        fillSecondary = ApplePalette.accent,
        fillTertiary = ApplePalette.lightFill,
        fillAccent = ApplePalette.accent,
        logo = ApplePalette.accent,
    ),
)

/**
 * Creates a [BitwardenColorScheme] based on dynamic Material You colors.
 */
@Suppress("LongMethod")
internal fun dynamicBitwardenColorScheme(
    materialColorScheme: ColorScheme,
    isDarkTheme: Boolean,
): BitwardenColorScheme {
    val defaultTheme = if (isDarkTheme) darkBitwardenColorScheme else lightBitwardenColorScheme
    return BitwardenColorScheme(
        isDarkTheme = isDarkTheme,
        isDynamicTheme = true,
        text = BitwardenColorScheme.TextColors(
            primary = materialColorScheme.onBackground,
            secondary = materialColorScheme.onSurface,
            interaction = materialColorScheme.primary,
            reversed = materialColorScheme.onTertiary,
            codePink = defaultTheme.text.codePink,
            codeBlue = defaultTheme.text.codeBlue,
        ),
        background = BitwardenColorScheme.BackgroundColors(
            primary = materialColorScheme.background,
            secondary = materialColorScheme.surfaceContainer,
            tertiary = materialColorScheme.surfaceContainerHighest,
            alert = materialColorScheme.inverseSurface,
            scrim = materialColorScheme.scrim.copy(alpha = 0.4f),
            pressed = materialColorScheme.onSurfaceVariant,
        ),
        stroke = BitwardenColorScheme.StrokeColors(
            divider = materialColorScheme.outlineVariant,
            border = materialColorScheme.primary,
            segmentedNav = materialColorScheme.outline,
        ),
        icon = BitwardenColorScheme.IconColors(
            primary = materialColorScheme.onBackground,
            secondary = materialColorScheme.primary,
            reversed = materialColorScheme.inversePrimary,
            badgeBackground = materialColorScheme.error,
            badgeForeground = materialColorScheme.onError,
        ),
        filledButton = BitwardenColorScheme.FilledButtonColors(
            background = materialColorScheme.primary,
            backgroundDisabled = materialColorScheme.onSurface.copy(alpha = 0.12f),
            backgroundReversed = materialColorScheme.surfaceContainerHighest,
            foreground = materialColorScheme.onPrimary,
            foregroundDisabled = materialColorScheme.onSurface.copy(alpha = 0.38f),
            foregroundReversed = materialColorScheme.onSurface,
        ),
        outlineButton = BitwardenColorScheme.OutlineButtonColors(
            border = materialColorScheme.outlineVariant,
            borderDisabled = materialColorScheme.outlineVariant,
            borderReversed = materialColorScheme.outlineVariant,
            foreground = materialColorScheme.primary,
            foregroundDisabled = materialColorScheme.onSurface,
            foregroundReversed = materialColorScheme.inversePrimary,
        ),
        toggleButton = BitwardenColorScheme.ToggleButtonColors(
            backgroundOn = materialColorScheme.primary,
            backgroundOff = materialColorScheme.onSurfaceVariant,
            switch = materialColorScheme.onPrimary,
        ),
        sliderButton = BitwardenColorScheme.SliderButtonColors(
            knobBackground = materialColorScheme.primary,
            knobLabel = materialColorScheme.onPrimary,
            filled = materialColorScheme.primary,
            unfilled = materialColorScheme.secondaryContainer,
        ),
        status = BitwardenColorScheme.StatusColors(
            strong = defaultTheme.status.strong,
            good = defaultTheme.status.good,
            weak1 = defaultTheme.status.weak1,
            weak2 = defaultTheme.status.weak2,
            error = defaultTheme.status.error,
        ),
        statusBadge = BitwardenColorScheme.StatusBadgeColors(
            success = defaultTheme.statusBadge.success,
            error = defaultTheme.statusBadge.error,
            warning = defaultTheme.statusBadge.warning,
            primary = defaultTheme.statusBadge.primary,
        ),
        illustration = BitwardenColorScheme.IllustrationColors(
            stroke = materialColorScheme.onSurface,
            fillPrimary = if (isDarkTheme) {
                materialColorScheme.outlineVariant
            } else {
                materialColorScheme.surfaceContainerHighest
            },
            fillSecondary = if (isDarkTheme) {
                materialColorScheme.surfaceContainerHighest
            } else {
                materialColorScheme.outlineVariant
            },
            fillTertiary = materialColorScheme.surface,
            fillAccent = materialColorScheme.tertiaryContainer,
            logo = materialColorScheme.primary,
        ),
    )
}

/**
 * Derives a Material [ColorScheme] from the [BitwardenColorScheme] using the [defaultColorScheme]
 * as a baseline.
 */
internal fun BitwardenColorScheme.toMaterialColorScheme(
    defaultColorScheme: ColorScheme,
): ColorScheme = defaultColorScheme.copy(
    primary = this.stroke.border,
    onSurfaceVariant = this.text.secondary,
)

/**
 * The colors of the iPhone app (the iOS system colors and its orange accent), so that both apps
 * look the same.
 */
private data object ApplePalette {
    val accent: Color = Color(color = 0xFFE87D17)
    val blue: Color = Color(color = 0xFF0A84FF)
    val red: Color = Color(color = 0xFFFF3B30)
    val white: Color = Color(color = 0xFFFFFFFF)

    val lightLabel: Color = Color(color = 0xFF000000)
    val lightSecondaryLabel: Color = Color(color = 0xFF6C6C70)
    val lightGroupedBackground: Color = Color(color = 0xFFF2F2F7)
    val lightCard: Color = Color(color = 0xFFFFFFFF)
    val lightFill: Color = Color(color = 0xFFE5E5EA)
    val lightSeparator: Color = Color(color = 0xFFD8D8DC)
    val lightDisabled: Color = Color(color = 0xFFAEAEB2)
    val lightGreen: Color = Color(color = 0xFF34C759)
    val lightSwitchOff: Color = Color(color = 0xFFC7C7CC)

    val darkLabel: Color = Color(color = 0xFFFFFFFF)
    val darkSecondaryLabel: Color = Color(color = 0xFF98989F)
    val darkGroupedBackground: Color = Color(color = 0xFF000000)
    val darkCard: Color = Color(color = 0xFF1C1C1E)
    val darkFill: Color = Color(color = 0xFF2C2C2E)
    val darkSeparator: Color = Color(color = 0xFF38383A)
    val darkDisabled: Color = Color(color = 0xFF636366)
    val darkGreen: Color = Color(color = 0xFF30D158)
    val darkSwitchOff: Color = Color(color = 0xFF39393D)
}

/**
 * The raw colors that support the [BitwardenColorScheme].
 */
private data object PrimitiveColors {
    val gray100: Color = Color(color = 0xFFFFFFFF)
    val gray200: Color = Color(color = 0xFFF3F6F9)
    val gray300: Color = Color(color = 0xFFE6E9EF)
    val gray400: Color = Color(color = 0xFFD3D9E3)
    val gray500: Color = Color(color = 0xFF96A3BB)
    val gray600: Color = Color(color = 0xFF7F8FAD)
    val gray700: Color = Color(color = 0xFF5A6D91)
    val gray800: Color = Color(color = 0xFF79808E)
    val gray900: Color = Color(color = 0xFF657185)
    val gray1000: Color = Color(color = 0xFF303946)
    val gray1100: Color = Color(color = 0xFF202733)
    val gray1200: Color = Color(color = 0xFF121A27)
    val gray1300: Color = Color(color = 0xFF1B2029)
    val gray1400: Color = Color(color = 0xFF000000)

    val blue050: Color = Color(color = 0xFFEEF6FF)
    val blue100: Color = Color(color = 0xFFDBE5F6)
    val blue150: Color = Color(color = 0xFFBEDBFF)
    val blue200: Color = Color(color = 0xFFAAC3EF)
    val blue300: Color = Color(color = 0xFF79A1E9)
    val blue400: Color = Color(color = 0xFF65ABFF)
    val blue500: Color = Color(color = 0xFF175DDC)
    val blue600: Color = Color(color = 0xFF1A41AC)
    val blue700: Color = Color(color = 0xFF020F66)

    val teal400: Color = Color(color = 0xFF2CDDE9)

    val green050: Color = Color(color = 0xFFF0FDF4)
    val green100: Color = Color(color = 0xFFBFECC3)
    val green150: Color = Color(color = 0xFFB9F8CF)
    val green200: Color = Color(color = 0xFF6BF178)
    val green300: Color = Color(color = 0xFF0C8018)
    val green400: Color = Color(color = 0xFF08540F)
    val green800: Color = Color(color = 0xFF016630)
    val green950: Color = Color(color = 0xFF032E15)

    val red050: Color = Color(color = 0xFFFEF2F2)
    val red100: Color = Color(color = 0xFFFFECEF)
    val red150: Color = Color(color = 0xFFFFC9C9)
    val red200: Color = Color(color = 0xFFFF4E63)
    val red300: Color = Color(color = 0xFFCB263A)
    val red400: Color = Color(color = 0xFF951B2A)
    val red800: Color = Color(color = 0xFF9F0712)
    val red950: Color = Color(color = 0xFF460809)

    val yellow100: Color = Color(color = 0xFFFFF8E4)
    val yellow200: Color = Color(color = 0xFFFFBF00)
    val yellow300: Color = Color(color = 0xFFAC5800)

    val orange050: Color = Color(color = 0xFFFFF8F1)
    val orange200: Color = Color(color = 0xFFFCD9BD)
    val orange700: Color = Color(color = 0xFFB23300)
    val orange800: Color = Color(color = 0xFF8A2203)
    val orange950: Color = Color(color = 0xFF441600)

    val pink100: Color = Color(color = 0xFFC01176)
    val pink200: Color = Color(color = 0xFFFF8FD0)
}
