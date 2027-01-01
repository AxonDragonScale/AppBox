package com.axondragonscale.respire.ui.session

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axondragonscale.respire.model.DeskRoutine
import com.axondragonscale.respire.ui.component.PoseFigure
import com.axondragonscale.respire.ui.component.PrimaryButton
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.SessionExit
import com.axondragonscale.respire.ui.component.SessionHeader
import com.axondragonscale.respire.ui.component.StepBead
import com.axondragonscale.respire.ui.component.StepBeadState
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import org.koin.androidx.compose.koinViewModel

@Composable
fun BodyResetScreen(
    modifier: Modifier = Modifier,
    routine: DeskRoutine? = null,
    onExit: () -> Unit = {},
) {
    val viewModel: BodyResetVM = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel, routine) {
        viewModel.onEvent(BodyResetUiEvent.Start(routine))
    }
    LaunchedEffect(viewModel) {
        viewModel.uiEffect.collect { effect ->
            if (effect is BodyResetUiEffect.Exit) onExit()
        }
    }
    SessionFeedbackEffect(viewModel.feedback)
    BackHandler { viewModel.onEvent(BodyResetUiEvent.Cancel) }

    BodyResetScreen(
        modifier = modifier,
        uiState = uiState,
        onBack = { viewModel.onEvent(BodyResetUiEvent.Back) },
        onNext = { viewModel.onEvent(BodyResetUiEvent.Next) },
        onCancel = { viewModel.onEvent(BodyResetUiEvent.Cancel) },
    )
}

@Composable
private fun BodyResetScreen(
    modifier: Modifier = Modifier,
    uiState: BodyResetUiState,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val routine = uiState.routine
    if (routine == null || uiState.status == BodyResetStatus.Loading) {
        SessionScaffold(
            modifier = modifier,
            exitLabel = "Cancel",
            onExit = onCancel,
            header = {
                SessionHeader(eyebrow = "BODY RESET", title = "Body reset", support = null)
            },
            actions = null,
        ) {}
        return
    }

    val step = routine.steps[uiState.stepIndex.coerceIn(0, routine.steps.lastIndex)]
    val isLast = uiState.stepIndex >= routine.steps.lastIndex

    SessionScaffold(
        modifier = modifier,
        exitLabel = "Cancel",
        onExit = onCancel,
        header = {
            SessionHeader(
                eyebrow = "BODY RESET",
                title = routine.label,
                support = step.instruction,
            )
        },
        actions = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuietButton(
                    label = "Back",
                    onClick = onBack,
                    enabled = uiState.stepIndex > 0,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                PrimaryButton(
                    label = if (isLast) "Done" else "Next step",
                    onClick = onNext,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(184.dp),
            contentAlignment = Alignment.Center,
        ) {
            PoseFigure(pose = routine.pose)
        }
        Spacer(Modifier.height(20.dp))
        BeadRail(total = routine.steps.size, currentIndex = uiState.stepIndex)
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Step ${uiState.stepIndex + 1} of ${routine.steps.size}",
            style = RespireTextStyles.data,
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        SessionTimer(seconds = uiState.secondsRemaining, color = colors.ink)
    }
}

@Composable
private fun BeadRail(total: Int, currentIndex: Int) {
    val colors = MaterialTheme.respire
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { index ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(Dimens.rule)
                        .background(colors.rule),
                )
            }
            val state = when {
                index < currentIndex -> StepBeadState.Done
                index == currentIndex -> StepBeadState.Current
                else -> StepBeadState.Later
            }
            StepBead(state = state)
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BodyResetScreenPreview() {
    RespireTheme {
        BodyResetScreen(
            uiState = BodyResetUiState(
                routine = DeskRoutine.WristsAndForearms,
                stepIndex = 1,
                secondsRemaining = 15,
                status = BodyResetStatus.Running,
            ),
            onBack = {},
            onNext = {},
            onCancel = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun BodyResetScreenThreeStepPreview() {
    RespireTheme {
        BodyResetScreen(
            uiState = BodyResetUiState(
                routine = DeskRoutine.JawRelease,
                stepIndex = 0,
                secondsRemaining = 7,
                status = BodyResetStatus.Running,
            ),
            onBack = {},
            onNext = {},
            onCancel = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BodyResetScreenLastStepPreview() {
    RespireTheme {
        BodyResetScreen(
            uiState = BodyResetUiState(
                routine = DeskRoutine.StandAndMove,
                stepIndex = 2,
                secondsRemaining = 20,
                status = BodyResetStatus.Running,
            ),
            onBack = {},
            onNext = {},
            onCancel = {},
        )
    }
}
