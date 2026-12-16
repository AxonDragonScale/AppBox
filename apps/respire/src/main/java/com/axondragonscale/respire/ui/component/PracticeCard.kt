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

/**
 * One practice on Today: its name, what is done against what is due, the next one, and the fill.
 * The count turns to Breath once the day's due slots are answered.
 */
@Composable
fun PracticeCard(
    modifier: Modifier = Modifier,
    title: String,
    count: String,
    meta: String,
    progress: Float,
    done: Boolean,
) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = RespireTextStyles.title,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = count,
                style = RespireTextStyles.micro,
                color = if (done) colors.breath else colors.inkMuted,
            )
        }
        Text(text = meta, style = RespireTextStyles.micro, color = colors.inkMuted)
        PaceBar(progress = progress)
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PracticeCardPreview() {
    RespireTheme {
        PracticeCard(
            title = "Eye breaks",
            count = "3 of 6",
            meta = "Next 14:20 · look 20 feet away for 20 seconds",
            progress = 0.5f,
            done = false,
            modifier = Modifier.padding(16.dp),
        )
    }
}
