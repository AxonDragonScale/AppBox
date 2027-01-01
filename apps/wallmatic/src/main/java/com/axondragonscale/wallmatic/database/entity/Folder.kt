package com.axondragonscale.wallmatic.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Created by Ronak Harkhani on 26/06/24
 */
@Entity(
    tableName = "folder",
    foreignKeys = [
        ForeignKey(
            entity = Album::class,
            parentColumns = ["id"],
            childColumns = ["albumId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["albumId"]),
        Index(value = ["albumId", "folderUri"], unique = true),
    ],
)
data class Folder(
    val name: String,
    val folderUri: String,
    val albumId: Int,
    @PrimaryKey(autoGenerate = true)
    var id: Int = 0,
)
