package com.jingtian.composedemo.base

import androidx.compose.runtime.Composable
import com.jingtian.composedemo.ui.theme.LocalDesktopConst
import com.jingtian.composedemo.ui.theme.LocalDeviceRealDensity

@Composable
actual fun screenWidth(): Float {
    return LocalDesktopConst.current.screenWidthDp.value
}

@Composable
actual fun screenHeight(): Float {
    return LocalDesktopConst.current.screenHeightDp.value
}