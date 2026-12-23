package com.jingtian.composedemo.main.settings

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastForEachIndexed
import com.jingtian.composedemo.ui.theme.physicalWindowInsetsPadding
import com.jingtian.composedemo.base.AppThemeConfirmDialog
import com.jingtian.composedemo.base.AppThemeSwitchView
import com.jingtian.composedemo.base.add
import com.jingtian.composedemo.base.platformDialogProperties
import com.jingtian.composedemo.base.resources.DrawableIcon
import com.jingtian.composedemo.base.resources.getPainter
import com.jingtian.composedemo.dao.model.AppThemePaletteItem
import com.jingtian.composedemo.demonstration.gradient.addVerticalEdgeMask
import com.jingtian.composedemo.main.gallery.FlowRadioGroup
import com.jingtian.composedemo.main.gallery.RadioGroup
import com.jingtian.composedemo.main.route.Gallery
import com.jingtian.composedemo.main.settings.SettingsPageState.SettingsPageHorizontalPadding
import com.jingtian.composedemo.main.settings.SettingsPageState.currentAppDensity
import com.jingtian.composedemo.main.settings.SettingsPageState.globalVisual
import com.jingtian.composedemo.main.viewer.SliderStateWrapper
import com.jingtian.composedemo.main.widget.AdaptiveFlowRow
import com.jingtian.composedemo.main.widget.AdaptiveFlowRowMeasurePolicy
import com.jingtian.composedemo.main.widget.SimpleNavHostController
import com.jingtian.composedemo.ui.theme.LayoutStyle
import com.jingtian.composedemo.ui.theme.LocalAppColorScheme
import com.jingtian.composedemo.ui.theme.LocalAppPalette
import com.jingtian.composedemo.ui.theme.LocalAppUIConstants
import com.jingtian.composedemo.ui.theme.LocalDeviceRealDensity
import com.jingtian.composedemo.ui.theme.LocalLayoutStyle
import com.jingtian.composedemo.ui.theme.appBackground
import com.jingtian.composedemo.ui.theme.appBackgroundSlide
import com.jingtian.composedemo.ui.theme.appBackgroundV2
import com.jingtian.composedemo.ui.theme.clipRouterPageDeviceRoundCorner
import com.jingtian.composedemo.ui.theme.physicalWindowInsets
import com.jingtian.composedemo.utils.BackgroundColor
import com.jingtian.composedemo.utils.BackgroundConfig
import com.jingtian.composedemo.utils.UserStorage
import com.jingtian.composedemo.utils.color
import com.jingtian.composedemo.utils.colorOf
import com.jingtian.composedemo.utils.deviceRealDp
import com.jingtian.composedemo.utils.dpValue
import com.jingtian.composedemo.viewmodels.rememberIsDark
import kotlinx.coroutines.launch
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import kotlin.math.roundToInt

@Composable
fun WindowInsets.rememberPaddingValue(
    start: Float = 0f,
    top: Float = 0f,
    end: Float = 0f,
    bottom: Float = 0f
): PaddingValues {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    return this.asPaddingValues(density)
        .add(direction, start = start.dp, top = top.dp, end = end.dp, bottom = bottom.dp)
}

@OptIn(ExperimentalContracts::class)
inline fun secondsToString(seconds: Long, fallback: () ->String): String {
    contract {
        callsInPlace(fallback, InvocationKind.AT_MOST_ONCE)
    }
    if (seconds <= 0) {
        return fallback()
    }
    val s = seconds % 60
    val minute = seconds / 60
    val m = minute % 60
    val hour = minute / 60
    val h = hour % 24
    val day = hour / 24
    val d = day
    return buildString {
        if (d > 0) {
            append(d)
            append("d")
        }
        if (h > 0) {
            append(h)
            append("h")
        }
        if (m > 0) {
            if (m < 10) {
                append("0")
            }
            append(m)
        } else {
            append("00")
        }
        append(":")
        if (s > 0) {
            if (s < 10) {
                append("0")
            }
            append(s)
        } else {
            append("00")
        }
    }
}

fun minuteToString(minute: Long): String {
    val m = minute % 60
    val h = (minute / 60) % 24
    val d = (minute / 60) / 24
    return buildString {
        if (d > 0) {
            append(d)
            append("天")
        }
        if (h > 0) {
            append(h)
            append("小时")
        }
        if (m > 0) {
            append(m)
            append("分")
        }
    }
}

private object SettingsPageState {
    const val SettingsPageHorizontalPadding = 12
    val globalAlphaAnim = AnimationState(initialValue = 1f)
    val globalAlpha: Float by globalAlphaAnim
    var currentAppDensity by mutableStateOf(Density(1f))

    class SettingsInfo(
        val drawableIcon: DrawableIcon,
        val title: String,
        initialExpand: Boolean = true,
        val content: @Composable () -> Unit,
        val collapseDrawerState: CollapseDrawerState = CollapseDrawerState(initialExpand),
    )

