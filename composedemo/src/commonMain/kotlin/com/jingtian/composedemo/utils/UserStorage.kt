package com.jingtian.composedemo.utils

import androidx.annotation.FloatRange
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import com.jingtian.composedemo.dao.model.AppThemePaletteItem
import com.jingtian.composedemo.dao.model.User
import com.jingtian.composedemo.main.settings.settingsViewModel
import com.jingtian.composedemo.main.settings.toArgbLong
import com.jingtian.composedemo.multiplatform.getJsonStorage
import com.jingtian.composedemo.ui.theme.deviceScale
import com.jingtian.composedemo.utils.UserStorage.DEFAULT_MAIN_COLOR_DARK
import com.jingtian.composedemo.utils.UserStorage.DEFAULT_MAIN_COLOR_LITE
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToLong

@Serializable
data class BackgroundColor(
    @FloatRange(0.0, 1.0)
    val startX: Float = 0f,
    val rawColor: Long,
) {
    fun stop() = startX to this.color

    fun withColor(color: Color): BackgroundColor = this.copy(rawColor = color.toRawColor())
}

private fun Color.toRawColor(): Long {
    return toArgbLong()
}

@Serializable
data class BackgroundConfig(
    val startColor: BackgroundColor,
    val endColor: BackgroundColor,
    val middleColor: BackgroundColor? = null,
) {
    companion object {
        val defaultLiteBackgroundColor = BackgroundConfig(
            startColor = BackgroundColor(
                rawColor = Color(0x80f9e7bb).toRawColor()
            ),
            middleColor = BackgroundColor(
                rawColor = Color(0x50e97cbb).toRawColor(),
                startX = 0.6f,
            ),
            endColor = BackgroundColor(
                rawColor = Color(0x403d47d9).toRawColor(),
                startX = 1f,
            ),
        )

        val defaultDarkBackgroundColor = BackgroundConfig(
            startColor = BackgroundColor(
                rawColor = Color(alpha = 0x5f, red = 0xca, green = 0xef, blue = 0xd7).toRawColor()
            ),
            middleColor = BackgroundColor(
                rawColor = Color(alpha = 0x5f, red = 0xf5, green = 0xbf, blue = 0xd7).toRawColor(),
                startX = 0.5f,
            ),
            endColor = BackgroundColor(
                rawColor = Color(alpha = 0x5f, red = 0xab, green = 0xc9, blue = 0xe9).toRawColor(),
                startX = 1f,
            ),
        )
    }

    fun horizontalGradient() = if (middleColor == null) {
        Brush.horizontalGradient(startColor.stop(), endColor.stop())
    } else {
        Brush.horizontalGradient(startColor.stop(), middleColor.stop(), endColor.stop())
    }
}

val BackgroundColor.color: Color get() = Color(this.rawColor)

fun BackgroundConfig.mainColor(): Color {
    return if (middleColor == null) {
        startColor.color.mul(startColor.startX).add(
            endColor.color.mul(1 - endColor.startX).add(
                startColor.color.mul(0.5f).add(endColor.color.mul(0.5f))
                    .mul((endColor.startX - startColor.startX))
            )
        )
    } else {
        startColor.color.mul(startColor.startX).add(
            endColor.color.mul(1 - endColor.startX).add(
                endColor.color.mul(0.5f).add(middleColor.color.mul(0.5f))
                    .mul((endColor.startX - middleColor.startX)).add(
                        middleColor.color.mul(0.5f).add(startColor.color.mul(0.5f))
                            .mul((middleColor.startX - startColor.startX))
                    )
            )
        )
    }
}

fun BackgroundConfig.colorOf(startX: Float): Long {
    return (startColor.color.mul((startX - startColor.startX) / (endColor.startX - startColor.startX))
        .add(endColor.color.mul((endColor.startX - startX) / (endColor.startX - startColor.startX)))).toRawColor()
}

private fun Color.mul(percent: Float): Color {
    return Color(
        alpha = this.alpha * percent,
        red = this.red * percent,
        green = this.green * percent,
        blue = this.blue * percent,
    )
}

