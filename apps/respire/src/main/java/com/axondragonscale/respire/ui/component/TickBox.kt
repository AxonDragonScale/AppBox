package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** 48dp touch target around a 26px 8px-radius tick box. */
@Composable
fun TickBox(
    modifier: Modifier = Modifier,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    contentDescription: String? = null,
    muted: Boolean = !enabled,
) {
    val colors = MaterialTheme.respire

    Box(
        modifier = modifier
            .size(48.dp)
            .alpha(if (muted) 0.38f else 1f)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            )
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape8)
                .background(if (checked) colors.breath else androidx.compose.ui.graphics.Color.Transparent)
                .border(
                    width = 1.5.dp,
                    color = if (checked) colors.breath else colors.ruleStrong,
                    shape = RoundedCornerShape8,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = RespireIcons.Check,
                    contentDescription = null,
                    tint = colors.ground,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

private val RoundedCornerShape8 = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TickBoxPreview() {
    RespireTheme {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            TickBox(checked = false, onCheckedChange = {}, contentDescription = "Dim the lights")
            TickBox(checked = true, onCheckedChange = {}, contentDescription = "Dim the lights")
        }
    }
}
