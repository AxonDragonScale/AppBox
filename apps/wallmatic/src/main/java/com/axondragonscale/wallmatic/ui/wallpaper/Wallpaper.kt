package com.axondragonscale.wallmatic.ui.wallpaper

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.axondragonscale.commons.collectWithLifecycle
import com.axondragonscale.wallmatic.core.MAX_CROP_ZOOM
import com.axondragonscale.wallmatic.core.MIN_CROP_ZOOM
import com.axondragonscale.wallmatic.core.cropBox
import com.axondragonscale.wallmatic.database.entity.Wallpaper
import com.axondragonscale.wallmatic.model.WallpaperCrop
import com.axondragonscale.wallmatic.ui.component.ErrorState
import com.axondragonscale.wallmatic.ui.component.HorizontalRule
import com.axondragonscale.wallmatic.ui.component.StateMessage
import com.axondragonscale.wallmatic.ui.component.TextAction
import com.axondragonscale.wallmatic.ui.component.WallmaticConfirmDialog
import com.axondragonscale.wallmatic.ui.component.WallmaticSnackbarHost
import com.axondragonscale.wallmatic.ui.component.WallmaticTopBar
import com.axondragonscale.wallmatic.ui.component.WallpaperImageLoadState
import com.axondragonscale.wallmatic.ui.component.wallpaperModel
import com.axondragonscale.wallmatic.ui.theme.Dimens
import com.axondragonscale.wallmatic.ui.theme.LocalWallmaticDarkTheme
import com.axondragonscale.wallmatic.ui.theme.WallmaticSystemBars
import com.axondragonscale.wallmatic.ui.theme.WallmaticTextStyles
import com.axondragonscale.wallmatic.ui.theme.WallmaticTheme
import com.axondragonscale.wallmatic.ui.theme.wallmatic
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Created by Ronak Harkhani on 11/07/24
 */

