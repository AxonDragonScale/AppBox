package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** Today's water: total against goal, the fill, and the one-tap amounts. */
@Composable
fun HydrationCard(
    modifier: Modifier = Modifier,
    total: String,
    goal: String,
    progress: Float,
    quickAdds: List<Int>,
    onQuickAdd: (Int) -> Unit,
) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Hydration", style = RespireTextStyles.title, color = colors.ink)
                Text(text = total, style = RespireTextStyles.display, color = colors.ink)
            }
            Text(text = goal, style = RespireTextStyles.micro, color = colors.inkMuted)
        }
        PaceBar(progress = progress)
        QuickAdd(amounts = quickAdds, onAdd = onQuickAdd)
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HydrationCardPreview() {
    RespireTheme {
        HydrationCard(
            total = "1.4 L",
            goal = "Goal 2.0 L",
            progress = 0.7f,
            quickAdds = listOf(250, 500, 750),
            onQuickAdd = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
