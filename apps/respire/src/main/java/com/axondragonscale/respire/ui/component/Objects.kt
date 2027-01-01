package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.model.PoseKind
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** The five Windowsill objects in small neutral glyph form. */
enum class ObjectKind { Glass, Window, Lantern, Figure, Lamp }

@Composable
fun ObjectGlyph(
    modifier: Modifier = Modifier,
    kind: ObjectKind,
    tint: Color = Color.Unspecified,
) {
    val colors = MaterialTheme.respire
    val resolved = if (tint == Color.Unspecified) colors.inkMuted else tint
    val icon = when (kind) {
        ObjectKind.Glass -> RespireIcons.GlyphGlass
        ObjectKind.Window -> RespireIcons.GlyphWindow
        ObjectKind.Lantern -> RespireIcons.GlyphLantern
        ObjectKind.Figure -> RespireIcons.GlyphFigure
        ObjectKind.Lamp -> RespireIcons.GlyphLamp
    }
    Box(modifier = modifier.size(20.dp), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = resolved,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** 60×88 glass with a 2px RuleStrong rim, BreathSoft water and a 2px Breath meniscus. */
@Composable
fun GlassMeter(
    modifier: Modifier = Modifier,
    fillFraction: Float,
) {
    val colors = MaterialTheme.respire

    Canvas(modifier = modifier.size(60.dp, 88.dp)) {
        val ux = size.width / 60f
        val uy = size.height / 88f
        val fraction = fillFraction.coerceIn(0f, 1f)
        if (fraction > 0f) {
            val waterHeight = 82f * uy * fraction
            val waterTop = size.height - 2f * uy - waterHeight
            val waterPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = 2f * ux,
                        top = waterTop,
                        right = size.width - 2f * ux,
                        bottom = size.height - 2f * uy,
                        topLeftCornerRadius = CornerRadius(4f * ux),
                        topRightCornerRadius = CornerRadius(4f * ux),
                        bottomRightCornerRadius = CornerRadius(16f * ux),
                        bottomLeftCornerRadius = CornerRadius(16f * ux),
                    ),
                )
            }
            drawPath(waterPath, color = colors.breathSoft)
            val meniscusTop = (waterTop - 2f * uy).coerceAtLeast(1f * uy)
            drawRoundRect(
                color = colors.breath,
                topLeft = Offset(2f * ux, meniscusTop),
                size = Size(56f * ux, 2f * uy),
                cornerRadius = CornerRadius(50f, 50f),
            )
        }
        val rimPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 1f * ux,
                    top = 1f * uy,
                    right = size.width - 1f * ux,
                    bottom = size.height - 1f * uy,
                    topLeftCornerRadius = CornerRadius(5f * ux),
                    topRightCornerRadius = CornerRadius(5f * ux),
                    bottomRightCornerRadius = CornerRadius(17f * ux),
                    bottomLeftCornerRadius = CornerRadius(17f * ux),
                ),
            )
        }
        drawPath(
            path = rimPath,
            color = colors.ruleStrong,
            style = Stroke(width = 2f * ux),
        )
    }
}

/** 44×52 arched window with horizon line and tiny far point. */
@Composable
fun WindowGlyph(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.respire

    Canvas(modifier = modifier.size(44.dp, 52.dp)) {
        val ux = size.width / 44f
        val uy = size.height / 52f
        val arch = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 4f * ux,
                    top = 2f * uy,
                    right = 40f * ux,
                    bottom = 48f * uy,
                    topLeftCornerRadius = CornerRadius(18f * ux),
                    topRightCornerRadius = CornerRadius(18f * ux),
                    bottomRightCornerRadius = CornerRadius(4f * ux),
                    bottomLeftCornerRadius = CornerRadius(4f * ux),
                ),
            )
        }
        drawPath(arch, color = colors.wash)
        drawPath(arch, color = colors.inkMuted, style = Stroke(width = 2f * ux))
        drawRect(
            color = colors.inkMuted,
            topLeft = Offset(8f * ux, 31f * uy),
            size = Size(28f * ux, 2f * uy),
        )
        drawCircle(
            color = colors.ink,
            radius = 2f * ux,
            center = Offset(26f * ux, 19f * uy),
        )
    }
}

