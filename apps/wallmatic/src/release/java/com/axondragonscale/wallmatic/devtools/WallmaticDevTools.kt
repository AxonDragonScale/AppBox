package com.axondragonscale.wallmatic.devtools

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.axondragonscale.wallmatic.background.UpdateCoordinator
import com.axondragonscale.wallmatic.core.WallpaperApplier
import com.axondragonscale.wallmatic.repository.ConfigRepository
import com.axondragonscale.wallmatic.repository.WallmaticRepository
import org.koin.compose.koinInject

/**
 * Created by Ronak Harkhani on 11/21/26
 *
 * Release counterpart of the debug screen: `:core:devtools` is not on this build's classpath. The
 * route stays in the nav graph, and Settings keeps its entry point behind `BuildConfig.DEV_TOOLS`,
 * so this destination is unreachable.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun WallmaticDevTools(
    modifier: Modifier = Modifier,
    configRepository: ConfigRepository = koinInject(),
    updateCoordinator: UpdateCoordinator = koinInject(),
    repository: WallmaticRepository = koinInject(),
    applier: WallpaperApplier = koinInject(),
) = Unit
