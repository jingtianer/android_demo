package com.jingtian.composedemo.base.resources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.painter.Painter
import com.jingtian.composedemo.viewmodels.appThemeViewModel
import org.jetbrains.compose.resources.painterResource
import demoapp.composedemo.generated.resources.*

@Composable
actual fun getCheckUnfocusedIcon(): Painter = painterResource(Res.drawable.check_unfocused)

@Composable
actual fun getFeedIcon(): Painter = painterResource(Res.drawable.feed)

@Composable
actual fun getGalleryIcon(): Painter = painterResource(Res.drawable.gallery)

@Composable
actual fun getHttpIcon(): Painter = painterResource(Res.drawable.http)

@Composable
actual fun getPauseIcon(): Painter = painterResource(Res.drawable.pause)

@Composable
actual fun getPlayingIcon(): Painter = painterResource(Res.drawable.play)

@Composable
actual fun getScaleIcon(): Painter = painterResource(Res.drawable.scale)

@Composable
actual fun getPaletteIcon(): Painter = painterResource(Res.drawable.palette)

@Composable
actual fun getBackgroundPaintIcon(): Painter = painterResource(Res.drawable.background_paint)


@Composable
actual fun getClearIcon(): Painter = painterResource(Res.drawable.clear)

@Composable
actual fun getArrowDownIcon(): Painter = painterResource(Res.drawable.arrow_down)

@Composable
actual fun getLockIcon(): Painter {
    val appThemeViewModel = appThemeViewModel()
    val isDark = appThemeViewModel.rememberIsDark()
    return if (isDark) {
        painterResource(Res.drawable.lock_night)
    } else {
        painterResource(Res.drawable.lock)
    }
}

@Composable
actual fun getSettingsIcon(): Painter = painterResource(Res.drawable.settings)

@Composable
actual fun getRefreshIcon(): Painter = painterResource(Res.drawable.refresh)

@Composable
actual fun getAppThemeAutoIcon(): Painter = painterResource(Res.drawable.app_theme_auto)

@Composable
actual fun getAppThemeLightIcon(): Painter = painterResource(Res.drawable.app_theme_light)

@Composable
actual fun getAppThemeNightIcon(): Painter = painterResource(Res.drawable.app_theme_night)

@Composable
actual fun getCheckIcon(): Painter = painterResource(Res.drawable.check)

@Composable
actual fun getUserIcon(): Painter = painterResource(Res.drawable.user)

@Composable
actual fun getTrashBinIcon(): Painter = painterResource(Res.drawable.trash_bin)

@Composable
actual fun getDrawerIcon(): Painter = painterResource(Res.drawable.drawer)

@Composable
actual fun getEditNormalIcon(): Painter = painterResource(Res.drawable.edit_normal)

@Composable
actual fun getDownIcon(): Painter = painterResource(Res.drawable.down)

@Composable
actual fun getAddIcon(): Painter = painterResource(Res.drawable.add)

@Composable
actual fun getImportIcon(): Painter = painterResource(Res.drawable.import_icon)

@Composable
actual fun getDeleteIcon(): Painter = painterResource(Res.drawable.delete)

@Composable
actual fun getExitIcon(): Painter = painterResource(Res.drawable.exit)

@Composable
actual fun getSelectAllIcon(): Painter = painterResource(Res.drawable.select_all)

@Composable
actual fun getSelectNoneIcon(): Painter = painterResource(Res.drawable.select_none)

@Composable
actual fun getMoveIcon(): Painter = painterResource(Res.drawable.move)

@Composable
actual fun getAddGreenIcon(): Painter = painterResource(Res.drawable.add_green)

@Composable
actual fun getCloseIcon(): Painter = painterResource(Res.drawable.close)

@Composable
actual fun getUploadToCloudIcon(): Painter = painterResource(Res.drawable.upload_to_cloud)

@Composable
actual fun getMusicIcon(): Painter = painterResource(Res.drawable.music)

@Composable
actual fun getChromeIcon(): Painter = painterResource(Res.drawable.chrome)

@Composable
actual fun getFileIcon(): Painter = painterResource(Res.drawable.file)

@Composable
actual fun getLoadFailedIcon(): Painter = painterResource(Res.drawable.load_failed)

@Composable
actual fun getPicIcon(): Painter = painterResource(Res.drawable.pic_icon)

@Composable
actual fun getVideoIcon(): Painter = painterResource(Res.drawable.video_icon)

@Composable
actual fun getMusicIconIcon(): Painter = painterResource(Res.drawable.music_icon)

@Composable
actual fun getWebIcon(): Painter = painterResource(Res.drawable.web_icon)

@Composable
actual fun getDocIcon(): Painter = painterResource(Res.drawable.doc_icon)

@Composable
actual fun getEditIcon(): Painter = painterResource(Res.drawable.edit)

@Composable
actual fun getCifsIcon(): Painter = painterResource(Res.drawable.CIFS)

@Composable
actual fun getSearchIcon(): Painter = painterResource(Res.drawable.search)