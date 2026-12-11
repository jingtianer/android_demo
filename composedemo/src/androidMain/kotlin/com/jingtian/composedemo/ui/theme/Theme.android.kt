package com.jingtian.composedemo.ui.theme

import android.os.Build
import android.view.RoundedCorner
import androidx.activity.compose.LocalActivity
import androidx.collection.floatListOf
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastMaxOf
import kotlin.math.sqrt

@Composable
actual fun deviceRoundCornerShape(
    topStart: Boolean,
    topEnd: Boolean,
    bottomStart: Boolean,
    bottomEnd: Boolean
): Shape {
    val view = LocalActivity.current?.window?.decorView ?: LocalView.current
    val shape =  remember(topStart, topEnd, bottomStart, bottomEnd, view) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return@remember RoundedCornerShape(0.dp)
        }
        val insets = view.rootWindowInsets ?: return@remember RoundedCornerShape(0.dp)
        fun getRadius(pos: Int): Float {
            val rc: RoundedCorner? = insets.getRoundedCorner(pos)
            val px = rc?.radius ?: 0
            return px.toFloat()
        }

        RoundedCornerShape(
            topStart = getRadius(RoundedCorner.POSITION_TOP_LEFT).takeIf { topStart } ?: 0f,
            topEnd = getRadius(RoundedCorner.POSITION_TOP_RIGHT).takeIf { topEnd } ?: 0f,
            bottomStart = getRadius(RoundedCorner.POSITION_BOTTOM_LEFT).takeIf { bottomStart } ?: 0f,
            bottomEnd = getRadius(RoundedCorner.POSITION_BOTTOM_RIGHT).takeIf { bottomEnd } ?: 0f,
        )
    }
    return shape
}

@Composable
actual fun deviceRoundCornerPaddings(): PaddingValues {
    val ratio = sqrt(2f) - 1
    val view = LocalActivity.current?.window?.decorView ?: LocalView.current
    val insets = remember {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return@remember floatListOf(0f, 0f, 0f, 0f)
        }
        val insets = view.rootWindowInsets ?: return@remember floatListOf(0f, 0f, 0f, 0f)
        fun getRadius(pos: Int): Float {
            val rc: RoundedCorner? = insets.getRoundedCorner(pos)
            val px = rc?.radius ?: 0
            return px.toFloat()
        }
        val topStart = getRadius(RoundedCorner.POSITION_TOP_LEFT) * (sqrt(2f) - 1)
        val topEnd = getRadius(RoundedCorner.POSITION_TOP_RIGHT) * (sqrt(2f) - 1)
        val bottomStart = getRadius(RoundedCorner.POSITION_BOTTOM_LEFT) * (sqrt(2f) - 1)
        val bottomEnd = getRadius(RoundedCorner.POSITION_BOTTOM_RIGHT) * (sqrt(2f) - 1)
        floatListOf(
            maxOf(topStart, bottomStart) * ratio,
            maxOf(topEnd, bottomEnd) * ratio,
            maxOf(topStart, topEnd) * ratio,
            maxOf(bottomStart, bottomEnd) * ratio
        )
    }
    val density = LocalDensity.current
    return with(density) {
        PaddingValues(
            start = insets[0].toDp(),
            end = insets[1].toDp(),
            top = insets[2].toDp(),
            bottom = insets[3].toDp(),
        )
    }
}