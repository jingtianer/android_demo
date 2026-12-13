import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.IntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ParentDataModifierNode
import androidx.compose.ui.platform.InspectableValue
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.util.fastForEachReversed
import androidx.compose.ui.util.fastMapIndexed
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.fastSumBy
import com.jingtian.composedemo.multiplatform.logD
import kotlinx.coroutines.launch
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract
import kotlin.math.max
import kotlin.math.roundToInt

data class AdaptiveColumnParentData(var weight: Float = 0f, var minHeight: Dp = Dp.Unspecified, var maxHeight: Dp = Dp.Unspecified)

class AdaptiveColumnNode(var weight: Float, var minHeight: Dp = Dp.Unspecified, var maxHeight: Dp = Dp.Unspecified) : Modifier.Node(), ParentDataModifierNode {
    override fun Density.modifyParentData(parentData: Any?): Any {
        val data = parentData as? AdaptiveColumnParentData ?: AdaptiveColumnParentData(weight, minHeight, maxHeight)
        data.weight = weight
        data.minHeight = minHeight
        data.maxHeight = maxHeight
        return data
    }
}

class AdaptiveColumnElement(val weight: Float, val minHeight: Dp, val maxHeight: Dp) : ModifierNodeElement<AdaptiveColumnNode>(), InspectableValue {
    override fun create() = AdaptiveColumnNode(weight, minHeight, maxHeight)

    override fun update(node: AdaptiveColumnNode) {
        node.weight = weight
        node.minHeight = minHeight
        node.maxHeight = maxHeight
    }

    override fun equals(other: Any?): Boolean {
        if (other !is AdaptiveColumnElement) return false
        return this.weight == other.weight && this.minHeight == other.minHeight && this.maxHeight == other.maxHeight
    }

    override fun hashCode(): Int = weight.hashCode()

    override fun toString(): String = "weight($weight)"
}

object AdaptiveColumnScope {
    fun Modifier.weight(weight: Float, minHeight: Dp = Dp.Unspecified, maxHeight: Dp = Dp.Unspecified): Modifier = this.then(AdaptiveColumnElement(weight, minHeight, maxHeight))
}

@Composable
fun AdaptiveColumn(
    modifier: Modifier = Modifier,
    scrollState: MutableFloatState = remember { mutableFloatStateOf(0f) },
    content: @Composable AdaptiveColumnScope.() -> Unit,
) {
    val velocityTracker = remember { VelocityTracker() }
    val yVelocity = remember { mutableFloatStateOf(0f) }
    Layout(
        content = {
            content(AdaptiveColumnScope)
        },
        modifier = modifier.clip(RectangleShape).pointerInput(Unit) {
            detectVerticalDragGestures (
                onDragStart = {
                    velocityTracker.resetTracking()
                },
                onVerticalDrag = { change, dragAmount ->
                    scrollState.value += -dragAmount
                    velocityTracker.addPointerInputChange(change)
                },
                onDragCancel = {
                    velocityTracker.resetTracking()
                },
                onDragEnd = {
                    yVelocity.value = velocityTracker.calculateVelocity().y
                    velocityTracker.resetTracking()
                }
            )
        },
        measurePolicy = adaptiveColumnMeasurePolicy(scrollState, yVelocity),
    )
}

private fun MeasureScope.transformConstraint(dp: Dp, unspecifiedValue: Int): Int {
    return if (dp == Dp.Unspecified) {
        unspecifiedValue
    } else if (dp == Dp.Infinity) {
        Constraints.Infinity
    } else if (dp == Dp.Hairline) {
        1
    } else {
        dp.roundToPx()
    }
}

@Suppress("BanInlineOptIn")
@OptIn(ExperimentalContracts::class)
private inline fun List<Measurable>.fastForEachMeasurableIndexed(weighted: (Int, Measurable, AdaptiveColumnParentData) -> Unit = {_, _, _ -> }, notWeighted: (Int, Measurable) -> Unit = {_, _ -> }) {
    contract {
        callsInPlace(weighted)
        callsInPlace(notWeighted)
    }
    for (index in indices) {
        val measurable = get(index)
        val pd = measurable.parentData as? AdaptiveColumnParentData
        val weight = pd?.weight
        if (weight != null && weight > 0) {
            weighted(index, measurable, pd)
        } else {
            notWeighted(index, measurable)
        }
    }
}

