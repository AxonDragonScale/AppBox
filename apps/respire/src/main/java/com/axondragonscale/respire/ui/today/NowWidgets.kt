package com.axondragonscale.respire.ui.today

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.axondragonscale.respire.ui.practice.formatVolume
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

private val GlassClipShape = RoundedCornerShape(
    topStart = 6.dp,
    topEnd = 6.dp,
    bottomStart = 18.dp,
    bottomEnd = 18.dp,
)

private data class QuickAddItem(
    val label: String,
    val muted: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun headerAdjustOffsetY(style: TextStyle = RespireTextStyles.practiceTitle): Dp =
    with(LocalDensity.current) { style.lineHeight.toDp() / 2 - Dimens.adjustTarget / 2 }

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
    val adjustOffsetY = headerAdjustOffsetY()
    val fontScale = LocalDensity.current.fontScale
    val quickAddItems = buildList {
        state.quickAdds.forEach { amount ->
            add(QuickAddItem(label = formatMlAmount(amount), muted = false) { onQuickAdd(amount) })
        }
        add(QuickAddItem(label = "Custom", muted = true, onClick = onCustom))
    }
    ShelfCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(GlassClipShape)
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
                        SingleLineFittedText(
                            text = "Hydration",
                            style = RespireTextStyles.practiceTitle,
                            color = colors.ink,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = Dimens.adjustTarget),
                        )
                        SingleLineFittedText(
                            text = state.totalText,
                            style = RespireTextStyles.waterTotal,
                            color = colors.ink,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SingleLineFittedText(
                            text = state.goalText,
                            style = RespireTextStyles.data,
                            color = colors.inkMuted,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                AdjustButton(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(y = adjustOffsetY),
                    contentDescription = "Adjust hydration",
                    onClick = onAdjust,
                )
            }
            if (fontScale > 1.15f) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickAddItems.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { item ->
                                PebbleButton(
                                    label = item.label,
                                    muted = item.muted,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                    singleLine = true,
                                    onClick = item.onClick,
                                )
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickAddItems.forEach { item ->
                        PebbleButton(
                            label = item.label,
                            muted = item.muted,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                            singleLine = true,
                            onClick = item.onClick,
                        )
                    }
                }
            }
        }
    }
}

/** One stable line that scales down to fit instead of wrapping or pushing the card taller. */
@Composable
internal fun SingleLineFittedText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minFontSize: TextUnit = 12.sp,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        autoSize = TextAutoSize.StepBased(
            minFontSize = minFontSize,
            maxFontSize = style.fontSize,
            stepSize = 0.25.sp,
        ),
    )
}

