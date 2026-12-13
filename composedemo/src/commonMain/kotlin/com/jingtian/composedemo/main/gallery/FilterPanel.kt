package com.jingtian.composedemo.main.gallery

import AdaptiveColumn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.staggeredgrid.LazyHorizontalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jingtian.composedemo.BuildKonfig
import com.jingtian.composedemo.base.AppThemeBasicTextField
import com.jingtian.composedemo.base.AppThemeText
import com.jingtian.composedemo.base.copy
import com.jingtian.composedemo.base.resources.DrawableIcon
import com.jingtian.composedemo.base.resources.getPainter
import com.jingtian.composedemo.demonstration.gradient.addHorizontalEdgeMask
import com.jingtian.composedemo.multiplatform.logD
import com.jingtian.composedemo.ui.theme.LocalAppColorScheme
import com.jingtian.composedemo.ui.theme.LocalAppPalette
import com.jingtian.composedemo.ui.theme.LocalAppUIConstants
import com.jingtian.composedemo.ui.theme.appBackgroundV2
import com.jingtian.composedemo.ui.theme.clipDeviceRoundCorner
import com.jingtian.composedemo.ui.theme.deviceRoundCornerPaddings
import com.jingtian.composedemo.ui.theme.deviceRoundCornerShape
import com.jingtian.composedemo.ui.theme.dialogBackground
import com.jingtian.composedemo.ui.theme.goldenRatio
import com.jingtian.composedemo.utils.splitBy
import com.jingtian.composedemo.viewmodels.AlbumViewModel
import com.jingtian.composedemo.viewmodels.albumViewModel
import com.jingtian.composedemo.viewmodels.notifyChange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.sqrt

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
        withFrameMillis {  }
        searchStaggerLabelListScrollState.scrollToItem(0, 0)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterPanel(
    sheetState: SheetState,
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
    val bottomPadding = if (BuildKonfig.isAndroid) { // android特有问题 不随键盘调整dialog
        with(density) {
            WindowInsets.navigationBars.add(WindowInsets.ime).getBottom(this).toDp()
        }
    } else {
        0.dp
    }
    Box(Modifier.fillMaxSize()) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            dragHandle = null,
            shape = RectangleShape,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(sqrt(goldenRatio))
                .align(Alignment.BottomCenter),
            containerColor = Color.Transparent,
            contentWindowInsets = { WindowInsets() }
        ) {
            CompositionLocalProvider(LocalDensity provides density) {
                val scope = rememberCoroutineScope()
                val direction = LocalLayoutDirection.current
                val deviceRoundCornerPadding = deviceRoundCornerPaddings()
                val horizontalDeviceRoundCornerPadding = deviceRoundCornerPadding.copy(direction = direction, top = 0.dp, bottom = 0.dp)
                val horizontalPadding = 4.dp + max(horizontalDeviceRoundCornerPadding.calculateStartPadding(direction).value, horizontalDeviceRoundCornerPadding.calculateEndPadding(direction).value).dp
                Column(modifier = Modifier
                    .clip(deviceRoundCornerShape(topStart = true, topEnd = true, bottomStart = false, bottomEnd = false))
                    .appBackgroundV2(0.2f)
                    .padding(deviceRoundCornerPadding.copy(direction, start = 0.dp, end = 0.dp)).padding(bottom = bottomPadding)
                ){
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.width(58.dp).height(10.dp).background(color = LocalAppPalette.current.labelChecked, shape = RoundedCornerShape(100)))
                    }
                    AdaptiveColumn(
                        modifier = Modifier.fillMaxSize().weight(1f)
                    ) {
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
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(horizontal = horizontalPadding)
                        ) {
                            fileTypeList.indices.forEach { index->
                                RoundRectCheckableLabel(
                                    item = fileTypeList[index],
                                    isChecked = fileTypeCheckStateList[fileTypeList[index]] ?: false,
                                    checkedList = fileTypeCheckStateList,
                                    wrapContent = true,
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
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(horizontal = horizontalPadding)
                        ) {
                            itemRankList.indices.forEach { index->
                                RoundRectCheckableLabel(
                                    item = itemRankList[index],
                                    isChecked = itemRankCheckStateList[itemRankList[index]] ?: false,
                                    checkedList = itemRankCheckStateList,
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
                            Text(
                                text = "标签筛选",
                                style = LocalTextStyle.current.copy(
                                    fontWeight = FontWeight(600),
                                    fontSize = 16.sp
                                ),
                                modifier = Modifier.align(Alignment.CenterStart)
                            )
                            RadioGroup(
                                modifier = Modifier.align(Alignment.CenterEnd),
                                radioButtonModifier = Modifier.padding(start = 6.dp, end = 4.dp).size(with(density) {
                                    (16.sp.toPx() + (verticalPadding + verticalPadding).toPx()).toDp()
                                }),
                                textString = checkButtonText,
                                checked = filterConfig.value.labelChecked
                            ) {
                                filterConfig.value.labelOr.value = it == 0
//                                viewModel.filterCheckChanged.notifyChange()
                            }
                        }
                        if (labelCheckStateList != null && labelList.isNotEmpty()) {
                            val labelItemHeight = LocalAppUIConstants.current.filterLabelHeight + LocalAppUIConstants.current.filterLabelPaddings[3] * 2
                            LazyHorizontalStaggeredGrid(
                                StaggeredGridCells.FixedSize(labelItemHeight),
                                Modifier
                                    .fillMaxSize()
                                    .weight(1f, minHeight = labelItemHeight * 3, maxHeight = labelItemHeight * 3)
                                    .addHorizontalEdgeMask(
                                        leftShadowWidthDp = horizontalPadding + horizontalInnerPadding,
                                        rightShadowWidthDp = horizontalPadding + horizontalInnerPadding,
                                    )
                                ,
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
                                        Row(modifier = Modifier
                                            .align(Alignment.CenterVertically)
                                            .fillMaxWidth()
                                            .padding(end = 8.dp)
                                            .height(LocalAppUIConstants.current.filterLabelHeight)
                                            .background(
                                                color = LocalAppPalette.current.labelUnChecked,
                                                shape = RoundedCornerShape(100)
                                            )
                                            .padding(start = 12.dp, bottom = 4.dp, top = 4.dp)
                                            .weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            BasicTextField(
                                                value = filterConfig.value.searchWord.value,
                                                onValueChange = {
                                                    scope.launch {
                                                        filterConfig.value.updateSearchWord(it, labelList)
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(vertical = 3.dp).weight(1f),
                                                singleLine = true,
                                                textStyle = LocalTextStyle.current.copy(fontSize = 16.sp, fontWeight = FontWeight(400), color = LocalTextStyle.current.color),
                                                cursorBrush = SolidColor(LocalAppColorScheme.current.primary)
                                            )
                                            if (filterConfig.value.searchWord.value.isNotEmpty()) {
                                                Spacer(Modifier.padding(3.dp))
                                                Image(
                                                    painter = getPainter(DrawableIcon.DrawableClose),
                                                    contentDescription = "清空搜索框",
                                                    Modifier
                                                        .padding(end = 2.dp)
                                                        .size(16.dp)
                                                        .clickable(interactionSource = null, indication = null) {
                                                            scope.launch {
                                                                filterConfig.value.updateSearchWord("", labelList)
                                                            }
                                                        },
                                                )
                                                Spacer(Modifier.padding(3.dp))
                                            }
                                        }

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
                                                    filterConfig.value.searchStaggerLabelListScrollState.scrollToItem(0, 0)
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

                                        val finalLabelList = if (filterConfig.value.isInSearch.value) {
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
    }
}

@Composable
fun RadioGroup(
    modifier: Modifier = Modifier,
    radioButtonModifier: Modifier = Modifier,
    textString: List<String>,
    checked: Int,
    onCheckChange: (Int) -> Unit
) {
    Box(modifier) {
        // 记录当前选中项 ID
        var selectedId by remember(checked) { mutableStateOf(checked) }

        // 选项列表
        val options = textString.withIndex()

        Row(modifier = Modifier.align(Alignment.Center)) {
            options.forEach { option ->
                Row(
                    modifier = Modifier,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        modifier = radioButtonModifier,
                        selected = selectedId == option.index,
                        onClick = {
                            selectedId = option.index
                            onCheckChange(option.index)
                        },
                    )
                    Text(
                        text = option.value,
                        modifier = Modifier
                    )
                }
            }
        }
    }
}
