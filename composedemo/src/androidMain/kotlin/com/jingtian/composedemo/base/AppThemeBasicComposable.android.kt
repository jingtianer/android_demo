package com.jingtian.composedemo.base

import android.os.Build
import android.view.View
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.jingtian.composedemo.R
import com.jingtian.composedemo.utils.AppTheme
import com.jingtian.composedemo.viewmodels.appThemeViewModel

actual fun platformDialogProperties(
    dismissOnBackPress: Boolean,
    dismissOnClickOutside: Boolean,
    usePlatformDefaultWidth: Boolean
): DialogProperties {
    return DialogProperties(
        dismissOnBackPress = dismissOnBackPress,
        dismissOnClickOutside = dismissOnClickOutside,
        usePlatformDefaultWidth = usePlatformDefaultWidth,
        decorFitsSystemWindows = false,
    )
}

@Composable
actual fun DialogHook() {
    val appThemeViewModel = appThemeViewModel()
    val isDark = AppTheme.isDark(appThemeViewModel.currentAppTheme.value, isSystemInDarkTheme())
    (LocalView.current.parent as? DialogWindowProvider)?.apply{
        window.setDimAmount(0f)
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setWindowAnimations(R.style.DialogAnim)
        updateSystemBarColor(window, isDark)
    }
}