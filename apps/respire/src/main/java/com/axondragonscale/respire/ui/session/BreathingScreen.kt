package com.axondragonscale.respire.ui.session

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.PowerManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.graphicsLayer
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
            viewModel.onEvent(BreathingUiEvent.End)
        }
    }

    BreathingScreen(
        modifier = modifier,
        uiState = uiState,
        reducedMotion = reducedMotion,
        onPause = { viewModel.onEvent(BreathingUiEvent.Pause) },
        onResume = { viewModel.onEvent(BreathingUiEvent.Resume) },
        onEnd = { viewModel.onEvent(BreathingUiEvent.End) },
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
    onDone: () -> Unit,
) {
    val colors = MaterialTheme.respire
    SessionScaffold(
        modifier = modifier,
        header = {
            SessionHeader(
                eyebrow = "BREATHING",
                title = uiState.techniqueLabel,
                support = uiState.pattern,
            )
        },
        actions = {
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
        },
    ) {
        val targetScale = when (uiState.lanternPhase) {
            LanternPhase.Inhale -> 1.2f
            LanternPhase.Hold -> 1f
            LanternPhase.Exhale -> 0.8f
        }
        val animationMillis = if (uiState.status == BreathingStatus.Running && uiState.phaseSeconds != null) {
            (uiState.phaseSeconds * 1000).toInt().coerceIn(250, 8000)
        } else {
            260
        }
        val scale by animateFloatAsState(
            targetValue = targetScale,
            animationSpec = if (reducedMotion) snap() else tween(animationMillis, easing = FastOutSlowInEasing),
            label = "lanternScale",
        )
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
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = uiState.phaseLabel,
                style = RespireTextStyles.masthead,
                color = colors.ink,
            )
            if (uiState.phaseSecondsLabel != null) {
                Spacer(Modifier.size(4.dp))
                Text(
                    text = "· ${uiState.phaseSecondsLabel} s",
                    style = RespireTextStyles.data,
                    color = colors.inkMuted,
                )
            }
        }
        if (uiState.status == BreathingStatus.Running || uiState.status == BreathingStatus.Paused) {
            Text(
                text = formatTimer(uiState.remainingSeconds),
                style = RespireTextStyles.timer,
                color = if (uiState.status == BreathingStatus.Paused) colors.inkMuted else colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            text = uiState.folio,
            style = RespireTextStyles.data,
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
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
                phaseSeconds = 4.0,
                lanternPhase = LanternPhase.Inhale,
                remainingSeconds = 101,
                folio = "1:41 left · cycle 2 of 6",
            ),
            reducedMotion = true,
            onPause = {},
            onResume = {},
            onEnd = {},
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
                phaseSeconds = null,
                lanternPhase = LanternPhase.Hold,
                remainingSeconds = 90,
                folio = "Held for 5 minutes.",
                hintVisible = false,
            ),
            reducedMotion = true,
            onPause = {},
            onResume = {},
            onEnd = {},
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
                phaseSeconds = null,
                lanternPhase = LanternPhase.Hold,
                remainingSeconds = 0,
                folio = "2 min · 6 cycles recorded",
                hintVisible = false,
            ),
            reducedMotion = true,
            onPause = {},
            onResume = {},
            onEnd = {},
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
                phaseSeconds = null,
                lanternPhase = LanternPhase.Exhale,
                remainingSeconds = 48,
                folio = "1:12 recorded",
                hintVisible = false,
            ),
            reducedMotion = true,
            onPause = {},
            onResume = {},
            onEnd = {},
            onDone = {},
        )
    }
}
