package com.axondragonscale.wallmatic.database.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.axondragonscale.wallmatic.model.WallpaperCrop

/**
 * Created by Ronak Harkhani on 01/07/24
 */
@Entity(
    tableName = "wallpaper",
    foreignKeys = [
        ForeignKey(
            entity = Album::class,
            parentColumns = ["id"],
            childColumns = ["albumId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = Folder::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["albumId"]),
        Index(value = ["folderId"]),
        // SQLite treats NULL folderId values as distinct, so direct rows are deduplicated in the DAO.
        Index(value = ["folderId", "uri"], unique = true),
    ],
)
data class Wallpaper(
    val uri: String,
    val albumId: Int,
    val folderId: Int? = null,
    var isBlacklisted: Boolean = false,
    @Embedded val crop: WallpaperCrop = WallpaperCrop.Default,
    @PrimaryKey(autoGenerate = true)
    var id: Int = 0,
) {
    val hasCustomCrop: Boolean get() = !crop.isDefault
}
