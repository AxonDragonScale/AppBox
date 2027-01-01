package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

enum class StepBeadState { Later, Current, Done }

/** 18px state marker: later empty ring, current BreathSoft + Breath ring + dot, done filled with check. */
@Composable
fun StepBead(
    modifier: Modifier = Modifier,
    state: StepBeadState = StepBeadState.Later,
) {
    val colors = MaterialTheme.respire

    Canvas(modifier = modifier.size(18.dp)) {
        val unit = size.minDimension / 18f
        val radius = 9f * unit
        val center = Offset(size.width / 2f, size.height / 2f)
        when (state) {
            StepBeadState.Later -> drawCircle(
                color = colors.ruleStrong,
                radius = radius - 0.75f * unit,
                center = center,
                style = Stroke(width = 1.5f * unit),
            )
            StepBeadState.Current -> {
                drawCircle(color = colors.breathSoft, radius = radius - 1f * unit, center = center)
                drawCircle(
                    color = colors.breath,
                    radius = radius - 1f * unit,
                    center = center,
                    style = Stroke(width = 2f * unit),
                )
                drawCircle(color = colors.breath, radius = 3f * unit, center = center)
            }
            StepBeadState.Done -> {
                drawCircle(color = colors.breath, radius = radius - 0.75f * unit, center = center)
                val path = Path().apply {
                    moveTo(5.5f * unit, 9.2f * unit)
                    lineTo(8.1f * unit, 11.8f * unit)
                    lineTo(12.8f * unit, 6.6f * unit)
                }
                drawPath(
                    path = path,
                    color = colors.ground,
                    style = Stroke(width = 1.8f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun StepBeadPreview() {
    RespireTheme {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StepBead(state = StepBeadState.Later)
            StepBead(state = StepBeadState.Current)
            StepBead(state = StepBeadState.Done)
        }
    }
}
