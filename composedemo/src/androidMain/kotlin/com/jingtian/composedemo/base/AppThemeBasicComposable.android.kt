package com.jingtian.composedemo.base

import android.os.Build
import android.view.View
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.jingtian.composedemo.R
import com.jingtian.composedemo.main.rememberNativeBackInvoker
import com.jingtian.composedemo.ui.theme.LocalNativeBackInvoker
import com.jingtian.composedemo.utils.AppTheme
import com.jingtian.composedemo.utils.UserStorage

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
actual fun DialogHook(content: @Composable () -> Unit) {
    val localBackHandler = rememberNativeBackInvoker()
    CompositionLocalProvider(LocalNativeBackInvoker provides localBackHandler) {
        val isDark = AppTheme.isDark(UserStorage.userAppThemeConfig, isSystemInDarkTheme())
        (LocalView.current.parent as? DialogWindowProvider)?.apply{
            window.setDimAmount(0f)
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            window.setWindowAnimations(R.style.DialogAnim)
            updateSystemBarColor(window, isDark)
        }
        content()
    }

}