    val settingsList = listOf(
        SettingsInfo(
            drawableIcon = DrawableIcon.DrawableThemeSwitch,
            title = "主题配置",
            content = {
                AppThemePaletteSwitchView()
            }
        ),
        SettingsInfo(
            drawableIcon = DrawableIcon.DrawableScale,
            title = "应用缩放",
            content = {
                AppScale()
            }
        ),
        SettingsInfo(
            drawableIcon = DrawableIcon.DrawableMusicIcon,
            title = "音乐播放器",
            content = {
                AudioPlayerSettings()
            }
        ),
        SettingsInfo(
            drawableIcon = DrawableIcon.DrawableBackgroundPaint,
            title = "背景调色盘",
            content = {
                AppBackgroundSlideBar()
            }
        ),
        SettingsInfo(
            drawableIcon = DrawableIcon.DrawablePalette,
            title = "调色盘",
            content = {
                Column {
                    MainColorSlideBar()
                    Spacer(
                        modifier = Modifier.height(
                            18.dp
                        ).globalVisual()
                    )
                    ResetAllColor()
                }
            }
        ),
        SettingsInfo(
            drawableIcon = DrawableIcon.DrawableFeed,
            title = "Feed流设置",
            content = {
                FeedSettings()
            }
        ),
        SettingsInfo(
            drawableIcon = DrawableIcon.DrawableClear,
            title = "清理功能",
            initialExpand = false,
            content = {
                AppClearButtons()
            }
        )
    )

    enum class FeedScreenOnOptions(val value: Long, val text: String) {
        FollowSystem(0, "跟随系统"), MINUTE_15(15, "15分钟"), MINUTE_30(30, "30分钟"), MINUTE_60(
            60,
            "60分钟"
        ),
        INF(-1, "保持常亮")
    }

    val feedScreenOnOptions = FeedScreenOnOptions.entries
    val feedScreenOnOptionsText = feedScreenOnOptions.map { it.text }

    private var currentPressedSlider by mutableStateOf<SettingsPageSliderToken>(
        DummySettingsPageSliderToken
    )

    fun setCurrentPressedToken(token: SettingsPageSliderToken) {
        currentPressedSlider = token
    }

    fun resetCurrentPressedSlider(token: SettingsPageSliderToken) {
        if (currentPressedSlider == token) {
            currentPressedSlider = DummySettingsPageSliderToken
        }
    }

    @Composable
    fun Modifier.globalVisual(token: SettingsPageSliderToken? = null): Modifier {
        return if (token == currentPressedSlider) {
            this
        } else {
            this.graphicsLayer { alpha = globalAlpha }
        }
    }

    @Composable
    fun Install(simpleNavHostController: SimpleNavHostController) {
        LaunchedEffect(currentPressedSlider) {
            if (currentPressedSlider == DummySettingsPageSliderToken) {
                globalAlphaAnim.animateTo(1f, animationSpec = tween(durationMillis = 500))
                withFrameMillis { }
                simpleNavHostController.extraRenderEntry = null
            } else {
                simpleNavHostController.extraRenderEntry = Gallery
                withFrameMillis { }
                withFrameMillis { }
                withFrameMillis { }
                globalAlphaAnim.animateTo(0f, animationSpec = tween(durationMillis = 500))
            }
        }
        val deviceRealDensity = LocalDeviceRealDensity.current
        val scaledDensity by UserStorage.scaledDensity(deviceRealDensity)
        LaunchedEffect(Unit) {
            currentAppDensity = scaledDensity
        }
        LaunchedEffect(Unit) {
            globalAlphaAnim.animateTo(1f)
        }
    }
}

fun <T> List<T>.chunkToNList(n: Int): List<List<T>> {
    val chunkSize = (this.size / n) + (if (this.size % n == 0) 0 else 1)
    return chunked(chunkSize)
}

