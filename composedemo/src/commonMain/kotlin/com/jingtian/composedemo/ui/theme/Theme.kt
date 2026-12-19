package com.jingtian.composedemo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jingtian.composedemo.BuildKonfig
import com.jingtian.composedemo.base.DialogHook
import com.jingtian.composedemo.base.platformDialogProperties
import com.jingtian.composedemo.base.screenHeight
import com.jingtian.composedemo.base.screenWidth
import com.jingtian.composedemo.dao.model.AppThemePaletteItem
import com.jingtian.composedemo.main.rememberNativeBackInvoker
import com.jingtian.composedemo.main.route.LocalRouterController
import com.jingtian.composedemo.main.settings.rememberPaddingValue
import com.jingtian.composedemo.main.settings.settingsViewModel
import com.jingtian.composedemo.multiplatform.logD
import com.jingtian.composedemo.utils.AppTheme
import com.jingtian.composedemo.utils.BackgroundConfig
import com.jingtian.composedemo.utils.UserStorage
import com.jingtian.composedemo.utils.UserStorage.DESIRED_DEVICE_SAFE_HEIGHT
import com.jingtian.composedemo.utils.UserStorage.DESIRED_DEVICE_WIDTH
import com.jingtian.composedemo.utils.deviceRealDp
import com.jingtian.composedemo.viewmodels.rememberIsDark
import kotlin.math.min
import kotlin.math.sqrt

private val DarkColorScheme = darkColorScheme(
    primary = Color(UserStorage.DEFAULT_MAIN_COLOR_DARK),
    secondary = PurpleGrey80,
    tertiary = Pink80,
    background = Color(red = 28, green = 28, blue = 28),

)

private val LightColorScheme = lightColorScheme(
    primary = Color(UserStorage.DEFAULT_MAIN_COLOR_LITE),
    secondary = PurpleGrey40,
    tertiary = Pink40,
    background = Color(red = 255, green = 255, blue = 255),

    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    */
)
val goldenRatio = 2f / (sqrt(5f) + 1)

private const val DIALOG_PERCENT_DEFAULT = 0.9f
private const val BOTTOM_SHEET_HEIGHT_PERCENT_DEFAULT = 0.818f

data class AppUIConstants(
    val bottomSheetHeightPercent: Float = BOTTOM_SHEET_HEIGHT_PERCENT_DEFAULT,
    val dialogVerticalPercent: Float = DIALOG_PERCENT_DEFAULT,
    val leftPageWidth: Float = DESIRED_DEVICE_WIDTH.toFloat(),
    val dialogHorizontalPercent: Float = DIALOG_PERCENT_DEFAULT,
    val editDialogHorizontalPercent: Float = DIALOG_PERCENT_DEFAULT,
    val editDialogVerticalPercent: Float = DIALOG_PERCENT_DEFAULT,
    val filterLabelHeight: Dp = 38.dp,
    val filterLabelAspectRatio: Float = 1 / (1 - goldenRatio),
    val filterLabelPaddings: List<Dp> = listOf(8.dp, 0.dp, 4.dp, 4.dp)
)

data class AppPalette(
    val labelChecked: Color,
    val labelUnChecked: Color,
    val dividerColor: Color,
    val galleryCardBg: Color,
    val galleryBg: Color,
    val strokeColor: Color,
    val labelTextColor: Color,
    val deleteButtonColor: Color,
    val gradientColors: BackgroundConfig,
    val isDark: Boolean,
)

private val darkAppPalette = AppPalette(
    labelChecked = colorD8D8D8_2f,
    labelUnChecked = colorD8D8D8_2f,
    dividerColor = colorA8A8A8,
//    cardBg = colorA8A8A8_7f,
    galleryCardBg = Color(0x301f1f1f),
    galleryBg = Color(0xff4f4f4f),
    strokeColor = Color(0x3fffffff),
    labelTextColor = colorA8A8A8,
    deleteButtonColor = Color(0xffFF5959),
    gradientColors = BackgroundConfig.defaultDarkBackgroundColor,
    isDark = true,
)
private val liteAppPalette = AppPalette(
    labelChecked = Color(0x10505050),
//    labelChecked = Color(0x4f90CCE5),
    labelUnChecked = Color(0x10505050),
//    labelUnChecked = colorA8A8A8_7f,
    dividerColor = color282828,
//    cardBg = colorA8A8A8_7f,
//    galleryCardBg = colorA8A8A8_7f,
    galleryCardBg = Color(0x60ffffff),
    galleryBg = Color(0xffe9e9e9),
    strokeColor = Color(0x7fffffff),
    labelTextColor = color686868,
    deleteButtonColor = Color(0xffFF5959),
    gradientColors = BackgroundConfig.defaultLiteBackgroundColor,
    isDark = false
)


