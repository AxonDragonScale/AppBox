package com.axondragonscale.wallmatic.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.transformations
import com.axondragonscale.wallmatic.core.WallpaperCropTransformation
import com.axondragonscale.wallmatic.model.WallpaperCrop

/**
 * Created by Ronak Harkhani on 11/13/26
 */

/**
 * The Coil model for a wallpaper preview: [uri] alone unless [crop] is a custom crop, in which
 * case the request carries the crop transformation. [retryKey] forces a fresh request on retry.
 */
@Composable
fun wallpaperModel(
    uri: String?,
    crop: WallpaperCrop = WallpaperCrop.Default,
    retryKey: Int = 0,
): Any? {
    if (uri.isNullOrBlank()) return uri
    if (crop.isDefault && retryKey == 0) return uri

    val context = LocalPlatformContext.current
    return remember(uri, crop, retryKey) {
        val builder = ImageRequest.Builder(context).data(uri)
        if (!crop.isDefault) {
            builder.transformations(WallpaperCropTransformation(crop))
        }
        if (retryKey != 0) {
            builder.memoryCacheKeyExtra("retry", retryKey.toString())
        }
        builder.build()
    }
}