@Composable
fun SettingsPage(navController: SimpleNavHostController) {
    SettingsPageState.Install(navController)
    CompositionLocalProvider(LocalDensity provides currentAppDensity) {
        Box(
            modifier = Modifier.fillMaxSize().clipRouterPageDeviceRoundCorner()
                .physicalWindowInsetsPadding(WindowInsets.ime)
        ) {
            Box(
                modifier = Modifier.fillMaxSize().globalVisual()
                    .appBackground()
            )
            var currentSelectedSettings by remember { mutableIntStateOf(0) }
            val layoutStyle = LocalLayoutStyle.current
            val settingsList = SettingsPageState.settingsList
            when(layoutStyle) {
                LayoutStyle.SinglePage -> {
                    val windowInsets =
                        physicalWindowInsets(WindowInsets.systemBars).rememberPaddingValue(
                            top = 4f,
                            bottom = 16f
                        )
                    var singlePageCurrentSelectedSettings by remember {
                        mutableIntStateOf(
                            currentSelectedSettings
                        )
                    }

                    val listState = rememberLazyListState()
                    LaunchedEffect(Unit) { // 旋转屏幕后 恢复滚动状态
                        if (currentSelectedSettings < 0 || currentSelectedSettings >= settingsList.size) {
                            return@LaunchedEffect
                        }
                        listState.scrollToItem(currentSelectedSettings, 0)
                    }
                    LaunchedEffect(listState.firstVisibleItemIndex) {
                        singlePageCurrentSelectedSettings = listState.firstVisibleItemIndex
                        currentSelectedSettings = listState.firstVisibleItemIndex
                    }
                    val viewPortHeight =
                        listState.layoutInfo.viewportSize.height - listState.layoutInfo.afterContentPadding - listState.layoutInfo.beforeContentPadding
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().addVerticalEdgeMask(
                            leftShadowWidthDp = windowInsets.calculateTopPadding(),
                            rightShadowWidthDp = windowInsets.calculateBottomPadding()
                        ),
                        contentPadding = windowInsets
                    ) {
                        settingsList.fastForEach { settings ->
                            item {
                                SettingsCollapsableWrapper(
                                    icon = settings.drawableIcon,
                                    title = settings.title,
                                    collapseDrawerState = settings.collapseDrawerState,
                                    content = { settings.content() }
                                )
                            }
                        }
                        item {
                            val lastSettingsHeight =
                                listState.layoutInfo.visibleItemsInfo.lastOrNull { it.index == settingsList.size - 1 }?.size
                                    ?: 0
                            Spacer(Modifier.height(with(LocalDensity.current) {
                                (viewPortHeight - lastSettingsHeight).coerceIn(0, viewPortHeight).toDp()
                            }))
                        }
                    }
                }
                LayoutStyle.MultiPage -> {
                    val verticalWindowInsets =
                        physicalWindowInsets(WindowInsets.systemBars).only(WindowInsetsSides.Vertical)
                            .rememberPaddingValue(top = 4f, bottom = 16f)
                    val horizontalWindowInsets =
                        physicalWindowInsets(WindowInsets.safeDrawing).only(WindowInsetsSides.Horizontal)
                    Row(
                        modifier = Modifier.fillMaxWidth().addVerticalEdgeMask(
                            leftShadowWidthDp = verticalWindowInsets.calculateTopPadding(),
                            rightShadowWidthDp = verticalWindowInsets.calculateBottomPadding()
                        ).windowInsetsPadding(horizontalWindowInsets),
                    ) {
                        var targetSettings by remember { mutableIntStateOf(currentSelectedSettings) } // currentSelectedSettings不在 remember key里面，旋转屏幕后 恢复滚动状态
                        val listState = rememberLazyListState()
                        val titleListState = rememberLazyListState()
                        LaunchedEffect(targetSettings) {
                            if (targetSettings < 0 || targetSettings >= settingsList.size) {
                                return@LaunchedEffect
                            }
                            listState.animateScrollToItem(targetSettings, 0)
                        }
                        LaunchedEffect(listState.firstVisibleItemIndex) {
                            currentSelectedSettings = listState.firstVisibleItemIndex
                            titleListState.animateScrollToItem(listState.firstVisibleItemIndex, 0)
                        }
                        val viewPortHeight =
                            listState.layoutInfo.viewportSize.height - listState.layoutInfo.afterContentPadding - listState.layoutInfo.beforeContentPadding

                        LazyColumn(
                            modifier = Modifier.fillMaxHeight().width(LocalAppUIConstants.current.leftPageWidth.dp.deviceRealDp()),
                            contentPadding = verticalWindowInsets,
                            state = titleListState
                        ) {
                            settingsList.fastForEachIndexed { index, settingsInfo ->
                                item {
                                    SettingsTitle(
                                        icon = settingsInfo.drawableIcon,
                                        text = settingsInfo.title,
                                        isChecked = currentSelectedSettings == index,
                                        tailContent = {},
                                        onClick = {
                                            targetSettings = index
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxHeight().weight(1f),
                            contentPadding = verticalWindowInsets
                        ) {
                            settingsList.fastForEachIndexed { index, settingsInfo ->
                                item {
                                    SettingsSubTitle(text = settingsInfo.title)
                                    Spacer(Modifier.height(6.dp))
                                    settingsInfo.content()
                                    if (index != settingsList.size - 1) {
                                        Spacer(Modifier.height(12.dp))
                                    }
                                }
                            }

                            item {
                                val lastSettingsHeight =
                                    listState.layoutInfo.visibleItemsInfo.lastOrNull { it.index == settingsList.size - 1 }?.size
                                        ?: 0
                                Spacer(Modifier.height(with(LocalDensity.current) {
                                    (viewPortHeight - lastSettingsHeight).coerceIn(0, viewPortHeight)
                                        .toDp()
                                }))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AppThemePaletteSwitchView() {
    val viewModel = settingsViewModel()
    viewModel.ObserveThemePalettes()
    val isDark = rememberIsDark()
    val scope = rememberCoroutineScope()
    val tmpTheme = viewModel.currentTempAppThemePaletteItem(isDark)
    Column(modifier = Modifier.globalVisual().fillMaxWidth()) {
        FlowRow(modifier = Modifier.fillMaxWidth()) {
            AppThemeSwitchView(modifier = Modifier.wrapContentWidth().padding(bottom = 8.dp, end = 8.dp))
            tmpTheme?.let { tmpItem->
                AppThemePaletteView(
                    isSelected = viewModel.isSelectedTheme(Int.MIN_VALUE, isDark),
                    appThemePaletteItem = tmpItem,
                    onClick = {
                        viewModel.select(Int.MIN_VALUE, tmpItem, isDark)
                    },
                    onLongClick = {
//                    scope.launch {
//                        viewModel.deleteAppThemePalettes(tmpItem.value, isDark)
//                    }
                        viewModel.clearTmpTheme(isDark)
                    }
                )
            }
            viewModel.currentAppThemePalettes.withIndex().forEach { item->
                AppThemePaletteView(
                    isSelected = viewModel.isSelectedTheme(item, isDark),
                    appThemePaletteItem = item.value,
                    onClick = {
                        viewModel.select(item, isDark)
                    },
                    onLongClick = {
                        scope.launch {
                            viewModel.deleteAppThemePalettes(item, isDark)
                        }
                    }
                )
            }
            viewModel.appDefaultAppThemePalettes.withIndex().forEach { item->
                AppThemePaletteView(
                    isSelected = viewModel.isSelectedTheme(-item.index-1, isDark),
                    appThemePaletteItem = item.value,
                    onClick = {
                        viewModel.select(item, isDark)
                    },
                    onLongClick = {

                    }
                )
            }
        }

        if (tmpTheme != null) {
            Button(onClick = {
                scope.launch {
                    viewModel.insertAppThemePalettes(tmpTheme, isDark)
                    viewModel.clearTmpTheme(isDark)
                }
            }, modifier = Modifier.width(160.dp).height(36.dp).align(Alignment.End)) {
                Text("保存", modifier = Modifier.align(Alignment.CenterVertically))
            }
        }
    }

}

@Composable
fun AppThemePaletteView(isSelected: Boolean, appThemePaletteItem: AppThemePaletteItem, onClick: () -> Unit, onLongClick: () -> Unit) {
    val boxSize = 42.dp
    val boxSizePx = boxSize.dpValue()
    val outLineWidth = 6.dp
    val direction = LocalLayoutDirection.current
    val density = LocalDensity.current
    val strokeColor = if (isSelected) LocalAppPalette.current.labelChecked else LocalAppPalette.current.strokeColor
    val outline = remember(direction, density) {
        CircleShape.createOutline(Size(boxSizePx, boxSizePx), direction, density)
    }
    Box {
        Box(modifier =
            Modifier.padding(end = 8.dp, bottom = 8.dp).size(boxSize).clip(CircleShape).combinedClickable(
                enabled = true,
                onClick = onClick,
                onLongClick = onLongClick
            ).appBackgroundV2(heightScale = 1f, localHorizontalGradient = appThemePaletteItem.appThemeBackgroundConfig)
                .drawWithContent {
                    drawContent()
                    drawOutline(
                        outline = outline,
                        color = strokeColor,
                        style = Stroke(width = outLineWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(8.dp).background(color = Color(appThemePaletteItem.mainColor), shape = CircleShape)
            )
        }
    }
}

@Composable
fun FeedSettings() {
    Column(modifier = Modifier.fillMaxSize().globalVisual()) {
        val feedSettings = UserStorage.feedKeepScreenOnTimeOutMinute
        val checkedSettings = remember(feedSettings) {
            SettingsPageState.feedScreenOnOptions.indexOfFirst { it.value == feedSettings }
        }
        AdaptiveFlowRow(
            adaptiveFlowRowMeasurePolicy = AdaptiveFlowRowMeasurePolicy.Grid(
                AdaptiveFlowRowMeasurePolicy.Grid.Alignment.FillLine
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            FlowRadioGroup(
                radioButtonModifier = {
                    Modifier.padding(end = 10.dp, bottom = 10.dp)
                },
                textString = SettingsPageState.feedScreenOnOptionsText, checked = checkedSettings
            ) { idx ->
                UserStorage.feedKeepScreenOnTimeOutMinute =
                    SettingsPageState.feedScreenOnOptions[idx].value
            }
        }
        var inputText by remember(feedSettings) { mutableStateOf(feedSettings.toString()) }
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = inputText,
            onValueChange = {
                inputText = it
                UserStorage.feedKeepScreenOnTimeOutMinute =
                    it.toLongOrNull()?.coerceIn(0, 24 * 60 * 7) ?: return@OutlinedTextField
            },
            keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Number),
            label = {
                val hint = if (UserStorage.doNotKeepScreenOn) {
                    "feed不会保持常亮"
                } else if (UserStorage.alwaysKeepScreenOn) {
                    "feed保持常亮"
                } else {
                    "feed将在${minuteToString(feedSettings)}后取消屏幕常亮"
                }
                Text(hint)
            }
        )
    }
}

class CollapseDrawerState {
    val anim: AnimationState<Float, AnimationVector1D>
    val expand: MutableState<Boolean>

    constructor(anim: AnimationState<Float, AnimationVector1D>, expand: MutableState<Boolean>) {
        this.anim = anim
        this.expand = expand
    }

    constructor(initialExpand: Boolean) {
        anim = AnimationState(if (initialExpand) 0f else 1f)
        expand = mutableStateOf(initialExpand)
    }
}

@Composable
fun rememberCollapseDrawerState(initialExpand: Boolean): CollapseDrawerState {
    return remember {
        CollapseDrawerState(
            anim = AnimationState(if (initialExpand) 0f else 1f),
            expand = mutableStateOf(initialExpand),
        )
    }
}

@Composable
fun CollapseDrawer(
    modifier: Modifier = Modifier,
    collapseDrawerState: CollapseDrawerState = rememberCollapseDrawerState(false),
    header: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    val expand by collapseDrawerState.expand
    LaunchedEffect(expand) {
        if (expand) {
            collapseDrawerState.anim.animateTo(0f)
        } else {
            collapseDrawerState.anim.animateTo(1f)
        }
    }
    val progress = collapseDrawerState.anim.value

    Column(modifier = modifier) {
        Box {
            header()
        }

        Box(
            modifier = Modifier
                .clipToBounds()
                .layout { measurable, constraints ->
                    // 强制无限高度测量content，拿到完整原生高度
                    val placeable =
                        measurable.measure(constraints.copy(maxHeight = Constraints.Infinity))
                    val fullHeight = placeable.height
                    val visibleHeight = (fullHeight * (1 - progress)).roundToInt()

                    // 当前容器自身高度随动画收缩，折叠时0，不占布局空间
                    layout(placeable.width, visibleHeight) {
                        if (visibleHeight > 0) {
                            val offsetY = -(fullHeight * progress).roundToInt()
                            placeable.place(0, offsetY)
                        }
                    }
                }
        ) {
            content()
        }
    }
}


private open class SettingsPageSliderToken
private object DummySettingsPageSliderToken : SettingsPageSliderToken()

@Composable
private fun rememberSliderVisualToken() = remember { SettingsPageSliderToken() }

@Composable
private fun ListenInteractionSource(
    interactSource: MutableInteractionSource,
    token: SettingsPageSliderToken,
    onEvent: (event: Interaction) -> Unit = {}
) {
    LaunchedEffect(Unit) {
        interactSource.interactions.collect { event ->
            when (event) {
                is PressInteraction.Press, is DragInteraction.Start -> {
                    SettingsPageState.setCurrentPressedToken(token)
                }

                is PressInteraction.Cancel, is PressInteraction.Release, is DragInteraction.Cancel, is DragInteraction.Stop -> {
                    SettingsPageState.resetCurrentPressedSlider(token)
                }
            }
            onEvent(event)
        }
    }
}

@Composable
private fun SliderTokenWrapper(interactSource: MutableInteractionSource = remember { MutableInteractionSource() }, content: @Composable (Modifier, MutableInteractionSource) -> Unit) {
    val token = rememberSliderVisualToken()
    ListenInteractionSource(interactSource, token)
    content(Modifier.globalVisual(token), interactSource)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SliderWrapper(state: SliderState, interactSource: MutableInteractionSource = remember { MutableInteractionSource() } , modifier: Modifier) {
    SliderTokenWrapper(interactSource) { innerModifier, mutableInteractionSource ->
        Slider(
            state = state,
            modifier = innerModifier.then(modifier),
            interactionSource = mutableInteractionSource,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScale() {
    val deviceRealDensity = LocalDeviceRealDensity.current
    val appScaleFactor = UserStorage.appScaleToSlider(UserStorage.appScaleFactor)
    val scaledDensity by UserStorage.scaledDensity(deviceRealDensity)
    val appScaleSliderState = remember {
        SliderStateWrapper(initialSliderValue = appScaleFactor, onSeek = { value ->
            UserStorage.appScaleFactor = UserStorage.transformSliderToAppScale(value)
        }, onFinish = {
            currentAppDensity = scaledDensity
        })
    }
    appScaleSliderState.Install(appScaleFactor)
    SliderWrapper(
        state = appScaleSliderState.sliderState,
        interactSource = appScaleSliderState.sliderInteractionSource,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun SettingsTitle(icon: DrawableIcon?, text: String, collapseDrawerState: CollapseDrawerState) {
    val anim by collapseDrawerState.anim
    SettingsTitle(icon = icon, text = text, isChecked = false, tailContent = {
        Icon(
            painter = getPainter(DrawableIcon.DrawableArrowDown),
            contentDescription = "expand icon",
            modifier = Modifier.size(24.dp).graphicsLayer {
                rotationZ = (1 - anim) * 180
            })
    }, onClick = {
        collapseDrawerState.expand.value = !collapseDrawerState.expand.value
    })
}

@Composable
fun SettingsSubTitle(
    text: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth().globalVisual()
            .padding(bottom = 10.dp)
    ) {
        Text(
            text,
            style = LocalTextStyle.current.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            modifier = Modifier.align(Alignment.CenterVertically)
        )
    }
}

@Composable
fun SettingsTitle(
    icon: DrawableIcon?,
    text: String,
    isChecked: Boolean,
    tailContent: @Composable BoxScope.() -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().globalVisual()
            .background(color = if (isChecked) LocalAppPalette.current.labelChecked else Color.Transparent)
            .clickable {
                onClick()
            }.padding(vertical = 10.dp, horizontal = SettingsPageHorizontalPadding.dp)
    ) {
        if (icon != null) {
            Icon(
                painter = getPainter(icon),
                contentDescription = text,
                modifier = Modifier.size(24.dp).align(Alignment.CenterVertically)
            )
            Spacer(modifier = Modifier.width(8.dp).align(Alignment.CenterVertically))
        }
        Text(
            text,
            style = LocalTextStyle.current.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            tailContent()
        }
    }
}

@Composable
fun AppClearButtons() {
    val viewModel = settingsViewModel()
    var showClearCacheConfirmDialog by remember { mutableStateOf(false) }
    var showClearDataConfirmDialog by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().globalVisual().padding(vertical = 10.dp)) {
        Button(onClick = {
            showClearCacheConfirmDialog = true
        }, modifier = Modifier.weight(1f).height(38.dp)) {
            Text("清空缓存", modifier = Modifier.align(Alignment.CenterVertically))
        }
        Spacer(Modifier.width(16.dp))
        Button(onClick = {
            showClearDataConfirmDialog = true
        }, modifier = Modifier.weight(1f).height(38.dp)) {
            Text("清空存储", modifier = Modifier.align(Alignment.CenterVertically))
        }
    }
    if (showClearDataConfirmDialog || showClearCacheConfirmDialog) {
        AppThemeConfirmDialog(
            "确认清空吗？",
            properties = platformDialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = true
            ),
            onNegative = {
                it.hide()
            },
            onPositive = {
                if (showClearCacheConfirmDialog) {
                    viewModel.clearCache()
                } else if (showClearDataConfirmDialog) {
                    viewModel.clearStorage()
                }
                it.hide()
            },
            onDismissRequest = {
                showClearDataConfirmDialog = false
                showClearCacheConfirmDialog = false
            },
            content = {}
        )
    }
}

@Composable
fun ResetAllColor() {
    val isDark = LocalAppPalette.current.isDark
    val deviceRealDensity = LocalDeviceRealDensity.current
    val scaledDensity by UserStorage.scaledDensity(deviceRealDensity)
    Box(modifier = Modifier.fillMaxWidth().globalVisual()) {
        Button(onClick = {
            UserStorage.resetColors(isDark)
            currentAppDensity = scaledDensity
        }, modifier = Modifier.width(160.dp).height(36.dp).align(Alignment.CenterEnd)) {
            Text("恢复所有设置", modifier = Modifier.align(Alignment.CenterVertically))
        }
    }
}

private enum class AppBackgroundSlideBarSelectedType {
    Start, End, Middle;
}

fun Color.toArgbLong(): Long {
    return this.toArgb().toUInt().toLong()
}

@Composable
fun MainColorSlideBar() {
    val isDark = LocalAppPalette.current.isDark
    val mainColorRaw = if (isDark) {
        UserStorage.darkMainColor
    } else {
        UserStorage.liteMainColor
    }
//    logD("jingtian") {
//        "MainColorSlideBar, mainColorRaw=$mainColorRaw"
//    }

    fun updateColor(color: Color) {
//        logD("jingtian") {
//            "MainColorSlideBar updateColor, color=${color.toArgbLong()}"
//        }

        if (isDark) {
            UserStorage.darkMainColor = color.toArgbLong()
        } else {
            UserStorage.liteMainColor = color.toArgbLong()
        }
    }

    val mainColor = remember(mainColorRaw) {
        Color(mainColorRaw)
    }

    ColorSlideBar(mainColor, true, ::updateColor)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorSlideBar(mainColor: Color, showDemo: Boolean = true, updateColor: (Color) -> Unit) {
    val redState = rememberSliderState(value = mainColor.red, valueRange = 0f..1f)
    val greenState = rememberSliderState(value = mainColor.green, valueRange = 0f..1f)
    val blueState = rememberSliderState(value = mainColor.blue, valueRange = 0f..1f)
    val alphaState = rememberSliderState(value = mainColor.alpha, valueRange = 0f..1f)

    LaunchedEffect(mainColor) {
        redState.value = mainColor.red
        greenState.value = mainColor.green
        blueState.value = mainColor.blue
        alphaState.value = mainColor.alpha
    }
    LaunchedEffect(redState.value, greenState.value, blueState.value, alphaState.value) {
        updateColor(
            Color(
                red = redState.value,
                green = greenState.value,
                blue = blueState.value,
                alpha = alphaState.value
            )
        )
    }
    Column(modifier = Modifier.fillMaxWidth().wrapContentHeight()) {
        Text(modifier = Modifier.globalVisual(), text = "alpha")
        SliderWrapper(state = alphaState, modifier = Modifier.fillMaxWidth())
        Text(modifier = Modifier.globalVisual(), text = "red")
        SliderWrapper(state = redState, modifier = Modifier.fillMaxWidth())
        Text(modifier = Modifier.globalVisual(), text = "green")
        SliderWrapper(state = greenState, modifier = Modifier.fillMaxWidth())
        Text(modifier = Modifier.globalVisual(), text = "blue")
        SliderWrapper(state = blueState, modifier = Modifier.fillMaxWidth())
        Row(modifier = Modifier.globalVisual().fillMaxWidth().padding(top = 12.dp)) {
            ColorEditText(mainColor, ColorType.A) {
                updateColor(mainColor.copy(alpha = it))
            }
            ColorEditText(mainColor, ColorType.R) {
                updateColor(mainColor.copy(red = it))
            }
            ColorEditText(mainColor, ColorType.G) {
                updateColor(mainColor.copy(green = it))
            }
            ColorEditText(mainColor, ColorType.B) {
                updateColor(mainColor.copy(blue = it))
            }
        }
    }
}

@Composable
fun SettingsCollapsableWrapper(
    icon: DrawableIcon?,
    title: String,
    collapseDrawerState:CollapseDrawerState = rememberCollapseDrawerState(initialExpand = true),
    content: @Composable BoxScope.() -> Unit
) {
    CollapseDrawer(
        modifier = Modifier.fillMaxWidth(),
        collapseDrawerState = collapseDrawerState,
        header = {
            SettingsTitle(icon, title, collapseDrawerState)
        },
        content = {
            Box(
                modifier = Modifier.padding(
                    horizontal = SettingsPageHorizontalPadding.dp,
                    vertical = 10.dp
                ), content = content
            )
        }
    )
}

@Composable
fun AppBackgroundSlideBar() {
    val isDark = LocalAppPalette.current.isDark
    val backgroundConfigState = if (isDark) {
        UserStorage.darkBackgroundConfig
    } else {
        UserStorage.liteBackgroundConfig
    }
    var selectedType by remember { mutableStateOf<AppBackgroundSlideBarSelectedType?>(null) }
    val slideBarHeight: Dp = 36.dp
    val dotSize = 34f
    var slideBarWidth by remember { mutableFloatStateOf(0F) }
    val density = LocalDensity.current
    val dotSizeGap = (slideBarHeight.value - dotSize) / 2f
    fun dotPosition(startX: Float): Float {
        return ((slideBarWidth - slideBarHeight.value) * startX + dotSizeGap)
    }

    fun dotValue(offsetX: Float): Float {
        return ((offsetX - dotSizeGap) / (slideBarWidth - slideBarHeight.value)).coerceIn(0f, 1f)
    }

    fun updateBackgroundConfig(onUpdate: BackgroundConfig.() -> BackgroundConfig) {
        if (isDark) {
            UserStorage.darkBackgroundConfig = UserStorage.darkBackgroundConfig.onUpdate()
        } else {
            UserStorage.liteBackgroundConfig = UserStorage.liteBackgroundConfig.onUpdate()
        }
    }


    Column(modifier = Modifier.fillMaxWidth()) {
        val token = rememberSliderVisualToken()
        Box(modifier = Modifier.globalVisual(token).fillMaxWidth()) {
            val startDotPosition = remember(
                backgroundConfigState,
                backgroundConfigState.startColor.startX,
                slideBarWidth
            ) {
                dotPosition(backgroundConfigState.startColor.startX).dp
            }
            val endDotPosition = remember(
                backgroundConfigState,
                backgroundConfigState.endColor.startX,
                slideBarWidth
            ) {
                dotPosition(backgroundConfigState.endColor.startX).dp
            }
            val middleDotPosition = remember(
                backgroundConfigState,
                backgroundConfigState.middleColor?.startX,
                slideBarWidth
            ) {
                backgroundConfigState.middleColor?.let { middleColor ->
                    dotPosition(middleColor.startX).dp
                }
            }
            val interactionSource = remember { MutableInteractionSource() }
            ListenInteractionSource(interactionSource, token) { event ->
                when (event) {
                    is PressInteraction.Release -> {
                        val offset = event.press.pressPosition
                        if (backgroundConfigState.middleColor == null) {
                            val value = dotValue(with(density) {
                                offset.x.toDp().value
                            })
                            updateBackgroundConfig {
                                copy(
                                    middleColor = BackgroundColor(
                                        rawColor = backgroundConfigState.colorOf(value),
                                        startX = value
                                    )
                                )
                            }
                            selectedType = AppBackgroundSlideBarSelectedType.Middle
                        }
                    }
                }
            }
            Box(
                modifier = Modifier.fillMaxWidth().align(Alignment.Center)
                    .clickable(indication = null, interactionSource = interactionSource) {

                    }.onSizeChanged {
                        slideBarWidth = with(density) {
                            it.width.toDp().value
                        }
                    }.height(slideBarHeight).clip(RoundedCornerShape(100)).appBackgroundSlide()
            )
            BackgroundSlideDot(
                token,
                dotSize,
                AppBackgroundSlideBarSelectedType.Start,
                selectedType,
                startDotPosition,
                onUpdate = {
                    selectedType = it
                }) {
                val dotValue = dotValue(with(density) {
                    it.toDp().value
                } + startDotPosition.value)
                val middleDotPosition = middleDotPosition
                if ((middleDotPosition != null && dotValue >= dotValue(middleDotPosition.value - dotSize)) || dotValue >= dotValue(
                        endDotPosition.value - dotSize
                    ) || !(dotValue >= 0f && dotValue <= 1f)
                ) {
                    return@BackgroundSlideDot
                }
                updateBackgroundConfig {
                    copy(
                        startColor = startColor.copy(
                            startX = dotValue
                        )
                    )
                }
            }
            BackgroundSlideDot(
                token,
                dotSize,
                AppBackgroundSlideBarSelectedType.End,
                selectedType,
                endDotPosition,
                onUpdate = {
                    selectedType = it
                }) {
                val dotValue = dotValue(with(density) {
                    it.toDp().value
                } + endDotPosition.value)
                val middleDotPosition = middleDotPosition
                if ((middleDotPosition != null && dotValue <= dotValue(middleDotPosition.value + dotSize)) || dotValue <= dotValue(
                        startDotPosition.value + dotSize
                    ) || !(dotValue >= 0f && dotValue <= 1f)
                ) {
                    return@BackgroundSlideDot
                }
                updateBackgroundConfig {
                    copy(
                        endColor = endColor.copy(
                            startX = dotValue
                        )
                    )
                }
            }

            if (backgroundConfigState.middleColor != null) {
                BackgroundSlideDot(
                    token,
                    dotSize,
                    AppBackgroundSlideBarSelectedType.Middle,
                    selectedType,
                    middleDotPosition ?: 0.dp,
                    onUpdate = {
                        selectedType = it
                    }) {
                    val dotValue = dotValue(with(density) {
                        it.toDp().value
                    } + (middleDotPosition?.value ?: 0f))
                    if (dotValue <= dotValue(startDotPosition.value + dotSize) || dotValue >= dotValue(
                            endDotPosition.value - dotSize
                        ) || !(dotValue >= 0f && dotValue <= 1f)
                    ) {
                        return@BackgroundSlideDot
                    }
                    updateBackgroundConfig {
                        copy(
                            middleColor = middleColor?.copy(
                                startX = dotValue
                            )
                        )
                    }
                }
            }
        }
        val color = when (selectedType) {
            AppBackgroundSlideBarSelectedType.Middle -> {
                backgroundConfigState.middleColor
            }

            AppBackgroundSlideBarSelectedType.Start -> {
                backgroundConfigState.startColor
            }

            AppBackgroundSlideBarSelectedType.End -> {
                backgroundConfigState.endColor
            }

            null -> {
                null
            }
        }?.color

        fun updateColor(color: Color) {
            val backgroundConfig = if (isDark) {
                UserStorage.darkBackgroundConfig
            } else {
                UserStorage.liteBackgroundConfig
            }
            val updateColor = when (selectedType) {
                AppBackgroundSlideBarSelectedType.Middle -> {
                    backgroundConfig.let {
                        it.copy(
                            middleColor = it.middleColor?.withColor(color)
                        )
                    }
                }

                AppBackgroundSlideBarSelectedType.Start -> {
                    backgroundConfig.let {
                        it.copy(
                            startColor = it.startColor.withColor(color)
                        )
                    }
                }

                AppBackgroundSlideBarSelectedType.End -> {
                    backgroundConfig.let {
                        it.copy(
                            endColor = it.endColor.withColor(color)
                        )
                    }
                }

                else -> {
                    null
                }
            }
            if (updateColor != null) {
                if (isDark) {
                    UserStorage.darkBackgroundConfig = updateColor
                } else {
                    UserStorage.liteBackgroundConfig = updateColor
                }
            }
        }
        color?.let { color ->
            Spacer(Modifier.height(12.dp))
            ColorSlideBar(color, false, ::updateColor)
        }
    }
}

enum class ColorType(val label: String) {
    A("alpha"), R("red"), G("green"), B("blue");
}

@Composable
fun RowScope.ColorEditText(color: Color, colorType: ColorType, onUpdate: (value: Float) -> Unit) {
    val colorValue = (when (colorType) {
        ColorType.A -> {
            color.alpha
        }

        ColorType.R -> {
            color.red
        }

        ColorType.G -> {
            color.green
        }

        ColorType.B -> {
            color.blue
        }
    } * 255).roundToInt()
    val label = colorType.label
    OutlinedTextField(
        value = if (colorValue >= 0) colorValue.toString() else "",
        modifier = Modifier.padding(horizontal = 3.dp).weight(1f),
        maxLines = 1,
        keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Number),
        label = { Text(label) },
        onValueChange = { value ->
            val colorValue = value.toIntOrNull()?.let { it / 255f } ?: 0f
            onUpdate(colorValue)
        })
}

@Composable
private fun BoxScope.BackgroundSlideDot(
    token: SettingsPageSliderToken,
    dotSize: Float,
    type: AppBackgroundSlideBarSelectedType,
    selectedType: AppBackgroundSlideBarSelectedType?,
    offset: Dp,
    onUpdate: (selectedType: AppBackgroundSlideBarSelectedType) -> Unit,
    onDrag: (Float) -> Unit,
) {
    // !!! 保证获取最新回调
    val onUpdate by rememberUpdatedState(onUpdate)
    val onDrag by rememberUpdatedState(onDrag)
    Box(
        modifier = Modifier.size(dotSize.dp).align(Alignment.CenterStart)
            .offset(x = offset)
            .clip(CircleShape).background(LocalAppColorScheme.current.primary).pointerInput(Unit) {
                detectTapGestures(onPress = {
                    onUpdate(type)
                })
            }.pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        onUpdate(type)
                        SettingsPageState.setCurrentPressedToken(token)
                    },
                    onDragEnd = {
                        SettingsPageState.resetCurrentPressedSlider(token)
                    },
                    onDragCancel = {
                        SettingsPageState.resetCurrentPressedSlider(token)
                    }
                ) { change, dragAmount ->
                    onDrag(dragAmount.x)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (type == selectedType) {
            Box(
                modifier = Modifier.size(6.dp).clip(CircleShape)
                    .background(LocalTextStyle.current.color)
            )
        }
    }
}

@Composable
fun AudioPlayerSettings() {
    RadioGroup(
        modifier = Modifier.fillMaxWidth().globalVisual(),
        adaptiveFlowRowMeasurePolicy = AdaptiveFlowRowMeasurePolicy.Grid(
            AdaptiveFlowRowMeasurePolicy.Grid.Alignment.Start
        ),
        radioButtonModifier = {
            Modifier.padding(end = 10.dp, bottom = 10.dp)
        },
        textString = listOf("不允许后台播放", "允许后台播放"),
        checked = UserStorage.enableAudioPlayBackground,
        onCheckChange = { index->
            UserStorage.enableAudioPlayBackground = index
        }
    )
}