package com.jingtian.composedemo.base

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideIn
import androidx.compose.animation.slideOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.PredictiveBackHandler
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jingtian.composedemo.base.resources.DrawableIcon
import com.jingtian.composedemo.base.resources.getPainter
import com.jingtian.composedemo.main.LocalPredictiveVisual
import com.jingtian.composedemo.ui.theme.physicalWindowInsets
import com.jingtian.composedemo.ui.theme.physicalWindowInsetsPadding
import com.jingtian.composedemo.main.MainState.Companion.ENTER_INITIAL_SCALE
import com.jingtian.composedemo.main.MainState.Companion.TRANSITION_ANIM_DURATION
import com.jingtian.composedemo.main.consumeAllGesture
import com.jingtian.composedemo.main.gallery.predictiveBackVisual
import com.jingtian.composedemo.main.widget.AppScrim
import com.jingtian.composedemo.main.widget.BackEventCompat
import com.jingtian.composedemo.main.widget.EnterTransitionCreator
import com.jingtian.composedemo.main.widget.ExitTransitionCreator
import com.jingtian.composedemo.main.widget.NavHostEnterTransitionCreator
import com.jingtian.composedemo.main.widget.NavRouter
import com.jingtian.composedemo.main.widget.SizeTransitionCreator
import com.jingtian.composedemo.multiplatform.logD
import com.jingtian.composedemo.ui.theme.LocalAppColorScheme
import com.jingtian.composedemo.ui.theme.LocalAppPalette
import com.jingtian.composedemo.ui.theme.LocalAppUIConstants
import com.jingtian.composedemo.ui.theme.LocalMiddleButtonConfig
import com.jingtian.composedemo.ui.theme.appBackgroundV2
import com.jingtian.composedemo.ui.theme.clipDeviceRoundCorner
import com.jingtian.composedemo.ui.theme.deviceRoundCornerPaddings
import com.jingtian.composedemo.viewmodels.GlobalSnapBar
import com.jingtian.composedemo.viewmodels.authViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs


@Composable
fun AppThemeText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    color: ColorProducer? = null,
    hint: String? = null,
    hintColor: Color = Color.Gray,
) {
    if (text.isNullOrBlank() && hint != null) {
        BasicText(
            hint,
            modifier,
            style.copy(hintColor),
            onTextLayout,
            overflow,
            softWrap,
            maxLines,
            minLines,
            color
        )
    } else {
        BasicText(
            text, modifier, style, onTextLayout, overflow, softWrap, maxLines, minLines, color
        )
    }
}

@Composable
fun AppThemeBasicTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    tailingBox: @Composable RowScope.() -> Unit = {},
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    cursorBrush: Brush = SolidColor(LocalTextStyle.current.color),
    overflow: TextOverflow = TextOverflow.Clip,
    hint: String? = null,
    hintColor: Color = Color.Gray,
) {
    val density = LocalDensity.current
    val textMeasure = rememberTextMeasurer()

    val textLayoutResult: TextLayoutResult = remember(hint) { if (value.isNullOrBlank() && !hint.isNullOrBlank()) {
        textMeasure.measure(hint, maxLines = 1, style = textStyle)
    } else {
        textMeasure.measure("")
    } }
    val outerModifier = if (value.isNullOrBlank() && !hint.isNullOrBlank()) {
        Modifier.width(with(density) { textLayoutResult.size.width.toDp() })
    } else {
        Modifier.width(IntrinsicSize.Min).widthIn(min = 0.dp)
    }
    BasicTextField(
        value,
        onValueChange,
        Modifier,
        true,
        readOnly,
        textStyle,
        keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        visualTransformation = visualTransformation,
        onTextLayout = onTextLayout,
        interactionSource = interactionSource,
        cursorBrush = cursorBrush,
        decorationBox = { innerTextField ->
            Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.CenterStart, modifier = outerModifier.weight(1f, fill = false)) {
                    if ((value.isNullOrBlank() && !hint.isNullOrBlank())) {
                        Text(
                            text = hint,
                            style = textStyle.copy(color = hintColor),
                            maxLines = 1,
                            overflow = overflow,
                        )
                    }
                    innerTextField()
                }
                tailingBox()
            }
        },
    )
}

