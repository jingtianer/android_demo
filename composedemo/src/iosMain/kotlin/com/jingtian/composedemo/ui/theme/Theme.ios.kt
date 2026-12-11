package com.jingtian.composedemo.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.util.fastMaxOf
import com.jingtian.composedemo.main.currentScreenRoundedCornerInsets
import com.jingtian.composedemo.main.currentScreenRoundedCornerMaxInsets
import kotlin.math.sqrt

@Composable
actual fun deviceRoundCornerShape(
    topStart: Boolean,
    topEnd: Boolean,
    bottomStart: Boolean,
    bottomEnd: Boolean
): Shape {
    val shape by remember {
        derivedStateOf {
            RoundedCornerShape(
                topStart = currentScreenRoundedCornerInsets.topStart.takeIf { topStart } ?: 0f,
                topEnd = currentScreenRoundedCornerInsets.topEnd.takeIf { topEnd } ?: 0f,
                bottomStart = currentScreenRoundedCornerInsets.bottomStart.takeIf { bottomStart } ?: 0f,
                bottomEnd = currentScreenRoundedCornerInsets.bottomEnd.takeIf { bottomEnd } ?: 0f,
            )
        }
    }
    return shape
}

@Composable
actual fun deviceRoundCornerPaddings(): PaddingValues {
    val density = LocalDensity.current
    val ratio = (sqrt(2f) - 1)
    return PaddingValues(
        start = with(density) {
            (maxOf(currentScreenRoundedCornerInsets.topStart, currentScreenRoundedCornerInsets.bottomStart) * ratio).toDp()
        },
        end = with(density) {
            (maxOf(currentScreenRoundedCornerInsets.topEnd, currentScreenRoundedCornerInsets.bottomEnd) * ratio).toDp()
        },
        top = with(density) {
            (maxOf(currentScreenRoundedCornerInsets.topStart, currentScreenRoundedCornerInsets.topEnd) * ratio).toDp()
        },
        bottom = with(density) {
            (maxOf(currentScreenRoundedCornerInsets.bottomStart, currentScreenRoundedCornerInsets.bottomEnd) * ratio).toDp()
        },
    )
}