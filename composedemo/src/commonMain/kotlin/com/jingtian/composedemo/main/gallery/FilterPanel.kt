package com.jingtian.composedemo.main.gallery

import AdaptiveColumn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.staggeredgrid.LazyHorizontalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.PredictiveBackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastRoundToInt
import com.jingtian.composedemo.ui.theme.physicalWindowInsetsPadding
import com.jingtian.composedemo.base.AppThemeBasicDialog
import com.jingtian.composedemo.base.AppThemeSearchBar
import com.jingtian.composedemo.base.AppThemeText
import com.jingtian.composedemo.base.copy
import com.jingtian.composedemo.base.platformDialogProperties
import com.jingtian.composedemo.base.resources.DrawableIcon
import com.jingtian.composedemo.base.resources.getAppCheckIcon
import com.jingtian.composedemo.base.resources.getPainter
import com.jingtian.composedemo.demonstration.gradient.addHorizontalEdgeMask
import com.jingtian.composedemo.demonstration.gradient.addVerticalEdgeMask
import com.jingtian.composedemo.main.widget.AdaptiveFlowRow
import com.jingtian.composedemo.main.widget.AdaptiveFlowRowMeasurePolicy
import com.jingtian.composedemo.main.widget.AppScrim
import com.jingtian.composedemo.main.widget.BackEventCompat
import com.jingtian.composedemo.ui.theme.LayoutStyle
import com.jingtian.composedemo.ui.theme.LocalAppPalette
import com.jingtian.composedemo.ui.theme.LocalAppUIConstants
import com.jingtian.composedemo.ui.theme.LocalLayoutStyle
import com.jingtian.composedemo.ui.theme.appBackgroundV2
import com.jingtian.composedemo.ui.theme.deviceRoundCornerPaddings
import com.jingtian.composedemo.ui.theme.deviceRoundCornerShape
import com.jingtian.composedemo.utils.UserStorage
import com.jingtian.composedemo.utils.deviceRealDp
import com.jingtian.composedemo.utils.splitBy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private val checkButtonText = listOf("or", "and")

internal fun calcSearchScore(searchWord: String, target: String): Double {
    if (searchWord.isBlank() || target.isBlank()) {
        return 0.0
    }
    val splitSearchWord = searchWord.splitBy { it.isWhitespace() }
        .filter { it.isNotBlank() }
    if (splitSearchWord.isEmpty()) {
        return 0.0
    }
    return splitSearchWord.map { subWord ->
        stringSim(subWord, target)
    }.withIndex().maxOf { (index, value) ->
        value
    }
}

internal fun calcSearchSortedList(searchWord: String, candidateList: List<String>): List<String> {
    return candidateList
        .map { candidate -> candidate to calcSearchScore(searchWord, candidate) }
        .sortedByDescending { it.second }
        .map { it.first }
}

private fun stringSim(a: String, b: String): Double {
    var strA = a
    var strB = b
    // 保证 b 更短，减少空间
    if (strA.length < strB.length) {
        val temp = strA
        strA = strB
        strB = temp
    }

    val lenA = strA.length
    val lenB = strB.length
    var prev = IntArray(lenB + 1) { it }

    for (i in 1..lenA) {
        val curr = IntArray(lenB + 1)
        curr[0] = i
        for (j in 1..lenB) {
            val cost = if (strA[i - 1] == strB[j - 1]) 0 else 1
            curr[j] = minOf(prev[j] + 1, curr[j - 1] + 1, prev[j - 1] + cost)
        }
        prev = curr
    }
    return 1 - prev[lenB].toDouble() / max(a.length, b.length)
}

private fun CharSequence.charMap(): Map<Char, Int> {
    val ret = mutableMapOf<Char, Int>()
    for (c in this) {
        ret[c] = ret.getOrElse(c) { 0 } + 1
    }
    return ret
}

