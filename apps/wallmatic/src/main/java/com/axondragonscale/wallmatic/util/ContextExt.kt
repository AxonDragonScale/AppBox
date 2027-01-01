package com.axondragonscale.wallmatic.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.axondragonscale.commons.catching
import com.axondragonscale.commons.getOrElse

/**
 * Created by Ronak Harkhani on 05/07/24
 */

/** Returns false when the provider cannot persist the grant or the grant limit is reached. */
fun Context.takePersistableUriPermission(uri: Uri): Boolean =
    "ContextExt".catching {
        // Wallmatic only reads these URIs, and a picker may grant read without write.
        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        true
    }.getOrElse { false }

/** Best-effort release; a URI that was never persisted is ignored. */
fun Context.releasePersistableUriPermission(uri: Uri): Boolean =
    "ContextExt".catching {
        if (contentResolver.persistedUriPermissions.none { it.uri == uri }) return@catching false
        contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        true
    }.getOrElse { false }