val darkButtonColors = ButtonColors(
    containerColor = Purple80,
    contentColor = colorC8c8c8,
    disabledContainerColor = colorC8c8c8,
    disabledContentColor = colorF8f8f8
)
val liteButtonColors = ButtonColors(
    containerColor = Purple40,
    contentColor = colorBlack,
    disabledContainerColor = color686868,
    disabledContentColor = colorF8f8f8,
)
data class MiddleButtonConfig(
    val colors: ButtonColors,
    val text: String = "",
)

private val darkMiddleButtonConfig = MiddleButtonConfig(
    colors = darkButtonColors
)
private val liteMiddleButtonConfig = MiddleButtonConfig(
    colors = liteButtonColors
)

enum class LayoutStyle {
    SinglePage, MultiPage
}

val LocalAppPalette = compositionLocalOf(structuralEqualityPolicy()) { liteAppPalette }
val LocalAppUIConstants = compositionLocalOf(structuralEqualityPolicy()) { AppUIConstants() }
val LocalSecondaryTextStyle = compositionLocalOf(structuralEqualityPolicy()) { TextStyle.Default }
val LocalMiddleButtonConfig = compositionLocalOf(structuralEqualityPolicy()) { liteMiddleButtonConfig }
val LocalAppColorScheme = compositionLocalOf(structuralEqualityPolicy()) { LightColorScheme }
val LocalDeviceRealDensity = compositionLocalOf(structuralEqualityPolicy()) { Density(1f) }
val LocalAppTheme = compositionLocalOf(structuralEqualityPolicy()) { AppTheme.AUTO }
val LocalNativeBackInvoker = compositionLocalOf(structuralEqualityPolicy()) { suspend {} }
val LocalLayoutStyle = compositionLocalOf(structuralEqualityPolicy()) { LayoutStyle.SinglePage }

@Composable
expect fun deviceRoundCornerShape(
    topStart: Boolean = true,
    topEnd: Boolean = true,
    bottomStart: Boolean = true,
    bottomEnd: Boolean = true,
): Shape

@Composable
expect fun deviceRoundCornerPaddings(): PaddingValues

@Composable
fun Modifier.clipDeviceRoundCorner(): Modifier {
    return this.clip(deviceRoundCornerShape())
}

@Composable
fun Modifier.clipRouterPageDeviceRoundCorner(): Modifier {
    val animating by LocalRouterController.current.isAnimating()
    return if (animating) {
        this.clipDeviceRoundCorner()
    } else {
        this
    }
}

@Composable
fun Modifier.appBackgroundV2(heightScale: Float = 1 - goldenRatio, backgroundColor: Color = LocalAppColorScheme.current.background, localHorizontalGradient: BackgroundConfig = LocalAppPalette.current.gradientColors): Modifier {
    val startColor = LocalAppColorScheme.current.background
    return this.drawWithCache {
        val height = min(size.height * heightScale, size.height)
        val verticalBrush = Brush.verticalGradient(
            colors = listOf(
                startColor.copy(alpha = 0f),
                backgroundColor.copy(alpha = 1f),
            ),
            endY = height
        )

        val horizontalBrush = localHorizontalGradient.horizontalGradient()

        onDrawBehind {
            drawRect(color = startColor)
            drawRect(brush = horizontalBrush)
            drawRect(brush = verticalBrush)
        }
    }
}

@Composable
fun Modifier.galleryBackground() = this.appBackgroundV2(heightScale = 0.78f, backgroundColor = LocalAppPalette.current.galleryBg)
@Composable
fun Modifier.appBackground() = this.appBackgroundV2(heightScale = goldenRatio)