@Composable
fun AppThemeHorizontalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = DividerDefaults.Thickness,
    color: Color = LocalAppPalette.current.dividerColor
) {
    HorizontalDivider(modifier, thickness, color)
}

@Composable
fun AppThemeConfirmDialog(
    title: String? = null,
    titleTextStyle: TextStyle = LocalTextStyle.current.copy(
        fontSize = 18.sp,
        fontWeight = FontWeight(600)
    ),
    properties: DialogProperties = platformDialogProperties(
        usePlatformDefaultWidth = false,
        dismissOnClickOutside = true
    ),
    reversed: Boolean = false,
    onMiddleClick: ((AppThemeDialogState) -> Unit)? = null,
    onNegative: ((AppThemeDialogState) -> Unit)? = { it.hide() },
    onPositive: ((AppThemeDialogState) -> Unit)? = { it.hide() },
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit = {}
) {
    val state: AppThemeDialogState = remember { AppThemeDialogState() }
    AppThemeDialog(
        state = state,
        modifier = Modifier
            .fillMaxWidth(LocalAppUIConstants.current.dialogHorizontalPercent)
            .clipDeviceRoundCorner()
            .background(LocalAppColorScheme.current.background),
        title = title,
        reversed = reversed,
        titleTextStyle = titleTextStyle,
        properties = properties,
        onNegative = onNegative,
        onMiddleClick = onMiddleClick,
        onPositive = onPositive,
        onDismissRequest = onDismissRequest
    ) { paddingValues, actionButton ->
        content()
        Column(
            modifier = Modifier.padding(paddingValues)
        ) {
            actionButton()
        }
    }
}

fun PaddingValues.copy(
    direction: LayoutDirection,
    start: Dp = this.calculateStartPadding(direction),
    end: Dp = this.calculateEndPadding(direction),
    top: Dp = this.calculateTopPadding(),
    bottom: Dp = this.calculateBottomPadding()
): PaddingValues {
    return PaddingValues(
        start = start,
        top = top,
        end = end,
        bottom = bottom
    )
}

fun PaddingValues.add(
    direction: LayoutDirection,
    addon: Dp = 0.dp
): PaddingValues {
    return add(direction, start = addon, end = addon, top = addon, bottom = addon)
}

fun PaddingValues.add(
    direction: LayoutDirection,
    addon: PaddingValues,
): PaddingValues {
    return add(
        direction,
        start = addon.calculateStartPadding(direction),
        end = addon.calculateEndPadding(direction),
        top = addon.calculateTopPadding(),
        bottom = addon.calculateBottomPadding()
    )
}

operator fun WindowInsets.plus(other: WindowInsets): WindowInsets = this.add(other)

fun PaddingValues.add(
    direction: LayoutDirection,
    start: Dp = 0.dp,
    end: Dp = 0.dp,
    top: Dp = 0.dp,
    bottom: Dp = 0.dp
): PaddingValues {
    return PaddingValues(
        start = this.calculateStartPadding(direction) + start,
        top = this.calculateTopPadding() + top,
        end = this.calculateEndPadding(direction) + end,
        bottom = this.calculateBottomPadding() + bottom
    )
}

expect fun platformDialogProperties(
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    usePlatformDefaultWidth: Boolean = false,
): DialogProperties

@Composable
expect fun DialogHook(content: @Composable () -> Unit)

