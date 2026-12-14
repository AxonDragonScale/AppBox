package com.axondragonscale.respire.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The app palette: two themes, one accent. Breath marks the breathing guide, the water fill and
 * the active state; nothing else in the app takes colour.
 */
@Immutable
data class RespireColors(
    val ground: Color,
    val surface: Color,
    val ink: Color,
    val inkMuted: Color,
    val rule: Color,
    val breath: Color,
    val breathSoft: Color,
    val isLight: Boolean,
)

val LightRespireColors = RespireColors(
    ground = Color(0xFFF4F6F2),
    surface = Color(0xFFFFFFFF),
    ink = Color(0xFF1B2422),
    inkMuted = Color(0xFF616F6C),
    rule = Color(0xFFE1E7E4),
    breath = Color(0xFF2A7362),
    breathSoft = Color(0xFFDCEDE7),
    isLight = true,
)

val DarkRespireColors = RespireColors(
    ground = Color(0xFF0F1514),
    surface = Color(0xFF182120),
    ink = Color(0xFFE4EDE9),
    inkMuted = Color(0xFF8FA39D),
    rule = Color(0xFF243130),
    breath = Color(0xFF5FBFA4),
    breathSoft = Color(0xFF123027),
    isLight = false,
)

val LocalRespireColors = staticCompositionLocalOf { LightRespireColors }
