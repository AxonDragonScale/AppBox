package com.axondragonscale.wallmatic.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.axondragonscale.wallmatic.database.entity.Album
import com.axondragonscale.wallmatic.database.entity.Folder
import com.axondragonscale.wallmatic.database.entity.Wallpaper
import kotlinx.coroutines.flow.Flow

/**
 * Created by Ronak Harkhani on 26/06/24
 */

data class AlbumSnapshot(
    val albums: List<Album>,
    val folders: List<Folder>,
    val wallpapers: List<Wallpaper>,
)

data class RemovedFolder(
    val folderUri: String,
    val wallpaperUris: List<String>,
)

data class RemovedAlbum(
    val folderUris: List<String>,
    val wallpaperUris: List<String>,
)

@Dao
interface WallmaticDao {

    // region Observe

    @Query("SELECT * FROM album ORDER BY id")
    fun observeAlbums(): Flow<List<Album>>

    @Query("SELECT * FROM folder ORDER BY id")
    fun observeFolders(): Flow<List<Folder>>

    @Query("SELECT * FROM wallpaper ORDER BY isBlacklisted, id")
    fun observeWallpapers(): Flow<List<Wallpaper>>

    // endregion

    // region Read

    @Query("SELECT * FROM album ORDER BY id")
    suspend fun getAlbums(): List<Album>

    @Query("SELECT * FROM album WHERE id = :id")
    suspend fun getAlbum(id: Int): Album?

    @Query("SELECT * FROM folder ORDER BY id")
    suspend fun getAllFolders(): List<Folder>

    @Query("SELECT * FROM folder WHERE albumId = :albumId ORDER BY id")
    suspend fun getFolders(albumId: Int): List<Folder>

    @Query("SELECT * FROM folder WHERE id = :id")
    suspend fun getFolder(id: Int): Folder?

    @Query("SELECT * FROM folder WHERE albumId = :albumId AND folderUri = :folderUri LIMIT 1")
    suspend fun getFolderByUri(albumId: Int, folderUri: String): Folder?

    @Query("SELECT * FROM wallpaper ORDER BY isBlacklisted, id")
    suspend fun getWallpapers(): List<Wallpaper>

    @Query("SELECT * FROM wallpaper WHERE albumId = :albumId ORDER BY isBlacklisted, id")
    suspend fun getWallpapersByAlbum(albumId: Int): List<Wallpaper>

    @Query("SELECT * FROM wallpaper WHERE id = :id")
    suspend fun getWallpaper(id: Int): Wallpaper?

    @Query("SELECT * FROM wallpaper WHERE albumId = :albumId AND folderId IS NULL ORDER BY isBlacklisted, id")
    suspend fun getDirectWallpapers(albumId: Int): List<Wallpaper>

    @Query("SELECT * FROM wallpaper WHERE folderId = :folderId ORDER BY isBlacklisted, id")
    suspend fun getFolderWallpapers(folderId: Int): List<Wallpaper>

    @Query("SELECT uri FROM wallpaper WHERE albumId = :albumId")
    suspend fun getAlbumWallpaperUris(albumId: Int): List<String>

