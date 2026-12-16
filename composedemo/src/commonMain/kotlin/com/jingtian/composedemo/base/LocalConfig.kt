package com.jingtian.composedemo.base

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo

@Composable
fun screenWidth(): Float = LocalWindowInfo.current.containerDpSize.width.value

@Composable
fun screenHeight(): Float = LocalWindowInfo.current.containerDpSize.height.value