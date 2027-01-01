package com.axondragonscale.wallmatic.core

import android.content.Context
import androidx.core.net.toUri
import com.axondragonscale.commons.catchingSuspend
import com.axondragonscale.commons.logW
import com.axondragonscale.wallmatic.database.dao.WallmaticDao
import com.axondragonscale.wallmatic.database.entity.Wallpaper
import com.axondragonscale.wallmatic.model.FullAlbum
import com.axondragonscale.wallmatic.model.FullFolder
import com.axondragonscale.wallmatic.repository.WallmaticRepository
import com.axondragonscale.wallmatic.util.FileUtil
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Created by Ronak Harkhani on 11/13/26
 */

/** Reconciles album rows with the files on disk. */
class AlbumSyncer(
    private val context: Context,
    private val repository: WallmaticRepository,
    private val dao: WallmaticDao,
) {

    private val syncMutex = Mutex()

    /**
     * Syncs albums with the filesystem; failures are logged and swallowed.
     *
     * Syncing is housekeeping, so a failure must never block the wallpaper update that follows,
     * nor app start. Albums and folders fail independently, and unreadable files are kept.
     */
    suspend fun syncAlbums() = syncMutex.withLock {
        val albums = "AlbumSyncer".catchingSuspend(onFinally = {}) {
            repository.getAllFullAlbums()
        }.getSuccessResultOrNull() ?: return@withLock
        albums.forEach { album ->
            "AlbumSyncer".catchingSuspend(onFinally = {}) { syncAlbum(album) }
        }
    }

    private suspend fun syncAlbum(album: FullAlbum) {
        "AlbumSyncer".catchingSuspend(onFinally = {}) { syncDirectWallpapers(album) }
        album.folders.forEach { folder ->
            "AlbumSyncer".catchingSuspend(onFinally = {}) { syncFolder(album.id, folder) }
        }
    }

    private suspend fun syncDirectWallpapers(album: FullAlbum) {
        val absentIds = album.wallpapers.mapNotNull { wallpaper ->
            when (val status = FileUtil.checkFile(context, wallpaper.uri.toUri())) {
                FileUtil.DocumentStatus.Present -> null
                FileUtil.DocumentStatus.Absent -> wallpaper.id
                is FileUtil.DocumentStatus.Unreadable -> {
                    this.logW {
                        val suffix = status.cause?.message?.let { ": $it" }.orEmpty()
                        "Keeping wallpaper ${wallpaper.id}: ${status.reason}$suffix"
                    }
                    null
                }
            }
        }
        if (absentIds.isNotEmpty()) dao.deleteWallpapers(absentIds)
    }

    private suspend fun syncFolder(albumId: Int, folder: FullFolder) {
        when (val scan = FileUtil.scanFolder(context, folder.folderUri.toUri())) {
            FileUtil.FolderScanResult.Absent -> dao.deleteFullFolder(folder.id)
            is FileUtil.FolderScanResult.Unreadable -> this.logW {
                val suffix = scan.cause?.message?.let { ": $it" }.orEmpty()
                "Skipping folder ${folder.id}: ${scan.reason}$suffix"
            }
            is FileUtil.FolderScanResult.Readable -> {
                val diskUris = scan.uris.map { it.toString() }.distinct()
                val knownUris = folder.wallpapers.mapTo(mutableSetOf()) { it.uri }
                val newWallpapers = diskUris
                    .filter { it !in knownUris }
                    .map { Wallpaper(uri = it, albumId = albumId, folderId = folder.id) }
                val removedIds = folder.wallpapers
                    .filter { it.uri !in diskUris }
                    .map { it.id }
                val deleteFolder = diskUris.isEmpty()
                if (deleteFolder || removedIds.isNotEmpty() || newWallpapers.isNotEmpty()) {
                    dao.reconcileFolder(
                        folderId = folder.id,
                        deleteWallpaperIds = removedIds,
                        insertWallpapers = newWallpapers,
                        deleteFolder = deleteFolder,
                    )
                }
            }
        }
    }

}
