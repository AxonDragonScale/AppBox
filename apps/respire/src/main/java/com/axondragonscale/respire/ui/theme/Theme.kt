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

private fun RespireColors.toColorScheme() = if (isLight) {
    lightColorScheme().copy(
        primary = breath,
        onPrimary = ground,
        secondary = breath,
        onSecondary = ground,
        background = ground,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = ground,
        onSurfaceVariant = inkMuted,
        outline = rule,
        outlineVariant = rule,
        scrim = ink,
    )
} else {
    darkColorScheme().copy(
        primary = breath,
        onPrimary = ground,
        secondary = breath,
        onSecondary = ground,
        background = ground,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = ground,
        onSurfaceVariant = inkMuted,
        outline = rule,
        outlineVariant = rule,
        scrim = ink,
    )
}
