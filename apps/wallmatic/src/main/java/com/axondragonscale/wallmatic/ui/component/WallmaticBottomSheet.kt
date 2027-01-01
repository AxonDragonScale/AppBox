package com.axondragonscale.wallmatic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.axondragonscale.wallmatic.ui.theme.Dimens
import com.axondragonscale.wallmatic.ui.theme.wallmatic

/**
 * Created by Ronak Harkhani on 12/11/26
 */

/**
 * Square paper sheet anchored above the navigation/IME insets. Content is capped to the space
 * available and [maxHeight], so callers with long content must make it scrollable.
 */
@Composable
fun WallmaticBottomSheet(
    modifier: Modifier = Modifier,
    maxHeight: Dp? = null,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    WallmaticOverlay(onDismiss = onDismiss) {
        BoxWithConstraints(
            modifier = modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val availableHeight = this.maxHeight
            val bound = maxHeight?.let { minOf(it, availableHeight) } ?: availableHeight
            Column(
                modifier = Modifier
                    .widthIn(max = Dimens.maxSheetWidth)
                    .fillMaxWidth()
                    .heightIn(max = bound)
                    .background(MaterialTheme.wallmatic.paper)
                    .border(1.dp, MaterialTheme.wallmatic.ink)
                    .padding(
                        start = Dimens.screenPadding,
                        top = 16.dp,
                        end = Dimens.screenPadding,
                        bottom = 24.dp,
                    ),
                content = content,
            )
        }
    }
}

/** Drag mark at the sheet's top edge; drag down past the threshold to dismiss. */
@Composable
fun SheetDragHandle(
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
            .pointerInput(onDismiss) {
                var dragged = 0f
                var dismissed = false
                detectVerticalDragGestures(
                    onDragStart = {
                        dragged = 0f
                        dismissed = false
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        if (onDismiss != null && !dismissed) {
                            dragged += dragAmount
                            if (dragged > 48.dp.toPx()) {
                                dismissed = true
                                onDismiss.invoke()
                            }
                        }
                    },
                    onDragEnd = { dragged = 0f },
                    onDragCancel = { dragged = 0f },
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .size(width = 32.dp, height = 4.dp)
                .background(MaterialTheme.wallmatic.ink)
        )
    }
}
