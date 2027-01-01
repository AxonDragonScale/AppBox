package com.axondragonscale.respire.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

val MaterialTheme.respire: RespireColors
    @Composable
    @ReadOnlyComposable
    get() = LocalRespireColors.current

/** Cards at 28, inner elements at 18, buttons and chips pills. */
val RespireShapes = Shapes(
    extraSmall = RoundedCornerShape(Dimens.radiusInner),
    small = RoundedCornerShape(Dimens.radiusInner),
    medium = RoundedCornerShape(Dimens.radiusCard),
    large = RoundedCornerShape(Dimens.radiusCard),
    extraLarge = RoundedCornerShape(Dimens.radiusCard),
)

/** Buttons, chips and pebble tiles are fully round pills. */
val PillShape = RoundedCornerShape(percent = 50)

@Composable
fun RespireTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkRespireColors else LightRespireColors

    CompositionLocalProvider(LocalRespireColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(),
            typography = RespireTypography,
            shapes = RespireShapes,
            content = content,
        )
    }
}

/**
 * Every Material slot a stock dialog or picker can reach is pinned to the palette, so no default
 * Material container or tint introduces a second colour beside Breath. Scrim is the theme-aware
 * token, never an ink fill with layer opacity.
 */
private fun RespireColors.toColorScheme() = (if (isLight) lightColorScheme() else darkColorScheme()).copy(
    primary = breath,
    onPrimary = ground,
    primaryContainer = breathSoft,
    onPrimaryContainer = ink,
    secondary = breath,
    onSecondary = ground,
    secondaryContainer = breathSoft,
    onSecondaryContainer = ink,
    tertiary = inkMuted,
    onTertiary = ground,
    tertiaryContainer = wash,
    onTertiaryContainer = ink,
    background = ground,
    onBackground = ink,
    surface = surface,
    onSurface = ink,
    surfaceVariant = wash,
    onSurfaceVariant = inkMuted,
    surfaceTint = surface,
    surfaceBright = surface,
    surfaceDim = ground,
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surface,
    surfaceContainerHighest = wash,
    inverseSurface = ink,
    inverseOnSurface = ground,
    inversePrimary = breathSoft,
    outline = ruleStrong,
    outlineVariant = rule,
    scrim = scrim,
    error = ink,
    onError = ground,
    errorContainer = surface,
    onErrorContainer = ink,
    primaryFixed = breathSoft,
    primaryFixedDim = breathSoft,
    onPrimaryFixed = ink,
    onPrimaryFixedVariant = ink,
    secondaryFixed = breathSoft,
    secondaryFixedDim = breathSoft,
    onSecondaryFixed = ink,
    onSecondaryFixedVariant = ink,
    tertiaryFixed = wash,
    tertiaryFixedDim = wash,
    onTertiaryFixed = ink,
    onTertiaryFixedVariant = ink,
)
