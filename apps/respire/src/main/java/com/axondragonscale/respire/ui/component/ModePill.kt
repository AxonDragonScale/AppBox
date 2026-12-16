package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** The header's mode and next-reminder line: the app is never silent about what it is doing. */
@Composable
fun ModePill(
    modifier: Modifier = Modifier,
    text: String,
) {
    val colors = MaterialTheme.respire

    Box(
        modifier = modifier
            .clip(PillShape)
            .background(colors.ground)
            .border(Dimens.rule, colors.rule, PillShape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(text = text, style = RespireTextStyles.microStrong, color = colors.inkMuted)
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ModePillPreview() {
    RespireTheme {
        ModePill(text = "Work · next 14:20")
    }
}
