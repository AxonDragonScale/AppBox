package com.axondragonscale.respire.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** The Windowsill line icons, traced from the design project's SVG source. */
object RespireIcons {

    val ChevronLeft: ImageVector by lazy { icon("ChevronLeft", 24f, 24f, path("M15 6l-6 6 6 6", strokeWidth = 2f)) }
    val ChevronRight: ImageVector by lazy { icon("ChevronRight", 24f, 24f, path("M9 6l6 6-6 6", strokeWidth = 2f)) }
    val Plus: ImageVector by lazy { icon("Plus", 24f, 24f, path("M12 5v14M5 12h14", strokeWidth = 2f)) }
    val Minus: ImageVector by lazy { icon("Minus", 24f, 24f, path("M5 12h14", strokeWidth = 2f)) }
    val Check: ImageVector by lazy {
        icon("Check", 24f, 24f, path("M5.5 12.5 10 17l8.5-10", strokeWidth = 2.4f))
    }
    val Adjust: ImageVector by lazy {
        icon(
            "Adjust",
            24f,
            24f,
            path("M4 7h16M4 12h16M4 17h16", strokeWidth = 1.8f),
            path(circle(9f, 7f, 2.2f), strokeWidth = 1.8f),
            path(circle(15f, 12f, 2.2f), strokeWidth = 1.8f),
            path(circle(10f, 17f, 2.2f), strokeWidth = 1.8f),
        )
    }
    val Clock: ImageVector by lazy {
        icon(
            "Clock",
            24f,
            24f,
            path(circle(12f, 12f, 8.5f), strokeWidth = 1.8f),
            path("M12 7.5V12l3 2", strokeWidth = 1.8f),
        )
    }
    val Day: ImageVector by lazy {
        icon(
            "Day",
            24f,
            24f,
            path("M3 18h18", strokeWidth = 1.6f),
            path("M7 18a5 5 0 0 1 10 0", strokeWidth = 1.6f),
            path("M12 7V4M5.6 9.6 3.8 7.8M18.4 9.6l1.8-1.8", strokeWidth = 1.6f),
        )
    }
    val Moon: ImageVector by lazy {
        icon(
            "Moon",
            24f,
            24f,
            path("M19.2 14.6A8 8 0 0 1 9.4 4.8a8 8 0 1 0 9.8 9.8Z", strokeWidth = 1.6f),
        )
    }

    // region Object glyphs (32 viewport)

    val GlyphGlass: ImageVector by lazy {
        icon(
            "GlyphGlass",
            32f,
            32f,
            path("M10 4h12l-1.5 23a2 2 0 0 1-2 1.8h-5a2 2 0 0 1-2-1.8L10 4Z", strokeWidth = 1.8f),
            path("M11.2 19c1.6 1.2 3.2 1.2 4.8 0s3.2-1.2 4.8 0", strokeWidth = 1.8f),
        )
    }
    val GlyphWindow: ImageVector by lazy {
        icon(
            "GlyphWindow",
            32f,
            32f,
            path("M8 28V15a8 8 0 0 1 16 0v13Z", strokeWidth = 1.8f),
            path("M5 22.5h22", strokeWidth = 1.8f),
            path(circle(20.5f, 13f, 1.5f), fill = true),
        )
    }
    val GlyphLantern: ImageVector by lazy {
        icon(
            "GlyphLantern",
            32f,
            32f,
            path("M12.5 8.5H19.5A7 7 0 0 1 26.5 15.5V16.5A7 7 0 0 1 19.5 23.5H12.5A7 7 0 0 1 5.5 16.5V15.5A7 7 0 0 1 12.5 8.5Z", strokeWidth = 1.8f),
            path("M3 8h26M3 24h26M16 2v6", strokeWidth = 1.8f),
            path("M10.5 12v8M16 11v10M21.5 12v8", strokeWidth = 1.4f),
        )
    }
    val GlyphLamp: ImageVector by lazy {
        icon(
            "GlyphLamp",
            32f,
            32f,
            path("M10 13 13 6.2A1.5 1.5 0 0 1 14.4 5.2h3.2A1.5 1.5 0 0 1 19 6.2L22 13Z", strokeWidth = 1.8f),
            path("M16 13v12M10.5 26h11", strokeWidth = 1.8f),
        )
    }
    val GlyphFigure: ImageVector by lazy {
        icon(
            "GlyphFigure",
            32f,
            32f,
            path(circle(16f, 6.5f, 3f), strokeWidth = 1.8f),
            path("M16 10v9M9.5 12.5 16 14l6.5-1.5M16 19l-5 9M16 19l5 9", strokeWidth = 1.8f),
        )
    }

