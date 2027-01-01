package com.axondragonscale.respire.ui.today

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.model.DeskRoutine
import com.axondragonscale.respire.ui.component.AdjustButton
import com.axondragonscale.respire.ui.component.GlassMeter
import com.axondragonscale.respire.ui.component.Lamp
import com.axondragonscale.respire.ui.component.LanternBand
import com.axondragonscale.respire.ui.component.PebbleButton
import com.axondragonscale.respire.ui.component.PoseGlyph
import com.axondragonscale.respire.ui.component.ShelfCard
import com.axondragonscale.respire.ui.component.ShelfTone
import com.axondragonscale.respire.ui.component.StepBead
import com.axondragonscale.respire.ui.component.StepBeadState
import com.axondragonscale.respire.ui.component.WindowGlyph
import com.axondragonscale.respire.ui.practice.formatMlAmount
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HydrationShelf(
    modifier: Modifier = Modifier,
    state: HydrationUi,
    onOpenWaterLog: () -> Unit,
    onQuickAdd: (Int) -> Unit,
    onCustom: () -> Unit,
    onAdjust: () -> Unit,
) {
    val colors = MaterialTheme.respire
    ShelfCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onOpenWaterLog),
                ) {
                    GlassMeter(fillFraction = state.fillFraction)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(role = Role.Button, onClick = onOpenWaterLog),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(text = "Hydration", style = RespireTextStyles.practiceTitle, color = colors.ink)
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(text = state.totalText, style = RespireTextStyles.waterTotal, color = colors.ink)
                        Text(text = state.goalText, style = RespireTextStyles.data, color = colors.inkMuted)
                    }
                    if (state.meta != null) {
                        Text(text = state.meta, style = RespireTextStyles.data, color = colors.inkMuted)
                    }
                }
                AdjustButton(
                    modifier = Modifier.offset(y = (-7).dp),
                    contentDescription = "Adjust hydration",
                    onClick = onAdjust,
                )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.quickAdds.forEach { amount ->
                    PebbleButton(
                        label = formatMlAmount(amount),
                        modifier = Modifier.widthIn(min = 79.dp),
                        onClick = { onQuickAdd(amount) },
                    )
                }
                PebbleButton(
                    label = "Custom",
                    muted = true,
                    modifier = Modifier.widthIn(min = 79.dp),
                    onClick = onCustom,
                )
            }
        }
    }
}

@Composable
internal fun EyeBreaksBand(
    modifier: Modifier = Modifier,
    state: EyeBreaksUi,
    onOpen: () -> Unit,
    onAdjust: () -> Unit,
) {
    val colors = MaterialTheme.respire
    ShelfCard(modifier = modifier, onClick = onOpen) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                WindowGlyph()
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(text = "Eye breaks", style = RespireTextStyles.practiceTitle, color = colors.ink)
                    Text(text = state.meta, style = RespireTextStyles.data, color = colors.inkMuted)
                }
                AdjustButton(
                    modifier = Modifier.offset(y = (-7).dp),
                    contentDescription = "Adjust eye breaks",
                    onClick = onAdjust,
                )
            }
            EyeBeadRail(beads = state.beads)
        }
    }
}

@Composable
private fun EyeBeadRail(beads: List<EyeBeadUi>) {
    val colors = MaterialTheme.respire
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp),
    ) {
        val lineY = 4.dp.toPx()
        val lineH = 1.dp.toPx()
        drawRect(
            color = colors.rule,
            topLeft = Offset(0f, lineY),
            size = androidx.compose.ui.geometry.Size(size.width, lineH),
        )
        if (beads.isEmpty()) return@Canvas
        val inset = 5.dp.toPx()
        val centerY = 5.dp.toPx()
        val span = (size.width - inset * 2f).coerceAtLeast(0f)
        val spacing = if (beads.size > 1) span / (beads.size - 1).toFloat() else 0f
        val radius = minOf(5.dp.toPx(), if (beads.size > 1) spacing / 2f else 5.dp.toPx())
        val stroke = minOf(1.5.dp.toPx(), radius * 0.8f)
        beads.forEachIndexed { index, bead ->
            val cx = if (beads.size == 1) size.width / 2f else inset + spacing * index
            val center = Offset(cx, centerY)
            when (bead) {
                EyeBeadUi.Taken -> drawCircle(color = colors.ruleStrong, radius = radius, center = center)
                EyeBeadUi.Next -> {
                    drawCircle(color = colors.breathSoft, radius = radius, center = center)
                    drawCircle(
                        color = colors.breath,
                        radius = radius - stroke / 2f,
                        center = center,
                        style = Stroke(width = stroke),
                    )
                    drawCircle(color = colors.breath, radius = minOf(2.dp.toPx(), radius * 0.45f), center = center)
                }
                EyeBeadUi.Ahead -> {
                    drawCircle(color = colors.surface, radius = radius, center = center)
                    drawCircle(
                        color = colors.ruleStrong,
                        radius = radius - stroke / 2f,
                        center = center,
                        style = Stroke(width = stroke),
                    )
                }
            }
        }
    }
}

private val BodyTileOrder = listOf(
    DeskRoutine.NeckAndShoulders,
    DeskRoutine.WristsAndForearms,
    DeskRoutine.JawRelease,
    DeskRoutine.StandAndMove,
)

