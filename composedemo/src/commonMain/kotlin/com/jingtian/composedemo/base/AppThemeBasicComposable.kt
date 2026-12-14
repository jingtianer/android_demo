package com.jingtian.composedemo.base

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jingtian.composedemo.BuildKonfig
import com.jingtian.composedemo.ui.theme.LocalAppPalette
import com.jingtian.composedemo.ui.theme.LocalAppUIConstants
import com.jingtian.composedemo.ui.theme.LocalMiddleButtonConfig
import com.jingtian.composedemo.ui.theme.clipDeviceRoundCorner
import com.jingtian.composedemo.ui.theme.deviceRoundCornerPaddings
import com.jingtian.composedemo.ui.theme.dialogBackground
import com.jingtian.composedemo.viewmodels.GlobalSnapBar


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
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    cursorBrush: Brush = SolidColor(LocalTextStyle.current.color),
    overflow: TextOverflow = TextOverflow.Clip,
    hint: String? = null,
    hintColor: Color = Color.Gray,
) {
    var textLayoutResult: TextLayoutResult? by remember { mutableStateOf(null) }
    val density = LocalDensity.current
    val textMeasure = rememberTextMeasurer()
    LaunchedEffect(hint) {
        textLayoutResult = if (!hint.isNullOrBlank()) {
            textMeasure.measure(hint, maxLines = 1, style = textStyle)
        } else {
            textMeasure.measure("")
        }
    }
    val modifier = if (value.isNullOrBlank() && !hint.isNullOrBlank()) {
        modifier.then(textLayoutResult?.let { Modifier.width(with(density) { it.size.width.toDp() }) }
            ?: Modifier)
    } else {
        modifier.then(textLayoutResult?.let {
            Modifier.width(IntrinsicSize.Min).widthIn(min = with(density) { it.size.width.toDp() })
        } ?: Modifier)
    }
    BasicTextField(
        value,
        onValueChange,
        modifier,
        enabled,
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
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isNullOrBlank() && !hint.isNullOrBlank()) {
                    Text(
                        text = hint,
                        style = textStyle.copy(color = hintColor),
                        maxLines = 1,
                        overflow = overflow,
                    )
                }
                innerTextField()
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
    properties: DialogProperties = platformDialogProperties(usePlatformDefaultWidth = false),
    reversed: Boolean = false,
    onMiddleClick: (() -> Unit)? = null,
    onNegative: (() -> Unit)? = {},
    onPositive: (() -> Unit)? = {},
    onDismissRequest: () -> Unit = {},
    content: @Composable () -> Unit = {}
) {
    AppThemeDialog(
        modifier = Modifier
            .fillMaxWidth(LocalAppUIConstants.current.dialogPercent)
            .clipDeviceRoundCorner()
            .background(LocalAppPalette.current.dialogBg),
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
    usePlatformDefaultWidth: Boolean = true,
): DialogProperties

@Composable
fun AppThemeDialog(
    modifier: Modifier = Modifier
        .fillMaxWidth(LocalAppUIConstants.current.dialogPercent)
        .clipDeviceRoundCorner()
        .background(LocalAppPalette.current.dialogBg),
    title: String? = null,
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
    titleTextStyle: TextStyle = LocalTextStyle.current.copy(
        fontSize = 18.sp,
        fontWeight = FontWeight(600)
    ),
    reversed: Boolean = false,
    properties: DialogProperties = platformDialogProperties(usePlatformDefaultWidth = false),
    onNegative: (() -> Unit)? = {},
    onMiddleClick: (() -> Unit)? = null,
    onPositive: (() -> Unit)? = {},
    onDismissRequest: () -> Unit = onNegative ?: {},
    content: @Composable ColumnScope.(
        paddingValues: PaddingValues,
        actionButton: @Composable () -> Unit
    ) -> Unit
) {
    val density = LocalDensity.current

    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        CompositionLocalProvider(LocalDensity provides density) {
            Scaffold(modifier = Modifier.fillMaxSize().windowInsetsPadding(windowInsets), snackbarHost = {
                GlobalSnapBar()
            }, containerColor = Color.Transparent) { _ ->
                val direction = LocalLayoutDirection.current
                val deviceCorner = deviceRoundCornerPaddings().add(direction, 8.dp)
                Box(Modifier.fillMaxWidth().fillMaxHeight()) {
                    Column(Modifier.align(Alignment.Center).then(modifier)) {
                        val contentPadding = if (!title.isNullOrBlank()) {
                            AppThemeText(
                                title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .dialogBackground()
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
                                        onClick = onPositive,
                                    ) {
                                        AppThemeText("确认")
                                    }
                                }
                            }

                            @Composable
                            fun MiddleButton() {
                                if (onMiddleClick != null) {
                                    Button(
                                        onClick = onMiddleClick,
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
                                        onClick = onNegative,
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
}