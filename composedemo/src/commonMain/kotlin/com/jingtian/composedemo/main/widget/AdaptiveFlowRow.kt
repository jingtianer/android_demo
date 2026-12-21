package com.jingtian.composedemo.main.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastMap
import androidx.compose.ui.util.fastMaxBy
import androidx.compose.ui.util.fastMaxOfOrDefault
import androidx.compose.ui.util.fastRoundToInt
import kotlin.math.max

private data class MeasureLine(val width: Int, val height: Int, val placeables: List<Placeable>)

sealed class AdaptiveFlowRowMeasurePolicy {
    class FullLine : AdaptiveFlowRowMeasurePolicy()
    class Grid(val alignment: AdaptiveFlowRowMeasurePolicy.Grid.Alignment) : AdaptiveFlowRowMeasurePolicy() {
        enum class Alignment {
            FillLine, Center, End, Start;
        }
    }
}

@Composable
fun AdaptiveFlowRow(
    adaptiveFlowRowMeasurePolicy: AdaptiveFlowRowMeasurePolicy = AdaptiveFlowRowMeasurePolicy.FullLine(),
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Alignment.Start
    Layout(
        content = content,
        modifier = modifier,
        measurePolicy = when (adaptiveFlowRowMeasurePolicy) {
            is AdaptiveFlowRowMeasurePolicy.FullLine -> {
                adaptiveMeasurePolicy()
            }

            is AdaptiveFlowRowMeasurePolicy.Grid -> {
                gridMeasurePolicy(adaptiveFlowRowMeasurePolicy)
            }
        }
    )
}

private fun gridMeasurePolicy(adaptiveFlowRowMeasurePolicy: AdaptiveFlowRowMeasurePolicy.Grid) = MeasurePolicy { measurables, constraints ->
    val maxWidth = constraints.maxWidth
    val maxHeight = constraints.maxHeight

    val childConstraint = constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
    var contentHeight = 0
    var contentWidth = 0
    var itemMaxWidth = 0
    var spanCount = 0
    val lineList: List<MeasureLine> = if (maxWidth == Constraints.Infinity) {
        buildList {
            val placeables = measurables.fastMap { measurable ->
                measurable.measure(childConstraint).also {
                    contentHeight = max(contentHeight, it.height)
                    contentWidth += it.width
                    itemMaxWidth = max(itemMaxWidth, it.width)
                }
            }
            spanCount = placeables.size
            add(MeasureLine(height = contentHeight, width = contentWidth, placeables = placeables))
        }
    } else {
        contentWidth = maxWidth
        itemMaxWidth = measurables.fastMaxOfOrDefault(0) { it.maxIntrinsicWidth(maxHeight) }
        spanCount = (maxWidth / itemMaxWidth.toFloat()).toInt().takeIf { it > 0 } ?: 1
        buildList measureList@{
            var idx = 0
            while (idx < measurables.size) {
                var lineHeight = 0
                var availableWidth = maxWidth
                var lineWidth = 0
                val lineStartIdx = idx
                val placeables = buildList placeableList@{
                    while (idx < measurables.size) {
                        val desiredWidth = measurables[idx].maxIntrinsicWidth(maxHeight)
                        if (idx - lineStartIdx < spanCount) {
                            availableWidth -= desiredWidth
                            idx++
                        } else {
                            break
                        }
                    }
                    for (idx in lineStartIdx until idx) {
                        val measurable = measurables[idx]
                        this@placeableList.add(
                            measurable.measure(
                                childConstraint.copy(
                                    minWidth = itemMaxWidth,
                                    maxWidth = itemMaxWidth
                                )
                            ).also {
                                lineHeight = max(lineHeight, it.height)
                                lineWidth += it.width
                            })
                    }
                }
                contentHeight += lineHeight
                this@measureList.add(MeasureLine(height = lineHeight, width = lineWidth, placeables = placeables))
            }

        }
    }
    val viewportWidth = constraints.constrainWidth(contentWidth)
    val viewportHeight = constraints.constrainHeight(contentHeight)
//    val padding = lineList.minOf { viewportWidth - it.width }.fastCoerceIn(0, viewportWidth) / 2
    val padding = if (spanCount <= 1) {
        (viewportWidth - itemMaxWidth * spanCount).fastCoerceIn(0, viewportWidth)
    } else {
        (viewportWidth - itemMaxWidth * spanCount).fastCoerceIn(0, viewportWidth) / (spanCount - 1)
    }
    layout(viewportWidth, viewportHeight) {
        var y = 0
        lineList.fastForEach {
            val (width, height, placeables) = it
//            var x = padding
            when(adaptiveFlowRowMeasurePolicy.alignment) {
                AdaptiveFlowRowMeasurePolicy.Grid.Alignment.FillLine -> {
                    var x = 0
                    placeables.fastForEach { placeable ->
                        placeable.place(x = x, y = y)
                        x += itemMaxWidth + padding
                    }
                }
                AdaptiveFlowRowMeasurePolicy.Grid.Alignment.Center -> {
                    var x = (viewportWidth - width).fastCoerceIn(0, viewportWidth) / 2
                    placeables.fastForEach { placeable ->
                        placeable.place(x = x, y = y)
                        x += placeable.width
                    }
                }

                AdaptiveFlowRowMeasurePolicy.Grid.Alignment.End -> {
                    var x = (viewportWidth - width).fastCoerceIn(0, viewportWidth)
                    placeables.fastForEach { placeable ->
                        placeable.place(x = x, y = y)
                        x += placeable.width
                    }
                }

                AdaptiveFlowRowMeasurePolicy.Grid.Alignment.Start -> {
                    var x = 0
                    placeables.fastForEach { placeable ->
                        placeable.place(x = x, y = y)
                        x += placeable.width
                    }
                }
            }
            y += height
        }
    }
}

