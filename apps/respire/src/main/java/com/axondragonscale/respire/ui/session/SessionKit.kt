package com.axondragonscale.respire.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.respire

/** Phase word with its atomic `· x s` countdown; the countdown wraps as a unit to the next line. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PhaseRow(
    label: String,
    secondsLabel: String?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.respire
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = RespireTextStyles.masthead, color = colors.ink)
        if (secondsLabel != null) {
            Text(
                text = "· $secondsLabel s",
                style = RespireTextStyles.data,
                color = colors.inkMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** One-line session countdown that shrinks to fit rather than clipping at large type scales. */
@Composable
internal fun SessionTimer(
    seconds: Int,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.respire.ink,
) {
    Text(
        text = formatTimer(seconds),
        style = RespireTextStyles.timer,
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(
            minFontSize = 28.sp,
            maxFontSize = RespireTextStyles.timer.fontSize,
            stepSize = 1.sp,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Muted one-line session folio such as `Session remaining · cycle 1 of 6`. */
@Composable
internal fun SessionFolio(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = RespireTextStyles.data,
        color = MaterialTheme.respire.inkMuted,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(
            minFontSize = 10.sp,
            maxFontSize = RespireTextStyles.data.fontSize,
            stepSize = 0.5.sp,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}
