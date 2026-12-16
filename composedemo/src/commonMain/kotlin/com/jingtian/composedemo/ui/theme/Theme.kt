package com.jingtian.composedemo.ui.theme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.ui.window.DialogProperties
import com.jingtian.composedemo.BuildKonfig
import com.jingtian.composedemo.base.AppThemeBasicDialog
import com.jingtian.composedemo.base.DialogHook
import com.jingtian.composedemo.base.platformDialogProperties
import com.jingtian.composedemo.base.screenHeight
import com.jingtian.composedemo.base.screenWidth
import com.jingtian.composedemo.main.rememberNativeBackInvoker
import com.jingtian.composedemo.main.route.LocalRouterController
import com.jingtian.composedemo.main.settings.rememberPaddingValue
import com.jingtian.composedemo.main.widget.AppScrim
import com.jingtian.composedemo.multiplatform.logD
import com.jingtian.composedemo.utils.AppTheme
import com.jingtian.composedemo.utils.BackgroundConfig
import com.jingtian.composedemo.utils.UserStorage
import com.jingtian.composedemo.utils.UserStorage.DESIRED_DEVICE_WIDTH
import com.jingtian.composedemo.utils.deviceRealDp
import com.jingtian.composedemo.viewmodels.GlobalSnapBar
import com.jingtian.composedemo.viewmodels.appThemeViewModel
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

data class AppUIConstants(
    val drawerMaxPercent: Float = 0.8f,
    val dialogPercent: Float = 0.9f,
    val filterLabelHeight: Dp = 38.dp,
    val filterLabelAspectRatio: Float = 1 / (1 - goldenRatio),
    val filterLabelPaddings: List<Dp> = listOf(8.dp, 0.dp, 4.dp, 4.dp)
)

data class AppPalette(
    val drawerBg: Color,
    val dialogBg: Color,
    val labelChecked: Color,
    val labelUnChecked: Color,
    val dividerColor: Color,
    val cardBg: Color,
    val galleryCardBg: Color,
    val strokeColor: Color,
    val bottomSheetBackgroundColor: Color,
    val labelTextColor: Color,
    val deleteButtonColor: Color,
    val galleryHeaderColor: Color,
    val gradientColors: BackgroundConfig,
    val isDark: Boolean,
)