private fun adaptiveMeasurePolicy() = MeasurePolicy { measurables, constraints ->
    val maxWidth = constraints.maxWidth
    val maxHeight = constraints.maxHeight

    val childConstraint = constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
    var contentHeight = 0
    var contentWidth = 0
    val lineList: List<MeasureLine> = if (maxWidth == Constraints.Infinity) {
        buildList {
            val placeables = measurables.fastMap { measurable ->
                measurable.measure(childConstraint).also {
                    contentHeight = max(contentHeight, it.height)
                    contentWidth += it.width
                }
            }
            add(MeasureLine(height = contentHeight, width = contentWidth, placeables = placeables))
        }
    } else {
        contentWidth = maxWidth
        buildList measureList@{
            var idx = 0
            while (idx < measurables.size) {
                var lineHeight = 0
                var availableWidth = maxWidth
                var lineWidth = 0
                var lineStartIdx = idx
                val placeables = buildList placeableList@{
                    while (idx < measurables.size) {
                        val desiredWidth = measurables[idx].maxIntrinsicWidth(maxHeight)
                        if ((desiredWidth <= availableWidth)) {
                            lineWidth += desiredWidth
                            availableWidth -= desiredWidth
                            idx++
                        } else {
                            break
                        }
                    }
                    if (idx == lineStartIdx && idx < measurables.size) {
                        idx++
                    }
                    val extraSize = if (idx - lineStartIdx > 0) {
                        (maxWidth - lineWidth) / (idx - lineStartIdx)
                    } else {
                        (maxWidth - lineWidth)
                    }
                    for (idx in lineStartIdx until idx) {
                        val measurable = measurables[idx]
                        val desiredWidth = measurables[idx].maxIntrinsicWidth(maxHeight)
                        this@placeableList.add(
                            measurable.measure(
                                childConstraint.copy(
                                    minWidth = desiredWidth + extraSize,
                                    maxWidth = desiredWidth + extraSize
                                )
                            ).also {
                                lineHeight = max(lineHeight, it.height)
                            })
                    }
                }
                contentHeight += lineHeight
                this@measureList.add(MeasureLine(height = lineHeight, width = lineWidth, placeables = placeables))
            }

        }
    }
    val viewportWidth = constraints.constrainWidth(contentWidth)
    val viewportHeight = constraints.constrainHeight(contentHeight)
    layout(viewportWidth, viewportHeight) {
        var y = 0
        lineList.fastForEach {
            var x = 0
            val (_, height, placeables) = it
            placeables.fastForEach { placeable ->
                placeable.place(x = x, y = y)
                x += placeable.width
            }
            y += height
        }
    }
}