package com.axondragonscale.respire.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The Windowsill palette: warm paper roles with one accent. Breath marks water, the active
 * breathing lantern, the current step, primary actions and active nav; nothing else takes colour.
 * [scrim] carries its own alpha and is drawn at full opacity.
 */
@Immutable
data class RespireColors(
    val ground: Color,
    val surface: Color,
    val ink: Color,
    val inkMuted: Color,
    val rule: Color,
    val ruleStrong: Color,
    val breath: Color,
    val breathSoft: Color,
    val wash: Color,
    val paper: Color,
    val paperRib: Color,
    val scrim: Color,
    val isLight: Boolean,
)

val LightRespireColors = RespireColors(
    ground = Color(0xFFEFE7DA),
    surface = Color(0xFFFAF6ED),
    ink = Color(0xFF27231D),
    inkMuted = Color(0xFF635B4F),
    rule = Color(0xFFDCD1BF),
    ruleStrong = Color(0xFF877C6A),
    breath = Color(0xFF2C655D),
    breathSoft = Color(0xFFD9E6DD),
    wash = Color(0xFFE7DDCC),
    paper = Color(0xFFFAF6ED),
    paperRib = Color(0xFFD2CBBF),
    scrim = Color(0x5927231D),
    isLight = true,
)

val DarkRespireColors = RespireColors(
    ground = Color(0xFF171411),
    surface = Color(0xFF221E19),
    ink = Color(0xFFF0E8DA),
    inkMuted = Color(0xFFA89E8C),
    rule = Color(0xFF39332A),
    ruleStrong = Color(0xFF8C8170),
    breath = Color(0xFF83C9B7),
    breathSoft = Color(0xFF1A3833),
    wash = Color(0xFF2A241D),
    paper = Color(0xFF2A241D),
    paperRib = Color(0xFF6B6052),
    scrim = Color(0xA6171411),
    isLight = false,
)

val LocalRespireColors = staticCompositionLocalOf { LightRespireColors }
