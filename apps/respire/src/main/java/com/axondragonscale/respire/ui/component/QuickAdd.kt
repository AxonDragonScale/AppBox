package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** The amount buttons water is logged with: one tap each, equal widths. */
@Composable
fun QuickAdd(
    modifier: Modifier = Modifier,
    amounts: List<Int>,
    onAdd: (Int) -> Unit,
) {
    val colors = MaterialTheme.respire

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        amounts.forEach { amount ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(Dimens.touchTarget)
                    .clip(PillShape)
                    .background(colors.surface)
                    .border(Dimens.rule, colors.rule, PillShape)
                    .clickable { onAdd(amount) },
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "$amount ml", style = RespireTextStyles.bodyStrong, color = colors.ink)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun QuickAddPreview() {
    RespireTheme {
        QuickAdd(amounts = listOf(250, 500, 750), onAdd = {}, modifier = Modifier.padding(16.dp))
    }
}
