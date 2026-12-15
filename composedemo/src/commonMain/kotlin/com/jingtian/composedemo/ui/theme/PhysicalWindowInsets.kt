package com.jingtian.composedemo.ui.theme

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import com.jingtian.composedemo.BuildKonfig

/** Keep iOS system insets in physical pixels independently of the app's UI density. */
@Composable
fun physicalWindowInsets(insets: WindowInsets): WindowInsets {
    if (!BuildKonfig.isIOS) return insets

    val density = LocalDeviceRealDensity.current
    val direction = LocalLayoutDirection.current
    return WindowInsets(
        left = insets.getLeft(density, direction),
        top = insets.getTop(density),
        right = insets.getRight(density, direction),
        bottom = insets.getBottom(density),
    )
}

@Composable
fun Modifier.physicalWindowInsetsPadding(insets: WindowInsets): Modifier =
    windowInsetsPadding(physicalWindowInsets(insets))
