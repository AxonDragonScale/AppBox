package com.axondragonscale.respire.ui.today

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.Spacing
import com.axondragonscale.respire.ui.theme.respire

/**
 * The day's practices. The cards land with the data layer; until then the screen says nothing has
 * been recorded rather than showing a zeroed day.
 */
@Composable
fun TodayScreen(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.ground)
            .statusBarsPadding()
            .padding(horizontal = Dimens.screenPadding),
    ) {
        Spacer(Modifier.height(Spacing.lg))
        Text(text = "Respire", style = RespireTextStyles.display, color = colors.ink)

        Spacer(Modifier.height(Spacing.xl))
        Text(text = "Nothing recorded yet.", style = RespireTextStyles.title, color = colors.ink)
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = "Log a glass of water or finish a break and it lands here.",
            style = RespireTextStyles.body,
            color = colors.inkMuted,
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TodayScreenPreview() {
    RespireTheme {
        TodayScreen()
    }
}
