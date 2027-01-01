package com.axondragonscale.wallmatic.ui.library

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.axondragonscale.wallmatic.model.FullAlbum
import com.axondragonscale.wallmatic.model.FullFolder
import com.axondragonscale.wallmatic.model.ScreenConfig
import com.axondragonscale.wallmatic.model.WallmaticConfig
import com.axondragonscale.wallmatic.ui.Route
import com.axondragonscale.wallmatic.ui.component.AlbumCard
import com.axondragonscale.wallmatic.ui.component.AlbumNameDialog
import com.axondragonscale.wallmatic.ui.component.EmptyAlbumScreen
import com.axondragonscale.wallmatic.ui.component.ErrorState
import com.axondragonscale.wallmatic.ui.component.Masthead
import com.axondragonscale.wallmatic.ui.component.StateMessage
import com.axondragonscale.wallmatic.ui.component.WallmaticConfirmDialog
import com.axondragonscale.wallmatic.ui.component.WallmaticFab
import com.axondragonscale.wallmatic.ui.component.WallmaticSnackbarHost
import com.axondragonscale.wallmatic.ui.theme.Dimens
import com.axondragonscale.wallmatic.ui.theme.WallmaticTheme
import com.axondragonscale.wallmatic.ui.theme.wallmatic
import com.axondragonscale.wallmatic.ui.util.adaptiveGridColumns
import com.axondragonscale.wallmatic.ui.util.countSummary
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * Created by Ronak Harkhani on 09/06/24
 */

@Composable
fun Library(
    modifier: Modifier = Modifier,
    onNavigate: (Route) -> Unit,
    openCreateAlbumDialog: Boolean = false,
    onOpenCreateAlbumDialogHandled: () -> Unit = {},
) {
    val vm: LibraryVM = koinViewModel()
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showCreateAlbumDialog by rememberSaveable { mutableStateOf(false) }
    var renameAlbumDialog by rememberSaveable { mutableStateOf<Int?>(null) }
    var albumActionsDialog by rememberSaveable { mutableStateOf<Int?>(null) }
    var deleteAlbumDialog by rememberSaveable { mutableStateOf<Int?>(null) }

    // Ids, not snapshots: a sync must not leave a stale album next to a live menu.
    val renameAlbum = renameAlbumDialog?.let { id -> uiState.albums.firstOrNull { it.id == id } }
    val actionsAlbum = albumActionsDialog?.let { id -> uiState.albums.firstOrNull { it.id == id } }
    val deleteAlbum = deleteAlbumDialog?.let { id -> uiState.albums.firstOrNull { it.id == id } }

    LaunchedEffect(uiState.albums, uiState.isLoading) {
        if (uiState.isLoading || uiState.error != null) return@LaunchedEffect
        if (renameAlbumDialog != null && renameAlbum == null) renameAlbumDialog = null
        if (albumActionsDialog != null && actionsAlbum == null) albumActionsDialog = null
        if (deleteAlbumDialog != null && deleteAlbum == null) deleteAlbumDialog = null
    }

    LaunchedEffect(openCreateAlbumDialog) {
        if (openCreateAlbumDialog) {
            showCreateAlbumDialog = true
            onOpenCreateAlbumDialogHandled()
        }
    }

    vm.uiEffect.collectWithLifecycle { uiEffect ->
        when (uiEffect) {
            is LibraryUiEffect.NavigateToAlbum ->
                onNavigate(Route.Album(uiEffect.albumId))
            is LibraryUiEffect.ShowMessage -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(uiEffect.message)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Library(
            modifier = Modifier.fillMaxSize(),
            uiState = uiState,
            onEvent = {
                when (it) {
                    is LibraryUiEvent.ShowCreateAlbumDialog ->
                        showCreateAlbumDialog = true

                    is LibraryUiEvent.ShowAlbumActionsDialog ->
                        albumActionsDialog = it.album.id

                    is LibraryUiEvent.NavigateToAlbum ->
                        onNavigate(Route.Album(it.albumId))

                    else -> vm.onEvent(it)
                }
            },
        )

        WallmaticSnackbarHost(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 88.dp),
            hostState = snackbarHostState,
        )
    }

    if (showCreateAlbumDialog) {
        AlbumNameDialog(
            onDismiss = { showCreateAlbumDialog = false },
            onConfirm = { albumName ->
                vm.onEvent(LibraryUiEvent.CreateAlbum(albumName = albumName))
            },
        )
    }

    renameAlbum?.let { album ->
        AlbumNameDialog(
            currentAlbumName = album.name,
            title = "Rename album",
            helper = null,
            confirmText = "Save",
            onDismiss = { renameAlbumDialog = null },
            onConfirm = { albumName ->
                vm.onEvent(LibraryUiEvent.RenameAlbum(albumId = album.id, albumName = albumName))
            },
        )
    }

    actionsAlbum?.let { album ->
        AlbumActionsOverlay(
            album = album,
            targetLabel = uiState.targetLabelFor(album.id),
            targets = uiState.targetsFor(album.id),
            applying = uiState.isApplying,
            onSetActive = { target ->
                albumActionsDialog = null
                vm.onEvent(LibraryUiEvent.SetActive(album.id, target))
            },
            onRename = {
                albumActionsDialog = null
                renameAlbumDialog = album.id
            },
            onDelete = {
                albumActionsDialog = null
                deleteAlbumDialog = album.id
            },
            onDismiss = { albumActionsDialog = null },
        )
    }

    deleteAlbum?.let { album ->
        WallmaticConfirmDialog(
            title = "Delete album",
            message = "\"${album.name}\" and its folders and wallpapers will be removed from Wallmatic. Your files stay on your device.",
            onConfirm = {
                deleteAlbumDialog = null
                vm.onEvent(LibraryUiEvent.DeleteAlbum(album.id))
            },
            onDismiss = { deleteAlbumDialog = null },
        )
    }
}