@Composable
fun Wallpaper(
    modifier: Modifier = Modifier,
    wallpaperId: Int,
    edit: Boolean,
    onBack: () -> Unit,
) {
    val vm: WallpaperVM = koinViewModel { parametersOf(wallpaperId, edit) }
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }

    // Survives process death; the VM is restored from the route arguments, then the draft is replayed.
    var savedMode by rememberSaveable { mutableStateOf(WallpaperMode.View.name) }
    var savedFocalX by rememberSaveable { mutableFloatStateOf(Float.NaN) }
    var savedFocalY by rememberSaveable { mutableFloatStateOf(Float.NaN) }
    var savedZoom by rememberSaveable { mutableFloatStateOf(Float.NaN) }
    var restoreChecked by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoading, uiState.wallpaper, uiState.mode, uiState.draftCrop) {
        if (uiState.isLoading || uiState.wallpaper == null) return@LaunchedEffect
        if (!restoreChecked) {
            restoreChecked = true
            if (!savedFocalX.isNaN()) {
                val mode = WallpaperMode.entries.firstOrNull { it.name == savedMode } ?: uiState.mode
                val crop = WallpaperCrop(savedFocalX, savedFocalY, savedZoom)
                if (mode != uiState.mode || crop != uiState.draftCrop) {
                    vm.onEvent(WallpaperUiEvent.Restore(mode, crop))
                }
                return@LaunchedEffect
            }
        }
        savedMode = uiState.mode.name
        savedFocalX = uiState.draftCrop.focalX
        savedFocalY = uiState.draftCrop.focalY
        savedZoom = uiState.draftCrop.zoom
    }

    val back: () -> Unit = {
        when {
            uiState.wallpaper == null -> onBack()
            uiState.mode == WallpaperMode.Edit && showDiscardDialog -> showDiscardDialog = false
            uiState.mode == WallpaperMode.Edit && uiState.isDirty -> showDiscardDialog = true
            uiState.mode == WallpaperMode.Edit -> vm.onEvent(WallpaperUiEvent.Back)
            else -> onBack()
        }
    }

    BackHandler(enabled = uiState.mode == WallpaperMode.Edit, onBack = back)

    vm.uiEffect.collectWithLifecycle { effect ->
        when (effect) {
            is WallpaperUiEffect.ShowMessage -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Wallpaper(
            modifier = Modifier.fillMaxSize(),
            uiState = uiState,
            onBack = onBack,
            onEvent = { event ->
                when (event) {
                    WallpaperUiEvent.Back -> back()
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

    if (showDiscardDialog) {
        WallmaticConfirmDialog(
            title = "Discard changes?",
            message = "Your crop adjustments won't be saved.",
            confirmText = "Discard",
            onConfirm = {
                showDiscardDialog = false
                vm.onEvent(WallpaperUiEvent.Back)
            },
            onDismiss = { showDiscardDialog = false },
        )
    }
}

@Composable
private fun Wallpaper(
    modifier: Modifier = Modifier,
    uiState: WallpaperUiState,
    onBack: () -> Unit,
    onEvent: (WallpaperUiEvent) -> Unit,
) {
    val wallpaper = uiState.wallpaper

    when {
        uiState.isLoading -> WallpaperStateScaffold(onBack = onBack) {
            StateMessage(
                modifier = Modifier.fillMaxSize(),
                title = "LOADING",
            )
        }

        uiState.error != null -> WallpaperStateScaffold(onBack = onBack) {
            ErrorState(
                modifier = Modifier.fillMaxSize(),
                description = uiState.error,
                onAction = { onEvent(WallpaperUiEvent.RetryLoad) },
            )
        }

        wallpaper == null -> WallpaperStateScaffold(onBack = onBack) {
            StateMessage(
                modifier = Modifier.fillMaxSize(),
                title = "WALLPAPER NOT FOUND",
                description = "This wallpaper may have been deleted.",
            )
        }

        else -> Content(
            modifier = modifier,
            uiState = uiState,
            wallpaper = wallpaper,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun WallpaperStateScaffold(
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    WallmaticSystemBars()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.wallmatic.paper)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        WallmaticTopBar(
            title = "Wallpaper",
            onBack = onBack,
        )
        HorizontalRule(
            modifier = Modifier.padding(horizontal = Dimens.screenPadding),
            color = MaterialTheme.wallmatic.ink,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            content()
        }
    }
}

@Composable
private fun Content(
    modifier: Modifier = Modifier,
    uiState: WallpaperUiState,
    wallpaper: Wallpaper,
    onEvent: (WallpaperUiEvent) -> Unit,
) {
    val mode = uiState.mode
    val view = LocalView.current
    val darkTheme = LocalWallmaticDarkTheme.current

    var sourceAspect by remember(wallpaper.uri) { mutableStateOf<Float?>(null) }
    var chromeVisible by rememberSaveable(wallpaper.uri) { mutableStateOf(mode == WallpaperMode.Edit) }
    var chromeTouches by remember { mutableIntStateOf(0) }
    var isGesturing by remember { mutableStateOf(false) }

    DisposableEffect(mode) {
        val wasOn = view.keepScreenOn
        if (!view.isInEditMode && mode == WallpaperMode.Edit) view.keepScreenOn = true
        onDispose {
            if (!view.isInEditMode && mode == WallpaperMode.Edit) view.keepScreenOn = wasOn
        }
    }

    val chromeAlpha by animateFloatAsState(
        targetValue = if (chromeVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "chrome",
    )
    val guideAlpha by animateFloatAsState(
        targetValue = if (isGesturing) 1f else 0f,
        animationSpec = if (isGesturing) snap() else tween(durationMillis = 400),
        label = "guides",
    )

    val chromeOnPaper = chromeAlpha > 0.5f
    WallmaticSystemBars(
        lightStatusBarIcons = if (chromeOnPaper) !darkTheme else false,
        lightNavigationBarIcons = if (mode == WallpaperMode.Edit && chromeOnPaper) !darkTheme else false,
    )

    // A mode switch starts a fresh chrome timer; edit mode always opens with chrome.
    LaunchedEffect(mode) {
        if (mode == WallpaperMode.Edit) chromeVisible = true
        chromeTouches++
    }

    LaunchedEffect(chromeVisible, chromeTouches) {
        if (!chromeVisible) return@LaunchedEffect
        delay(3_000)
        chromeVisible = false
    }

    fun touch() {
        chromeTouches++
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val viewportAspect = constraints.maxWidth.toFloat() / constraints.maxHeight.toFloat()
        val geometry = sourceAspect?.let { cropGeometry(it, viewportAspect) }
        val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        when (mode) {
            WallpaperMode.View -> ViewerImage(
                wallpaper = wallpaper,
                onTap = { chromeVisible = !chromeVisible },
            )

            WallpaperMode.Edit -> {
                CropViewport(
                    modifier = Modifier.fillMaxSize(),
                    uri = wallpaper.uri,
                    sourceAspect = sourceAspect,
                    zoom = uiState.draftCrop.zoom,
                    focalX = uiState.draftCrop.focalX,
                    focalY = uiState.draftCrop.focalY,
                    onSourceAspect = { sourceAspect = it },
                    onGestureStart = {
                        chromeVisible = false
                        isGesturing = true
                    },
                    onGestureEnd = { isGesturing = false },
                    onTap = { chromeVisible = !chromeVisible },
                    onZoom = { onEvent(WallpaperUiEvent.ZoomChanged(it)) },
                    onFocus = { x, y -> onEvent(WallpaperUiEvent.FocusChanged(x, y)) },
                )

                ThirdsGuides(alpha = guideAlpha)
            }
        }

        val topScrimAlpha = 1f - chromeAlpha
        if (topScrimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusBarHeight + 24.dp)
                    .alpha(topScrimAlpha)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)
                        )
                    )
            )
        }

        val bottomScrimAlpha = if (mode == WallpaperMode.View) 1f else 1f - chromeAlpha
        if (bottomScrimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(navBarHeight + 24.dp)
                    .alpha(bottomScrimAlpha)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                        )
                    )
            )
        }

        if (chromeAlpha > 0f) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .alpha(chromeAlpha)
                    .background(MaterialTheme.wallmatic.paper)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    ),
            ) {
                WallmaticTopBar(
                    title = if (mode == WallpaperMode.Edit) "Adjust" else "Wallpaper",
                    onBack = { onEvent(WallpaperUiEvent.Back) },
                    trailing = {
                        if (mode == WallpaperMode.Edit) {
                            TextAction(
                                text = "Done",
                                enabled = uiState.isDirty && !uiState.isSaving,
                                onClick = { onEvent(WallpaperUiEvent.Save) },
                            )
                        } else {
                            TextAction(
                                text = "Adjust",
                                onClick = { onEvent(WallpaperUiEvent.EnterEdit) },
                            )
                        }
                    },
                )

                HorizontalRule(color = MaterialTheme.wallmatic.ink)
            }

            if (mode == WallpaperMode.Edit) {
                EditorFooter(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .alpha(chromeAlpha),
                    uiState = uiState,
                    onZoomChange = { target ->
                        touch()
                        val zoom = target.coerceIn(MIN_CROP_ZOOM, MAX_CROP_ZOOM)
                        onEvent(WallpaperUiEvent.ZoomChanged(zoom))
                        geometry?.let { crop ->
                            val x = clampFocal(uiState.draftCrop.focalX, crop.fractionX, zoom)
                            val y = clampFocal(uiState.draftCrop.focalY, crop.fractionY, zoom)
                            if (x != uiState.draftCrop.focalX || y != uiState.draftCrop.focalY) {
                                onEvent(WallpaperUiEvent.FocusChanged(x, y))
                            }
                        }
                    },
                    onCenter = {
                        touch()
                        onEvent(WallpaperUiEvent.Center)
                    },
                    onReset = {
                        touch()
                        onEvent(WallpaperUiEvent.Reset)
                    },
                )
            }
        }
    }
}

