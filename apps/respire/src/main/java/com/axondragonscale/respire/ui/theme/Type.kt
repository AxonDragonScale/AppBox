package com.axondragonscale.respire.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * One sans — Roboto, the platform default — with weight and size carrying the hierarchy. Sizes
 * match the UI doc; the timer uses tabular figures because it is the one number that ticks.
 */
object RespireTextStyles {

    val display = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Light,
        fontSize = 34.sp,
        lineHeight = 40.sp,
    )

    val timer = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Light,
        fontSize = 56.sp,
        lineHeight = 60.sp,
        fontFeatureSettings = "tnum",
    )

    val title = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    )

    val body = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )

    val bodyStrong = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )

    val label = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.2.sp,
    )

    val micro = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )

    val microStrong = micro.copy(fontWeight = FontWeight.Medium)
}

val RespireTypography = Typography(
    displayLarge = RespireTextStyles.display,
    displayMedium = RespireTextStyles.display,
    displaySmall = RespireTextStyles.timer,
    headlineMedium = RespireTextStyles.title,
    headlineSmall = RespireTextStyles.title,
    titleLarge = RespireTextStyles.title,
    titleMedium = RespireTextStyles.bodyStrong,
    titleSmall = RespireTextStyles.bodyStrong,
    bodyLarge = RespireTextStyles.body,
    bodyMedium = RespireTextStyles.body,
    bodySmall = RespireTextStyles.micro,
    labelLarge = RespireTextStyles.bodyStrong,
    labelMedium = RespireTextStyles.label,
    labelSmall = RespireTextStyles.label,
)
