package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

enum class Tab(val label: String) {
    Now("Now"),
    History("History"),
    Settings("Settings"),
}

/** Bottom nav on Ground: hairline top rule, plain labels and a 24×3 Breath underline on the active tab. */
@Composable
fun NavBar(
    modifier: Modifier = Modifier,
    selected: Tab,
    onSelect: (Tab) -> Unit,
) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.ground)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.navHeight)
                .padding(horizontal = 12.dp),
        ) {
            Tab.entries.forEach { tab ->
                val active = tab == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(role = Role.Tab) { onSelect(tab) }
                        .semantics { this.selected = active },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = tab.label,
                        style = RespireTextStyles.metaMedium,
                        color = if (active) colors.ink else colors.inkMuted,
                    )
                    Box(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(Dimens.activeRule)
                            .clip(PillShape)
                            .background(if (active) colors.breath else Color.Transparent),
                    )
                }
            }
        }
    }
}

/** Kept name for callers of the v1 tab bar; same component as [NavBar]. */
@Composable
fun RespireTabBar(
    modifier: Modifier = Modifier,
    selected: Tab,
    onSelect: (Tab) -> Unit,
) = NavBar(modifier = modifier, selected = selected, onSelect = onSelect)

@Preview(showBackground = true, widthDp = 412)
@Preview(showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NavBarPreview() {
    RespireTheme {
        NavBar(selected = Tab.Now, onSelect = {})
    }
}