@Composable
fun AppThemeBasicDialog(
    modifier: Modifier = Modifier,
    properties: DialogProperties = platformDialogProperties(usePlatformDefaultWidth = false),
    onDismissRequest: () -> Unit = {},
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
    background: @Composable () -> Unit = {
        AppScrim(modifier = Modifier.fillMaxSize())
    },
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val predictiveBack = LocalPredictiveVisual.current
    val isVisible by authViewModel().finalVisible
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        DialogHook {
            CompositionLocalProvider(LocalDensity provides density) {
                Box(modifier = Modifier.fillMaxSize().predictiveBackVisual(predictiveBack.anim.asState()).then(
                    if (isVisible) {
                        Modifier
                    } else {
                        Modifier.consumeAllGesture()
                    }
                )) {
                    background()
                    Scaffold(
                        modifier = modifier.fillMaxSize().physicalWindowInsetsPadding(windowInsets),
                        contentWindowInsets = physicalWindowInsets(ScaffoldDefaults.contentWindowInsets),
                        snackbarHost = {
                            GlobalSnapBar()
                        },
                        containerColor = Color.Transparent
                    ) {
                        if (properties.dismissOnClickOutside) {
                            Box(
                                Modifier.fillMaxSize()
                                    .clickable(interactionSource = null, indication = null) {
                                        onDismissRequest()
                                    })
                        }
                        Box(
                            modifier = Modifier.clickable(
                                interactionSource = null,
                                indication = null
                            ) {}) {
                            content()
                        }
                    }
                }
                if (!isVisible) {
                    Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null) {
                        authViewModel().login {  }
                    })
                }
            }
        }
    }
}

typealias DialogEnterTransitionCreator = EnterTransitionCreator<Boolean>
typealias DialogExitTransitionCreator = ExitTransitionCreator<Boolean>
typealias DialogSizeTransitionCreator = SizeTransitionCreator<Boolean>

private object DefaultDialogTransition {

    val enterTransition: DialogEnterTransitionCreator = { swipeEdge ->
        val orientation = when (swipeEdge) {
            BackEventCompat.EDGE_LEFT -> 1
            else -> -1
        }
        val scale = scaleIn(
            initialScale = ENTER_INITIAL_SCALE,
            animationSpec = tween(
                durationMillis = TRANSITION_ANIM_DURATION,
                easing = LinearEasing
            )
        )
        val slide = slideIn(
            animationSpec = tween(
                durationMillis = TRANSITION_ANIM_DURATION,
                easing = LinearEasing
            )
        ) { IntOffset(0, it.height) }
        scale + slide
    }

    val sizeTransition: DialogSizeTransitionCreator = { _ ->
        null
    }

    val exitTransition: DialogExitTransitionCreator = { swipeEdge ->
        val orientation = when (swipeEdge) {
            BackEventCompat.EDGE_LEFT -> 1
            else -> -1
        }
        val slide = slideOut(
            animationSpec = tween(
                durationMillis = TRANSITION_ANIM_DURATION,
                easing = LinearEasing
            ),
            targetOffset = {
                IntOffset(
                    orientation * it.width,
                    0
                )
            }
        )
        val scale = scaleOut(
            animationSpec = keyframes { // ios要用keyframe 大小才不会乱
                durationMillis = TRANSITION_ANIM_DURATION
                1f at 0
                ENTER_INITIAL_SCALE at TRANSITION_ANIM_DURATION
            },
            targetScale = ENTER_INITIAL_SCALE
        )
        slide + scale
    }
}

