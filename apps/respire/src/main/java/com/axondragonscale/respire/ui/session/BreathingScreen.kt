package com.axondragonscale.respire.ui.session

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.PowerManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axondragonscale.respire.ui.component.Lantern
import com.axondragonscale.respire.ui.component.LanternPhase
import com.axondragonscale.respire.ui.component.PrimaryButton
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.SessionExit
import com.axondragonscale.respire.ui.component.SessionHeader
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import org.koin.androidx.compose.koinViewModel

@Composable
fun BreathingScreen(
    modifier: Modifier = Modifier,
    onExit: () -> Unit = {},
) {
    val viewModel: BreathingVM = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reducedMotion = rememberReducedMotion()

    SessionFeedbackEffect(viewModel.feedback)

    LaunchedEffect(viewModel) {
        viewModel.uiEffect.collect { effect ->
            if (effect is BreathingUiEffect.Exit) onExit()
        }
    }

    var screenOff by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val appContext = context.applicationContext
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> screenOff = true
                    Intent.ACTION_SCREEN_ON -> screenOff = false
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(appContext, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { appContext.unregisterReceiver(receiver) }
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val powerManager = context.getSystemService(PowerManager::class.java)
                val interactive = powerManager?.isInteractive ?: true
                if (!screenOff && interactive) {
                    viewModel.onEvent(BreathingUiEvent.Pause)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    BackHandler {
        if (uiState.status == BreathingStatus.Complete || uiState.status == BreathingStatus.Ended) {
            viewModel.onEvent(BreathingUiEvent.Done)
        } else {
            viewModel.onEvent(BreathingUiEvent.Cancel)
        }
    }

    BreathingScreen(
        modifier = modifier,
        uiState = uiState,
        reducedMotion = reducedMotion,
        onPause = { viewModel.onEvent(BreathingUiEvent.Pause) },
        onResume = { viewModel.onEvent(BreathingUiEvent.Resume) },
        onEnd = { viewModel.onEvent(BreathingUiEvent.End) },
        onCancel = { viewModel.onEvent(BreathingUiEvent.Cancel) },
        onDone = { viewModel.onEvent(BreathingUiEvent.Done) },
    )
}

@Composable
private fun BreathingScreen(
    modifier: Modifier = Modifier,
    uiState: BreathingUiState,
    reducedMotion: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val loading = uiState.loading
    val showExit = uiState.status == BreathingStatus.Running || uiState.status == BreathingStatus.Paused
    SessionScaffold(
        modifier = modifier,
        exitLabel = if (showExit) "Cancel" else null,
        onExit = onCancel,
        header = {
            if (!loading) {
                SessionHeader(
                    eyebrow = "BREATHING",
                    title = uiState.techniqueLabel,
                    support = uiState.pattern,
                )
            }
        },
        actions = if (loading) {
            null
        } else {
            {
                when (uiState.status) {
                    BreathingStatus.Running -> {
                        QuietButton(label = "End session", onClick = onEnd)
                    }
                    BreathingStatus.Paused -> {
                        PrimaryButton(label = "Resume", onClick = onResume)
                        QuietButton(label = "End session", onClick = onEnd)
                    }
                    BreathingStatus.Complete,
                    BreathingStatus.Ended,
                    -> {
                        QuietButton(label = "Done", onClick = onDone)
                    }
                }
            }
        },
    ) {
        if (!loading) {
            val sizeFraction = lanternSizeFraction(
                phase = uiState.lanternPhase,
                phaseProgress = uiState.phaseProgress,
                reducedMotion = reducedMotion,
            )
            val fontScale = LocalDensity.current.fontScale
            val lanternBoxHeight = when {
                fontScale >= 1.5f -> 160.dp
                fontScale >= 1.3f -> 180.dp
                else -> 252.dp
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(lanternBoxHeight),
                contentAlignment = Alignment.Center,
            ) {
                Lantern(
                    phase = uiState.lanternPhase,
                    sizeProgress = sizeFraction,
                )
            }
            Spacer(Modifier.height(16.dp))
            PhaseRow(label = uiState.phaseLabel, secondsLabel = uiState.phaseSecondsLabel)
            if (uiState.status == BreathingStatus.Running || uiState.status == BreathingStatus.Paused) {
                SessionTimer(
                    seconds = uiState.remainingSeconds,
                    color = if (uiState.status == BreathingStatus.Paused) colors.inkMuted else colors.ink,
                )
            }
            SessionFolio(uiState.folio)
            Spacer(Modifier.height(12.dp))
            if (uiState.hintVisible) {
                Text(
                    text = "Paced by haptics. Screen off is fine.",
                    style = RespireTextStyles.micro,
                    color = colors.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BreathingScreenPreview() {
    RespireTheme {
        BreathingScreen(
            uiState = BreathingUiState(
                status = BreathingStatus.Running,
                phaseLabel = "Inhale",
                phaseSecondsLabel = "4",
                phaseRemainingSeconds = 4.0,
                phaseProgress = 0.25f,
                lanternPhase = LanternPhase.Inhale,
                remainingSeconds = 101,
                folio = "Session remaining · cycle 2 of 6",
            ),
            reducedMotion = true,
            onPause = {},
            onResume = {},
            onEnd = {},
            onCancel = {},
            onDone = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun BreathingScreenPausedPreview() {
    RespireTheme {
        BreathingScreen(
            uiState = BreathingUiState(
                status = BreathingStatus.Paused,
                phaseLabel = "Paused",
                phaseSecondsLabel = null,
                phaseRemainingSeconds = null,
                phaseProgress = 0.5f,
                lanternPhase = LanternPhase.Inhale,
                remainingSeconds = 90,
                folio = "Held for 5 minutes.",
                hintVisible = false,
            ),
            reducedMotion = true,
            onPause = {},
            onResume = {},
            onEnd = {},
            onCancel = {},
            onDone = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun BreathingScreenCompletePreview() {
    RespireTheme {
        BreathingScreen(
            uiState = BreathingUiState(
                status = BreathingStatus.Complete,
                phaseLabel = "Complete",
                phaseSecondsLabel = null,
                phaseRemainingSeconds = null,
                phaseProgress = 0f,
                lanternPhase = LanternPhase.Hold,
                remainingSeconds = 0,
                folio = "2 min · 6 cycles recorded",
                hintVisible = false,
            ),
            reducedMotion = true,
            onPause = {},
            onResume = {},
            onEnd = {},
            onCancel = {},
            onDone = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun BreathingScreenEndedPreview() {
    RespireTheme {
        BreathingScreen(
            uiState = BreathingUiState(
                status = BreathingStatus.Ended,
                phaseLabel = "Ended",
                phaseSecondsLabel = null,
                phaseRemainingSeconds = null,
                phaseProgress = 0f,
                lanternPhase = LanternPhase.Exhale,
                remainingSeconds = 48,
                folio = "1:12 recorded",
                hintVisible = false,
            ),
            reducedMotion = true,
            onPause = {},
            onResume = {},
            onEnd = {},
            onCancel = {},
            onDone = {},
        )
    }
}
