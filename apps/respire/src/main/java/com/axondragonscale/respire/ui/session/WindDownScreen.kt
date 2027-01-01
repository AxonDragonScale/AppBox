package com.axondragonscale.respire.ui.session

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axondragonscale.respire.model.PoseKind
import com.axondragonscale.respire.ui.component.Lamp
import com.axondragonscale.respire.ui.component.LampSize
import com.axondragonscale.respire.ui.component.Lantern
import com.axondragonscale.respire.ui.component.LanternPhase
import com.axondragonscale.respire.ui.component.PoseFigure
import com.axondragonscale.respire.ui.component.PrimaryButton
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.SessionHeader
import com.axondragonscale.respire.ui.component.ShelfCard
import com.axondragonscale.respire.ui.component.StepBead
import com.axondragonscale.respire.ui.component.StepBeadState
import com.axondragonscale.respire.ui.component.TickBox
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import org.koin.androidx.compose.koinViewModel

@Composable
fun WindDownScreen(
    modifier: Modifier = Modifier,
    onExit: () -> Unit = {},
) {
    val viewModel: WindDownVM = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val reducedMotion = rememberReducedMotion()

    SessionFeedbackEffect(viewModel.feedback)
    LaunchedEffect(viewModel) {
        viewModel.uiEffect.collect { effect ->
            if (effect is WindDownUiEffect.Exit) onExit()
        }
    }
    BackHandler {
        if (uiState.closing != null) {
            viewModel.onEvent(WindDownUiEvent.Done)
        } else {
            onExit()
        }
    }

    WindDownScreen(
        modifier = modifier,
        uiState = uiState,
        reducedMotion = reducedMotion,
        onSkip = { viewModel.onEvent(WindDownUiEvent.Skip) },
        onPrimary = { viewModel.onEvent(WindDownUiEvent.Primary) },
        onToggleLights = { viewModel.onEvent(WindDownUiEvent.SetLightsTicked(it)) },
        onNotTonight = onExit,
        onDone = { viewModel.onEvent(WindDownUiEvent.Done) },
    )
}

private enum class StepDisplay { Done, Current, Later, Skipped }

@Composable
private fun WindDownScreen(
    modifier: Modifier = Modifier,
    uiState: WindDownUiState,
    reducedMotion: Boolean,
    onSkip: () -> Unit,
    onPrimary: () -> Unit,
    onToggleLights: (Boolean) -> Unit,
    onNotTonight: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val closing = uiState.closing

    val headerSupport = when (closing) {
        WindClosing.Complete -> "That's all for tonight."
        WindClosing.Partial -> "Recorded for tonight."
        null -> "Three steps. Skip any of them."
    }
    val primaryLabel = when {
        closing != null -> "Done"
        uiState.step == WindStep.Breathe -> "Start Neck and shoulders"
        uiState.step == WindStep.Neck -> "Continue to Dim the lights"
        else -> "Done"
    }

    SessionScaffold(
        modifier = modifier,
        topRight = if (closing == null) {
            {
                QuietTextAction(label = "Not tonight", onClick = onNotTonight)
            }
        } else {
            null
        },
        header = {
            SessionHeader(
                eyebrow = uiState.timeLabel,
                title = "Wind-down",
                support = headerSupport,
            )
        },
        actions = {
            if (closing == null) {
                QuietTextAction(
                    label = "Skip this step",
                    onClick = onSkip,
                    modifier = Modifier.fillMaxWidth(),
                )
                PrimaryButton(label = primaryLabel, onClick = onPrimary)
            } else {
                QuietButton(label = "Done", onClick = onDone)
            }
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WindStepsCard(
                uiState = uiState,
                onToggleLights = onToggleLights,
            )
            when {
                closing != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Lamp(dim = true, size = LampSize.Figure)
                    }
                    if (closing == WindClosing.Complete) {
                        Text(
                            text = "Recorded for tonight.",
                            style = RespireTextStyles.meta,
                            color = colors.inkMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                uiState.step == WindStep.Breathe -> {
                    BreatheStage(uiState = uiState, reducedMotion = reducedMotion)
                }
                uiState.step == WindStep.Neck -> {
                    NeckStage(uiState = uiState)
                }
                uiState.step == WindStep.Lights -> {
                    LightsStage()
                }
            }
        }
    }
}

@Composable
private fun WindStepsCard(
    uiState: WindDownUiState,
    onToggleLights: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.respire
    val closing = uiState.closing
    val breatheDisplay = when {
        closing != null -> if (uiState.breatheDone) StepDisplay.Done else StepDisplay.Skipped
        uiState.step == WindStep.Breathe -> StepDisplay.Current
        uiState.step == WindStep.Neck || uiState.step == WindStep.Lights ->
            if (uiState.breatheDone) StepDisplay.Done else StepDisplay.Skipped
        else -> StepDisplay.Later
    }
    val neckDisplay = when {
        closing != null -> if (uiState.neckDone) StepDisplay.Done else StepDisplay.Skipped
        uiState.step == WindStep.Breathe -> StepDisplay.Later
        uiState.step == WindStep.Neck -> StepDisplay.Current
        uiState.step == WindStep.Lights ->
            if (uiState.neckDone) StepDisplay.Done else StepDisplay.Skipped
        else -> StepDisplay.Later
    }
    val lightsDisplay = when {
        closing != null -> if (uiState.lightsDone) StepDisplay.Done else StepDisplay.Skipped
        uiState.step == WindStep.Lights -> StepDisplay.Current
        else -> StepDisplay.Later
    }

    ShelfCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            WindStepRow(
                title = "Breathe",
                detail = "${uiState.techniqueLabel} · 2 min",
                display = breatheDisplay,
            )
            HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
            WindStepRow(
                title = "Neck and shoulders",
                detail = "30 s · body reset routine",
                display = neckDisplay,
            )
            HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
            WindStepRow(
                title = "Dim the lights",
                detail = when {
                    closing != null -> if (uiState.lightsDone) "Done" else "Skipped"
                    else -> null
                },
                display = lightsDisplay,
                showStatus = false,
                showTickBox = uiState.step == WindStep.Lights || closing != null,
                ticked = if (closing != null) uiState.lightsDone else uiState.lightsTicked,
                tickEnabled = closing == null && uiState.step == WindStep.Lights,
                onToggleTick = onToggleLights,
            )
        }
    }
}

