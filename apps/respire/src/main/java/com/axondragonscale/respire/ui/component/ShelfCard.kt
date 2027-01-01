package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** The flat card planes: Surface default, Wash dusk, BreathSoft breathing band. */
enum class ShelfTone { Surface, Wash, Breath }

/** Shared flat card: 28px corners, 1px Rule border, 16px padding, no shadow. */
@Composable
fun ShelfCard(
    modifier: Modifier = Modifier,
    tone: ShelfTone = ShelfTone.Surface,
    onClick: (() -> Unit)? = null,
    role: Role? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.respire
    val shape = MaterialTheme.shapes.medium
    val fill = when (tone) {
        ShelfTone.Surface -> colors.surface
        ShelfTone.Wash -> colors.wash
        ShelfTone.Breath -> colors.breathSoft
    }
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(fill)
        .border(Dimens.rule, colors.rule, shape)
    val interactive = if (onClick != null) {
        base.clickable(onClickLabel = onClickLabel, role = role, onClick = onClick)
    } else {
        base
    }

    Column(
        modifier = interactive.padding(16.dp),
        content = content,
    )
}

@Preview(showBackground = true, widthDp = 412)
@Preview(showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ShelfCardPreview() {
    RespireTheme {
        ShelfCard(modifier = Modifier.padding(20.dp)) {
            androidx.compose.material3.Text(
                text = "Shelf card",
                style = com.axondragonscale.respire.ui.theme.RespireTextStyles.practiceTitle,
                color = MaterialTheme.respire.ink,
            )
        }
    }
}
