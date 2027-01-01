package com.axondragonscale.respire.devtools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.axondragonscale.commons.devtools.DevToolsScreen
import com.axondragonscale.respire.BuildConfig

/** The Respire Dev Tools screen (debug builds only). */
@Composable
fun RespireDevTools(modifier: Modifier = Modifier) {
    DevToolsScreen(
        modifier = modifier,
        title = "Respire Dev Tools",
        subtitle = "Debug utilities for Respire",
        tools = {
            section("App Info", Icons.Rounded.Info)
            info("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            info("Package", BuildConfig.APPLICATION_ID)
            info("Build", BuildConfig.BUILD_TYPE)
        },
    )
}
