package com.jingtian.composedemo.base

import androidx.compose.runtime.Composable

@Composable
expect fun screenWidth(): Float

@Composable
expect fun screenHeight(): Float