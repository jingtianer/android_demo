package com.jingtian.composedemo.main.widget

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jingtian.composedemo.ui.theme.LocalDeviceRealDensity
import com.jingtian.composedemo.utils.AppTheme
import com.jingtian.composedemo.viewmodels.AppThemeViewModel
import com.jingtian.composedemo.viewmodels.appThemeViewModel
import demoapp.composedemo.generated.resources.*
import kotlinx.datetime.format.Padding
import org.jetbrains.compose.resources.painterResource
import kotlin.math.max

@Composable
fun DesktopStarRateView(
    modifier: Modifier = Modifier,
    enable: Boolean = true,
    initialScore: Float = 0f,
    onScoreChange: (Float) -> Unit = {}
) {
    val appThemeViewModel: AppThemeViewModel = appThemeViewModel()
    val isNight = appThemeViewModel.rememberIsDark()

    @Composable
    fun RowScope.StarView(score: Int, currentSore: Int, onClick: (Int) -> Unit) {
        Image(
            painter = if (isNight) {
                if (currentSore >= score) {
                    painterResource(Res.drawable.star_high_lighted_night)
                } else {
                    painterResource(Res.drawable.star_night)
                }
            } else {
                if (currentSore >= score) {
                    painterResource(Res.drawable.star_high_lighted)
                } else {
                    painterResource(Res.drawable.star)
                }
            },
            contentDescription = "评分: $score",
            modifier = Modifier.size(30.dp).weight(1f, fill = false)
                .clickable(enabled = enable, interactionSource = null, indication = null) {
                    if (enable) {
                        if (score == currentSore) {
                            onClick(max(score - 1, 0))
                        } else {
                            onClick(score)
                        }
                    }
                }
        )
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp, alignment = Alignment.CenterHorizontally)
    ) {
        StarView(1, initialScore.toInt()) { score ->
            onScoreChange(score.toFloat())
        }
        StarView(2, initialScore.toInt()) { score ->
            onScoreChange(score.toFloat())
        }
        StarView(3, initialScore.toInt()) { score ->
            onScoreChange(score.toFloat())
        }
        StarView(4, initialScore.toInt()) { score ->
            onScoreChange(score.toFloat())
        }
        StarView(5, initialScore.toInt()) { score ->
            onScoreChange(score.toFloat())
        }
    }
}