@Composable
private fun WindStepRow(
    title: String,
    detail: String?,
    display: StepDisplay,
    showStatus: Boolean = true,
    showTickBox: Boolean = false,
    ticked: Boolean = false,
    tickEnabled: Boolean = false,
    onToggleTick: (Boolean) -> Unit = {},
) {
    val colors = MaterialTheme.respire
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepBead(
            state = when (display) {
                StepDisplay.Done -> StepBeadState.Done
                StepDisplay.Current -> StepBeadState.Current
                StepDisplay.Later, StepDisplay.Skipped -> StepBeadState.Later
            },
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            Text(text = title, style = RespireTextStyles.bodyMedium, color = colors.ink)
            if (detail != null) {
                Text(text = detail, style = RespireTextStyles.micro, color = colors.inkMuted)
            }
        }
        if (showTickBox) {
            Box(
                modifier = Modifier.width(48.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                TickBox(
                    checked = ticked,
                    onCheckedChange = onToggleTick,
                    enabled = tickEnabled,
                    contentDescription = "Dim the lights",
                )
            }
        } else if (showStatus) {
            Box(
                modifier = Modifier.width(48.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                WindStatusLabel(display)
            }
        }
    }
}

@Composable
private fun WindStatusLabel(display: StepDisplay) {
    val colors = MaterialTheme.respire
    val label = when (display) {
        StepDisplay.Done -> "Done"
        StepDisplay.Current -> "Now"
        StepDisplay.Later -> "Later"
        StepDisplay.Skipped -> "Skipped"
    }
    val color = when (display) {
        StepDisplay.Current -> colors.breath
        StepDisplay.Done, StepDisplay.Later, StepDisplay.Skipped -> colors.inkMuted
    }
    Text(
        text = label,
        style = RespireTextStyles.meta.copy(fontWeight = FontWeight.SemiBold),
        color = color,
        textAlign = TextAlign.End,
    )
}

@Composable
private fun BreatheStage(
    uiState: WindDownUiState,
    reducedMotion: Boolean,
) {
    val colors = MaterialTheme.respire
    val targetScale = when (uiState.breatheLanternPhase) {
        LanternPhase.Inhale -> 1.2f
        LanternPhase.Hold -> 1f
        LanternPhase.Exhale -> 0.8f
    }
    val animationMillis = uiState.breathePhaseSeconds?.let { (it * 1000).toInt().coerceIn(250, 8000) } ?: 600
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (reducedMotion) snap() else tween(animationMillis, easing = FastOutSlowInEasing),
        label = "windDownLantern",
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(252.dp),
            contentAlignment = Alignment.Center,
        ) {
            Lantern(
                phase = LanternPhase.Hold,
                modifier = Modifier
                    .size(240.dp, 252.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = uiState.breathePhaseLabel, style = RespireTextStyles.masthead, color = colors.ink)
            if (uiState.breathePhaseSecondsLabel != null) {
                Spacer(Modifier.size(4.dp))
                Text(
                    text = "· ${uiState.breathePhaseSecondsLabel} s",
                    style = RespireTextStyles.data,
                    color = colors.inkMuted,
                )
            }
        }
        Text(
            text = formatTimer(uiState.breatheRemainingSeconds),
            style = RespireTextStyles.timer,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = uiState.breatheFolio,
            style = RespireTextStyles.data,
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun NeckStage(uiState: WindDownUiState) {
    val colors = MaterialTheme.respire
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(184.dp),
            contentAlignment = Alignment.Center,
        ) {
            PoseFigure(pose = PoseKind.Neck)
        }
        Text(
            text = "Slow side tilt, shoulders drop.",
            style = RespireTextStyles.body,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = formatTimer(uiState.neckSecondsRemaining),
            style = RespireTextStyles.timer,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "Step ${uiState.neckSubStep + 1} of 2 · 30 s",
            style = RespireTextStyles.data,
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LightsStage() {
    val colors = MaterialTheme.respire
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp),
            contentAlignment = Alignment.Center,
        ) {
            Lamp(dim = false, size = LampSize.Figure)
        }
        Text(
            text = "Turn on the phone's warm light or bedtime mode and lower the room lights.",
            style = RespireTextStyles.body,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "Then tick Dim the lights above.",
            style = RespireTextStyles.micro,
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun QuietTextAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.respire.inkMuted,
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(PillShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = RespireTextStyles.bodyMedium, color = color)
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WindDownScreenPreview() {
    RespireTheme {
        WindDownScreen(
            uiState = WindDownUiState(
                step = WindStep.Breathe,
                breathePhaseLabel = "Inhale",
                breathePhaseSecondsLabel = "4",
                breathePhaseSeconds = 4.0,
                breatheLanternPhase = LanternPhase.Inhale,
                breatheRemainingSeconds = 101,
                breatheFolio = "1:41 left · cycle 2 of 6",
            ),
            reducedMotion = true,
            onSkip = {},
            onPrimary = {},
            onToggleLights = {},
            onNotTonight = {},
            onDone = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun WindDownScreenNeckPreview() {
    RespireTheme {
        WindDownScreen(
            uiState = WindDownUiState(
                step = WindStep.Neck,
                breatheDone = true,
                neckSubStep = 0,
                neckSecondsRemaining = 15,
            ),
            reducedMotion = true,
            onSkip = {},
            onPrimary = {},
            onToggleLights = {},
            onNotTonight = {},
            onDone = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun WindDownScreenLightsPreview() {
    RespireTheme {
        WindDownScreen(
            uiState = WindDownUiState(
                step = WindStep.Lights,
                breatheDone = true,
                neckDone = true,
                lightsTicked = false,
            ),
            reducedMotion = true,
            onSkip = {},
            onPrimary = {},
            onToggleLights = {},
            onNotTonight = {},
            onDone = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WindDownScreenCompletePreview() {
    RespireTheme {
        WindDownScreen(
            uiState = WindDownUiState(
                step = WindStep.Lights,
                closing = WindClosing.Complete,
                breatheDone = true,
                neckDone = true,
                lightsDone = true,
                lightsTicked = true,
            ),
            reducedMotion = true,
            onSkip = {},
            onPrimary = {},
            onToggleLights = {},
            onNotTonight = {},
            onDone = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun WindDownScreenPartialPreview() {
    RespireTheme {
        WindDownScreen(
            uiState = WindDownUiState(
                step = WindStep.Lights,
                closing = WindClosing.Partial,
                breatheDone = true,
                neckDone = true,
                lightsSkipped = true,
                lightsTicked = false,
            ),
            reducedMotion = true,
            onSkip = {},
            onPrimary = {},
            onToggleLights = {},
            onNotTonight = {},
            onDone = {},
        )
    }
}