@Composable
private fun ViewerImage(
    modifier: Modifier = Modifier,
    wallpaper: Wallpaper,
    onTap: () -> Unit,
) {
    val hasUri = wallpaper.uri.isNotBlank()
    var attempt by remember(wallpaper.uri) { mutableIntStateOf(0) }
    val model = wallpaperModel(uri = wallpaper.uri, crop = wallpaper.crop, retryKey = attempt)
    val painter = rememberAsyncImagePainter(
        model = if (hasUri) model else null,
        contentScale = ContentScale.Crop,
    )
    val painterState by painter.state.collectAsState()
    val loadState = when {
        !hasUri -> WallpaperImageLoadState.Error
        painterState is AsyncImagePainter.State.Success -> WallpaperImageLoadState.Loaded
        painterState is AsyncImagePainter.State.Error -> WallpaperImageLoadState.Error
        else -> WallpaperImageLoadState.Loading
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap,
            ),
    ) {
        if (hasUri) {
            Image(
                modifier = Modifier.fillMaxSize(),
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
            )
        }

        when (loadState) {
            WallpaperImageLoadState.Loaded -> Unit
            WallpaperImageLoadState.Loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "LOADING",
                    style = WallmaticTextStyles.microStrong,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }
            WallpaperImageLoadState.Error -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                ImageLoadErrorPanel(
                    onRetry = { attempt++ },
                )
            }
        }
    }
}

