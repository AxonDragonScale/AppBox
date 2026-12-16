package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

private val GUIDE_SIZE = 280.dp

/** The still core: the mark onboarding shows before any session breathes with it. */
val StillCore = 128.dp

/**
 * One circle that grows and shrinks with the phase — the only continuous motion in the app. The
 * sessions will drive [coreSize] from the phase; the welcome step shows the still mark.
 */
@Composable
fun BreathGuide(
    modifier: Modifier = Modifier,
    coreSize: Dp = StillCore,
) {
    val colors = MaterialTheme.respire

    Box(
        modifier = modifier
            .size(GUIDE_SIZE)
            .clip(CircleShape)
            .background(colors.breathSoft),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(coreSize)
                .clip(CircleShape)
                .background(colors.breath),
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BreathGuidePreview() {
    RespireTheme {
        BreathGuide()
    }
}
