package com.jingtian.composedemo.base.resources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.jingtian.composedemo.R
import com.jingtian.composedemo.viewmodels.rememberIsDark
import demoapp.composedemo.generated.resources.Res

@Composable
actual fun getThemeSwitchIcon(): Painter = painterResource(R.drawable.theme_switch)

@Composable
actual fun getCheckUnfocusedIcon(): Painter = painterResource(R.drawable.check_unfocused)

@Composable
actual fun getFeedIcon(): Painter = painterResource(R.drawable.feed)

@Composable
actual fun getGalleryIcon(): Painter = painterResource(R.drawable.gallery)

@Composable
actual fun getHttpIcon(): Painter = painterResource(R.drawable.http)

@Composable
actual fun getPauseIcon(): Painter = painterResource(R.drawable.pause)

@Composable
actual fun getPlayingIcon(): Painter = painterResource(R.drawable.playing)

@Composable
actual fun getScaleIcon(): Painter = painterResource(R.drawable.scale)

@Composable
actual fun getPaletteIcon(): Painter = painterResource(R.drawable.palette)

@Composable
actual fun getBackgroundPaintIcon(): Painter = painterResource(R.drawable.background_paint)

@Composable
actual fun getClearIcon(): Painter = painterResource(R.drawable.clear)

@Composable
actual fun getArrowDownIcon(): Painter = painterResource(R.drawable.arrow_down)

@Composable
actual fun getLockIcon(): Painter {
    val isDark = rememberIsDark()
    return if (isDark) {
        painterResource(R.drawable.lock_night)
    } else {
        painterResource(R.drawable.lock)
    }
}

@Composable
actual fun getSettingsIcon(): Painter = painterResource(R.drawable.settings)

@Composable
actual fun getRefreshIcon(): Painter = painterResource(R.drawable.refresh)

@Composable
actual fun getAppThemeAutoIcon(): Painter = painterResource(R.drawable.app_theme_auto)

@Composable
actual fun getAppThemeLightIcon(): Painter = painterResource(R.drawable.app_theme_light)

@Composable
actual fun getAppThemeNightIcon(): Painter = painterResource(R.drawable.app_theme_night)

@Composable
actual fun getCheckIcon(): Painter = painterResource(R.drawable.check)

@Composable
actual fun getUserIcon(): Painter = painterResource(R.drawable.user)

@Composable
actual fun getTrashBinIcon(): Painter = painterResource(R.drawable.trash_bin)

@Composable
actual fun getDrawerIcon(): Painter = painterResource(R.drawable.drawer)

@Composable
actual fun getEditNormalIcon(): Painter = painterResource(R.drawable.edit_normal)

@Composable
actual fun getDownIcon(): Painter = painterResource(R.drawable.down)

@Composable
actual fun getAddIcon(): Painter = painterResource(R.drawable.add)

@Composable
actual fun getImportIcon(): Painter = painterResource(R.drawable.import_icon)

@Composable
actual fun getDeleteIcon(): Painter = painterResource(R.drawable.delete)

@Composable
actual fun getExitIcon(): Painter = painterResource(R.drawable.exit)

@Composable
actual fun getSelectAllIcon(): Painter = painterResource(R.drawable.select_all)

@Composable
actual fun getSelectNoneIcon(): Painter = painterResource(R.drawable.select_none)

@Composable
actual fun getMoveIcon(): Painter = painterResource(R.drawable.move)

@Composable
actual fun getAddGreenIcon(): Painter = painterResource(R.drawable.add_green)

@Composable
actual fun getCloseIcon(): Painter = painterResource(R.drawable.close)

@Composable
actual fun getUploadToCloudIcon(): Painter = painterResource(R.drawable.upload_to_cloud)

@Composable
actual fun getMusicIcon(): Painter = painterResource(R.drawable.music)

@Composable
actual fun getChromeIcon(): Painter = painterResource(R.drawable.chrome)

@Composable
actual fun getFileIcon(): Painter = painterResource(R.drawable.file)

@Composable
actual fun getLoadFailedIcon(): Painter = painterResource(R.drawable.load_failed)

@Composable
actual fun getPicIcon(): Painter = painterResource(R.drawable.pic_icon)

@Composable
actual fun getVideoIcon(): Painter = painterResource(R.drawable.video_icon)

@Composable
actual fun getMusicIconIcon(): Painter = painterResource(R.drawable.music_icon)

@Composable
actual fun getWebIcon(): Painter = painterResource(R.drawable.web_icon)

@Composable
actual fun getDocIcon(): Painter = painterResource(R.drawable.doc_icon)

@Composable
actual fun getEditIcon(): Painter = painterResource(R.drawable.edit)

@Composable
actual fun getCifsIcon(): Painter = painterResource(R.drawable.cifs)

@Composable
actual fun getSearchIcon(): Painter = painterResource(R.drawable.search)