enum class LanternPhase { Inhale, Hold, Exhale }

private data class LanternGeometry(
    val cordTop: Float,
    val topCapLeft: Float,
    val topCapTop: Float,
    val topCapWidth: Float,
    val paperLeft: Float,
    val paperTop: Float,
    val paperWidth: Float,
    val paperHeight: Float,
    val paperRadius: Float,
    val bottomCapTop: Float,
    val ribs: List<Triple<Float, Float, Float>>,
)

private fun geometryFor(phase: LanternPhase): LanternGeometry = when (phase) {
    LanternPhase.Hold -> LanternGeometry(
        cordTop = 38f, topCapLeft = 22f, topCapTop = 56f, topCapWidth = 196f,
        paperLeft = 30f, paperTop = 62f, paperWidth = 180f, paperHeight = 144f, paperRadius = 54f,
        bottomCapTop = 200f,
        ribs = listOf(Triple(59f, 93f, 82f), Triple(89f, 82f, 104f), Triple(120f, 77f, 114f), Triple(150f, 82f, 104f), Triple(180f, 93f, 82f)),
    )
    LanternPhase.Inhale -> LanternGeometry(
        cordTop = 32f, topCapLeft = 4f, topCapTop = 50f, topCapWidth = 232f,
        paperLeft = 12f, paperTop = 56f, paperWidth = 216f, paperHeight = 172f, paperRadius = 64f,
        bottomCapTop = 222f,
        ribs = listOf(Triple(46f, 88f, 108f), Triple(83f, 76f, 132f), Triple(120f, 71f, 142f), Triple(156f, 76f, 132f), Triple(193f, 88f, 108f)),
    )
    LanternPhase.Exhale -> LanternGeometry(
        cordTop = 34f, topCapLeft = 40f, topCapTop = 52f, topCapWidth = 160f,
        paperLeft = 48f, paperTop = 58f, paperWidth = 144f, paperHeight = 116f, paperRadius = 44f,
        bottomCapTop = 168f,
        ribs = listOf(Triple(70f, 85f, 62f), Triple(95f, 77f, 78f), Triple(120f, 72f, 88f), Triple(144f, 77f, 78f), Triple(169f, 85f, 62f)),
    )
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

/** Geometry for continuous breathing: 0 is Exhale minimum, 1 is Inhale/Hold maximum. */
private fun breathingGeometry(progress: Float): LanternGeometry {
    val t = progress.coerceIn(0f, 1f)
    val min = geometryFor(LanternPhase.Exhale)
    val max = geometryFor(LanternPhase.Inhale)
    return LanternGeometry(
        cordTop = lerp(min.cordTop, max.cordTop, t),
        topCapLeft = lerp(min.topCapLeft, max.topCapLeft, t),
        topCapTop = lerp(min.topCapTop, max.topCapTop, t),
        topCapWidth = lerp(min.topCapWidth, max.topCapWidth, t),
        paperLeft = lerp(min.paperLeft, max.paperLeft, t),
        paperTop = lerp(min.paperTop, max.paperTop, t),
        paperWidth = lerp(min.paperWidth, max.paperWidth, t),
        paperHeight = lerp(min.paperHeight, max.paperHeight, t),
        paperRadius = lerp(min.paperRadius, max.paperRadius, t),
        bottomCapTop = lerp(min.bottomCapTop, max.bottomCapTop, t),
        ribs = min.ribs.zip(max.ribs).map { (from, to) ->
            Triple(
                lerp(from.first, to.first, t),
                lerp(from.second, to.second, t),
                lerp(from.third, to.third, t),
            )
        },
    )
}

/**
 * Session paper lantern: wide ribbed paper body with Wash caps and Breath outline. Phase changes
 * the fixed size (Inhale widest, Hold neutral sample, Exhale narrowest); [sizeProgress] instead
 * morphs the body continuously from Exhale (0) to Inhale (1) without scaling strokes or caps.
 * Dark mode uses the raised paper tokens.
 */
@Composable
fun Lantern(
    modifier: Modifier = Modifier,
    phase: LanternPhase = LanternPhase.Hold,
    scale: Float = 1f,
    sizeProgress: Float? = null,
) {
    val colors = MaterialTheme.respire
    val geometry = if (sizeProgress != null) breathingGeometry(sizeProgress) else geometryFor(phase)

    Canvas(
        modifier = modifier
            .widthIn(max = 240.dp * scale)
            .aspectRatio(240f / 252f),
    ) {
        val u = size.width / 240f
        // cord
        drawRoundRect(
            color = colors.ruleStrong,
            topLeft = Offset(119f * u, geometry.cordTop * u),
            size = Size(2f * u, 20f * u),
            cornerRadius = CornerRadius(50f, 50f),
        )
        // paper body
        drawRoundRect(
            color = colors.paper,
            topLeft = Offset(geometry.paperLeft * u, geometry.paperTop * u),
            size = Size(geometry.paperWidth * u, geometry.paperHeight * u),
            cornerRadius = CornerRadius(geometry.paperRadius * u, geometry.paperRadius * u),
        )
        drawRoundRect(
            color = colors.breath,
            topLeft = Offset(geometry.paperLeft * u, geometry.paperTop * u),
            size = Size(geometry.paperWidth * u, geometry.paperHeight * u),
            cornerRadius = CornerRadius(geometry.paperRadius * u, geometry.paperRadius * u),
            style = Stroke(width = 2f * u),
        )
        // ribs
        geometry.ribs.forEach { (x, y, h) ->
            drawRoundRect(
                color = colors.paperRib,
                topLeft = Offset(x * u, y * u),
                size = Size(1f * u, h * u),
                cornerRadius = CornerRadius(50f, 50f),
            )
        }
        // caps
        drawCap(geometry.topCapLeft, geometry.topCapTop, geometry.topCapWidth, u, colors.wash, colors.ruleStrong)
        drawCap(geometry.topCapLeft, geometry.bottomCapTop, geometry.topCapWidth, u, colors.wash, colors.ruleStrong)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCap(
    left: Float,
    top: Float,
    width: Float,
    unit: Float,
    fill: Color,
    border: Color,
) {
    drawRoundRect(
        color = fill,
        topLeft = Offset(left * unit, top * unit),
        size = Size(width * unit, 12f * unit),
        cornerRadius = CornerRadius(50f, 50f),
    )
    drawRoundRect(
        color = border,
        topLeft = Offset(left * unit, top * unit),
        size = Size(width * unit, 12f * unit),
        cornerRadius = CornerRadius(50f, 50f),
        style = Stroke(width = 1f * unit),
    )
}

/** Compact 64×68 lantern for the Now Breathing band. */
@Composable
fun LanternBand(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.respire

    Canvas(modifier = modifier.size(64.dp, 68.dp)) {
        val u = size.width / 64f
        drawRoundRect(
            color = colors.breath,
            topLeft = Offset(31f * u, 6f * u),
            size = Size(2f * u, 8f * u),
            cornerRadius = CornerRadius(50f, 50f),
        )
        // top cap
        drawRoundRect(
            color = colors.wash,
            topLeft = Offset(2f * u, 12f * u),
            size = Size(60f * u, 6f * u),
            cornerRadius = CornerRadius(50f, 50f),
        )
        drawRoundRect(
            color = colors.ruleStrong,
            topLeft = Offset(2f * u, 12f * u),
            size = Size(60f * u, 6f * u),
            cornerRadius = CornerRadius(50f, 50f),
            style = Stroke(width = 1f * u),
        )
        // paper
        drawRoundRect(
            color = colors.paper,
            topLeft = Offset(5f * u, 15f * u),
            size = Size(54f * u, 44f * u),
            cornerRadius = CornerRadius(16f * u, 16f * u),
        )
        drawRoundRect(
            color = colors.breath,
            topLeft = Offset(5f * u, 15f * u),
            size = Size(54f * u, 44f * u),
            cornerRadius = CornerRadius(16f * u, 16f * u),
            style = Stroke(width = 2f * u),
        )
        listOf(Triple(17f, 25f, 24f), Triple(32f, 21f, 32f), Triple(46f, 25f, 24f)).forEach { (x, y, h) ->
            drawRoundRect(
                color = colors.paperRib,
                topLeft = Offset(x * u, y * u),
                size = Size(1f * u, h * u),
                cornerRadius = CornerRadius(50f, 50f),
            )
        }
        // bottom cap
        drawRoundRect(
            color = colors.wash,
            topLeft = Offset(2f * u, 56f * u),
            size = Size(60f * u, 6f * u),
            cornerRadius = CornerRadius(50f, 50f),
        )
        drawRoundRect(
            color = colors.ruleStrong,
            topLeft = Offset(2f * u, 56f * u),
            size = Size(60f * u, 6f * u),
            cornerRadius = CornerRadius(50f, 50f),
            style = Stroke(width = 1f * u),
        )
    }
}

enum class LampSize { Object, Figure }

/** Dusk lamp on a flat halo disc; [dim] crossfades halo to Wash and lamp to InkMuted. */
@Composable
fun Lamp(
    modifier: Modifier = Modifier,
    dim: Boolean = false,
    size: LampSize = LampSize.Object,
) {
    val colors = MaterialTheme.respire
    val haloColor = if (dim) colors.wash else colors.surface
    val lampColor = if (dim) colors.inkMuted else colors.ink
    val boxWidth = if (size == LampSize.Object) 76.dp else 156.dp
    val boxHeight = if (size == LampSize.Object) 76.dp else 152.dp
    val haloSize = if (size == LampSize.Object) 72.dp else 140.dp
    val haloX = if (size == LampSize.Object) 2.dp else 8.dp
    val haloY = if (size == LampSize.Object) 2.dp else 4.dp
    val lampWidth = if (size == LampSize.Object) 44.dp else 80.dp
    val lampHeight = if (size == LampSize.Object) 52.dp else 94.dp
    val lampX = if (size == LampSize.Object) 16.dp else 38.dp
    val lampY = if (size == LampSize.Object) 12.dp else 28.dp

    Box(modifier = modifier.size(boxWidth, boxHeight)) {
        Box(
            modifier = Modifier
                .offset(haloX, haloY)
                .size(haloSize)
                .clip(CircleShape)
                .background(haloColor),
        )
        Icon(
            imageVector = RespireIcons.Lamp,
            contentDescription = null,
            tint = lampColor,
            modifier = Modifier
                .offset(lampX, lampY)
                .size(lampWidth, lampHeight),
        )
    }
}

@Composable
fun PoseGlyph(
    modifier: Modifier = Modifier,
    pose: PoseKind,
    tint: Color = Color.Unspecified,
) {
    val colors = MaterialTheme.respire
    val resolved = if (tint == Color.Unspecified) colors.ink else tint
    Icon(
        imageVector = poseIcon(pose),
        contentDescription = null,
        tint = resolved,
        modifier = modifier.size(26.dp),
    )
}

@Composable
fun PoseFigure(
    modifier: Modifier = Modifier,
    pose: PoseKind,
    tint: Color = Color.Unspecified,
) {
    val colors = MaterialTheme.respire
    val resolved = if (tint == Color.Unspecified) colors.ink else tint
    Icon(
        imageVector = poseIcon(pose),
        contentDescription = null,
        tint = resolved,
        modifier = modifier.size(184.dp),
    )
}

private fun poseIcon(pose: PoseKind) = when (pose) {
    PoseKind.Neck -> RespireIcons.PoseNeck
    PoseKind.Wrists -> RespireIcons.PoseWrists
    PoseKind.Jaw -> RespireIcons.PoseJaw
    PoseKind.Stand -> RespireIcons.PoseStand
}

@Preview(showBackground = true, widthDp = 412, heightDp = 900)
@Preview(showBackground = true, widthDp = 412, heightDp = 900, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ObjectsPreview() {
    RespireTheme {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassMeter(fillFraction = 0.7f)
                Lamp()
                LanternBand()
                WindowGlyph()
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ObjectKind.entries.forEach { ObjectGlyph(kind = it) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PoseKind.entries.forEach { PoseGlyph(pose = it) }
            }
            Lantern(phase = LanternPhase.Hold, scale = 0.75f)
        }
    }
}