private fun Color.add(other: Color): Color {
    return Color(
        alpha = this.alpha + other.alpha,
        red = this.red + other.red,
        green = this.green + other.green,
        blue = this.blue + other.blue,
    )
}

@Serializable
data class UserStorageSettings(
    val theme: Long = AppTheme.AUTO.value,
    val currentSelectedLightAppThemePalette: Int = -1,
    val currentSelectedDarkAppThemePalette: Int = -1,
    val liteTmpAppThemePaletteItem: AppThemePaletteItem? = null,
    val darkTmpAppThemePaletteItem: AppThemePaletteItem? = null,
    val galleryScale: Float = 1f,
    val appScale: Float = 1f,
    val enableAudioPlayBackground: Int = 0,
    val feedKeepScreenOnTimeOutMinute: Long = 60,
)

object UserStorage {
    const val DEFAULT_MAIN_COLOR_LITE = 0x8becabc4L
    const val DEFAULT_MAIN_COLOR_DARK = 0x73bb95cbL
    var userInstance: User by getJsonStorage(
        "user_info",
        User(),
        serializer = User.serializer(),
        jsonFormat = Json { ignoreUnknownKeys = true },
    ).asMutableState()

    private val userConfigState = getJsonStorage(
        "user_config",
        UserStorageSettings(),
        serializer = UserStorageSettings.serializer(),
        jsonFormat = Json { ignoreUnknownKeys = true },
    )

    private var userConfig by userConfigState.asMutableState()

    var enableAudioPlayBackground: Int
        get() = userConfig.enableAudioPlayBackground
        set(value) {
            userConfig = userConfig.copy(enableAudioPlayBackground = value)
        }

    val canPlayBackground: Boolean
        get() = userConfig.enableAudioPlayBackground == 1


    var currentSelectedLightAppThemePalette: Int
        get() = userConfig.currentSelectedLightAppThemePalette
        set(value) {
            userConfig = userConfig.copy(currentSelectedLightAppThemePalette = value)
        }

    var currentSelectedDarkAppThemePalette: Int
        get() = userConfig.currentSelectedDarkAppThemePalette
        set(value) {
            userConfig = userConfig.copy(currentSelectedDarkAppThemePalette = value)
        }

    var liteTmpAppThemePaletteItem: AppThemePaletteItem?
        get() = userConfig.liteTmpAppThemePaletteItem
        set(value) {
            userConfig = userConfig.copy(liteTmpAppThemePaletteItem = value)
        }

    var darkTmpAppThemePaletteItem: AppThemePaletteItem?
        get() = userConfig.darkTmpAppThemePaletteItem
        set(value) {
            userConfig = userConfig.copy(darkTmpAppThemePaletteItem = value)
        }

    var userAppThemeConfig: AppTheme
        get() = AppTheme.parse(userConfig.theme)
        set(value) {
            userConfig = userConfig.copy(theme = value.value)
        }

    val viewModel = settingsViewModel()

    var liteAppThemePaletteItem: IndexedValue<AppThemePaletteItem>
        get() = viewModel.currentSelectedAppThemePalette(isDark = false)
        set(value) {
            if (currentSelectedLightAppThemePalette != Int.MIN_VALUE) {
                viewModel.createTmpTheme(isDark = false, value.value)
            } else {
                liteTmpAppThemePaletteItem = value.value
            }
        }


    var darkAppThemePaletteItem: IndexedValue<AppThemePaletteItem>
        get() = viewModel.currentSelectedAppThemePalette(isDark = true)
        set(value) {
            if (currentSelectedDarkAppThemePalette != Int.MIN_VALUE) {
                viewModel.createTmpTheme(isDark = true, value.value)
            } else {
                darkTmpAppThemePaletteItem = value.value
            }
        }

    var liteBackgroundConfig: BackgroundConfig
        get() = liteAppThemePaletteItem.value.appThemeBackgroundConfig
        set(value) {
            if (value == liteAppThemePaletteItem.value.appThemeBackgroundConfig) {
                return
            }
            liteAppThemePaletteItem = IndexedValue(liteAppThemePaletteItem.index, liteAppThemePaletteItem.value.copy(appThemeBackgroundConfig = value))
        }