class FilterConfig(
    val labelOr: MutableState<Boolean> = mutableStateOf(true),
    val isInSearch: MutableState<Boolean> = mutableStateOf(false)
) {
    val labelChecked: Int get() = if (labelOr.value) 0 else 1
    val searchWord: MutableState<String> = mutableStateOf("")

    val searchWordList = mutableStateListOf<String>()

    val defaultStaggerLabelListScrollState = LazyStaggeredGridState(
        0,
        0
    )

    val searchStaggerLabelListScrollState by lazy {
        LazyStaggeredGridState(
            0,
            0
        )
    }

    val staggerLabelListScrollState get() = if (isInSearch.value) searchStaggerLabelListScrollState else defaultStaggerLabelListScrollState

    suspend fun updateSearchWord(searchWord: String, labelList: List<String>) {
        this.searchWord.value = searchWord
        val searchWordList = withContext(Dispatchers.Default) {
            calcSearchSortedList(searchWord, labelList)
        }
//        logD("updateSearchWord") {
//            "searchWordList=${searchWordList.toTypedArray().contentDeepToString()}"
//        }
        this.searchWordList.clear()
        this.searchWordList.addAll(searchWordList)
        withFrameMillis { }
        searchStaggerLabelListScrollState.scrollToItem(0, 0)
    }
}