@Composable
internal fun EyeBreaksBand(
    modifier: Modifier = Modifier,
    state: EyeBreaksUi,
    onOpen: () -> Unit,
    onAdjust: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val adjustOffsetY = headerAdjustOffsetY()
    ShelfCard(
        modifier = modifier,
        onClick = onOpen,
        role = Role.Button,
        onClickLabel = "Start eye break",
    ) {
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
                    SingleLineFittedText(
                        text = "Eye breaks",
                        style = RespireTextStyles.practiceTitle,
                        color = colors.ink,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SingleLineFittedText(
                        text = state.meta,
                        style = RespireTextStyles.data,
                        color = colors.inkMuted,
                        modifier = Modifier.fillMaxWidth(),
                        minFontSize = 8.sp,
                    )
                }
                AdjustButton(
                    modifier = Modifier.offset(y = adjustOffsetY),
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
    val adjustOffsetY = headerAdjustOffsetY()
    val singleColumn = LocalDensity.current.fontScale >= 1.5f
    ShelfCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    SingleLineFittedText(
                        text = "Body reset",
                        style = RespireTextStyles.practiceTitle,
                        color = colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    AdjustButton(
                        modifier = Modifier.offset(y = adjustOffsetY),
                        contentDescription = "Adjust body reset",
                        onClick = onAdjust,
                    )
                }
                Text(
                    text = state.meta,
                    style = RespireTextStyles.data,
                    color = colors.inkMuted,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (singleColumn) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BodyTileOrder.forEach { routine ->
                        PebbleTile(
                            modifier = Modifier.fillMaxWidth(),
                            routine = routine,
                            nextDot = state.nextRoutine == routine,
                            onClick = { onStartRoutine(routine) },
                        )
                    }
                }
            } else {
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
}

@Composable
private fun PebbleTile(
    modifier: Modifier = Modifier,
    routine: DeskRoutine,
    nextDot: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.respire
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(PillShape)
            .background(colors.ground)
            .border(Dimens.rule, colors.ruleStrong, PillShape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PoseGlyph(pose = routine.pose, tint = colors.ink, modifier = Modifier.size(26.dp))
            Text(
                text = routine.shortLabel,
                style = RespireTextStyles.metaMedium,
                color = colors.ink,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = if (nextDot) 10.dp else 0.dp),
            )
        }
        if (nextDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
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
    onOpen: () -> Unit,
    onAdjust: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val adjustOffsetY = headerAdjustOffsetY()
    ShelfCard(
        modifier = modifier,
        tone = ShelfTone.Breath,
        onClick = onOpen,
        role = Role.Button,
        onClickLabel = "Start breathing session",
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                SingleLineFittedText(
                    text = "Breathing",
                    style = RespireTextStyles.practiceTitle,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                AdjustButton(
                    modifier = Modifier.offset(y = adjustOffsetY),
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
                    SingleLineFittedText(
                        text = state.label,
                        style = RespireTextStyles.data,
                        color = colors.inkMuted,
                        modifier = Modifier.fillMaxWidth(),
                        minFontSize = 8.sp,
                    )
                    if (state.stateNote != null) {
                        SingleLineFittedText(
                            text = state.stateNote,
                            style = RespireTextStyles.data,
                            color = colors.inkMuted,
                            modifier = Modifier.fillMaxWidth(),
                            minFontSize = 8.sp,
                        )
                    }
                    Text(
                        text = state.support,
                        style = RespireTextStyles.micro,
                        color = colors.inkMuted,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                LanternBand()
            }
        }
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
    val adjustOffsetY = headerAdjustOffsetY()
    ShelfCard(
        modifier = modifier,
        tone = ShelfTone.Wash,
        onClick = onOpen,
        role = Role.Button,
        onClickLabel = "Start wind-down",
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Lamp(dim = state.done)
            Column(modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    SingleLineFittedText(
                        text = "Wind-down",
                        style = RespireTextStyles.practiceTitle,
                        color = colors.ink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = Dimens.adjustTarget),
                    )
                    AdjustButton(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(y = adjustOffsetY),
                        contentDescription = "Adjust wind-down",
                        onClick = onAdjust,
                    )
                }
                SingleLineFittedText(
                    text = state.meta,
                    style = RespireTextStyles.data,
                    color = colors.inkMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    minFontSize = 8.sp,
                )
                Spacer(Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    WindStepLabels.forEach { label ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.height(22.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                StepBead(state = if (state.done) StepBeadState.Done else StepBeadState.Later)
                            }
                            Text(
                                text = label,
                                style = RespireTextStyles.bodyMedium,
                                color = colors.ink,
                                modifier = Modifier.weight(1f),
                            )
                        }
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
                state = HydrationUi(
                    totalMl = 1400,
                    totalText = formatVolume(1400),
                    goalText = "of\u00A0${formatVolume(2000)}",
                    fillFraction = 0.7f,
                ),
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
            BreathingBandCard(state = BreathingUi(), onOpen = {}, onAdjust = {})
            WindDownCard(state = WindDownUi(meta = "21:30", done = false), onOpen = {}, onAdjust = {})
        }
    }
}