@Composable
private fun ImageLoadErrorPanel(
    modifier: Modifier = Modifier,
    onRetry: () -> Unit,
) {
    val colors = MaterialTheme.wallmatic

    Column(
        modifier = modifier
            .padding(24.dp)
            .widthIn(max = 280.dp)
            .background(colors.paper)
            .border(1.dp, colors.ink)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "COULDN'T LOAD WALLPAPER",
            style = WallmaticTextStyles.microStrong,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "The file may have been moved or access revoked.",
            style = WallmaticTextStyles.caption,
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        TextAction(
            text = "Retry",
            onClick = onRetry,
        )
    }
}

@Composable
private fun CropViewport(
    modifier: Modifier = Modifier,
    uri: String,
    sourceAspect: Float?,
    zoom: Float,
    focalX: Float,
    focalY: Float,
    onSourceAspect: (Float) -> Unit,
    onGestureStart: () -> Unit,
    onGestureEnd: () -> Unit,
    onTap: () -> Unit,
    onZoom: (Float) -> Unit,
    onFocus: (Float, Float) -> Unit,
) {
    val currentZoom by rememberUpdatedState(zoom)
    val currentFocalX by rememberUpdatedState(focalX)
    val currentFocalY by rememberUpdatedState(focalY)

    val hasUri = uri.isNotBlank()
    var attempt by remember(uri) { mutableIntStateOf(0) }
    var timedOut by remember(uri, attempt) { mutableStateOf(false) }
    val model = wallpaperModel(uri = uri, crop = WallpaperCrop.Default, retryKey = attempt)
    val painter = rememberAsyncImagePainter(
        model = if (hasUri) model else null,
        contentScale = ContentScale.Fit,
    )
    val painterState by painter.state.collectAsState()
    val successImage = (painterState as? AsyncImagePainter.State.Success)?.result?.image
    val successAspect = successImage
        ?.takeIf { it.height > 0 }
        ?.let { it.width.toFloat() / it.height }
    val imageAspect = sourceAspect ?: successAspect
    val loadState = when {
        !hasUri -> WallpaperImageLoadState.Error
        painterState is AsyncImagePainter.State.Success ->
            if (successImage != null && successImage.height > 0) {
                WallpaperImageLoadState.Loaded
            } else {
                WallpaperImageLoadState.Error
            }
        painterState is AsyncImagePainter.State.Error -> WallpaperImageLoadState.Error
        timedOut -> WallpaperImageLoadState.Error
        else -> WallpaperImageLoadState.Loading
    }

    LaunchedEffect(uri, attempt) {
        if (hasUri) {
            delay(15_000)
            if (painter.state.value !is AsyncImagePainter.State.Success) {
                timedOut = true
            }
        }
    }

    LaunchedEffect(uri, successAspect) {
        if (successAspect != null) onSourceAspect(successAspect)
    }

    Box(modifier = modifier) {
        if (hasUri) {
            Image(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (imageAspect == null || loadState != WallpaperImageLoadState.Loaded) {
                            alpha = 0f
                        } else {
                            alpha = 1f
                            applyCropTransform(imageAspect, zoom, focalX, focalY)
                        }
                    },
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Fit,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(imageAspect) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)

                        var started = false
                        var pastSlop = false
                        var gestureZoom = currentZoom
                        var gestureFocalX = currentFocalX
                        var gestureFocalY = currentFocalY

                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.none { it.pressed }) break

                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()

                            if (!pastSlop) {
                                pastSlop = panChange.getDistance() > viewConfiguration.touchSlop ||
                                    abs(1f - zoomChange) > 0.01f
                                if (!pastSlop) continue
                            }

                            val aspect = imageAspect
                            if (aspect == null) continue

                            if (!started) {
                                started = true
                                onGestureStart()
                            }

                            val targetAspect = size.width.toFloat() / size.height.toFloat()
                            val crop = cropGeometry(aspect, targetAspect)
                            val fractionX = crop.fractionX
                            val fractionY = crop.fractionY

                            val newZoom = (gestureZoom * zoomChange).coerceIn(MIN_CROP_ZOOM, MAX_CROP_ZOOM)
                            if (newZoom != gestureZoom) {
                                gestureZoom = newZoom
                                gestureFocalX = clampFocal(gestureFocalX, fractionX, gestureZoom)
                                gestureFocalY = clampFocal(gestureFocalY, fractionY, gestureZoom)
                                onZoom(gestureZoom)
                            }

                            if (panChange != Offset.Zero) {
                                gestureFocalX = clampFocal(
                                    gestureFocalX - panChange.x * fractionX / (size.width * gestureZoom),
                                    fractionX,
                                    gestureZoom,
                                )
                                gestureFocalY = clampFocal(
                                    gestureFocalY - panChange.y * fractionY / (size.height * gestureZoom),
                                    fractionY,
                                    gestureZoom,
                                )
                                onFocus(gestureFocalX, gestureFocalY)
                            }

                            event.changes.forEach { change ->
                                if (change.positionChanged()) change.consume()
                            }
                        }

                        if (started) onGestureEnd() else onTap()
                    }
                },
        )

        when (loadState) {
            WallpaperImageLoadState.Loaded -> Unit
            WallpaperImageLoadState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "LOADING",
                    style = WallmaticTextStyles.microStrong,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }
            WallpaperImageLoadState.Error -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                ImageLoadErrorPanel(
                    onRetry = { attempt++ },
                )
            }
        }
    }
}