class AppThemeDialogState(
    private val animDuration: Int = 300,
    private val enterTransitionCreator: DialogEnterTransitionCreator = DefaultDialogTransition.enterTransition,
    private val exitTransitionCreator: DialogExitTransitionCreator = DefaultDialogTransition.exitTransition,
    private val sizeTransitionCreator: DialogSizeTransitionCreator? = DefaultDialogTransition.sizeTransition,
) {
    private val transitionState = SeekableTransitionState(false)
    private var finalEnterTransition by mutableStateOf<AnimatedContentTransitionScope<Boolean>.() -> EnterTransition>(
        { EnterTransition.None })
    private var finalExitTransition by mutableStateOf<AnimatedContentTransitionScope<Boolean>.() -> ExitTransition>(
        { ExitTransition.None })
    private var finalSizeTransition by mutableStateOf<(AnimatedContentTransitionScope<Boolean>.() -> SizeTransform?)?>(
        null
    )

    private fun updateTransition(isPop: Boolean = true) {
        finalEnterTransition = if (isPop) {
            { EnterTransition.None }
        } else {
            { enterTransitionCreator(this, swipeEdge) }
        }
        finalExitTransition = if (isPop) {
            { exitTransitionCreator(this, swipeEdge) }
        } else {
            { ExitTransition.None }
        }
        finalSizeTransition =
            sizeTransitionCreator?.let { sizeTransition -> { sizeTransition(this, swipeEdge) } }
    }

    var isExpand by mutableStateOf(false)
        private set

    private val anim = Animatable(initialValue = 0f)

    private fun <T> animSpec(targetValue: Float) = tween<T>(
        durationMillis = (animDuration * abs(targetValue - anim.value)).fastRoundToInt(),
        easing = LinearEasing
    )

    val animValue: State<Float> get() = anim.asState()

    // 可预测返回
    var backProgress by mutableFloatStateOf(0f)
        private set

    var swipeEdge by mutableIntStateOf(BackEventCompat.EDGE_RIGHT)
        private set

    var inPredictiveBack by mutableStateOf(false)
        private set

    var inPredictiveBackCancel by mutableStateOf(false)
        private set

    fun expand() {
        isExpand = true
    }

    fun hide() {
        isExpand = false
    }

    suspend fun animateHide(scope: CoroutineScope, onDismissRequest: () -> Unit) {
        updateTransition(isPop = true)
        anim.animateTo(0f, animationSpec = animSpec(0f)) {
            scope.launch {
                transitionState.seekTo(1 - value, false)
            }
        }
        isExpand = false
        onDismissRequest()
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    internal fun Install(onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
        val transition = rememberTransition(transitionState, label = "dialog")

        remember {
            updateTransition(isPop = false)
            expand()
        }
        val scope = rememberCoroutineScope()
        LaunchedEffect(isExpand) {
            inPredictiveBack = false
            if (isExpand) {
                updateTransition(isPop = false)
                transitionState.seekTo(anim.value, true)
                anim.animateTo(1f, animationSpec = animSpec(1f)) {
                    this@LaunchedEffect.launch {
                        transitionState.seekTo(value, true)
                    }
                }
            } else {
                animateHide(this@LaunchedEffect, onDismissRequest)
            }
        }

        LaunchedEffect(inPredictiveBack, backProgress) {
            if (!inPredictiveBack) {
                return@LaunchedEffect
            }
            anim.snapTo(1 - backProgress)
            transitionState.seekTo(backProgress, false)
        }

        LaunchedEffect(inPredictiveBackCancel) {
            if (inPredictiveBackCancel) {
                anim.animateTo(1f, animationSpec = animSpec(1f)) {
                    this@LaunchedEffect.launch {
                        transitionState.seekTo(1 - value, false)
                    }
                }
                anim.snapTo(1f)
                transitionState.seekTo(0f)
                transitionState.snapTo(true)
                inPredictiveBackCancel = false
            }
        }

        PredictiveBackHandler(enabled = isExpand) { backFlow ->
            try {
                runCatching {
                    updateTransition()
                    backProgress = 0f
                    inPredictiveBack = true
                    inPredictiveBackCancel = false
                }
                backFlow.collect { event ->
                    inPredictiveBack = true
                    val shouldUpdateTransition = swipeEdge != event.swipeEdge
                    backProgress = event.progress
                    swipeEdge = event.swipeEdge
                    if (shouldUpdateTransition) {
                        updateTransition()
                    }
                }
                inPredictiveBack = false
                backProgress = 1f
                hide()
            } catch (e: CancellationException) {
                inPredictiveBack = false
                backProgress = 0f
                inPredictiveBackCancel = true
//                expand()
            }
        }

        transition.AnimatedContent(
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = anim.value },
            transitionSpec = {
                ContentTransform(
                    initialContentExit = finalExitTransition.invoke(this),
                    targetContentEnter = finalEnterTransition.invoke(this),
                    sizeTransform = finalSizeTransition?.invoke(this),
                )
            }
        ) { state ->
            if (state) {
                content()
            }
        }
    }
}

