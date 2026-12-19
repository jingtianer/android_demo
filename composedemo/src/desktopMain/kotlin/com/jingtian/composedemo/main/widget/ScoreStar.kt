package com.jingtian.composedemo.main.widget

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

@Composable
actual fun ColumnScope.ScoreStar(itemScore: Float, modifier: Modifier, height: Dp) {
    DesktopStarRateView(enable = false, initialScore = itemScore, modifier = modifier, height = height)
}