@Composable
private fun ThirdsGuides(
    modifier: Modifier = Modifier,
    alpha: Float,
) {
    if (alpha <= 0f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val color = Color.White.copy(alpha = 0.28f * alpha)
        val stroke = 1.dp.toPx()
        for (step in 1..2) {
            val x = size.width * step / 3f
            drawLine(color, Offset(x, 0f), Offset(x, size.height), stroke)
            val y = size.height * step / 3f
            drawLine(color, Offset(0f, y), Offset(size.width, y), stroke)
        }
    }
}

@Composable
private fun EditorFooter(
    modifier: Modifier = Modifier,
    uiState: WallpaperUiState,
    onZoomChange: (Float) -> Unit,
    onCenter: () -> Unit,
    onReset: () -> Unit,
) {
    val colors = MaterialTheme.wallmatic
    val centered = uiState.draftCrop.focalX == 0.5f && uiState.draftCrop.focalY == 0.5f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.paper)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            ),
    ) {
        HorizontalRule(color = colors.ink)

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ZOOM",
                    style = WallmaticTextStyles.microStrong,
                    color = colors.inkMuted,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = zoomLabel(uiState.draftCrop.zoom),
                    style = WallmaticTextStyles.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                )
            }

            ZoomRail(
                zoom = uiState.draftCrop.zoom,
                onZoomChange = onZoomChange,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextAction(
                    text = "Center",
                    enabled = !centered,
                    onClick = onCenter,
                )
                TextAction(
                    text = "Reset",
                    enabled = !centered || uiState.draftCrop.zoom != 1f,
                    onClick = onReset,
                )
            }
        }
    }
}

