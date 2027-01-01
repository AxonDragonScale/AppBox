package com.axondragonscale.limitless.ui.devtools

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Release counterpart of the debug screen: `:core:devtools` is not on this build's classpath.
 * The route stays in the nav graph, and Settings keeps its entry point behind
 * `BuildConfig.DEV_TOOLS`, so this destination is unreachable.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun LimitlessDevTools(modifier: Modifier = Modifier) = Unit