@Composable
private fun Library(
    modifier: Modifier = Modifier,
    uiState: LibraryUiState,
    onEvent: (LibraryUiEvent) -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = Dimens.maxContentWidth)
                .fillMaxWidth()
                .fillMaxHeight(),
        ) {
            when {
                uiState.isLoading -> Loading()

                uiState.error != null -> ErrorState(
                    modifier = Modifier.fillMaxSize(),
                    description = uiState.error,
                    onAction = { onEvent(LibraryUiEvent.RetryLoad) },
                )

                uiState.albums.isEmpty() -> EmptyAlbumScreen(
                    eyebrow = "GET STARTED",
                    title = "No albums yet.",
                    description = "An album is a folder of wallpapers. Create one to start rotating.",
                    steps = listOf("Create an album", "Add wallpapers", "Set it active"),
                    actionText = "Create album",
                    onAction = { onEvent(LibraryUiEvent.ShowCreateAlbumDialog) },
                )

                else -> AlbumGrid(
                    uiState = uiState,
                    onAlbumClick = { onEvent(LibraryUiEvent.NavigateToAlbum(it.id)) },
                    onAlbumLongClick = { onEvent(LibraryUiEvent.ShowAlbumActionsDialog(it)) },
                )
            }

            if (!uiState.isLoading && uiState.error == null && uiState.albums.isNotEmpty()) {
                WallmaticFab(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = Dimens.fabEndInset, bottom = Dimens.fabBottomInset),
                    onClick = { onEvent(LibraryUiEvent.ShowCreateAlbumDialog) },
                )
            }
        }
    }
}

@Composable
private fun Loading() {
    StateMessage(
        modifier = Modifier.fillMaxSize(),
        title = "LOADING",
    )
}

@Composable
private fun AlbumGrid(
    modifier: Modifier = Modifier,
    uiState: LibraryUiState,
    onAlbumClick: (FullAlbum) -> Unit,
    onAlbumLongClick: (FullAlbum) -> Unit,
) {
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
                top = 24.dp,
                bottom = Dimens.gridBottomInset,
            ),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(24.dp),
        ) {
            items(uiState.albums, key = { it.id }) { album ->
                AlbumCard(
                    title = album.name,
                    subtitle = album.countSummary(),
                    cover = album.cover,
                    target = uiState.targetLabelFor(album.id),
                    onClick = { onAlbumClick(album) },
                    onLongClick = { onAlbumLongClick(album) },
                )
            }
        }
    }
}

@Preview(name = "Light Mode", showBackground = true, widthDp = 412, heightDp = 787)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 412, heightDp = 787)
@Composable
private fun LibraryPreview() {
    WallmaticTheme {
        Column(modifier = Modifier.background(MaterialTheme.wallmatic.paper)) {
            Masthead(section = "Library")
            Library(
                uiState = previewState(),
                onEvent = {},
            )
        }
    }
}

@Preview(name = "Tablet", showBackground = true, widthDp = 840, heightDp = 600)
@Composable
private fun LibraryTabletPreview() {
    WallmaticTheme {
        Column(modifier = Modifier.background(MaterialTheme.wallmatic.paper)) {
            Masthead(section = "Library")
            Library(
                uiState = previewState().copy(gridSize = 3),
                onEvent = {},
            )
        }
    }
}

@Preview(name = "Light Mode", showBackground = true, widthDp = 412, heightDp = 787)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 412, heightDp = 787)
@Composable
private fun LibraryEmptyPreview() {
    WallmaticTheme {
        Column(modifier = Modifier.background(MaterialTheme.wallmatic.paper)) {
            Masthead(section = "Library")
            Library(
                uiState = LibraryUiState(isLoading = false),
                onEvent = {},
            )
        }
    }
}

@Preview(name = "Light Mode", showBackground = true, widthDp = 412, heightDp = 787)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 412, heightDp = 787)
@Composable
private fun LibraryErrorPreview() {
    WallmaticTheme {
        Column(modifier = Modifier.background(MaterialTheme.wallmatic.paper)) {
            Masthead(section = "Library")
            Library(
                uiState = LibraryUiState(isLoading = false, error = "Couldn't load your albums."),
                onEvent = {},
            )
        }
    }
}

private fun previewState() = LibraryUiState(
    isLoading = false,
    albums = listOf(
        previewAlbum(id = 1, name = "Test", folders = 1, wallpapers = 24),
        previewAlbum(id = 2, name = "Nature", folders = 1, wallpapers = 24),
        previewAlbum(id = 3, name = "City", folders = 1, wallpapers = 12),
        previewAlbum(id = 4, name = "Space", folders = 1, wallpapers = 31),
    ),
    config = WallmaticConfig(
        mirrorHomeForLock = false,
        home = ScreenConfig(albumId = 1),
        lock = ScreenConfig(albumId = 3),
    ),
)

private fun previewAlbum(id: Int, name: String, folders: Int, wallpapers: Int) = FullAlbum(
    id = id,
    name = name,
    folders = List(folders) { index ->
        FullFolder(
            id = index + 1,
            name = "Folder",
            folderUri = "",
            wallpapers = emptyList(),
        )
    },
    wallpapers = List(wallpapers) { Wallpaper(uri = "", albumId = id) },
)
