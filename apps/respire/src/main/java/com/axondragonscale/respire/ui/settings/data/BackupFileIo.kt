package com.axondragonscale.respire.ui.settings.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.getSystemService
import com.axondragonscale.commons.catching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads and writes backup JSON through the system document picker's content URIs only. */
internal object BackupFileIo {

    private const val MAX_CHARS = 4 * 1024 * 1024

    suspend fun displayName(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        "BackupFileIo".catching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index >= 0) cursor.getString(index) else null
                    } else {
                        null
                    }
                }
        }.getSuccessResultOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    suspend fun read(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        "BackupFileIo".catching {
            val input = context.contentResolver.openInputStream(uri) ?: error("No input stream")
            input.bufferedReader(Charsets.UTF_8).use { reader ->
                val buffer = CharArray(8 * 1024)
                val text = StringBuilder()
                var total = 0
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_CHARS) error("Backup file is too large")
                    text.append(buffer, 0, count)
                }
                text.toString()
            }
        }.getSuccessResultOrNull()
    }

    suspend fun write(context: Context, uri: Uri, json: String): Boolean = withContext(Dispatchers.IO) {
        val result = "BackupFileIo".catching {
            val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("No output stream")
            output.use { it.write(json.toByteArray(Charsets.UTF_8)) }
        }
        if (result.isFailure()) {
            // Remove a partial document when the provider allows it; the failure sheet still reports honestly.
            "BackupFileIo".catching { context.contentResolver.delete(uri, null, null) }
        }
        result.isSuccess()
    }
}
