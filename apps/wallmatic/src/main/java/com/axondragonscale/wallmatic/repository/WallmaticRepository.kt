package com.axondragonscale.wallmatic.repository

import com.axondragonscale.wallmatic.database.dao.RemovedAlbum
import com.axondragonscale.wallmatic.database.dao.RemovedFolder
import com.axondragonscale.wallmatic.database.dao.WallmaticDao
import com.axondragonscale.wallmatic.database.entity.Album
import com.axondragonscale.wallmatic.database.entity.Folder
import com.axondragonscale.wallmatic.database.entity.Wallpaper
import com.axondragonscale.wallmatic.model.FullAlbum
import com.axondragonscale.wallmatic.model.FullFolder
import com.axondragonscale.wallmatic.model.WallpaperCrop
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Created by Ronak Harkhani on 26/06/24
 */
class WallmaticRepository(private val dao: WallmaticDao) {

    fun observeFullAlbums(): Flow<List<FullAlbum>> =
        combine(dao.observeAlbums(), dao.observeFolders(), dao.observeWallpapers()) { albums, folders, wallpapers ->
            assembleAlbums(albums, folders, wallpapers)
        }

    fun observeFullFolders(): Flow<List<FullFolder>> =
        combine(dao.observeFolders(), dao.observeWallpapers()) { folders, wallpapers ->
            assembleFolders(folders, wallpapers)
        }

    suspend fun getAllFullAlbums(): List<FullAlbum> {
        val snapshot = dao.snapshotAlbums()
        return assembleAlbums(snapshot.albums, snapshot.folders, snapshot.wallpapers)
    }

    suspend fun getFullAlbum(albumId: Int): FullAlbum? {
        val snapshot = dao.snapshotAlbum(albumId) ?: return null
        return assembleAlbums(snapshot.albums, snapshot.folders, snapshot.wallpapers).firstOrNull()
    }

    suspend fun getWallpaper(id: Int): Wallpaper? = dao.getWallpaper(id)

    suspend fun getAlbumWallpaperUris(albumId: Int): Set<String> =
        dao.getAlbumWallpaperUris(albumId).toSet()

    suspend fun getAlbumFolderUris(albumId: Int): Set<String> =
        dao.getAlbumFolderUris(albumId).toSet()

    suspend fun saveAlbum(name: String): Int = dao.upsertAlbum(Album(name)).toInt()
    suspend fun renameAlbum(albumId: Int, name: String) = dao.updateAlbumName(albumId, name)
    suspend fun saveFolderWithWallpapers(folder: Folder, wallpapers: List<Wallpaper>): Int =
        dao.upsertFolderWithWallpapers(folder, wallpapers)

    /** Returns the new folder id, or null when the album already contains that folder URI. */
    suspend fun saveFolderWithWallpapersIfAbsent(folder: Folder, wallpapers: List<Wallpaper>): Int? =
        dao.insertFolderWithWallpapersIfAbsent(folder, wallpapers)

    suspend fun saveWallpapers(wallpapers: List<Wallpaper>): List<Int> =
        dao.insertWallpapersSkippingDuplicates(wallpapers)

    suspend fun updateWallpaperCrop(wallpaperId: Int, crop: WallpaperCrop) =
        dao.updateWallpaperCrop(wallpaperId, crop.focalX, crop.focalY, crop.zoom)

    suspend fun setBlacklisted(wallpaperId: Int, blacklisted: Boolean) =
        dao.setBlacklisted(wallpaperId, blacklisted)

    suspend fun deleteFullAlbum(albumId: Int) = dao.deleteFullAlbum(albumId)
    suspend fun deleteFullFolder(folderId: Int) = dao.deleteFullFolder(folderId)
    suspend fun deleteFullAlbumReturningUris(albumId: Int): RemovedAlbum? =
        dao.deleteFullAlbumReturningUris(albumId)
    suspend fun deleteFullFolderReturningUris(folderId: Int): RemovedFolder? =
        dao.deleteFullFolderReturningUris(folderId)
    suspend fun deleteWallpaper(wallpaperId: Int) = dao.deleteWallpaper(wallpaperId)

    private fun assembleAlbums(albums: List<Album>, folders: List<Folder>, wallpapers: List<Wallpaper>): List<FullAlbum> {
        val foldersByAlbum = folders.groupBy { it.albumId }
        val wallpapersByFolder = wallpapers.filter { it.folderId != null }.groupBy { it.folderId }
        val directByAlbum = wallpapers.filter { it.folderId == null }.groupBy { it.albumId }
        return albums.map { album ->
            val fullFolders = foldersByAlbum[album.id].orEmpty().map { folder ->
                FullFolder(folder.id, folder.name, folder.folderUri, wallpapersByFolder[folder.id].orEmpty())
            }
            FullAlbum(album.id, album.name, fullFolders, directByAlbum[album.id].orEmpty())
        }
    }

    private fun assembleFolders(folders: List<Folder>, wallpapers: List<Wallpaper>): List<FullFolder> {
        val byFolder = wallpapers.filter { it.folderId != null }.groupBy { it.folderId }
        return folders.map { FullFolder(it.id, it.name, it.folderUri, byFolder[it.id].orEmpty()) }
    }
}
