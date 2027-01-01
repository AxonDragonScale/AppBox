package com.axondragonscale.wallmatic.core

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.axondragonscale.commons.catching
import com.axondragonscale.commons.getOrElse
import com.axondragonscale.wallmatic.database.entity.Folder
import com.axondragonscale.wallmatic.database.entity.Wallpaper
import com.axondragonscale.wallmatic.repository.WallmaticRepository
import com.axondragonscale.wallmatic.util.FileUtil
import com.axondragonscale.wallmatic.util.releasePersistableUriPermission
import com.axondragonscale.wallmatic.util.takePersistableUriPermission
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Created by Ronak Harkhani on 11/13/26
 */

/** Outcome of a user-driven album edit, carrying enough detail for a user-facing message. */
sealed interface AlbumEditResult {
    data class Added(val count: Int, val skipped: Int = 0) : AlbumEditResult
    data class Rejected(val reason: Rejection) : AlbumEditResult
    data class Failed(val cause: Exception) : AlbumEditResult
    data object Removed : AlbumEditResult

    enum class Rejection {
        Duplicate,
        Empty,
        Invalid,
        PermissionDenied,
    }
}

/** User-driven album edits: add folders and wallpapers, remove folders and albums. */
class AlbumEditor(
    private val context: Context,
    private val repository: WallmaticRepository,
) {

    private val editMutex = Mutex()

    suspend fun addFolder(albumId: Int, folderUri: Uri): AlbumEditResult =
        editMutex.withLock { addFolderLocked(albumId, folderUri) }

    private suspend fun addFolderLocked(albumId: Int, folderUri: Uri): AlbumEditResult {
        val existing = catching { repository.getAlbumFolderUris(albumId) }
        existing.getFailureResultOrNull()?.let { return AlbumEditResult.Failed(it) }
        if (folderUri.toString() in existing.getSuccessResult()) {
            return AlbumEditResult.Rejected(AlbumEditResult.Rejection.Duplicate)
        }

        val folder = catching { DocumentFile.fromTreeUri(context, folderUri) }.getOrElse { null }
            ?: return AlbumEditResult.Rejected(AlbumEditResult.Rejection.Invalid)
        val valid = catching { folder.exists() && folder.isDirectory }.getOrElse { false }
        if (!valid) return AlbumEditResult.Rejected(AlbumEditResult.Rejection.Invalid)
        val contains = catching { folder.containsWallpaper() }
        contains.getFailureResultOrNull()?.let { return AlbumEditResult.Failed(it) }
        if (!contains.getSuccessResult()) {
            return AlbumEditResult.Rejected(AlbumEditResult.Rejection.Empty)
        }

        if (!context.takePersistableUriPermission(folderUri)) {
            return AlbumEditResult.Rejected(AlbumEditResult.Rejection.PermissionDenied)
        }

        val scan = catching { FileUtil.scanFolder(context, folderUri) }
        scan.getFailureResultOrNull()?.let { cause ->
            context.releasePersistableUriPermission(folderUri)
            return AlbumEditResult.Failed(cause)
        }
        val wallpapers = when (val result = scan.getSuccessResult()) {
            is FileUtil.FolderScanResult.Readable -> result.uris
            FileUtil.FolderScanResult.Absent -> {
                context.releasePersistableUriPermission(folderUri)
                return AlbumEditResult.Rejected(AlbumEditResult.Rejection.Invalid)
            }
            is FileUtil.FolderScanResult.Unreadable -> {
                context.releasePersistableUriPermission(folderUri)
                return AlbumEditResult.Rejected(AlbumEditResult.Rejection.PermissionDenied)
            }
        }
        if (wallpapers.isEmpty()) {
            context.releasePersistableUriPermission(folderUri)
            return AlbumEditResult.Rejected(AlbumEditResult.Rejection.Empty)
        }

        val save = catching {
            repository.saveFolderWithWallpapersIfAbsent(
                folder = Folder(
                    name = FileUtil.getFolderName(context, folderUri),
                    folderUri = folderUri.toString(),
                    albumId = albumId,
                ),
                wallpapers = wallpapers.map { Wallpaper(uri = it.toString(), albumId = albumId) },
            )
        }
        save.getFailureResultOrNull()?.let { cause ->
            releaseUnreferenced(folderUris = listOf(folderUri.toString()), wallpaperUris = emptyList())
            return AlbumEditResult.Failed(cause)
        }
        if (save.getSuccessResult() == null) {
            releaseUnreferenced(folderUris = listOf(folderUri.toString()), wallpaperUris = emptyList())
            return AlbumEditResult.Rejected(AlbumEditResult.Rejection.Duplicate)
        }
        return AlbumEditResult.Added(wallpapers.size)
    }

    suspend fun addWallpapers(albumId: Int, uris: List<Uri>): AlbumEditResult =
        editMutex.withLock { addWallpapersLocked(albumId, uris) }

    private suspend fun addWallpapersLocked(albumId: Int, uris: List<Uri>): AlbumEditResult {
        if (uris.isEmpty()) return AlbumEditResult.Rejected(AlbumEditResult.Rejection.Empty)

        val existing = catching { repository.getAlbumWallpaperUris(albumId) }
        existing.getFailureResultOrNull()?.let { return AlbumEditResult.Failed(it) }
        val existingUris = existing.getSuccessResult()

        val seen = existingUris.toMutableSet()
        val candidates = mutableListOf<Uri>()
        var duplicates = 0
        var invalid = 0

        uris.forEach { uri ->
            val value = uri.toString()
            when {
                !seen.add(value) || value in existingUris -> duplicates++
                !catching {
                    DocumentFile.fromSingleUri(context, uri)?.exists() == true
                }.getOrElse { false } -> invalid++
                else -> candidates += uri
            }
        }

        if (candidates.isEmpty()) {
            val rejection = when {
                duplicates > 0 && invalid == 0 -> AlbumEditResult.Rejection.Duplicate
                else -> AlbumEditResult.Rejection.Invalid
            }
            return AlbumEditResult.Rejected(rejection)
        }

        val granted = mutableListOf<Uri>()
        var permissionFailed = 0
        candidates.forEach { uri ->
            if (!context.takePersistableUriPermission(uri)) {
                permissionFailed++
                return@forEach
            }
            when (FileUtil.checkFile(context, uri)) {
                FileUtil.DocumentStatus.Present -> granted += uri
                FileUtil.DocumentStatus.Absent -> {
                    context.releasePersistableUriPermission(uri)
                    invalid++
                }
                is FileUtil.DocumentStatus.Unreadable -> {
                    context.releasePersistableUriPermission(uri)
                    permissionFailed++
                }
            }
        }
        if (granted.isEmpty()) {
            return AlbumEditResult.Rejected(AlbumEditResult.Rejection.PermissionDenied)
        }

        val save = catching {
            repository.saveWallpapers(granted.map { Wallpaper(uri = it.toString(), albumId = albumId) })
        }
        save.getFailureResultOrNull()?.let { cause ->
            releaseUnreferenced(
                folderUris = emptyList(),
                wallpaperUris = granted.map { it.toString() },
            )
            return AlbumEditResult.Failed(cause)
        }
        val inserted = save.getSuccessResult()
        val skippedTotal = duplicates + invalid + permissionFailed + (granted.size - inserted.size)
        if (inserted.isEmpty()) {
            return AlbumEditResult.Rejected(AlbumEditResult.Rejection.Duplicate)
        }
        return AlbumEditResult.Added(
            count = inserted.size,
            skipped = skippedTotal,
        )
    }

    suspend fun removeFolder(folderId: Int): AlbumEditResult =
        editMutex.withLock { removeFolderLocked(folderId) }

    private suspend fun removeFolderLocked(folderId: Int): AlbumEditResult {
        val removed = catching { repository.deleteFullFolderReturningUris(folderId) }
        removed.getFailureResultOrNull()?.let { return AlbumEditResult.Failed(it) }

        removed.getSuccessResult()?.let { folder ->
            releaseUnreferenced(
                folderUris = listOf(folder.folderUri),
                wallpaperUris = folder.wallpaperUris,
            )
        }
        return AlbumEditResult.Removed
    }

    suspend fun removeAlbum(albumId: Int): AlbumEditResult =
        editMutex.withLock { removeAlbumLocked(albumId) }

    private suspend fun removeAlbumLocked(albumId: Int): AlbumEditResult {
        val removed = catching { repository.deleteFullAlbumReturningUris(albumId) }
        removed.getFailureResultOrNull()?.let { return AlbumEditResult.Failed(it) }

        removed.getSuccessResult()?.let { album ->
            releaseUnreferenced(
                folderUris = album.folderUris,
                wallpaperUris = album.wallpaperUris,
            )
        }
        return AlbumEditResult.Removed
    }

    private suspend fun releaseUnreferenced(
        folderUris: Collection<String>,
        wallpaperUris: Collection<String>,
    ) {
        val remaining = catching { repository.getAllFullAlbums() }.getOrElse { return }
        val remainingFolders = remaining.flatMap { it.folders }.mapTo(mutableSetOf()) { it.folderUri }
        val remainingWallpapers = remaining.flatMap { album ->
            album.wallpapers + album.folders.flatMap { it.wallpapers }
        }.mapTo(mutableSetOf()) { it.uri }

        folderUris
            .filter { it.isNotBlank() && it !in remainingFolders }
            .forEach { context.releasePersistableUriPermission(Uri.parse(it)) }
        wallpaperUris
            .filter { it.isNotBlank() && it !in remainingWallpapers }
            .forEach { context.releasePersistableUriPermission(Uri.parse(it)) }
    }

    private fun DocumentFile.containsWallpaper(): Boolean =
        listFiles().any { file ->
            if (file.isDirectory) {
                file.containsWallpaper()
            } else {
                val name = file.name ?: return@any false
                name.extension() in supportedExtensions
            }
        }

    private fun String.extension(): String = substringAfterLast('.').lowercase()

    private companion object {
        val supportedExtensions = setOf("jpg", "jpeg", "png", "heif", "webp")
    }
}