    @Query("SELECT folderUri FROM folder WHERE albumId = :albumId")
    suspend fun getAlbumFolderUris(albumId: Int): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM wallpaper WHERE albumId = :albumId AND folderId IS NULL AND uri = :uri)")
    suspend fun hasDirectWallpaper(albumId: Int, uri: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM wallpaper WHERE folderId = :folderId AND uri = :uri)")
    suspend fun hasFolderWallpaper(folderId: Int, uri: String): Boolean

    /** Consistent snapshot of all three tables, read inside one transaction. */
    @Transaction
    suspend fun snapshotAlbums(): AlbumSnapshot = AlbumSnapshot(
        albums = getAlbums(),
        folders = getAllFolders(),
        wallpapers = getWallpapers(),
    )

    /** Consistent snapshot of one album and its children, read inside one transaction. */
    @Transaction
    suspend fun snapshotAlbum(albumId: Int): AlbumSnapshot? {
        val album = getAlbum(albumId) ?: return null
        return AlbumSnapshot(
            albums = listOf(album),
            folders = getFolders(albumId),
            wallpapers = getWallpapersByAlbum(albumId),
        )
    }

    // endregion

    // region Update

    @Query("UPDATE wallpaper SET focalX = :focalX, focalY = :focalY, zoom = :zoom WHERE id = :id")
    suspend fun updateWallpaperCrop(id: Int, focalX: Float, focalY: Float, zoom: Float)

    @Query("UPDATE wallpaper SET isBlacklisted = :blacklisted WHERE id = :id")
    suspend fun setBlacklisted(id: Int, blacklisted: Boolean)

    @Query("UPDATE album SET name = :name WHERE id = :id")
    suspend fun updateAlbumName(id: Int, name: String)

    // endregion

    // region Insert / Upsert

    @Upsert
    suspend fun upsertAlbum(album: Album): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFolderIgnore(folder: Folder): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWallpaperIgnore(wallpaper: Wallpaper): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWallpapersIgnore(wallpapers: List<Wallpaper>): LongArray

    /** Inserts a folder with its wallpapers; returns null when the album already has that folder. */
    @Transaction
    suspend fun insertFolderWithWallpapersIfAbsent(folder: Folder, wallpapers: List<Wallpaper>): Int? {
        val folderId = insertFolderIgnore(folder)
        if (folderId == -1L) return null
        if (wallpapers.isNotEmpty()) {
            insertWallpapersIgnore(wallpapers.map { it.copy(folderId = folderId.toInt()) })
        }
        return folderId.toInt()
    }

    @Transaction
    suspend fun upsertFolderWithWallpapers(folder: Folder, wallpapers: List<Wallpaper>): Int {
        val folderId = insertFolderIgnore(folder)
        if (folderId != -1L) {
            if (wallpapers.isNotEmpty()) {
                insertWallpapersIgnore(wallpapers.map { it.copy(folderId = folderId.toInt()) })
            }
            return folderId.toInt()
        }
        return getFolderByUri(folder.albumId, folder.folderUri)?.id ?: folder.id
    }

    /**
     * Inserts wallpapers, skipping URIs already present in the folder or directly in the album.
     * Unique `(folderId, uri)` covers folders; direct rows are checked inside this transaction.
     */
    @Transaction
    suspend fun insertWallpapersSkippingDuplicates(wallpapers: List<Wallpaper>): List<Int> {
        val insertedIds = mutableListOf<Int>()
        wallpapers.forEach { wallpaper ->
            val duplicate = if (wallpaper.folderId == null) {
                hasDirectWallpaper(wallpaper.albumId, wallpaper.uri)
            } else {
                hasFolderWallpaper(wallpaper.folderId, wallpaper.uri)
            }
            if (duplicate) return@forEach
            val id = insertWallpaperIgnore(wallpaper)
            if (id != -1L) insertedIds += id.toInt()
        }
        return insertedIds
    }

    // endregion

    // region Delete

    @Query("DELETE FROM wallpaper WHERE id = :id")
    suspend fun deleteWallpaper(id: Int)

    @Query("DELETE FROM wallpaper WHERE folderId = :folderId")
    suspend fun deleteFolderWallpapers(folderId: Int)

    @Query("DELETE FROM wallpaper WHERE albumId = :albumId")
    suspend fun deleteAlbumWallpapers(albumId: Int)

    @Query("DELETE FROM folder WHERE id = :id")
    suspend fun deleteFolder(id: Int)

    @Query("DELETE FROM folder WHERE albumId = :albumId")
    suspend fun deleteAlbumFolders(albumId: Int)

    @Query("DELETE FROM album WHERE id = :id")
    suspend fun deleteAlbum(id: Int)

    @Transaction
    suspend fun deleteFullAlbum(id: Int) {
        deleteAlbumWallpapers(id)
        deleteAlbumFolders(id)
        deleteAlbum(id)
    }

    @Transaction
    suspend fun deleteFullFolder(id: Int) {
        deleteFolderWallpapers(id)
        deleteFolder(id)
    }

    /** Deletes a folder with its children and returns the URIs they held, atomically. */
    @Transaction
    suspend fun deleteFullFolderReturningUris(folderId: Int): RemovedFolder? {
        val folder = getFolder(folderId) ?: return null
        val wallpaperUris = getFolderWallpapers(folderId).map { it.uri }
        deleteFolderWallpapers(folderId)
        deleteFolder(folderId)
        return RemovedFolder(folder.folderUri, wallpaperUris)
    }

    /** Deletes an album with its children and returns the URIs they held, atomically. */
    @Transaction
    suspend fun deleteFullAlbumReturningUris(albumId: Int): RemovedAlbum? {
        val album = getAlbum(albumId) ?: return null
        val folderUris = getFolders(albumId).map { it.folderUri }
        val wallpaperUris = getWallpapersByAlbum(albumId).map { it.uri }
        deleteAlbumWallpapers(albumId)
        deleteAlbumFolders(albumId)
        deleteAlbum(albumId)
        return RemovedAlbum(folderUris, wallpaperUris)
    }

    @Transaction
    suspend fun deleteWallpapers(ids: List<Int>) {
        ids.forEach { deleteWallpaper(it) }
    }

    @Transaction
    suspend fun reconcileFolder(
        folderId: Int,
        deleteWallpaperIds: List<Int>,
        insertWallpapers: List<Wallpaper>,
        deleteFolder: Boolean,
    ) {
        if (deleteFolder) {
            deleteFolderWallpapers(folderId)
            deleteFolder(folderId)
            return
        }
        if (getFolder(folderId) == null) return
        deleteWallpaperIds.forEach { deleteWallpaper(it) }
        if (insertWallpapers.isNotEmpty()) {
            insertWallpapersIgnore(insertWallpapers.map { it.copy(folderId = folderId) })
        }
    }

    // endregion
}