    var darkBackgroundConfig: BackgroundConfig
        get() = darkAppThemePaletteItem.value.appThemeBackgroundConfig
        set(value) {
            if (value == darkAppThemePaletteItem.value.appThemeBackgroundConfig) {
                return
            }
            darkAppThemePaletteItem = IndexedValue(darkAppThemePaletteItem.index, darkAppThemePaletteItem.value.copy(appThemeBackgroundConfig = value))
        }

    var liteMainColor: Long
        get() = liteAppThemePaletteItem.value.mainColor
        set(value) {
            if (value == liteAppThemePaletteItem.value.mainColor) {
                return
            }
            liteAppThemePaletteItem = IndexedValue(index = liteAppThemePaletteItem.index, liteAppThemePaletteItem.value.copy(mainColor = value))
        }

    var darkMainColor: Long
        get() = darkAppThemePaletteItem.value.mainColor
        set(value) {
            if (value == darkAppThemePaletteItem.value.mainColor) {
                return
            }
            darkAppThemePaletteItem = IndexedValue(index = darkAppThemePaletteItem.index, darkAppThemePaletteItem.value.copy(mainColor = value))
        }

    fun resetColors(isDark: Boolean) {
        userConfig = if (isDark) {
            UserStorageSettings().copy(
                currentSelectedLightAppThemePalette = userConfig.currentSelectedLightAppThemePalette,
                liteTmpAppThemePaletteItem = userConfig.liteTmpAppThemePaletteItem,
            )
        } else {
            UserStorageSettings().copy(
                currentSelectedDarkAppThemePalette = userConfig.currentSelectedDarkAppThemePalette,
                darkTmpAppThemePaletteItem = userConfig.darkTmpAppThemePaletteItem,
            )
        }
    }

    var appScaleFactor
        get() = userConfig.appScale
        set(value) {
            userConfig = userConfig.copy(appScale = value.coerceIn(MIN_APP_SCALE_FACTOR, MAX_APP_SCALE_FACTOR))
        }

    var galleryScaleFactor
        get() = userConfig.galleryScale
        set(value) {
            userConfig = userConfig.copy(galleryScale = value)
        }

    const val MIN_APP_SCALE_FACTOR = 0.5f
    const val MAX_APP_SCALE_FACTOR = 4f

    fun transformSliderToAppScale(slider: Float): Float {
        return if (slider > 0.5) {
            (slider - 0.5f) / 0.5f * (MAX_APP_SCALE_FACTOR - 1f) + 1f
        } else {
            slider / 0.5f * (1f - MIN_APP_SCALE_FACTOR) + MIN_APP_SCALE_FACTOR
        }
    }

//    y = 6x -2 (x > 0.5, y > 1)
//    y = x + 0.5 (x < 0.5, 0 < y < 1)

//    x = (y-1)/6 + 0.5
//    x = y - 0.5

    fun appScaleToSlider(appScale: Float): Float {
        return if (appScale > 1f) {
            (appScale - 1f) / (MAX_APP_SCALE_FACTOR - 1f) * 0.5f + 0.5f
        } else {
            (appScale - 0.5f) / (1f - MIN_APP_SCALE_FACTOR) * 0.5f
        }
    }

    const val DESIRED_DEVICE_WIDTH = 380
    const val DESIRED_DEVICE_SAFE_HEIGHT = 767

    @Composable
    fun scaledDensity(currentDensity: Density, deviceScale: Float = deviceScale()): State<Density> {
        return remember(deviceScale) {
            derivedStateOf {
                Density(
                    currentDensity.density * appScaleFactor * deviceScale,
                    currentDensity.fontScale
                )
            }
        }
    }


    var feedKeepScreenOnTimeOutMinute
        get() = userConfig.feedKeepScreenOnTimeOutMinute
        set(value) {
            userConfig = userConfig.copy(feedKeepScreenOnTimeOutMinute = value)
        }

    val doNotKeepScreenOn:Boolean get() = feedKeepScreenOnTimeOutMinute == 0L
    val alwaysKeepScreenOn:Boolean get() = feedKeepScreenOnTimeOutMinute < 0L

}