@Composable
fun DemoAppTheme(
    content: @Composable () -> Unit
) {
    AppThemeWrapper {
        val realTheme = UserStorage.userAppThemeConfig
        val settingsViewModel = settingsViewModel()
        settingsViewModel.LaunchTask(AppTheme.isDark(realTheme, isSystemInDarkTheme()))
        CompositionLocalProvider(LocalAppTheme provides realTheme) {
            LocalDemoAppTheme(content)
        }
    }
}

@Composable
private fun AppThemeWrapper(
    content: @Composable () -> Unit
) {
    val localBackHandler = rememberNativeBackInvoker()
    if (BuildKonfig.isAndroid) {
        Dialog(onDismissRequest = { }, properties = platformDialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)) {
            DialogHook {
                CompositionLocalProvider(LocalNativeBackInvoker provides localBackHandler) {
                    content()
                }
            }
        }
    } else {
        CompositionLocalProvider(LocalNativeBackInvoker provides localBackHandler) {
            content()
        }
    }
}

@Composable
fun LocalDemoAppTheme(
    content: @Composable () -> Unit
) {
    val isDark = rememberIsDark()
    val backgroundConfig = when {
        isDark -> UserStorage.darkBackgroundConfig
        else -> UserStorage.liteBackgroundConfig
    }
    val mainColor = when {
        isDark -> UserStorage.darkMainColor
        else -> UserStorage.liteMainColor
    }
    val colorScheme = when {
        isDark -> DarkColorScheme
        else -> LightColorScheme
    }.copy(primary = Color(mainColor))
    val customTextStyle = LocalTextStyle.current.copy(
        color = if (isDark) colorF8f8f8 else colorBlack
    )
    val customSecondaryTextStyle = LocalTextStyle.current.copy(
        color = if (isDark) colorA8A8A8 else color686868,
        fontStyle = FontStyle.Italic
    )
    val appPalette = if (isDark) {
        darkAppPalette
    } else {
        liteAppPalette
    }
    val middleButtonConfig = if (isDark) {
        darkMiddleButtonConfig
    } else {
        liteMiddleButtonConfig
    }
    val contentColor = if (isDark) {
        Color.Black
    } else {
        Color.White
    }

    val screenWidth = screenWidth()
    val screenHeight = screenHeight()
    val deviceScale = deviceScale(screenWidth, screenHeight)

    val layoutStyle = if (screenWidth / deviceScale >= DESIRED_DEVICE_WIDTH * 2) {
        LayoutStyle.MultiPage
    } else {
        LayoutStyle.SinglePage
    }


    val safeHeight = (screenHeight / deviceScale) - WindowInsets.systemBars.asPaddingValues().let {
        it.calculateTopPadding() + it.calculateBottomPadding()
    }.value

    val layoutDirection = LocalLayoutDirection.current
    val safeWidth = (screenWidth / deviceScale) - WindowInsets.safeDrawing.asPaddingValues().let {
        it.calculateStartPadding(layoutDirection) + it.calculateEndPadding(layoutDirection)
    }.value

    val dialogVerticalPercent = if (safeHeight > 0) (DESIRED_DEVICE_SAFE_HEIGHT * DIALOG_PERCENT_DEFAULT / safeHeight).coerceIn(0.1f, 1f) else DIALOG_PERCENT_DEFAULT
    val editDialogHorizontalPercent = if (safeWidth > 0) (when(layoutStyle) {
        LayoutStyle.SinglePage -> {
            if (screenWidth > screenHeight) {
                DESIRED_DEVICE_WIDTH * 1f
            } else {
                DESIRED_DEVICE_WIDTH * 1f
            }
        }
        LayoutStyle.MultiPage -> {
            if (screenWidth > screenHeight) {
                DESIRED_DEVICE_WIDTH * 2.5f
            } else {
                DESIRED_DEVICE_WIDTH * 1.7f
            } + 150
        }
    } * DIALOG_PERCENT_DEFAULT / safeWidth).coerceIn(0.1f, 1f) else DIALOG_PERCENT_DEFAULT

    val appUIConstants = AppUIConstants(
        leftPageWidth = leftPageWidth(),
        editDialogHorizontalPercent = editDialogHorizontalPercent,
        editDialogVerticalPercent = dialogVerticalPercent,
        dialogHorizontalPercent = if (safeWidth > 0) (DESIRED_DEVICE_WIDTH * DIALOG_PERCENT_DEFAULT / safeWidth).coerceIn(0.1f, 1f) else DIALOG_PERCENT_DEFAULT,
        dialogVerticalPercent = dialogVerticalPercent,
        bottomSheetHeightPercent = if (safeHeight > 0) (DESIRED_DEVICE_SAFE_HEIGHT * BOTTOM_SHEET_HEIGHT_PERCENT_DEFAULT / safeHeight).coerceIn(0.1f, 1f) else BOTTOM_SHEET_HEIGHT_PERCENT_DEFAULT
    )

//    logD("jingtian") {
//        "safeWidth=$safeWidth, safeHeight=$safeHeight, horizontalRatio=${DESIRED_DEVICE_WIDTH / safeWidth}, verticalRatio=${DESIRED_DEVICE_SAFE_HEIGHT / safeHeight}"
//    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = {
            CompositionLocalProvider(
//                LocalLabelViewConfig provides LabelViewConfig(),
                LocalLayoutStyle provides layoutStyle,
                LocalAppColorScheme provides colorScheme,
                LocalTextStyle provides customTextStyle,
                LocalAppPalette provides appPalette.copy(
                    gradientColors = backgroundConfig,
                    labelChecked = Color(mainColor).copy(alpha = 0x66 / 255f)
                ),
                LocalAppUIConstants provides appUIConstants,
                LocalContentColor provides contentColor,
                LocalSecondaryTextStyle provides customSecondaryTextStyle,
                LocalMiddleButtonConfig provides middleButtonConfig,
                LocalDeviceRealDensity provides LocalDensity.current,
                LocalDensity provides UserStorage.scaledDensity(LocalDensity.current, deviceScale).value,
                content = content
            )
        }
    )
}


