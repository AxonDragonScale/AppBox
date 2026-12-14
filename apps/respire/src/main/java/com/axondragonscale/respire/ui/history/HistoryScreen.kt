package com.axondragonscale.respire.ui.history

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

@Composable
fun HistoryScreen(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.ground)
            .statusBarsPadding()
            .padding(horizontal = Dimens.screenPadding),
    ) {
        Spacer(Modifier.height(Spacing.lg))
        Text(text = "History", style = RespireTextStyles.display, color = colors.ink)
        Spacer(Modifier.height(Spacing.xs))
        Text(text = "Your days, not a score.", style = RespireTextStyles.body, color = colors.inkMuted)

        Spacer(Modifier.height(Spacing.xl))
        Text(text = "Nothing recorded yet.", style = RespireTextStyles.title, color = colors.ink)
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = "Your days will appear here once you log water or finish a break.",
            style = RespireTextStyles.body,
            color = colors.inkMuted,
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HistoryScreenPreview() {
    RespireTheme {
        HistoryScreen()
    }
}