private val darkAppPalette = AppPalette(
    drawerBg = Color(red = 28, green = 28, blue = 28),
    dialogBg = Color(red = 28, green = 28, blue = 28),
    labelChecked = colorD8D8D8_2f,
    labelUnChecked = colorD8D8D8_2f,
    dividerColor = colorA8A8A8,
//    cardBg = colorA8A8A8_7f,
    cardBg = Color.Transparent,
    galleryCardBg = Color(0x301f1f1f),
    strokeColor = Color(0x3fffffff),
    bottomSheetBackgroundColor = Color(red = 28, green = 28, blue = 28),
    labelTextColor = colorA8A8A8,
    deleteButtonColor = Color(0xffFF5959),
    galleryHeaderColor = colorF8f8f8,
    gradientColors = BackgroundConfig.defaultDarkBackgroundColor,
    isDark = true,
)
private val liteAppPalette = AppPalette(
    drawerBg = Color(red = 255, green = 255, blue = 255),
    dialogBg = Color(red = 255, green = 255, blue = 255),
    labelChecked = Color(0x10505050),
//    labelChecked = Color(0x4f90CCE5),
    labelUnChecked = Color(0x10505050),
//    labelUnChecked = colorA8A8A8_7f,
    dividerColor = color282828,
//    cardBg = colorA8A8A8_7f,
    cardBg = Color.Transparent,
//    galleryCardBg = colorA8A8A8_7f,
    galleryCardBg = Color(0x60ffffff),
    strokeColor = Color(0x7fffffff),
    bottomSheetBackgroundColor = Color(red = 255, green = 255, blue = 255),
    labelTextColor = color686868,
    deleteButtonColor = Color(0xffFF5959),
    galleryHeaderColor = Color(0xFF272727),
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

val goldenRatio = 2f / (sqrt(5f) + 1)

@Composable
fun desiredColumnCount(): Int {
    val direction = LocalLayoutDirection.current
    val safeAreaWidth = physicalWindowInsets(WindowInsets.safeDrawing).rememberPaddingValue().let {
        it.calculateStartPadding(direction) + it.calculateEndPadding(direction)
    }.deviceRealDp()
    return ((screenWidth() - safeAreaWidth.value) / (DESIRED_DEVICE_WIDTH - safeAreaWidth.value)).toInt().coerceAtLeast(1)
}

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
fun Modifier.galleryBackgroundV2(): Modifier {
    val localHorizontalGradient = LocalAppPalette.current
    val backgroundColor = LocalAppColorScheme.current.background

    return this.drawWithCache {
        val horizontalBrush = localHorizontalGradient.gradientColors.horizontalGradient()
        onDrawBehind {
            drawRect(color = backgroundColor)
            drawRect(brush = horizontalBrush)
        }
    }
}

@Composable
fun Modifier.appBackgroundV2(heightScale: Float = 1 - goldenRatio): Modifier {
    val backgroundColor = LocalAppColorScheme.current.background
    val localHorizontalGradient = LocalAppPalette.current
    return this.drawWithCache {
        val height = min(size.height * heightScale, size.height)
        val verticalBrush = Brush.verticalGradient(
            colors = listOf(
                backgroundColor.copy(alpha = 0f),
                backgroundColor.copy(alpha = 1f),
            ),
            endY = height
        )

        val horizontalBrush = localHorizontalGradient.gradientColors.horizontalGradient()

        onDrawBehind {
            drawRect(color = backgroundColor)
            drawRect(brush = horizontalBrush)
            drawRect(brush = verticalBrush)
        }
    }
}

@Composable
fun Modifier.galleryBackground() = this.galleryBackgroundV2()
@Composable
fun Modifier.appBackground() = this.appBackgroundV2(heightScale = goldenRatio)
@Composable
fun Modifier.drawerBackground() = this.appBackgroundV2(heightScale = 1f)
@Composable
fun Modifier.dialogBackground() = appBackgroundV2(heightScale = 1f)

@Composable
fun DemoAppTheme(
    content: @Composable () -> Unit
) {
    AppThemeWrapper {
        val appThemeViewModel = appThemeViewModel()
        val realTheme by appThemeViewModel.currentAppTheme
        CompositionLocalProvider(LocalAppTheme provides realTheme) {
            LocalDemoAppTheme(content)
        }
    }
}

@Composable
private fun AppThemeWrapper(
    content: @Composable () -> Unit
) {
    if (BuildKonfig.isAndroid) {
        val localBackHandler = rememberNativeBackInvoker()
        Dialog(onDismissRequest = { }, properties = platformDialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)) {
            DialogHook()
            CompositionLocalProvider(LocalNativeBackInvoker provides localBackHandler) {
                content()
            }
        }
    } else {
        content()
    }
}

@Composable
fun LocalDemoAppTheme(
    content: @Composable () -> Unit
) {
    val appThemeViewModel = appThemeViewModel()
    val isDark = appThemeViewModel.rememberIsDark()
    val backgroundConfig by when {
        isDark -> UserStorage.darkBackgroundConfigState
        else -> UserStorage.liteBackgroundConfigState
    }
    val mainColor by when {
        isDark -> UserStorage.darkMainColorState
        else -> UserStorage.liteMainColorState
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

    val layoutStyle = if (screenWidth() > screenHeight()) {
        LayoutStyle.MultiPage
    } else {
        LayoutStyle.SinglePage
    }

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
                LocalAppUIConstants provides AppUIConstants(),
                LocalContentColor provides contentColor,
                LocalSecondaryTextStyle provides customSecondaryTextStyle,
                LocalMiddleButtonConfig provides middleButtonConfig,
                LocalDeviceRealDensity provides LocalDensity.current,
                LocalDensity provides UserStorage.scaledDensity(LocalDensity.current).value,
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