@Composable
private fun ZoomRail(
    modifier: Modifier = Modifier,
    zoom: Float,
    onZoomChange: (Float) -> Unit,
) {
    val colors = MaterialTheme.wallmatic
    val currentOnZoomChange by rememberUpdatedState(onZoomChange)
    val currentZoom by rememberUpdatedState(zoom)
    val thumbSize = 10.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .systemGestureExclusion()
            .pointerInput(Unit) {
                val thumbPx = thumbSize.toPx()
                val usableWidthPx = size.width - thumbPx

                fun zoomAt(x: Float): Float {
                    if (usableWidthPx <= 0f) return MIN_CROP_ZOOM
                    val fraction = ((x - thumbPx / 2) / usableWidthPx).coerceIn(0f, 1f)
                    return zoomForFraction(fraction)
                }

                var lastZoom = currentZoom

                fun emit(x: Float) {
                    val value = zoomAt(x)
                    if (value == lastZoom) return
                    lastZoom = value
                    currentOnZoomChange(value)
                }

                awaitEachGesture {
                    val down = awaitFirstDown()
                    lastZoom = currentZoom
                    emit(down.position.x)

                    drag(down.id) { change ->
                        change.consume()
                        emit(change.position.x)
                    }
                }
            },
    ) {
        val usableWidth = maxWidth - thumbSize

        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerY = size.height / 2
            drawLine(
                color = colors.ruleSoft,
                start = Offset(0f, centerY),
                end = Offset(size.width, centerY),
                strokeWidth = 1.dp.toPx(),
            )
            ZoomTicks.indices.forEach { index ->
                val x = size.width * index / (ZoomTicks.size - 1)
                drawLine(
                    color = colors.ink,
                    start = Offset(x, centerY - 2.dp.toPx()),
                    end = Offset(x, centerY + 2.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = usableWidth * zoomFraction(zoom))
                .size(thumbSize)
                .background(colors.primary),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .semantics {
                    contentDescription = "Zoom"
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = zoom,
                        range = MIN_CROP_ZOOM..MAX_CROP_ZOOM,
                        steps = 0,
                    )
                    setProgress { target ->
                        currentOnZoomChange(quantizeZoom(target))
                        true
                    }
                },
        )
    }
}

private val ZoomTicks = List(7) { index ->
    MIN_CROP_ZOOM + (MAX_CROP_ZOOM - MIN_CROP_ZOOM) * index / 6f
}

private fun zoomFraction(zoom: Float): Float = ((zoom - MIN_CROP_ZOOM) / (MAX_CROP_ZOOM - MIN_CROP_ZOOM))
    .coerceIn(0f, 1f)

private fun zoomForFraction(fraction: Float): Float =
    quantizeZoom(MIN_CROP_ZOOM + fraction * (MAX_CROP_ZOOM - MIN_CROP_ZOOM))

private fun quantizeZoom(zoom: Float): Float =
    (zoom.coerceIn(MIN_CROP_ZOOM, MAX_CROP_ZOOM) * 100f).roundToInt() / 100f

private data class CropGeometry(
    val fractionX: Float,
    val fractionY: Float,
)

