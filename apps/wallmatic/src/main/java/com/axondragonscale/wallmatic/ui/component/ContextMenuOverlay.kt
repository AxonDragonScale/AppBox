package com.axondragonscale.wallmatic.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Created by Ronak Harkhani on 12/11/26
 */

/** Scrim plus a square context menu, for actions that do not need a preview plate. */
@Composable
fun ContextMenuOverlay(
    modifier: Modifier = Modifier,
    items: List<ContextMenuItem>,
    onDismiss: () -> Unit,
) {
    val menuWidth = if (LocalDensity.current.fontScale > 1.3f) 220.dp else 140.dp
    WallmaticOverlay(onDismiss = onDismiss) {
        ContextMenu(
            modifier = modifier
                .align(Alignment.Center)
                .padding(24.dp)
                .width(menuWidth),
            items = items,
        )
    }
}
