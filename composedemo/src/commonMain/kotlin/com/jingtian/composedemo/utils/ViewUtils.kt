package com.jingtian.composedemo.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.jingtian.composedemo.ui.theme.LocalDeviceRealDensity

@Composable
fun Dp.dpValue(): Float = with(LocalDensity.current) {
    this@dpValue.roundToPx().toFloat()
}

@Composable
fun Dp.deviceRealDp(): Dp = with(LocalDeviceRealDensity.current) {
    this@deviceRealDp.roundToPx()
}.let {
    with(LocalDensity.current) {
        it.toDp()
    }
}