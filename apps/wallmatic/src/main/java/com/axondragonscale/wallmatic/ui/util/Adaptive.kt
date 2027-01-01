package com.axondragonscale.wallmatic.ui.util

import androidx.compose.ui.unit.Dp
import com.axondragonscale.wallmatic.ui.theme.Dimens

/**
 * Created by Ronak Harkhani on 12/11/26
 */

/** Widens a grid past its preferred column count when the extra width can hold more tiles. */
fun adaptiveGridColumns(
    preferred: Int,
    availableWidth: Dp,
    minTileWidth: Dp = Dimens.minGridTileWidth,
): Int {
    val fitting = (availableWidth.value / minTileWidth.value).toInt()
    return maxOf(preferred, fitting, 1).coerceAtMost(8)
}
