package com.axondragonscale.wallmatic.util

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.axondragonscale.commons.logW
import java.io.FileNotFoundException

/**
 * Created by Ronak Harkhani on 06/07/24
 */

object FileUtil {

    /** The result of probing a SAF document without mistaking a failed query for absence. */
    sealed interface DocumentStatus {
        data object Present : DocumentStatus
        data object Absent : DocumentStatus
        data class Unreadable(val reason: String, val cause: Throwable? = null) : DocumentStatus
    }

    /** The result of scanning a SAF tree; [Readable] is only returned when every listing succeeded. */
    sealed interface FolderScanResult {
        data class Readable(val uris: List<Uri>) : FolderScanResult
        data object Absent : FolderScanResult
        data class Unreadable(val reason: String, val cause: Throwable? = null) : FolderScanResult
    }

    private sealed interface DocumentQuery {
        data class Found(val rows: List<DocumentRow>) : DocumentQuery
        data object NoCursor : DocumentQuery
        data class Failed(val reason: String, val cause: Throwable? = null) : DocumentQuery
    }

    private sealed interface FolderRoot {
        data class Present(val documentId: String) : FolderRoot
        data object Absent : FolderRoot
        data class Unreadable(val reason: String, val cause: Throwable? = null) : FolderRoot
    }

    private data class DocumentRow(
        val documentId: String,
        val name: String?,
        val mimeType: String?,
    )

    private val supportedExtensions = listOf("jpg", "jpeg", "png", "heif", "webp")