@Composable
fun Modifier.appBackgroundSlide(): Modifier {
    val localHorizontalGradient = LocalAppPalette.current
    return this.drawWithCache {
        val horizontalBrush = localHorizontalGradient.gradientColors.horizontalGradient()

        onDrawBehind {
            drawRect(brush = horizontalBrush)
        }
    }
}

fun Color.toHsl(): FloatArray {
    val r = red
    val g = green
    val b = blue
    val a = alpha

    val cMax = maxOf(r, g, b)
    val cMin = minOf(r, g, b)
    val delta = cMax - cMin

    val l = (cMax + cMin) / 2f
    val s = if (delta == 0f) {
        0f
    } else {
        delta / (1f - kotlin.math.abs(2f * l - 1f))
    }

    val h = if (delta == 0f) {
        0f
    } else {
        when (cMax) {
            r -> (((g - b) / delta) % 6f).let { if (it < 0) it + 6f else it }
            g -> ((b - r) / delta) + 2f
            b -> ((r - g) / delta) + 4f
            else -> 0f
        } * 60f
    }
    return floatArrayOf(a, h, s, l)
}

@Composable
fun DarkWrapper(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppTheme provides AppTheme.Dark) {
        LocalDemoAppTheme(content)
    }
}

@Composable
fun Modifier.dialogSize(): Modifier {
    val uiConstants = LocalAppUIConstants.current
    return this.fillMaxWidth(fraction = uiConstants.dialogHorizontalPercent).fillMaxHeight(fraction = uiConstants.dialogVerticalPercent)
}

@Composable
fun Modifier.editDialogSize(): Modifier {
    val uiConstants = LocalAppUIConstants.current
    return this.fillMaxWidth(fraction = uiConstants.editDialogHorizontalPercent).fillMaxHeight(fraction = uiConstants.editDialogVerticalPercent)
}



@Composable
fun deviceScale(screenWidth: Float = screenWidth(), screenHeight: Float = screenHeight()): Float {
    val minDim = min(screenWidth, screenHeight)
    val deviceScale = if (minDim < DESIRED_DEVICE_WIDTH && !BuildKonfig.isDesktop) {
        minDim / DESIRED_DEVICE_WIDTH
    } else {
        1f
    }
    return deviceScale
}

@Composable
private fun leftPageWidth(): Float {
    val layoutDirection = LocalLayoutDirection.current
    val safeWidth = DESIRED_DEVICE_WIDTH - physicalWindowInsets(WindowInsets.safeDrawing).asPaddingValues()
        .calculateStartPadding(layoutDirection).value
    return safeWidth
}