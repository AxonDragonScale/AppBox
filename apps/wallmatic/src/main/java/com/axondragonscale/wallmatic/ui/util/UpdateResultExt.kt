package com.axondragonscale.wallmatic.ui.util

import com.axondragonscale.wallmatic.model.WallpaperUpdateResult

/** User-facing message for outcomes the user needs to know about; success stays silent. */
fun WallpaperUpdateResult.errorMessage(): String? = when (this) {
    WallpaperUpdateResult.Updated, WallpaperUpdateResult.NotDue -> null
    is WallpaperUpdateResult.Failed -> "Couldn't apply the wallpaper."
    is WallpaperUpdateResult.Skipped -> "No wallpaper was applied."
}
