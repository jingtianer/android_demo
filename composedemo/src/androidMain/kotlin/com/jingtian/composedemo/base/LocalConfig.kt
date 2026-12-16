package com.jingtian.composedemo.base

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

@Composable
actual fun screenWidth(): Float = LocalConfiguration.current.screenWidthDp.toFloat()

@Composable
actual fun screenHeight(): Float = LocalConfiguration.current.screenWidthDp.toFloat()