package com.axondragonscale.limitless.widget

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.unit.ColorProvider
import com.axondragonscale.limitless.model.HabitColor

/**
 * Neutral monochrome widget palette; habit colors are used only as accents.
 * Avoids wallpaper Material You colors so widgets stay consistent with Limitless.
 */
internal object WidgetPalette {
    val surface: ColorProvider = DayNightColorProvider(day = Color(0xFFFAFAF8), night = Color(0xFF131313))
    val surfaceVariant: ColorProvider = DayNightColorProvider(day = Color(0xFFECECE9), night = Color(0xFF242424))
    val onSurface: ColorProvider = DayNightColorProvider(day = Color(0xFF1B1B1A), night = Color(0xFFF0F0EE))
    val onSurfaceVariant: ColorProvider = DayNightColorProvider(day = Color(0xFF62625F), night = Color(0xFFADADAA))

    fun habit(habitColor: HabitColor): ColorProvider = ColorProvider(Color(habitColor.argb))

    fun onHabit(habitColor: HabitColor): ColorProvider = ColorProvider(
        // WCAG relative-luminance crossover where dark text beats white on contrast.
        if (Color(habitColor.argb).luminance() > 0.179f) Color(0xFF111111) else Color.White
    )
}
