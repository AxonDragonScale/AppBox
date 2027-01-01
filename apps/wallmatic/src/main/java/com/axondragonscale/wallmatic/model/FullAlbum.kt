package com.axondragonscale.wallmatic.model

import com.axondragonscale.wallmatic.database.entity.Wallpaper

/**
 * Created by Ronak Harkhani on 01/07/24
 */
data class FullAlbum(
    val id: Int,
    val name: String,
    val folders: List<FullFolder>,
    val wallpapers: List<Wallpaper>,
) {
    val cover: Wallpaper? get() = folders.firstOrNull()?.cover ?: wallpapers.firstOrNull()
    val allWallpapers: List<Wallpaper> get() = wallpapers + folders.flatMap { it.wallpapers }
    val hasWallpapers: Boolean get() = allWallpapers.isNotEmpty()

    /** Non-blacklisted rows, deduplicated by id so a joined row can never bias the pick. */
    fun whitelistedWallpapers(): List<Wallpaper> =
        allWallpapers.asSequence().filter { !it.isBlacklisted }.distinctBy { it.id }.toList()

    fun getRandomWallpaperOrNull(): Wallpaper? = whitelistedWallpapers().randomOrNull()
}