    private val documentProjection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
    )

    fun checkFile(context: Context, uri: Uri): DocumentStatus {
        if (!context.hasPersistedReadGrant(uri)) {
            return DocumentStatus.Unreadable("missing persisted read permission")
        }
        return when (val query = query(context, uri)) {
            is DocumentQuery.Failed -> DocumentStatus.Unreadable(query.reason, query.cause)
            DocumentQuery.NoCursor -> probeDocument(context, uri)
            is DocumentQuery.Found -> if (query.rows.isNotEmpty()) {
                DocumentStatus.Present
            } else {
                probeDocument(context, uri)
            }
        }
    }

    fun checkFolder(context: Context, treeUri: Uri): DocumentStatus =
        when (val root = queryFolderRoot(context, treeUri)) {
            FolderRoot.Absent -> DocumentStatus.Absent
            is FolderRoot.Present -> DocumentStatus.Present
            is FolderRoot.Unreadable -> DocumentStatus.Unreadable(root.reason, root.cause)
        }

    fun scanFolder(context: Context, treeUri: Uri): FolderScanResult =
        when (val root = queryFolderRoot(context, treeUri)) {
            FolderRoot.Absent -> FolderScanResult.Absent
            is FolderRoot.Unreadable -> FolderScanResult.Unreadable(root.reason, root.cause)
            is FolderRoot.Present -> {
                val uris = mutableListOf<Uri>()
                when (val failure = collectWallpapers(context, treeUri, root.documentId, uris)) {
                    null -> FolderScanResult.Readable(uris)
                    else -> failure
                }
            }
        }

    fun isValidFile(context: Context, uri: Uri): Boolean =
        checkFile(context, uri) == DocumentStatus.Present

    fun isValidFolder(context: Context, uri: Uri): Boolean =
        checkFolder(context, uri) == DocumentStatus.Present

    fun getAllWallpapersInFolder(context: Context, uri: Uri): List<Uri> =
        when (val scan = scanFolder(context, uri)) {
            is FolderScanResult.Readable -> scan.uris
            FolderScanResult.Absent -> emptyList()
            is FolderScanResult.Unreadable -> {
                "FileUtil".logW { "Could not scan folder: ${scan.reason}" }
                emptyList()
            }
        }

    fun getFolderName(context: Context, uri: Uri): String {
        val folder = DocumentFile.fromTreeUri(context, uri)
        return folder?.name ?: ""
    }

    // A null cursor is ambiguous: ExternalStorageProvider returns one for a missing file,
    // while ContentResolver returns one when the provider is unavailable.
    private fun probeDocument(context: Context, uri: Uri): DocumentStatus {
        val descriptor = try {
            context.contentResolver.openFileDescriptor(uri, "r")
        } catch (e: SecurityException) {
            return DocumentStatus.Unreadable("permission denied", e)
        } catch (e: FileNotFoundException) {
            return confirmAbsent(context, uri)
        } catch (e: Exception) {
            return DocumentStatus.Unreadable("open failed", e)
        }
        if (descriptor == null) return DocumentStatus.Unreadable("provider returned no file descriptor")
        try {
            descriptor.use { }
        } catch (_: Exception) {
        }
        return DocumentStatus.Present
    }

    private fun confirmAbsent(context: Context, uri: Uri): DocumentStatus {
        return when (val retry = query(context, uri)) {
            is DocumentQuery.Failed -> DocumentStatus.Unreadable(retry.reason, retry.cause)
            DocumentQuery.NoCursor -> missingIfProviderReachable(context, uri)
            is DocumentQuery.Found -> if (retry.rows.isNotEmpty()) {
                DocumentStatus.Present
            } else {
                missingIfProviderReachable(context, uri)
            }
        }
    }

    private fun missingIfProviderReachable(context: Context, uri: Uri): DocumentStatus {
        val client = try {
            context.contentResolver.acquireContentProviderClient(uri)
        } catch (_: Exception) {
            null
        } ?: return DocumentStatus.Unreadable("provider unavailable")
        return try {
            DocumentStatus.Absent
        } finally {
            client.close()
        }
    }

    private fun collectWallpapers(
        context: Context,
        treeUri: Uri,
        directoryDocumentId: String,
        result: MutableList<Uri>,
    ): FolderScanResult.Unreadable? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, directoryDocumentId)
        val query = query(context, childrenUri)
        query.asFailureOrNull()?.let { return FolderScanResult.Unreadable(it.reason, it.cause) }
        val rows = (query as DocumentQuery.Found).rows
        for (row in rows) {
            if (row.mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                val failure = collectWallpapers(context, treeUri, row.documentId, result)
                if (failure != null) return failure
            } else if (row.name?.substringAfterLast('.').orEmpty().lowercase() in supportedExtensions) {
                result += DocumentsContract.buildDocumentUriUsingTree(treeUri, row.documentId)
            }
        }
        return null
    }

    private fun queryFolderRoot(context: Context, treeUri: Uri): FolderRoot {
        if (!context.hasPersistedReadGrant(treeUri)) {
            return FolderRoot.Unreadable("missing persisted read permission")
        }
        val documentId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (e: Exception) {
            return FolderRoot.Unreadable("invalid tree URI", e)
        }
        val rootUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
        val query = query(context, rootUri)
        query.asFailureOrNull()?.let { return FolderRoot.Unreadable(it.reason, it.cause) }
        val rows = (query as DocumentQuery.Found).rows
        return when {
            rows.isEmpty() -> FolderRoot.Absent
            rows.first().mimeType == DocumentsContract.Document.MIME_TYPE_DIR ->
                FolderRoot.Present(documentId)
            else -> FolderRoot.Unreadable("tree root is not a directory")
        }
    }

    private fun DocumentQuery.asFailureOrNull(): DocumentQuery.Failed? = when (this) {
        is DocumentQuery.Failed -> this
        DocumentQuery.NoCursor -> DocumentQuery.Failed("provider returned no cursor")
        is DocumentQuery.Found -> null
    }

    private fun query(context: Context, uri: Uri): DocumentQuery =
        try {
            val cursor = context.contentResolver.query(uri, documentProjection, null, null, null)
            if (cursor == null) {
                DocumentQuery.NoCursor
            } else {
                cursor.use { c ->
                    val documentIdIndex = c.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIndex = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeTypeIndex = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val rows = mutableListOf<DocumentRow>()
                    var failed: DocumentQuery.Failed? = null
                    while (c.moveToNext() && failed == null) {
                        val documentId = c.getString(documentIdIndex)
                        if (documentId == null) {
                            failed = DocumentQuery.Failed("provider returned a document without an id")
                        } else {
                            rows += DocumentRow(
                                documentId = documentId,
                                name = nameIndex.takeIf { it >= 0 }?.let { c.getString(it) },
                                mimeType = mimeTypeIndex.takeIf { it >= 0 }?.let { c.getString(it) },
                            )
                        }
                    }
                    failed ?: DocumentQuery.Found(rows)
                }
            }
        } catch (e: SecurityException) {
            DocumentQuery.Failed("permission denied", e)
        } catch (e: Exception) {
            DocumentQuery.Failed("query failed", e)
        }

    private fun Context.hasPersistedReadGrant(uri: Uri): Boolean =
        try {
            val uriString = uri.toString()
            contentResolver.persistedUriPermissions.any { permission ->
                permission.isReadPermission &&
                    (permission.uri == uri || uriString.startsWith("${permission.uri}/document/"))
            }
        } catch (e: Exception) {
            false
        }

}
