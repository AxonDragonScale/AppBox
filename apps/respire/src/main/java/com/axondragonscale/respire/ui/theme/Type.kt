package com.axondragonscale.respire.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.axondragonscale.respire.R

/** Fraunces for display and titles. */
val Fraunces = FontFamily(
    Font(R.font.fraunces_regular, FontWeight.Normal),
    Font(R.font.fraunces_medium, FontWeight.Medium),
)

/** DM Sans for body and UI. */
val DmSans = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_medium, FontWeight.Medium),
    Font(R.font.dm_sans_semibold, FontWeight.SemiBold),
)

/** DM Mono for numbers, timers and metadata. */
val DmMono = FontFamily(
    Font(R.font.dm_mono_light, FontWeight.Light),
    Font(R.font.dm_mono_regular, FontWeight.Normal),
    Font(R.font.dm_mono_medium, FontWeight.Medium),
)

private const val TABULAR = "tnum"

/**
 * The Windowsill type scale: Fraunces mastheads and titles, DM Sans body and UI, DM Mono numbers
 * and data. Updated numerals use tabular figures so they never jitter while changing.
 */
object RespireTextStyles {

    /** Fraunces 34 / 38 Regular — wordmark and screen headings. */
    val masthead = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Normal,
        fontSize = 34.sp,
        lineHeight = 38.sp,
    )

    /** Fraunces 26 / 30 Medium — card and session titles, sheet titles. */
    val practiceTitle = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 30.sp,
    )

    /** Fraunces 20 / 26 Medium — small headings and empty-state titles. */
    val title = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    )

    /** DM Mono 20 / 26 Medium, tabular — water-log amounts and TimeRow values. */
    val titleMono = TextStyle(
        fontFamily = DmMono,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontFeatureSettings = TABULAR,
    )

    /** DM Mono 32 / 36 Light, tabular — Hours fields and the time picker readout. */
    val clock = TextStyle(
        fontFamily = DmMono,
        fontWeight = FontWeight.Light,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        fontFeatureSettings = TABULAR,
    )

    /** DM Mono 40 / 44 Light, tabular — Now's water total and the amount sheet. */
    val waterTotal = TextStyle(
        fontFamily = DmMono,
        fontWeight = FontWeight.Light,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        fontFeatureSettings = TABULAR,
    )

    /** DM Mono 52 / 56 Light, tabular — session countdowns. */
    val timer = TextStyle(
        fontFamily = DmMono,
        fontWeight = FontWeight.Light,
        fontSize = 52.sp,
        lineHeight = 56.sp,
        fontFeatureSettings = TABULAR,
    )

    /** DM Sans 15 / 22 Regular — instructions, rows, body copy. */
    val body = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )

    /** DM Sans 15 / 22 SemiBold — strong body and button labels. */
    val bodyStrong = body.copy(fontWeight = FontWeight.SemiBold)

    /** DM Sans 15 / 22 Medium. */
    val bodyMedium = body.copy(fontWeight = FontWeight.Medium)

    /** DM Sans 13 / 18 Regular — secondary labels and reasons. */
    val meta = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )

    /** DM Sans 13 / 18 Medium. */
    val metaMedium = meta.copy(fontWeight = FontWeight.Medium)

    /** DM Sans 12 / 16 SemiBold caps +0.06em — eyebrows and section labels. */
    val label = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.72.sp,
    )

    /** DM Sans 12 / 16 Regular — notes, captions and quiet asides. */
    val micro = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )

    /** DM Sans 12 / 16 Medium. */
    val microMedium = micro.copy(fontWeight = FontWeight.Medium)

    /** DM Sans 12 / 16 SemiBold. */
    val microStrong = micro.copy(fontWeight = FontWeight.SemiBold)

    /** DM Mono 13 / 18 Regular, tabular — counts and data lines. */
    val data = TextStyle(
        fontFamily = DmMono,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = TABULAR,
    )

    /** DM Mono 15 / 22 Medium, tabular — stepper values. */
    val dataMedium = TextStyle(
        fontFamily = DmMono,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = TABULAR,
    )

    /** Legacy alias kept for screens still awaiting the Windowsill migration. */
    val display = masthead
}

val RespireTypography = Typography(
    displayLarge = RespireTextStyles.masthead,
    displayMedium = RespireTextStyles.practiceTitle,
    displaySmall = RespireTextStyles.timer,
    headlineLarge = RespireTextStyles.masthead,
    headlineMedium = RespireTextStyles.practiceTitle,
    headlineSmall = RespireTextStyles.title,
    titleLarge = RespireTextStyles.title,
    titleMedium = RespireTextStyles.titleMono,
    titleSmall = RespireTextStyles.bodyStrong,
    bodyLarge = RespireTextStyles.body,
    bodyMedium = RespireTextStyles.body,
    bodySmall = RespireTextStyles.meta,
    labelLarge = RespireTextStyles.bodyStrong,
    labelMedium = RespireTextStyles.label,
    labelSmall = RespireTextStyles.micro,
)