class SimpleModalBottomSheetState(
    initialExpand: Boolean = false,
    private val animDuration: Int = 300
) {
    var isExpand by mutableStateOf(initialExpand)
    val anim = Animatable(initialValue = if (initialExpand) 1f else 0f)
    private fun <T> animSpec(targetValue: Float) = tween<T>(
        durationMillis = (animDuration * abs(targetValue - anim.value)).fastRoundToInt(),
        easing = LinearEasing
    )

    private val containerHeight = mutableIntStateOf(0)
    private val velocityTracker = VelocityTracker()
    private val dragAmountState = mutableFloatStateOf(0f)
    private val isDraging = mutableStateOf(false)

    // 可预测返回
    var backProgress by mutableFloatStateOf(0f)
        private set

    var swipeEdge by mutableIntStateOf(BackEventCompat.EDGE_RIGHT)
        private set

    var inPredictiveBack by mutableStateOf(false)
        private set

    fun expand() {
        isExpand = true
    }

    fun hide() {
        isExpand = false
    }

    private fun consumeDragDelta(deltaY: Float): Float {
        val height = containerHeight.value.toFloat()
        if (height <= 0f || !isExpand || inPredictiveBack) return 0f
        val oldOffset = if (isDraging.value) dragAmountState.value else height * (1f - anim.value)
        val newOffset = (oldOffset + deltaY).coerceIn(0f, height)
        val consumed = newOffset - oldOffset
        if (consumed != 0f) {
            dragAmountState.value = newOffset
            isDraging.value = true
        }
        return consumed
    }

    private suspend fun finishDrag(
        velocityY: Float,
        minimumFlingVelocity: Float,
        cancelled: Boolean = false
    ) {
        val height = containerHeight.value.toFloat()
        val progress = if (height > 0f) (dragAmountState.value / height).coerceIn(0f, 1f) else 0f
        anim.snapTo(1f - progress)
        if (!cancelled && (progress >= 0.6f || velocityY > abs(minimumFlingVelocity))) {
            hide()
        }
        isDraging.value = false
        dragAmountState.value = 0f
        velocityTracker.resetTracking()
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    fun Install(onDismissRequest: () -> Unit) {
        if (isDraging.value) {
            LaunchedEffect(dragAmountState.value) {
                if (containerHeight.value <= 0) return@LaunchedEffect
                anim.snapTo(
                    1 - (dragAmountState.value / containerHeight.value).coerceIn(
                        0f,
                        1f
                    )
                )
            }
        } else {
            LaunchedEffect(isExpand) {
                if (isExpand) {
                    anim.animateTo(targetValue = 1f, animationSpec = animSpec(1f))
                } else {
                    anim.animateTo(targetValue = 0f, animationSpec = animSpec(0f))
                    onDismissRequest()
                }
            }
        }

        val scope = rememberCoroutineScope()

        LaunchedEffect(inPredictiveBack, backProgress) {
            if (!inPredictiveBack) {
                return@LaunchedEffect
            }
            anim.snapTo(1 - backProgress)
        }

        PredictiveBackHandler(enabled = true) { backFlow ->
            try {
                backProgress = 0f
                backFlow.collect { event ->
                    inPredictiveBack = true
                    backProgress = event.progress
                    swipeEdge = event.swipeEdge
                }
                inPredictiveBack = false
                backProgress = 1f
                hide()
            } catch (e: CancellationException) {
                inPredictiveBack = false
                backProgress = 0f
                expand()
                scope.launch {
                    anim.animateTo(1f, animationSpec = animSpec(1f))
                }
            }
        }
    }

    @Composable
    fun Content(
        onDismissRequest: () -> Unit,
        modifier: Modifier,
        content: @Composable BoxScope.() -> Unit,
    ) {
        val sheetState = this
        AppThemeBasicDialog(
            onDismissRequest = {
                hide()
            },
            windowInsets = WindowInsets(),
            background = {},
            properties = platformDialogProperties(
                dismissOnClickOutside = false,
                dismissOnBackPress = true,
                usePlatformDefaultWidth = false
            )
        ) {
            sheetState.Install(onDismissRequest)
            val scope = rememberCoroutineScope()
            val viewConfig = LocalViewConfiguration.current
            val nestedScrollConnection = remember(sheetState, viewConfig.minimumFlingVelocity) {
                object : NestedScrollConnection {
                    override fun onPreScroll(
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset {
                        return if (source == NestedScrollSource.UserInput && isDraging.value && available.y < 0f) {
                            Offset(0f, consumeDragDelta(available.y))
                        } else {
                            Offset.Zero
                        }
                    }

                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset {
                        return if (source == NestedScrollSource.UserInput) {
                            Offset(0f, consumeDragDelta(available.y))
                        } else {
                            Offset.Zero
                        }
                    }

                    override suspend fun onPreFling(available: Velocity): Velocity {
                        if (!isDraging.value || dragAmountState.value <= 0f) return Velocity.Zero
                        finishDrag(available.y, viewConfig.minimumFlingVelocity)
                        return Velocity(0f, available.y)
                    }

                    override suspend fun onPostFling(
                        consumed: Velocity,
                        available: Velocity
                    ): Velocity {
                        if (!isDraging.value) return Velocity.Zero
                        finishDrag(available.y, viewConfig.minimumFlingVelocity)
                        return Velocity(0f, available.y)
                    }
                }
            }
            LaunchedEffect(Unit) {
                velocityTracker.resetTracking()
                isDraging.value = false
            }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                AppScrim(
                    alpha = anim.asState(),
                    modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            sheetState.hide()
                        })
                    }
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    velocityTracker.resetTracking()
                                    dragAmountState.value =
                                        containerHeight.value * (1f - anim.value)
                                    isDraging.value = true
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    consumeDragDelta(dragAmount)
                                    velocityTracker.addPointerInputChange(change)
                                },
                                onDragCancel = {
                                    scope.launch {
                                        finishDrag(
                                            0f,
                                            viewConfig.minimumFlingVelocity,
                                            cancelled = true
                                        )
                                    }
                                },
                                onDragEnd = {
                                    val velocityY = velocityTracker.calculateVelocity().y
                                    scope.launch {
                                        finishDrag(velocityY, viewConfig.minimumFlingVelocity)
                                    }
                                }
                            )
                        })
                Box(
                    modifier = modifier
                    .nestedScroll(nestedScrollConnection)
                    .onSizeChanged { containerHeight.value = it.height }
                    .offset {
                        IntOffset(
                            x = 0,
                            y = (containerHeight.value * (1 - sheetState.anim.value)).roundToInt()
                        )
                    }
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun SimpleModalBottomSheet(
    sheetState: SimpleModalBottomSheetState,
    onDismissRequest: () -> Unit,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    sheetState.Content(onDismissRequest, modifier, content)
}

@Composable
fun ColumnScope.FilterPanelScaffold(
    labelItemHeight: Dp,
    fixedFilters: @Composable () -> Unit,
    labelFilters: @Composable (Modifier) -> Unit
) {
    when (LocalLayoutStyle.current) {
        LayoutStyle.SinglePage -> {
            AdaptiveColumn(
                modifier = Modifier.fillMaxSize().weight(1f)
            ) {
                fixedFilters()
                labelFilters(
                    Modifier.weight(
                        1f,
                        minHeight = labelItemHeight * 3,
                        maxHeight = labelItemHeight * 3
                    )
                )
            }
        }

        LayoutStyle.MultiPage -> {
            Row(Modifier.fillMaxSize().weight(1f).clipToBounds()) {
                Column(
                    modifier = Modifier
                        .width(LocalAppUIConstants.current.leftPageWidth.dp.deviceRealDp())
                        .addVerticalEdgeMask(leftShadowWidthDp = 4.dp, rightShadowWidthDp = 16.dp)
                        .verticalScroll(state = rememberScrollState(), overscrollEffect = null)
                ) {
                    Spacer(Modifier.height(4.dp))
                    fixedFilters()
                    Spacer(Modifier.height(16.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Spacer(Modifier.height(4.dp))
                    labelFilters(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun FilterPanel(
    sheetState: SimpleModalBottomSheetState,
    fileTypeCheckStateList: SnapshotStateMap<String, Boolean>,
    fileTypeList: List<String>,
    itemRankCheckStateList: SnapshotStateMap<String, Boolean>,
    itemRankList: List<String>,
    labelCheckStateList: SnapshotStateMap<String, Boolean>?,
    labelList: List<String>,
    filterConfig: MutableState<FilterConfig> = mutableStateOf(FilterConfig()),
    onDismiss: () -> Unit,
) {
    val verticalPadding = 6.dp
    val horizontalInnerPadding = LocalAppUIConstants.current.filterLabelPaddings[2]
    LaunchedEffect(labelList) {
        filterConfig.value.updateSearchWord(filterConfig.value.searchWord.value, labelList)
    }
    val density = LocalDensity.current
    SimpleModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .fillMaxHeight(LocalAppUIConstants.current.bottomSheetHeightPercent),
    ) {
        val scope = rememberCoroutineScope()
        val direction = LocalLayoutDirection.current
        val deviceRoundCornerPadding = deviceRoundCornerPaddings()
        val horizontalDeviceRoundCornerPadding =
            deviceRoundCornerPadding.copy(direction = direction, top = 0.dp, bottom = 0.dp)
        val horizontalPadding = 4.dp + max(
            horizontalDeviceRoundCornerPadding.calculateStartPadding(direction).value,
            horizontalDeviceRoundCornerPadding.calculateEndPadding(direction).value
        ).dp
        Column(
            modifier = Modifier
                .clip(
                    deviceRoundCornerShape(
                        topStart = true,
                        topEnd = true,
                        bottomStart = false,
                        bottomEnd = false
                    )
                )
                .appBackgroundV2(0.2f)
                .padding(deviceRoundCornerPadding.copy(direction, start = 0.dp, end = 0.dp))
                .physicalWindowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.width(58.dp).height(10.dp).background(
                        color = LocalAppPalette.current.labelChecked,
                        shape = RoundedCornerShape(100)
                    )
                )
            }

            val labelItemHeight =
                LocalAppUIConstants.current.filterLabelHeight + LocalAppUIConstants.current.filterLabelPaddings[3] * 2
            FilterPanelScaffold(
                labelItemHeight = labelItemHeight,
                fixedFilters = {
                    Text(
                        text = "类型筛选",
                        Modifier.fillMaxWidth().wrapContentHeight().padding(
                            horizontal = horizontalPadding + horizontalInnerPadding,
                            vertical = verticalPadding
                        ),
                        style = LocalTextStyle.current.copy(
                            fontWeight = FontWeight(600),
                            fontSize = 16.sp
                        )
                    )

                    AdaptiveFlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .padding(horizontal = horizontalPadding)
                    ) {
                        fileTypeList.indices.forEach { index ->
                            RoundRectCheckableLabel(
                                item = fileTypeList[index],
                                isChecked = fileTypeCheckStateList[fileTypeList[index]]
                                    ?: false,
                                checkedList = fileTypeCheckStateList,
                                wrapContent = false,
                            )
                        }
                    }
                    Text(
                        text = "排行筛选",
                        Modifier.fillMaxWidth().padding(
                            horizontal = horizontalPadding + horizontalInnerPadding,
                            vertical = verticalPadding
                        ),
                        style = LocalTextStyle.current.copy(
                            fontWeight = FontWeight(600),
                            fontSize = 16.sp
                        )
                    )
                    AdaptiveFlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .padding(horizontal = horizontalPadding)
                    ) {
                        itemRankList.indices.forEach { index ->
                            RoundRectCheckableLabel(
                                item = itemRankList[index],
                                isChecked = itemRankCheckStateList[itemRankList[index]]
                                    ?: false,
                                checkedList = itemRankCheckStateList,
                                wrapContent = false,
                            )
                        }
                    }
                },
                labelFilters = { modifier ->
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(
                            horizontal = horizontalPadding + horizontalInnerPadding,
                            vertical = verticalPadding
                        )
                    ) {
                        Text(
                            text = "标签筛选",
                            style = LocalTextStyle.current.copy(
                                fontWeight = FontWeight(600),
                                fontSize = 16.sp
                            ),
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                        RadioGroup(
                            adaptiveFlowRowMeasurePolicy = AdaptiveFlowRowMeasurePolicy.Grid(
                                AdaptiveFlowRowMeasurePolicy.Grid.Alignment.End
                            ),
                            radioButtonModifier = { Modifier },
                            textString = checkButtonText,
                            buttonSize = 26.dp,
                            buttonSpace = 4.dp,
                            checked = filterConfig.value.labelChecked
                        ) {
                            filterConfig.value.labelOr.value = it == 0
//                                viewModel.filterCheckChanged.notifyChange()
                        }
                    }
                    if (labelCheckStateList != null && labelList.isNotEmpty()) {
                        LazyHorizontalStaggeredGrid(
                            StaggeredGridCells.FixedSize(labelItemHeight),
                            Modifier
                                .fillMaxSize()
                                .then(modifier)
                                .addHorizontalEdgeMask(
                                    leftShadowWidthDp = horizontalPadding + horizontalInnerPadding,
                                    rightShadowWidthDp = horizontalPadding + horizontalInnerPadding,
                                ),
                            state = filterConfig.value.staggerLabelListScrollState,
                            contentPadding = PaddingValues(horizontal = horizontalPadding)
                        ) {
                            val finalLabelList = if (filterConfig.value.isInSearch.value) {
                                filterConfig.value.searchWordList
                            } else {
                                labelList
                            }
                            items(
                                finalLabelList.size,
                                { index -> finalLabelList[index] }) { index ->
                                val item = finalLabelList[index]
                                RoundRectCheckableLabel(
                                    item = item,
                                    isChecked = labelCheckStateList[item] ?: false,
                                    checkedList = labelCheckStateList,
                                    wrapContent = true,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxWidth().padding(
                                horizontal = horizontalPadding + horizontalInnerPadding,
                                vertical = verticalPadding
                            )
                        ) {
                            Row(Modifier.align(Alignment.CenterEnd)) {
                                if (filterConfig.value.isInSearch.value) {
                                    val focusRequester = remember { FocusRequester() }
                                    LaunchedEffect(filterConfig.value.isInSearch.value) {
                                        if (filterConfig.value.isInSearch.value) {
                                            focusRequester.requestFocus()
                                        }
                                    }
                                    DisposableEffect(Unit) {
                                        onDispose {
                                            filterConfig.value.isInSearch.value = false
                                        }
                                    }
                                    AppThemeSearchBar(
                                        value = filterConfig.value.searchWord.value,
                                        onValueChange = {
                                            scope.launch {
                                                filterConfig.value.updateSearchWord(
                                                    it,
                                                    labelList
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .align(Alignment.CenterVertically)
                                            .fillMaxWidth()
                                            .padding(end = 8.dp)
                                            .height(LocalAppUIConstants.current.filterLabelHeight)
                                            .background(
                                                color = LocalAppPalette.current.labelUnChecked,
                                                shape = RoundedCornerShape(100)
                                            )
                                            .weight(1f)
                                            .focusRequester(focusRequester = focusRequester),
                                        textStyle = LocalTextStyle.current.copy(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight(400),
                                            color = LocalTextStyle.current.color
                                        ),
                                        onValueClear = {
                                            scope.launch {
                                                filterConfig.value.updateSearchWord(
                                                    "",
                                                    labelList
                                                )
                                            }
                                        }
                                    )
                                }
                                Icon(
                                    painter = getPainter(DrawableIcon.DrawableSearch),
                                    contentDescription = "搜索",
                                    modifier = Modifier
                                        .size(LocalAppUIConstants.current.filterLabelHeight)
                                        .clip(CircleShape)
                                        .background(LocalAppPalette.current.labelUnChecked)
                                        .clickable {
                                            filterConfig.value.isInSearch.value =
                                                !filterConfig.value.isInSearch.value

                                            scope.launch {
                                                filterConfig.value.searchStaggerLabelListScrollState.scrollToItem(
                                                    0,
                                                    0
                                                )
                                            }
                                        }
                                        .padding(8.dp)
                                        .align(Alignment.CenterVertically)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.Default) {
                                fun SnapshotStateMap<String, Boolean>.reverseList(totalList: List<String>) {
                                    val reveredList = totalList.toSet() - this.keys
                                    this.clear()
                                    this.putAll(reveredList.map { it to true })
                                }

                                val finalLabelList =
                                    if (filterConfig.value.isInSearch.value) {
                                        filterConfig.value.searchWordList
                                    } else {
                                        labelList
                                    }
                                fileTypeCheckStateList.reverseList(fileTypeList)
                                itemRankCheckStateList.reverseList(itemRankList)
                                labelCheckStateList?.reverseList(finalLabelList)
                            }
//                            viewModel.filterCheckChanged.notifyChange()
                        }
                    },
                    contentPadding = PaddingValues.Zero,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .weight(1f)
                        .padding(horizontal = horizontalInnerPadding)
                ) {
                    AppThemeText(text = "反转")
                }
                Button(
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.Default) {
                                fileTypeCheckStateList.clear()
                                itemRankCheckStateList.clear()
                                labelCheckStateList?.clear()
                            }
//                            viewModel.filterCheckChanged.notifyChange()
                        }
                    },
                    contentPadding = PaddingValues.Zero,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .weight(1f)
                        .padding(horizontal = horizontalInnerPadding)
                ) {
                    AppThemeText(text = "清空")
                }
                Button(
                    onClick = {
                        onDismiss()
                    },
                    contentPadding = PaddingValues.Zero,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .weight(1f)
                        .padding(horizontal = horizontalInnerPadding)
                ) {
                    AppThemeText(text = "确认")
                }
            }
        }
    }
}

@Composable
fun RadioGroup(
    modifier: Modifier = Modifier,
    adaptiveFlowRowMeasurePolicy: AdaptiveFlowRowMeasurePolicy = AdaptiveFlowRowMeasurePolicy.Grid(
        AdaptiveFlowRowMeasurePolicy.Grid.Alignment.FillLine
    ),
    buttonSpace: Dp = 12.dp,
    buttonSize: Dp = 32.dp,
    radioButtonModifier: (Int) -> Modifier = { _ -> Modifier },
    textString: List<String>,
    checked: Int = -1,
    onCheckChange: (Int) -> Unit
) {
    AdaptiveFlowRow(
        modifier = modifier,
        adaptiveFlowRowMeasurePolicy = adaptiveFlowRowMeasurePolicy
    ) {
        FlowRadioGroup(
            radioButtonModifier = radioButtonModifier,
            buttonSize = buttonSize,
            buttonSpace = buttonSpace,
            textString = textString,
            checked = checked,
            onCheckChange = onCheckChange
        )
    }
}

@Composable
fun FlowRadioGroup(
    radioButtonModifier: (Int) -> Modifier = { _ -> Modifier },
    buttonSpace: Dp = 12.dp,
    buttonSize: Dp = 32.dp,
    textString: List<String>,
    checked: Int = -1,
    onCheckChange: (Int) -> Unit
) {
    // 记录当前选中项 ID
    var selectedId by remember(checked) { mutableStateOf(checked) }

    // 选项列表
    val options = textString.withIndex()

    options.forEach { option ->
        val isSelected = selectedId == option.index
        Row(
            modifier = radioButtonModifier(option.index).clickable(
                interactionSource = null,
                indication = null
            ) {
                selectedId = option.index
                onCheckChange(option.index)
            },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = getAppCheckIcon(isSelected),
                contentDescription = null,
                modifier = Modifier.size(buttonSize).clip(CircleShape).background(
                    color = if (isSelected) {
                        LocalAppPalette.current.labelChecked
                    } else {
                        LocalAppPalette.current.labelUnChecked
                    }
                ).clickable {
                    selectedId = option.index
                    onCheckChange(option.index)
                }
            )
            Spacer(modifier = Modifier.width(buttonSpace))
            Text(
                text = option.value,
                modifier = Modifier
            )
        }
    }
}
