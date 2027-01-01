package com.axondragonscale.wallmatic.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.wallmatic.ui.theme.Dimens
import com.axondragonscale.wallmatic.ui.theme.WallmaticTextStyles
import com.axondragonscale.wallmatic.ui.theme.WallmaticTheme
import com.axondragonscale.wallmatic.ui.theme.wallmatic

/**
 * Created by Ronak Harkhani on 11/13/26
 */

/** Square paper/ink snackbar host shared by every screen that reports one-shot messages. */
@Composable
fun WallmaticSnackbarHost(
    modifier: Modifier = Modifier,
    hostState: SnackbarHostState,
) {
    SnackbarHost(
        modifier = modifier,
        hostState = hostState,
    ) { data ->
        WallmaticSnackbarMessage(message = data.visuals.message)
    }
}

@Composable
private fun WallmaticSnackbarMessage(
    modifier: Modifier = Modifier,
    message: String,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding, vertical = 12.dp)
            .background(MaterialTheme.wallmatic.inverseSurface)
            .border(1.dp, MaterialTheme.wallmatic.ink)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = message,
            style = WallmaticTextStyles.body,
            color = MaterialTheme.wallmatic.inverseOnSurface,
        )
    }
}

@Preview(name = "Light Mode", showBackground = true, widthDp = 412, heightDp = 120)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 412, heightDp = 120)
@Composable
private fun WallmaticSnackbarMessagePreview() {
    WallmaticTheme {
        Box(
            modifier = Modifier
                .background(MaterialTheme.wallmatic.paper)
                .padding(vertical = 24.dp),
        ) {
            WallmaticSnackbarMessage(message = "Folder added.")
        }
    }
}