@Composable
fun AppThemeDialog(
    modifier: Modifier = Modifier
        .fillMaxWidth(LocalAppUIConstants.current.dialogHorizontalPercent)
        .clipDeviceRoundCorner()
        .background(LocalAppColorScheme.current.background),
    state: AppThemeDialogState = remember { AppThemeDialogState() },
    title: String? = null,
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
    titleTextStyle: TextStyle = LocalTextStyle.current.copy(
        fontSize = 18.sp,
        fontWeight = FontWeight(600)
    ),
    reversed: Boolean = false,
    properties: DialogProperties = platformDialogProperties(usePlatformDefaultWidth = false),
    onNegative: ((AppThemeDialogState) -> Unit)? = { },
    onMiddleClick: ((AppThemeDialogState) -> Unit)? = null,
    onPositive: ((AppThemeDialogState) -> Unit)? = { },
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.(
        paddingValues: PaddingValues,
        actionButton: @Composable () -> Unit
    ) -> Unit
) {
    AppThemeBasicDialog(
        onDismissRequest = { state.hide() },
        properties = properties,
        windowInsets = WindowInsets(),
        background = {
            AppScrim(modifier = Modifier.fillMaxSize(), alpha = state.animValue)
        }) {
        state.Install(onDismissRequest) {
            val direction = LocalLayoutDirection.current
            val deviceCorner = deviceRoundCornerPaddings().add(direction, 8.dp)
            Box(modifier = Modifier.fillMaxSize()) {
                if (properties.dismissOnClickOutside) {
                    Box(
                        modifier = Modifier.fillMaxSize()
                            .clickable(interactionSource = null, indication = null) {
                                state.hide()
                            })
                }
                Column(
                    Modifier.align(Alignment.Center)
                        .clickable(interactionSource = null, indication = null) {}
                        .physicalWindowInsetsPadding(windowInsets).then(modifier)
                ) {
                    val contentPadding = if (!title.isNullOrBlank()) {
                        AppThemeText(
                            title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .appBackgroundV2(1f)
                                .padding(deviceCorner),
                            style = titleTextStyle,
                        )
                        deviceCorner.copy(direction = direction, top = 0.dp)
                    } else {
                        deviceCorner
                    }
                    content(contentPadding) {
                        @Composable
                        fun PositiveButton() {
                            if (onPositive != null) {
                                Button(
                                    onClick = {
                                        onPositive(state)
                                    },
                                ) {
                                    AppThemeText("确认")
                                }
                            }
                        }

                        @Composable
                        fun MiddleButton() {
                            if (onMiddleClick != null) {
                                Button(
                                    onClick = {
                                        onMiddleClick(state)
                                    },
                                    colors = LocalMiddleButtonConfig.current.colors,
                                ) {
                                    Text(
                                        LocalMiddleButtonConfig.current.text,
                                        style = LocalTextStyle.current.copy(color = LocalMiddleButtonConfig.current.colors.contentColor)
                                    )
                                }
                            }
                        }

                        @Composable
                        fun NegativeButton() {
                            if (onNegative != null) {
                                Button(
                                    onClick = {
                                        onNegative(state)
                                    },
                                ) {
                                    AppThemeText("取消")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            if (reversed) {
                                PositiveButton()
                                Spacer(modifier = Modifier.width(8.dp))
                                MiddleButton()
                                Spacer(modifier = Modifier.width(8.dp))
                                NegativeButton()
                            } else {
                                NegativeButton()
                                Spacer(modifier = Modifier.width(8.dp))
                                MiddleButton()
                                Spacer(modifier = Modifier.width(8.dp))
                                PositiveButton()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppThemeSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    onValueClear: () -> Unit,
    modifier: Modifier,
    textStyle: TextStyle = LocalTextStyle.current.copy(
        fontSize = 16.sp,
        fontWeight = FontWeight(400),
        color = LocalTextStyle.current.color
    )
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(LocalAppColorScheme.current.primary),
        decorationBox = { innerTextField ->
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.padding(start = 12.dp).weight(1f)) { innerTextField() }
                if (value.isNotEmpty()) {
                    Spacer(Modifier.padding(3.dp))
                    Image(
                        painter = getPainter(DrawableIcon.DrawableClose),
                        contentDescription = "清空搜索框",
                        Modifier
                            .padding(end = 2.dp)
                            .size(16.dp)
                            .clickable(
                                interactionSource = null,
                                indication = null
                            ) {
                                onValueClear()
                            },
                    )
                    Spacer(Modifier.padding(3.dp))
                }
            }
        }
    )
}
