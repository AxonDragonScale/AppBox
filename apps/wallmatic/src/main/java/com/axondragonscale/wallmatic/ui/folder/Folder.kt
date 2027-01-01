package com.axondragonscale.wallmatic.ui.folder

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axondragonscale.commons.collectWithLifecycle
import com.axondragonscale.wallmatic.database.entity.Wallpaper
import com.axondragonscale.wallmatic.model.FullFolder
import com.axondragonscale.wallmatic.ui.Route
import com.axondragonscale.wallmatic.ui.component.EmptyStateCard
import com.axondragonscale.wallmatic.ui.component.ErrorState
import com.axondragonscale.wallmatic.ui.component.HorizontalRule
import com.axondragonscale.wallmatic.ui.component.StateMessage
import com.axondragonscale.wallmatic.ui.component.WallpaperTile
import com.axondragonscale.wallmatic.ui.component.WallmaticSnackbarHost
import com.axondragonscale.wallmatic.ui.component.WallmaticTopBar
import com.axondragonscale.wallmatic.ui.theme.Dimens
import com.axondragonscale.wallmatic.ui.theme.WallmaticTheme
import com.axondragonscale.wallmatic.ui.theme.wallmatic
import com.axondragonscale.wallmatic.ui.util.adaptiveGridColumns
import com.axondragonscale.wallmatic.ui.wallpaper.WallpaperActionsOverlay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Created by Ronak Harkhani on 17/09/24
 */

@Composable
fun Folder(
    modifier: Modifier = Modifier,
    folderId: Int,
    onBack: () -> Unit,
    onNavigate: (Route) -> Unit,
) {
    val vm: FolderVM = koinViewModel { parametersOf(folderId) }
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var wallpaperActionsId by rememberSaveable { mutableStateOf<Int?>(null) }
    val wallpaperActionsTarget = wallpaperActionsId?.let { id ->
        uiState.folder?.wallpapers?.firstOrNull { it.id == id }
    }

    vm.uiEffect.collectWithLifecycle { effect ->
        when (effect) {
            is FolderUiEffect.ShowMessage -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Folder(
            modifier = Modifier.fillMaxSize(),
            uiState = uiState,
            onBack = onBack,
            onEvent = { event ->
                when (event) {
                    is FolderUiEvent.NavigateToWallpaper ->
                        onNavigate(Route.Wallpaper(event.wallpaperId))
                    is FolderUiEvent.ShowWallpaperActions ->
                        wallpaperActionsId = event.wallpaper.id

                    else -> vm.onEvent(event)
                }
            },
        )

        WallmaticSnackbarHost(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                )
                .padding(bottom = 24.dp),
            hostState = snackbarHostState,
        )
    }

    wallpaperActionsTarget?.let { wallpaper ->
        WallpaperActionsOverlay(
            wallpaper = wallpaper,
            applying = uiState.isApplying,
            onSetWallpaper = { target ->
                wallpaperActionsId = null
                vm.onEvent(FolderUiEvent.SetWallpaper(wallpaper, target))
            },
            onAdjust = { onAdjustTarget ->
                wallpaperActionsId = null
                onNavigate(Route.Wallpaper(onAdjustTarget.id, edit = true))
            },
            onBlacklist = {
                wallpaperActionsId = null
                vm.onEvent(FolderUiEvent.BlacklistWallpaper(wallpaper))
            },
            onWhitelist = {
                wallpaperActionsId = null
                vm.onEvent(FolderUiEvent.WhitelistWallpaper(wallpaper))
            },
            onDismiss = { wallpaperActionsId = null },
        )
    }
}

@Composable
private fun Folder(
    modifier: Modifier = Modifier,
    uiState: FolderUiState,
    onBack: () -> Unit,
    onEvent: (FolderUiEvent) -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.wallmatic.paper)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = Dimens.maxContentWidth)
                    .fillMaxWidth()
                    .fillMaxHeight(),
            ) {
                WallmaticTopBar(
                    title = uiState.folder?.name ?: "Folder",
                    onBack = onBack,
                )

                HorizontalRule(
                    modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                    color = MaterialTheme.wallmatic.ink,
                )

                when {
                    uiState.isLoading -> Loading()

                    uiState.error != null -> ErrorState(
                        modifier = Modifier.fillMaxSize(),
                        description = uiState.error,
                        onAction = { onEvent(FolderUiEvent.RetryLoad) },
                    )

                    uiState.folder == null -> NotFound()

                    uiState.folder.wallpapers.isEmpty() -> EmptyFolder()

                    else -> FolderGrid(
                        uiState = uiState,
                        onEvent = onEvent,
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderGrid(
    modifier: Modifier = Modifier,
    uiState: FolderUiState,
    onEvent: (FolderUiEvent) -> Unit,
) {
    val folder = uiState.folder ?: return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = adaptiveGridColumns(
            preferred = uiState.gridSize,
            availableWidth = maxWidth - Dimens.screenPadding * 2f,
        )
        LazyVerticalGrid(
            modifier = Modifier.fillMaxSize(),
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(
                start = Dimens.screenPadding,
                end = Dimens.screenPadding,
                top = 32.dp,
                bottom = 32.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            itemsIndexed(folder.wallpapers) { index, wallpaper ->
                WallpaperTile(
                    uri = wallpaper.uri,
                    crop = wallpaper.crop,
                    index = index + 1,
                    onClick = { onEvent(FolderUiEvent.NavigateToWallpaper(wallpaper.id)) },
                    onLongClick = { onEvent(FolderUiEvent.ShowWallpaperActions(wallpaper)) },
                )
            }
        }
    }
}

@Composable
private fun Loading() {
    CenteredMessage(title = "LOADING")
}

@Composable
private fun NotFound() {
    CenteredMessage(
        title = "FOLDER NOT FOUND",
        description = "This folder may have been deleted.",
    )
}

@Composable
private fun EmptyFolder() {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewportHeight)
                .padding(Dimens.screenPadding),
            verticalArrangement = Arrangement.Center,
        ) {
            EmptyStateCard(
                title = "No wallpapers",
                description = "This folder doesn't contain any images.",
            )
        }
    }
}

@Composable
private fun CenteredMessage(
    title: String,
    description: String? = null,
) {
    StateMessage(
        modifier = Modifier.fillMaxSize(),
        title = title,
        description = description,
    )
}

@Preview(name = "Light Mode", showBackground = true, widthDp = 412, heightDp = 851)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 412, heightDp = 851)
@Composable
private fun FolderPreview() {
    WallmaticTheme {
        Folder(
            uiState = FolderUiState(
                isLoading = false,
                folder = previewFolder(),
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Light Mode", showBackground = true, widthDp = 412, heightDp = 851)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 412, heightDp = 851)
@Composable
private fun FolderEmptyPreview() {
    WallmaticTheme {
        Folder(
            uiState = FolderUiState(
                isLoading = false,
                folder = FullFolder(
                    id = 1,
                    name = "Wallpapers",
                    folderUri = "",
                    wallpapers = emptyList(),
                ),
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Light Mode", showBackground = true, widthDp = 412, heightDp = 851)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 412, heightDp = 851)
@Composable
private fun FolderErrorPreview() {
    WallmaticTheme {
        Folder(
            uiState = FolderUiState(
                isLoading = false,
                error = "Couldn't load this folder.",
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

private fun previewFolder() = FullFolder(
    id = 1,
    name = "Wallpapers",
    folderUri = "",
    wallpapers = (1..8).map { Wallpaper(uri = "", albumId = 1).apply { id = it } },
)
