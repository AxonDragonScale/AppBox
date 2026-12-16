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

/** Cards at 20, inner elements at 12, buttons at 16 — the radii the UI doc lays down. */
val RespireShapes = Shapes(
    extraSmall = RoundedCornerShape(Dimens.radiusInner),
    small = RoundedCornerShape(Dimens.radiusButton),
    medium = RoundedCornerShape(Dimens.radiusCard),
    large = RoundedCornerShape(Dimens.radiusCard),
    extraLarge = RoundedCornerShape(Dimens.radiusCard),
)

/** What the design file calls a pill: buttons and chips at 999. */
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
 * Every Material slot a stock dialog or picker can reach is pinned to the app's own palette, so no
 * default Material container or tint introduces a second colour beside Breath.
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
    tertiaryContainer = breathSoft,
    onTertiaryContainer = ink,
    background = ground,
    onBackground = ink,
    surface = surface,
    onSurface = ink,
    surfaceVariant = ground,
    onSurfaceVariant = inkMuted,
    surfaceTint = surface,
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surface,
    surfaceContainerHighest = ground,
    inverseSurface = ink,
    inverseOnSurface = ground,
    outline = rule,
    outlineVariant = rule,
    scrim = ink,
)