@Composable
internal fun BodyResetCard(
    modifier: Modifier = Modifier,
    state: BodyResetUi,
    onStartRoutine: (DeskRoutine) -> Unit,
    onAdjust: () -> Unit,
) {
    val colors = MaterialTheme.respire
    ShelfCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(text = "Body reset", style = RespireTextStyles.practiceTitle, color = colors.ink)
                    Text(text = state.meta, style = RespireTextStyles.data, color = colors.inkMuted)
                }
                AdjustButton(
                    modifier = Modifier.offset(y = (-7).dp),
                    contentDescription = "Adjust body reset",
                    onClick = onAdjust,
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BodyTileOrder.chunked(2).forEach { rowRoutines ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowRoutines.forEach { routine ->
                            PebbleTile(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                routine = routine,
                                nextDot = state.nextRoutine == routine,
                                onClick = { onStartRoutine(routine) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PebbleTile(
    modifier: Modifier = Modifier,
    routine: DeskRoutine,
    nextDot: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.respire
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(PillShape)
            .background(colors.ground)
            .border(Dimens.rule, colors.ruleStrong, PillShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PoseGlyph(pose = routine.pose, tint = colors.ink, modifier = Modifier.size(26.dp))
        Text(
            text = routine.shortLabel,
            style = RespireTextStyles.metaMedium,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        if (nextDot) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(colors.breath),
            )
        }
    }
}

@Composable
internal fun BreathingBandCard(
    modifier: Modifier = Modifier,
    state: BreathingUi,
    onBegin: () -> Unit,
    onAdjust: () -> Unit,
) {
    val colors = MaterialTheme.respire
    ShelfCard(modifier = modifier, tone = ShelfTone.Breath) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(text = "Breathing", style = RespireTextStyles.practiceTitle, color = colors.ink)
                AdjustButton(
                    modifier = Modifier.offset(y = (-7).dp),
                    contentDescription = "Adjust breathing",
                    onClick = onAdjust,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(text = state.label, style = RespireTextStyles.data, color = colors.inkMuted)
                    if (state.stateNote != null) {
                        Text(text = state.stateNote, style = RespireTextStyles.data, color = colors.inkMuted)
                    }
                    Text(text = state.support, style = RespireTextStyles.micro, color = colors.inkMuted)
                }
                BeginPill(onClick = onBegin)
                LanternBand()
            }
        }
    }
}

@Composable
private fun BeginPill(onClick: () -> Unit) {
    val colors = MaterialTheme.respire
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 80.dp)
            .clip(PillShape)
            .background(colors.breath)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = "Begin", style = RespireTextStyles.bodyStrong, color = colors.ground, textAlign = TextAlign.Center)
    }
}

private val WindStepLabels = listOf("Breathe", "Neck and shoulders", "Dim the lights")

@Composable
internal fun WindDownCard(
    modifier: Modifier = Modifier,
    state: WindDownUi,
    onOpen: () -> Unit,
    onAdjust: () -> Unit,
) {
    val colors = MaterialTheme.respire
    ShelfCard(modifier = modifier, tone = ShelfTone.Wash, onClick = onOpen) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Lamp(dim = state.done)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(text = "Wind-down", style = RespireTextStyles.practiceTitle, color = colors.ink)
                        Text(text = state.meta, style = RespireTextStyles.data, color = colors.inkMuted)
                    }
                    AdjustButton(
                        modifier = Modifier.offset(y = (-7).dp),
                        contentDescription = "Adjust wind-down",
                        onClick = onAdjust,
                    )
                }
                WindStepLabels.forEach { label ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.height(22.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            StepBead(state = if (state.done) StepBeadState.Done else StepBeadState.Later)
                        }
                        Text(text = label, style = RespireTextStyles.bodyMedium, color = colors.ink)
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 1500)
@Preview(showBackground = true, widthDp = 412, heightDp = 1500, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NowWidgetsPreview() {
    RespireTheme {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HydrationShelf(
                state = HydrationUi(totalMl = 1400, totalText = "1.4 L", goalText = "of 2.0 L", fillFraction = 0.7f),
                onOpenWaterLog = {},
                onQuickAdd = {},
                onCustom = {},
                onAdjust = {},
            )
            EyeBreaksBand(
                state = EyeBreaksUi(
                    meta = "3 of 6 · next 14:20",
                    beads = listOf(
                        EyeBeadUi.Taken, EyeBeadUi.Taken, EyeBeadUi.Taken,
                        EyeBeadUi.Next, EyeBeadUi.Ahead, EyeBeadUi.Ahead,
                    ),
                ),
                onOpen = {},
                onAdjust = {},
            )
            BodyResetCard(
                state = BodyResetUi(meta = "Next 15:00 · Wrists and forearms", nextRoutine = DeskRoutine.WristsAndForearms),
                onStartRoutine = {},
                onAdjust = {},
            )
            BreathingBandCard(state = BreathingUi(), onBegin = {}, onAdjust = {})
            WindDownCard(state = WindDownUi(meta = "21:30", done = false), onOpen = {}, onAdjust = {})
        }
    }
}
