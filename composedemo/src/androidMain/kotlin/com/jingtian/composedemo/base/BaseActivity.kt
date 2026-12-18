package com.jingtian.composedemo.base

import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.Window
import android.view.WindowInsetsController
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.jingtian.composedemo.ui.theme.DemoAppTheme
import com.jingtian.composedemo.utils.AppTheme
import com.jingtian.composedemo.viewmodels.appThemeViewModel

abstract class BaseActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val isDark = AppTheme.isDark(AppTheme.currentAppTheme(), isSystemInDarkTheme())
        updateSystemBarColor(isDark)
        setContent {
            DemoAppTheme {
                Content()
                val appThemeViewModel = appThemeViewModel()
                val isNight = appThemeViewModel.rememberIsDark()
                LaunchedEffect(isNight) {
                    updateSystemBarColor(isNight)
                }
            }
        }
//        fitSystemBars()
    }

    private fun updateSystemBarColor(isDark: Boolean) {
        if (isDark) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), // 淺色圖示（適合深色背景）
                // 若為淺色背景，改用 SystemBarStyle.light(TRANSPARENT, TRANSPARENT) 以顯示深色圖示
                navigationBarStyle = SystemBarStyle.dark(
                    android.graphics.Color.TRANSPARENT,
                )
            )
        } else {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT), // 淺色圖示（適合深色背景）
                // 若為淺色背景，改用 SystemBarStyle.light(TRANSPARENT, TRANSPARENT) 以顯示深色圖示
                navigationBarStyle = SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
            )
        }

    }

    fun updateSystemBarColor(newConfig: Configuration) {
        val isSystemDark = isSystemInDarkTheme()
        val uiMode = newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val isDark = when (uiMode) {
            Configuration.UI_MODE_NIGHT_YES -> {
                AppTheme.isDark(AppTheme.currentAppTheme(), true)
            }
            Configuration.UI_MODE_NIGHT_NO -> {
                AppTheme.isDark(AppTheme.currentAppTheme(), false)
            }
            Configuration.UI_MODE_NIGHT_UNDEFINED -> {
                AppTheme.isDark(AppTheme.currentAppTheme(), isSystemDark)
            }
            else -> {
                AppTheme.isDark(AppTheme.currentAppTheme(), isSystemDark)
            }
        }
        updateSystemBarColor(isDark)
    }

    @Composable
    abstract fun Content()

    open fun shouldFitSystemBars(): Boolean {
        return true
    }

    open fun fitSystemBars() {
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateSystemBarColor(newConfig)
    }

    private fun isSystemInDarkTheme(): Boolean {
        val uiMode = resources.configuration.uiMode
        return (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }
}

fun updateSystemBarColor(window: Window, isDark: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        window.insetsController?.setSystemBarsAppearance(
            if (!isDark) WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS else 0,
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
        )
        window.insetsController?.setSystemBarsAppearance(
            if (!isDark) WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS else 0,
            WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        )
    } else {
        val decorView = window.decorView
        val currentFlags = decorView.systemUiVisibility
        decorView.systemUiVisibility = if (!isDark) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                currentFlags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            } else {
                currentFlags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                (currentFlags and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()) and View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            } else {
                currentFlags and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
            }
        }
    }

    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.isAppearanceLightStatusBars = !isDark
    controller.isAppearanceLightNavigationBars = !isDark
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        window.isNavigationBarContrastEnforced = false
    }
}