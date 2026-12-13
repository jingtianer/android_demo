package com.jingtian.composedemo.main.widget

import android.view.ViewGroup
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jingtian.composedemo.ui.widget.StarRateView
import com.jingtian.composedemo.utils.AppTheme
import com.jingtian.composedemo.utils.ViewUtils.commonConfig
import com.jingtian.composedemo.viewmodels.AppThemeViewModel
import com.jingtian.composedemo.viewmodels.appThemeViewModel

@Composable
actual fun ColumnScope.ScoreStar(itemScore: Float, modifier: Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .align(Alignment.CenterHorizontally)
    ) {
        val viewModel: AppThemeViewModel = appThemeViewModel()
        val isDark = viewModel.rememberIsDark()
        val density = LocalDensity.current
        AndroidView(
            factory = { context ->
                StarRateView(context).commonConfig(isDark).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    updateStarConfig(starPadding = with(density) { 2.dp.toPx() })
                }
            },
            modifier = Modifier
                .wrapContentWidth()
                .height(30.dp)
                .align(Alignment.Center),
            update = {
                it.commonConfig(isDark)
                it.setScore(itemScore)
                it.updateStarConfig(starPadding = with(density) { 2.dp.toPx() })
                it.layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    with(density) { 30.dp.roundToPx() })
            })
    }
}