    // endregion

    // region Objects

    val Lamp: ImageVector by lazy {
        icon(
            "Lamp",
            120f,
            140f,
            path(
                "M26 64 44 20c1.4-3.4 4.4-5.5 8-5.5h16c3.6 0 6.6 2.1 8 5.5l18 44c1 2.6-.9 5.4-3.8 5.4H29.8c-2.9 0-4.8-2.8-3.8-5.4Z",
                fill = true,
            ),
            path("M56 64h8v50h-8z", fill = true),
            path("M34 112h52v12H34z", fill = true),
            path("M60 4v10", strokeWidth = 4f),
        )
    }
    val PoseNeck: ImageVector by lazy {
        icon(
            "PoseNeck",
            200f,
            200f,
            path(circle(100f, 66f, 26f), strokeWidth = 7f, joinRound = false),
            path("M100 92v14", strokeWidth = 7f),
            path("M56 126c12-12 28-18 44-18s32 6 44 18", strokeWidth = 7f),
            path("M70 124l-10 52M130 124l10 52", strokeWidth = 7f),
            path("M54 46c12-20 30-30 46-30s34 10 46 30", strokeWidth = 5f),
            path("M146 46l-14-2M146 46l2-14", strokeWidth = 5f),
        )
    }
    val PoseWrists: ImageVector by lazy {
        icon(
            "PoseWrists",
            200f,
            200f,
            path(
                "M76 186L82 136C76 130 70 122 70 110V92L70 66a7 7 0 0 1 14 0V86L84 50a7 7 0 0 1 14 0V84L98 40a7 7 0 0 1 14 0V86L112 48a7 7 0 0 1 14 0V94C128 106 124 124 120 136L126 186",
                strokeWidth = 7f,
            ),
            path("M70 112C58 108 48 98 44 84", strokeWidth = 7f),
            path("M152 62A62 62 0 0 1 158 172", strokeWidth = 5f),
            path("M158 172l16-6M158 172l0-16", strokeWidth = 5f),
        )
    }
    val PoseJaw: ImageVector by lazy {
        icon(
            "PoseJaw",
            200f,
            200f,
            path("M50 180c14-14 30-20 50-20s36 6 50 20", strokeWidth = 7f),
            path("M60 96c0-28 18-48 40-48s40 20 40 48c0 18-4 30-12 40", strokeWidth = 7f),
            path("M88 100c8 8 16 8 24 0", strokeWidth = 5f),
            path("M100 118v36", strokeWidth = 5f),
            path("M100 154l-9-12M100 154l9-12", strokeWidth = 5f),
            path("M154 100c8 22 2 42-12 58", strokeWidth = 5f),
            path("M142 158l14-3M142 158l1-14", strokeWidth = 5f),
        )
    }
    val PoseStand: ImageVector by lazy {
        icon(
            "PoseStand",
            200f,
            200f,
            path(circle(80f, 34f, 17f), strokeWidth = 7f, joinRound = false),
            path("M80 51v58", strokeWidth = 7f),
            path("M80 72l-30 26M80 72l30 22", strokeWidth = 7f),
            path("M80 109l-22 62M80 109l26 60", strokeWidth = 7f),
            path("M144 148a62 62 0 0 0-4-56", strokeWidth = 5f),
            path("M140 92l-10 8M140 92l2 14", strokeWidth = 5f),
        )
    }

    // endregion
}

private class PathSpec(
    val d: String,
    val fill: Boolean,
    val strokeWidth: Float,
    val joinRound: Boolean,
)

private fun path(
    d: String,
    fill: Boolean = false,
    strokeWidth: Float = 1.8f,
    joinRound: Boolean = true,
): PathSpec = PathSpec(d, fill, strokeWidth, joinRound)

private fun circle(cx: Float, cy: Float, r: Float): String {
    val left = cx - r
    val right = cx + r
    return "M$left,$cy a$r,$r 0 1 0 ${2 * r},0 a$r,$r 0 1 0 ${-2 * r},0 Z"
}

private fun icon(name: String, width: Float, height: Float, vararg paths: PathSpec): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = width.dp,
        defaultHeight = height.dp,
        viewportWidth = width,
        viewportHeight = height,
    )
    paths.forEach { spec ->
        builder.addPath(
            pathData = PathParser().parsePathString(spec.d).toNodes(),
            fill = if (spec.fill) SolidColor(Color.Black) else null,
            stroke = if (spec.fill) null else SolidColor(Color.Black),
            strokeLineWidth = if (spec.fill) 0f else spec.strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = if (spec.joinRound) StrokeJoin.Round else StrokeJoin.Miter,
        )
    }
    return builder.build()
}
