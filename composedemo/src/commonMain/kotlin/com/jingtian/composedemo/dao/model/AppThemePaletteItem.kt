package com.jingtian.composedemo.dao.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.jingtian.composedemo.dao.AppThemePaletteDao
import com.jingtian.composedemo.utils.BackgroundColor
import com.jingtian.composedemo.utils.BackgroundConfig
import com.jingtian.composedemo.utils.UserStorage.DEFAULT_MAIN_COLOR_DARK
import com.jingtian.composedemo.utils.UserStorage.DEFAULT_MAIN_COLOR_LITE
import kotlinx.serialization.Serializable

@Entity(
    tableName = AppThemePaletteDao.TABLE_NAME
)
@Serializable
data class AppThemePaletteItem(
    @PrimaryKey(autoGenerate = true)
    var itemId: Long? = null,

    var isDark: Boolean = false,
    var appThemeBackgroundConfig: BackgroundConfig = BackgroundConfig.defaultLiteBackgroundColor,
    var mainColor: Long = DEFAULT_MAIN_COLOR_LITE
) {
    companion object {
        object Defaults {
            val appDefaultLightThemePalette = arrayOf(
                AppThemePaletteItem(
                    itemId = -1,
                    isDark = false,
                    appThemeBackgroundConfig = BackgroundConfig.defaultLiteBackgroundColor,
                    mainColor = DEFAULT_MAIN_COLOR_LITE
                ),
                AppThemePaletteItem(
                    itemId = -2,
                    isDark = false,
                    appThemeBackgroundConfig = BackgroundConfig(
                        startColor = BackgroundColor(
                            rawColor = 0x7f95ecb0L,
                        ),
                        endColor = BackgroundColor(
                            rawColor = 0x7ff3f98aL,
                            startX = 1f,
                        ),
                    ),
                    mainColor = 0xaf32c4c0L

                ),
                AppThemePaletteItem(
                    itemId = -3,
                    isDark = false,
                    appThemeBackgroundConfig = BackgroundConfig(
                        startColor = BackgroundColor(
                            rawColor = 0xCAEFD7eeL
                        ),
                        middleColor = BackgroundColor(
                            rawColor = 0xC0BFD7eeL,
                            startX = 0.8f,
                        ),
                        endColor = BackgroundColor(
                            rawColor = 0xC4C9E9eeL,
                            startX = 1f,
                        ),
                    ),
                    mainColor = 0x6e6ebadcL
                )
            )

            val appDefaultDarkThemePalette = arrayOf(
                AppThemePaletteItem(
                    itemId = -1,
                    isDark = true,
                    appThemeBackgroundConfig = BackgroundConfig.defaultDarkBackgroundColor,
                    mainColor = DEFAULT_MAIN_COLOR_DARK
                )
            )
        }
    }
}