@Composable
private fun adaptiveColumnMeasurePolicy(scrollState: MutableFloatState, yVelocity: MutableFloatState): MeasurePolicy {
    var placeable = remember { Array<Placeable?>(0) { null } }
    val decay = rememberSplineBasedDecay<Float>()
    val maxScrollState = remember { mutableIntStateOf(0) }
    LaunchedEffect(yVelocity.value, maxScrollState.value) {
        AnimationState(initialValue = scrollState.value, initialVelocity = -yVelocity.value).animateDecay(decay) {
            val boundedValue = value.coerceIn(
                0f,
                maxScrollState.intValue.toFloat()
            )

            scrollState.value = boundedValue

            if (boundedValue != value) {
                cancelAnimation()
            }
        }
        yVelocity.value = 0f
    }
    return MeasurePolicy { measurables, constraints ->
        val offset = scrollState.value
        fun AdaptiveColumnParentData.minHeightConstraint() = transformConstraint(this.minHeight, 0)
        fun AdaptiveColumnParentData.maxHeightConstraint() = transformConstraint(this.maxHeight, Constraints.Infinity)
        val maxHeight = constraints.maxHeight
        if (placeable.size != measurables.size) {
            placeable = Array(measurables.size) { null }
        }
        var weightSum = 0.0
        val childConstraints = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)

        var usedFixed = 0
        measurables.fastForEachMeasurableIndexed(
            weighted = { _, _, pd->
                weightSum += pd.weight
            },
            notWeighted = { idx, m ->
                m.measure(childConstraints).let {
//                    logD("adaptiveColumnMeasurePolicy") {
//                        "noWeight m=${m}, height=${it.height}"
//                    }
                    placeable[idx] = it
                    usedFixed += it.height
                    it.height
                }
            }
        )

        val remaining = maxHeight - usedFixed

        if (weightSum <= 0f || maxHeight == Constraints.Infinity || remaining <= 0) {
            measurables.fastForEachMeasurableIndexed(weighted = { idx, m, pd->
//                val weight = pd.weight
//                logD("adaptiveColumnMeasurePolicy") {
//                    "HasWeight, Infinite m=${m}, minHeight = ${pd.minHeightConstraint()}, maxHeight = ${pd.maxHeightConstraint()}"
//                }
                val childMinHeight = pd.minHeightConstraint()
                m.measure(childConstraints.copy(
                    minHeight = childMinHeight,
                    maxHeight = pd.maxHeightConstraint()
                )).let {
//                    logD("adaptiveColumnMeasurePolicy") {
//                        "HasWeight, NotWeighted m=${m}, weight=$weight, height=${it.height}"
//                    }
                    placeable[idx] = it
                    it.height
                }
            })
        } else {
            measurables.fastForEachMeasurableIndexed(weighted = { idx, m, pd->
                val weight = pd.weight
                val share = remaining * (weight / weightSum)
                val childMinHeight = pd.minHeightConstraint()
                val childMaxHeight = max(share.fastRoundToInt(), childMinHeight)
                m.measure(childConstraints.copy(
                    minHeight = childMinHeight,
                    maxHeight = childMaxHeight
                )).let {
//                    logD("adaptiveColumnMeasurePolicy") {
//                        "HasWeight Weighted m=${m}, weight=$weight, height=${it.height}"
//                    }
                    placeable[idx] = it
                    it.height
                }
            })
        }

        val contentWidth = placeable.maxOfOrNull { it?.width ?: 0 } ?: constraints.maxWidth
        val contentHeight = placeable.sumOf { it?.height ?: 0 }
        val viewportWidth = constraints.constrainWidth(contentWidth)
        val viewportHeight = constraints.constrainHeight(contentHeight)
        val maxScroll = (contentHeight - viewportHeight).coerceAtLeast(0)
        val finalOffset = if (maxScroll <= 0 || offset < 0) {
            scrollState.value = 0f
            0
        } else if (offset > maxScroll) {
            scrollState.value = maxScroll.toFloat()
            maxScroll
        } else {
            offset.toInt()
        }
        maxScrollState.value = maxScroll
//        logD("adaptiveColumnMeasurePolicy") {
//            "result: viewportWidth=$viewportWidth, viewportHeight = $viewportHeight, offset=${finalOffset}"
//        }
        layout(viewportWidth,  viewportHeight) {
            var y = 0
            placeable.forEach { p ->
                p ?: return@forEach
                p.placeRelative(0, y - finalOffset)
                y += p.height
            }
        }
    }
}