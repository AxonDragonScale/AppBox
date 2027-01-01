package com.axondragonscale.wallmatic.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Created by Ronak Harkhani on 12/11/26
 */

/**
 * Overrides the system bar icon appearance while this screen is composed. [lightStatusBarIcons]
 * and [lightNavigationBarIcons] are true for dark icons over a light surface; null falls back to
 * the app theme's edition.
 */
@Composable
fun WallmaticSystemBars(
    lightStatusBarIcons: Boolean? = null,
    lightNavigationBarIcons: Boolean? = null,
) {
    val view = LocalView.current
    val appLightIcons = !LocalWallmaticDarkTheme.current
    val lightStatus = lightStatusBarIcons ?: appLightIcons
    val lightNav = lightNavigationBarIcons ?: appLightIcons

    DisposableEffect(view, lightStatus, lightNav, appLightIcons) {
        if (!view.isInEditMode) {
            view.context.findActivity()?.window?.let { window ->
                applySystemBarIcons(window, view, lightStatus, lightNav)
            }
        }
        onDispose {
            if (!view.isInEditMode) {
                view.context.findActivity()?.window?.let { window ->
                    applySystemBarIcons(window, view, appLightIcons, appLightIcons)
                }
            }
        }
    }
}

private fun applySystemBarIcons(window: Window, view: View, lightStatus: Boolean, lightNav: Boolean) {
    window.isStatusBarContrastEnforced = false
    window.isNavigationBarContrastEnforced = false
    WindowCompat.getInsetsController(window, view).apply {
        isAppearanceLightStatusBars = lightStatus
        isAppearanceLightNavigationBars = lightNav
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
