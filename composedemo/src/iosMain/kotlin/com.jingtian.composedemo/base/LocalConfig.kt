package com.jingtian.composedemo.base

import androidx.compose.runtime.Composable
import com.jingtian.composedemo.ui.theme.LocalDeviceRealDensity
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.UIKit.UIScreen

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun screenWidth(): Float {
    return UIScreen.mainScreen.bounds.useContents { size.width }.toFloat()
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun screenHeight(): Float {
    return UIScreen.mainScreen.bounds.useContents { size.height }.toFloat()
}