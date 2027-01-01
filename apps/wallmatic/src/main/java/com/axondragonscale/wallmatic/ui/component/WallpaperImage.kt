package com.axondragonscale.wallmatic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.axondragonscale.wallmatic.model.WallpaperCrop
import com.axondragonscale.wallmatic.ui.theme.WallmaticTextStyles
import com.axondragonscale.wallmatic.ui.theme.wallmatic

/**
 * Created by Ronak Harkhani on 12/11/26
 */

internal enum class WallpaperImageLoadState { Loading, Loaded, Error }

/**
 * Coil image with visible loading and retryable failure states. [content] draws over the image
 * (badges, marks) and [compact] switches to an icon-only fallback for tiny thumbnails.
 */
@Composable
fun WallpaperImage(
    modifier: Modifier = Modifier,
    uri: String?,
    crop: WallpaperCrop = WallpaperCrop.Default,
    contentScale: ContentScale = ContentScale.Crop,
    compact: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val colors = MaterialTheme.wallmatic
    val hasUri = !uri.isNullOrBlank()
    var attempt by remember(uri) { mutableIntStateOf(0) }
    var loadState by remember(uri) {
        mutableStateOf(if (hasUri) WallpaperImageLoadState.Loading else WallpaperImageLoadState.Error)
    }
    val model = wallpaperModel(uri = uri, crop = crop, retryKey = attempt)

    Box(modifier = modifier) {
        if (hasUri) {
            AsyncImage(
                modifier = Modifier.fillMaxSize(),
                model = model,
                contentDescription = null,
                contentScale = contentScale,
                onLoading = { loadState = WallpaperImageLoadState.Loading },
                onSuccess = { loadState = WallpaperImageLoadState.Loaded },
                onError = { loadState = WallpaperImageLoadState.Error },
            )
        }

        when (loadState) {
            WallpaperImageLoadState.Loaded -> Unit

            WallpaperImageLoadState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.paperHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (compact) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(colors.primary.copy(alpha = 0.35f))
                    )
                } else {
                    Text(
                        text = "LOADING",
                        style = WallmaticTextStyles.microStrong,
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            WallpaperImageLoadState.Error -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.paperLow)
                    .then(
                        if (compact) {
                            Modifier.clickable {
                                loadState = WallpaperImageLoadState.Loading
                                attempt++
                            }
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (compact) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "COULDN'T LOAD",
                            style = WallmaticTextStyles.microStrong,
                            color = colors.ink,
                            textAlign = TextAlign.Center,
                        )
                        TextAction(
                            text = "Retry",
                            compact = true,
                            onClick = {
                                loadState = WallpaperImageLoadState.Loading
                                attempt++
                            },
                        )
                    }
                }
            }
        }

        content()
    }
}