private fun cropGeometry(sourceAspect: Float, targetAspect: Float): CropGeometry {
    val box = cropBox(sourceAspect, targetAspect, WallpaperCrop.Default)
    return CropGeometry(fractionX = box.width, fractionY = box.height)
}

private fun clampFocal(focal: Float, fraction: Float, zoom: Float): Float {
    val half = fraction / (2f * zoom)
    return focal.coerceIn(half, 1f - half)
}

private fun zoomLabel(zoom: Float): String {
    val rounded = (zoom * 10f).roundToInt() / 10f
    val text = if (rounded % 1f == 0f) {
        rounded.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
    return "$text×"
}

private fun GraphicsLayerScope.applyCropTransform(
    sourceAspect: Float,
    zoom: Float,
    focalX: Float,
    focalY: Float,
) {
    if (sourceAspect <= 0f || size.width <= 0f || size.height <= 0f) return

    val targetAspect = size.width / size.height
    val sourceHeight = 1f / sourceAspect
    val box = cropBox(sourceAspect, targetAspect, WallpaperCrop(focalX, focalY, zoom))
    val cropWidth = box.width
    val cropHeight = box.height
    if (cropWidth <= 0f || cropHeight <= 0f) return

    val fit = min(size.width, size.height / sourceHeight)
    val scale = size.width / cropWidth / fit
    val offsetX = (size.width - fit) / 2f
    val offsetY = (size.height - sourceHeight * fit) / 2f

    scaleX = scale
    scaleY = scale
    transformOrigin = TransformOrigin(0f, 0f)
    translationX = -box.left * (size.width / cropWidth) - scale * offsetX
    translationY = -box.top * (size.height / cropHeight) - scale * offsetY
    clip = true
}

@Composable
private fun Message(
    title: String,
    description: String? = null,
) {
    StateMessage(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.wallmatic.paper),
        title = title,
        description = description,
    )
}

@Preview(name = "Light Mode", showBackground = true, widthDp = 412, heightDp = 915)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 412, heightDp = 915)
@Composable
private fun WallpaperViewPreview() {
    WallmaticTheme {
        Wallpaper(
            uiState = WallpaperUiState(
                isLoading = false,
                wallpaper = Wallpaper(uri = "", albumId = 1).apply { id = 1 },
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Light Mode", showBackground = true, widthDp = 412, heightDp = 915)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 412, heightDp = 915)
@Composable
private fun WallpaperEditPreview() {
    WallmaticTheme {
        Wallpaper(
            uiState = WallpaperUiState(
                isLoading = false,
                wallpaper = Wallpaper(uri = "", albumId = 1).apply { id = 1 },
                mode = WallpaperMode.Edit,
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Light Mode", showBackground = true, widthDp = 412, heightDp = 915)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 412, heightDp = 915)
@Composable
private fun WallpaperEditAdjustedPreview() {
    WallmaticTheme {
        Wallpaper(
            uiState = WallpaperUiState(
                isLoading = false,
                wallpaper = Wallpaper(
                    uri = "",
                    albumId = 1,
                    crop = WallpaperCrop(focalX = 0.42f, focalY = 0.5f, zoom = 2f),
                ).apply { id = 1 },
                mode = WallpaperMode.Edit,
                draftCrop = WallpaperCrop(focalX = 0.38f, focalY = 0.5f, zoom = 2.5f),
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Light Mode", showBackground = true, widthDp = 412, heightDp = 915)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 412, heightDp = 915)
@Composable
private fun WallpaperErrorPreview() {
    WallmaticTheme {
        Wallpaper(
            uiState = WallpaperUiState(
                isLoading = false,
                error = "Couldn't load this wallpaper.",
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Light Mode", showBackground = true, widthDp = 412, heightDp = 915)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 412, heightDp = 915)
@Composable
private fun WallpaperMissingPreview() {
    WallmaticTheme {
        Wallpaper(
            uiState = WallpaperUiState(isLoading = false, wallpaper = null),
            onBack = {},
            onEvent = {},
        )
    }
}
