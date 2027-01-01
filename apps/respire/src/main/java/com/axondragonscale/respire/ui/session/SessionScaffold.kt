package com.axondragonscale.respire.ui.session

import android.content.Context
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.axondragonscale.commons.catching
import com.axondragonscale.commons.getOrDefault
import com.axondragonscale.respire.ui.component.SessionExit
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.coroutines.flow.Flow

/** Session haptic cues emitted by the session ViewModels. */
enum class SessionFeedback { Tick, Confirm }

/**
 * Shared full-screen session shell: top-left header block, a scrollable stage centred between the
 * header and pinned action bar, and optional top-right quiet exit.
 */
@Composable
internal fun SessionScaffold(
    modifier: Modifier = Modifier,
    exitLabel: String? = null,
    onExit: (() -> Unit)? = null,
    header: @Composable ColumnScope.() -> Unit,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.respire
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val topAir = 20.dp
    val bottomAir = 12.dp
    var headerHeight by remember { mutableStateOf(0.dp) }
    val textMeasurer = rememberTextMeasurer()
    val exitReserve: Dp = remember(exitLabel, density, textMeasurer) {
        if (exitLabel != null) {
            val measured = textMeasurer.measure(
                text = AnnotatedString(exitLabel),
                style = RespireTextStyles.bodyMedium,
            )
            with(density) { measured.size.width.toDp() } + 16.dp
        } else {
            0.dp
        }
    }

    Box(modifier = modifier.fillMaxSize().background(colors.ground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                val stageMinHeight = (maxHeight - headerHeight - topAir - bottomAir).coerceAtLeast(0.dp)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = Dimens.screenPadding),
                ) {
                    Spacer(Modifier.height(topAir))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = exitReserve)
                            .onSizeChanged { headerHeight = with(density) { it.height.toDp() } },
                    ) {
                        Column(modifier = Modifier.weight(1f), content = header)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = stageMinHeight),
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        content = content,
                    )
                    Spacer(Modifier.height(bottomAir))
                }
            }
            if (actions != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.ground)
                        .navigationBarsPadding(),
                ) {
                    HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        content = actions,
                    )
                }
            }
        }
        if (exitLabel != null && onExit != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .background(colors.ground)
                    .padding(top = 8.dp, end = 8.dp),
            ) {
                SessionExit(label = exitLabel, onClick = onExit)
            }
        }
    }
}

/** Plays one haptic tick per feedback event while the session screen is composed. */
@Composable
internal fun SessionFeedbackEffect(feedback: Flow<SessionFeedback>) {
    val view = LocalView.current
    LaunchedEffect(feedback) {
        feedback.collect { event ->
            val constant = when (event) {
                SessionFeedback.Tick -> HapticFeedbackConstants.CLOCK_TICK
                SessionFeedback.Confirm -> HapticFeedbackConstants.CONFIRM
            }
            view.performHapticFeedback(constant)
        }
    }
}

@Composable
internal fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    var scale by remember { mutableFloatStateOf(readAnimatorScale(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        scale = readAnimatorScale(context)
    }
    return scale == 0f
}

private fun readAnimatorScale(context: Context): Float =
    context.catching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)

/** "2:00", "0:07"; "1:02:03" once an hour is reached. */
internal fun formatTimer(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    if (safe >= 3600) {
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }
    return "${safe / 60}:${(safe % 60).toString().padStart(2, '0')}"
}
