package com.axondragonscale.respire.ui.session

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.SessionExit
import com.axondragonscale.respire.ui.component.SessionHeader
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import org.koin.androidx.compose.koinViewModel

@Composable
fun EyeBreakScreen(
    modifier: Modifier = Modifier,
    onExit: () -> Unit = {},
) {
    val viewModel: EyeBreakVM = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.uiEffect.collect { effect ->
            if (effect is EyeBreakUiEffect.Exit) onExit()
        }
    }
    BackHandler { viewModel.onEvent(EyeBreakUiEvent.Cancel) }

    EyeBreakScreen(
        modifier = modifier,
        uiState = uiState,
        onFinish = { viewModel.onEvent(EyeBreakUiEvent.Finish) },
        onCancel = { viewModel.onEvent(EyeBreakUiEvent.Cancel) },
    )
}

@Composable
private fun EyeBreakScreen(
    modifier: Modifier = Modifier,
    uiState: EyeBreakUiState,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = MaterialTheme.respire
    SessionScaffold(
        modifier = modifier,
        exitLabel = "Not now",
        onExit = onCancel,
        header = {
            SessionHeader(
                eyebrow = "20 · 20 · 20",
                title = "Eye breaks",
                support = "Look at something 20 feet away for 20 seconds.",
            )
            if (uiState.secondLineEnabled) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Then sit back to arm's length from the screen.",
                    style = RespireTextStyles.body,
                    color = colors.inkMuted,
                )
            }
        },
        actions = {
            QuietButton(label = "Done", onClick = onFinish)
        },
    ) {
        Spacer(Modifier.height(16.dp))
        EyeWindowScene(remainingSeconds = uiState.remainingSeconds)
        Spacer(Modifier.height(28.dp))
        Text(
            text = "Look away",
            style = RespireTextStyles.practiceTitle,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        SessionTimer(seconds = uiState.remainingSeconds, color = colors.ink)
    }
}

@Composable
private fun EyeWindowScene(remainingSeconds: Int) {
    val colors = MaterialTheme.respire
    val shape = RoundedCornerShape(Dimens.radiusCard)
    val panelHeight = if (LocalDensity.current.fontScale >= 1.4f) {
        240.dp
    } else {
        336.dp
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .clip(shape)
            .background(colors.surface)
            .border(Dimens.rule, colors.rule, shape),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val width = size.width
            val height = size.height
            val landHeight = 104.dp.toPx()
            drawRect(
                color = colors.wash,
                topLeft = Offset(0f, height - landHeight),
                size = androidx.compose.ui.geometry.Size(width, landHeight),
            )
            val horizonHeight = 2.dp.toPx()
            drawRect(
                color = colors.inkMuted,
                topLeft = Offset(0f, height - landHeight - horizonHeight),
                size = androidx.compose.ui.geometry.Size(width, horizonHeight),
            )
            val farX = width * (275f / 372f)
            val farY = height * (151f / 336f)
            drawCircle(color = colors.breath, radius = 3.dp.toPx(), center = Offset(farX, farY))

            val beadCount = 20
            val nominalDiameter = 6.dp.toPx()
            val nominalGap = 8.dp.toPx()
            val nominalTotal = beadCount * nominalDiameter + (beadCount - 1) * nominalGap
            val maxTotal = (width - 32.dp.toPx()).coerceAtLeast(1f)
            val factor = (maxTotal / nominalTotal).coerceIn(0f, 1f)
            val beadDiameter = nominalDiameter * factor
            val gap = nominalGap * factor
            val totalWidth = beadCount * beadDiameter + (beadCount - 1) * gap
            val startX = (width - totalWidth) / 2f + beadDiameter / 2f
            val centerY = height - 22.dp.toPx() - beadDiameter / 2f
            val retired = (20 - remainingSeconds.coerceIn(0, 20))
            val stroke = 1.5.dp.toPx() * factor.coerceAtLeast(0.5f)
            repeat(beadCount) { index ->
                val cx = startX + index * (beadDiameter + gap)
                val center = Offset(cx, centerY)
                if (index < retired) {
                    drawCircle(
                        color = colors.ruleStrong,
                        radius = beadDiameter / 2f - stroke / 2f,
                        center = center,
                        style = Stroke(width = stroke),
                    )
                } else {
                    drawCircle(color = colors.breath, radius = beadDiameter / 2f, center = center)
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EyeBreakScreenPreview() {
    RespireTheme {
        EyeBreakScreenPreviewContent(
            uiState = EyeBreakUiState(secondLineEnabled = true, remainingSeconds = 12),
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun EyeBreakScreenNoSecondLinePreview() {
    RespireTheme {
        EyeBreakScreenPreviewContent(
            uiState = EyeBreakUiState(secondLineEnabled = false, remainingSeconds = 20),
        )
    }
}

@Composable
private fun EyeBreakScreenPreviewContent(uiState: EyeBreakUiState) {
    // The pure content composable is private to the screen file; previews call the same body via
    // an inert state holder.
    EyeBreakScreen(
        modifier = Modifier,
        uiState = uiState,
        onFinish = {},
        onCancel = {},
    )
}
