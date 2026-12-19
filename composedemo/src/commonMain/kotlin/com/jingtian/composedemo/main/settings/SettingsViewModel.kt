package com.jingtian.composedemo.main.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jingtian.composedemo.dao.DataBase
import com.jingtian.composedemo.dao.model.AppThemePaletteItem
import com.jingtian.composedemo.utils.CoroutineUtils
import com.jingtian.composedemo.utils.UserStorage
import com.jingtian.composedemo.utils.deleteRecursively
import com.jingtian.composedemo.utils.getDBStorageRootDir
import com.jingtian.composedemo.utils.getFileCacheStorageRootDir
import com.jingtian.composedemo.utils.getFileStorageRootDir
import com.jingtian.composedemo.viewmodels.SingletonViewModel
import com.jingtian.composedemo.viewmodels.albumViewModel
import com.jingtian.composedemo.viewmodels.rememberIsDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

fun settingsViewModel() = SettingsViewModel

object SettingsViewModel : SingletonViewModel() {

    private const val COUNTDOWN_COUNT = 3

    private val albumViewModel = albumViewModel()

    fun sendMessage(message: String) {
        albumViewModel.sendMessage(message)
    }

    private suspend fun kill() {
        for (countDown in (1 .. COUNTDOWN_COUNT).reversed()) {
            for (i in 1..5) {
                sendMessage("清空成功 $countDown${".".repeat(i)}")
                delay(200)
            }
        }
        throw Exception()
    }

    fun clearStorage() {
        CoroutineUtils.runIOTask({
            getFileStorageRootDir().deleteRecursively {
                sendMessage("正在删除: $it")
            }
            getFileCacheStorageRootDir().deleteRecursively {
                sendMessage("正在删除: $it")
            }
            getDBStorageRootDir().deleteRecursively {
                sendMessage("正在删除: $it")
            }
        }, onFailure = {
            sendMessage("清空失败")
        }) {
            kill()
        }
    }

    fun clearCache() {
        CoroutineUtils.runIOTask({
            getFileCacheStorageRootDir().deleteRecursively {
                sendMessage("正在删除: $it")
            }
        }, onFailure = {
            sendMessage("清空失败")
        }) {
            kill()
        }
    }

//    private var currentAppThemePalettesFlow by mutableStateOf<Flow<List<AppThemePaletteItem>>>(flowOf())

    var appDefaultAppThemePalettes by mutableStateOf<Array<AppThemePaletteItem>>(arrayOf())
    var currentAppThemePalettes by mutableStateOf<List<AppThemePaletteItem>>(listOf())
//    var currentTempAppThemePaletteItem by mutableStateOf<IndexedValue<AppThemePaletteItem>?>(null)

    fun currentTempAppThemePaletteItem(isDark: Boolean) = if (isDark) {
        UserStorage.darkTmpAppThemePaletteItem
    } else {
        UserStorage.liteTmpAppThemePaletteItem
    }

//    private fun createAppThemePalettesFlow(): Flow<List<AppThemePaletteItem>> {
//        return DataBase.dbImpl.getAppThemePaletteDao().getAll()
//    }

    fun createTmpTheme(isDark: Boolean, newTmpTheme: AppThemePaletteItem = currentSelectedAppThemePalette(isDark).value): IndexedValue<AppThemePaletteItem> {
//        logD("jingtian") {
//            "createTmpTheme: ${Exception().stackTraceToString()}"
//        }
//        currentTempAppThemePaletteItem = IndexedValue(index = Int.MIN_VALUE, newTmpTheme)
//        currentSelectedAppThemeId = Int.MIN_VALUE
        if (isDark) {
            UserStorage.currentSelectedDarkAppThemePalette = Int.MIN_VALUE
            UserStorage.darkTmpAppThemePaletteItem = newTmpTheme
        } else {
            UserStorage.currentSelectedLightAppThemePalette = Int.MIN_VALUE
            UserStorage.liteTmpAppThemePaletteItem = newTmpTheme
        }
        return IndexedValue(index = Int.MIN_VALUE, value = newTmpTheme)
    }

    fun select(appThemePaletteItem: IndexedValue<AppThemePaletteItem>, isDark: Boolean) {
        select(appThemePaletteItem.index, appThemePaletteItem.value, isDark)
    }

    fun select(index: Int, appThemePaletteItem: AppThemePaletteItem, isDark: Boolean) {
        // 不考虑数据库里个数大于 Int.MAX_VALUE的情况
        val id = appThemePaletteItem.itemId ?: -1
        val targetSelectedAppThemeId = if (id > 0 || index == Int.MIN_VALUE) {
            index
        } else {
            -index -1
        }
        if (isDark) {
            UserStorage.currentSelectedDarkAppThemePalette = targetSelectedAppThemeId
        } else {
            UserStorage.currentSelectedLightAppThemePalette = targetSelectedAppThemeId
        }
    }

    fun currentSelectedAppThemePalette(isDark: Boolean): IndexedValue<AppThemePaletteItem> {
        return currentAppThemePalettesIndex(isDark).let { index ->
            currentAppThemePalettes.getOrNull(index)?.let {
                IndexedValue(index = index, value = it)
            }
        } ?: currentDefaultAppThemePalettesIndex(isDark).let { index ->
            appDefaultAppThemePalettes.getOrNull(index)?.let {
                IndexedValue(
                    index = -index-1,
                    value = it)
            }
        } ?: currentTempAppThemePaletteItem(isDark)?.let { IndexedValue(index = Int.MIN_VALUE, value = it) } ?: appDefaultAppThemePalettes.withIndex().first()
    }

    fun currentAppThemePalettesIndex(isDark: Boolean): Int {
        val currentSelectedAppThemeId = if (isDark) {
            UserStorage.currentSelectedDarkAppThemePalette
        } else {
            UserStorage.currentSelectedLightAppThemePalette
        }
        return if (currentSelectedAppThemeId >= 0) {
            currentSelectedAppThemeId.takeIf { it in currentAppThemePalettes.indices } ?: -1 // -1代表列表里面没有被选中
        } else {
            -1
        }
    }

    fun currentDefaultAppThemePalettesIndex(isDark: Boolean): Int {
        val currentSelectedAppThemeId = if (isDark) {
            UserStorage.currentSelectedDarkAppThemePalette
        } else {
            UserStorage.currentSelectedLightAppThemePalette
        }
        return if (currentSelectedAppThemeId < 0 && currentSelectedAppThemeId != Int.MIN_VALUE) {
            (-currentSelectedAppThemeId - 1).takeIf { it in appDefaultAppThemePalettes.indices } ?: -1 // -1代表列表里面没有被选中
        } else {
            -1
        }
    }

    fun isSelectedTheme(appThemePaletteItem: IndexedValue<AppThemePaletteItem>, isDark: Boolean): Boolean {
        return isSelectedTheme(appThemePaletteItem.index, isDark)
    }

    fun clearTmpTheme(isDark: Boolean) {
        if (isDark) {
            UserStorage.darkTmpAppThemePaletteItem = null
            UserStorage.currentSelectedDarkAppThemePalette = UserStorage.currentSelectedDarkAppThemePalette.takeIf { it != Int.MIN_VALUE } ?: -1
        } else {
            UserStorage.liteTmpAppThemePaletteItem = null
            UserStorage.currentSelectedLightAppThemePalette = UserStorage.currentSelectedLightAppThemePalette.takeIf { it != Int.MIN_VALUE } ?: -1
        }
    }

    fun isSelectedTheme(index: Int, isDark: Boolean): Boolean {
        val currentSelectedAppThemeId = if (isDark) {
            UserStorage.currentSelectedDarkAppThemePalette
        } else {
            UserStorage.currentSelectedLightAppThemePalette
        }
        return currentSelectedAppThemeId == index
    }

    @Composable
    fun LaunchTask(isDark: Boolean) {
        if (isDark) {
            appDefaultAppThemePalettes = AppThemePaletteItem.Companion.Defaults.appDefaultDarkThemePalette
        } else {
            appDefaultAppThemePalettes = AppThemePaletteItem.Companion.Defaults.appDefaultLightThemePalette
        }
        LaunchedEffect(isDark) {
            withContext(Dispatchers.IO) {
                currentAppThemePalettes = DataBase.dbImpl.getAppThemePaletteDao().getAllList(isDark)
            }
        }
    }

    @Composable
    fun ObserveThemePalettes(isDark: Boolean = rememberIsDark()) {
//        appDefaultAppThemePalettes = if (isDark) {
//            AppThemePaletteItem.Companion.Defaults.appDefaultDarkThemePalette
//        } else {
//            AppThemePaletteItem.Companion.Defaults.appDefaultLightThemePalette
//        }
//        val currentSelectedAppThemeId = if (isDark) {
//            UserStorage.currentSelectedDarkAppThemePalette
//        } else {
//            UserStorage.currentSelectedLightAppThemePalette
//        }
        LaunchedEffect(isDark) {
//            currentAppThemePalettesFlow = withContext(Dispatchers.IO) {
//                createAppThemePalettesFlow()
//            }
            withContext(Dispatchers.IO) {
                DataBase.dbImpl.getAppThemePaletteDao().getAll(isDark).collect {
                    currentAppThemePalettes = it
                }
            }
        }
//        LaunchedEffect(currentAppThemePalettesFlow) {
//            currentAppThemePalettesFlow.collect {
//                currentAppThemePalettes = it
//            }
//        }
//        LaunchedEffect(currentTempAppThemePaletteItem(isDark)) {
//            val currentTempAppThemePaletteItem = currentTempAppThemePaletteItem(isDark)
//            if (currentTempAppThemePaletteItem != null) {
//                if (isDark) {
//                    UserStorage.darkTmpAppThemePaletteItem = currentTempAppThemePaletteItem.value
//                } else {
//                    UserStorage.liteTmpAppThemePaletteItem = currentTempAppThemePaletteItem.value
//                }
//            }
//        }
    }

    suspend fun updateAppThemePalettes(newAppThemePaletteItem: AppThemePaletteItem) {
        withContext(Dispatchers.IO) {
            DataBase.dbImpl.getAppThemePaletteDao().update(newAppThemePaletteItem)
        }
//        currentAppThemePalettesFlow = createAppThemePalettesFlow()
    }

    suspend fun insertAppThemePalettes(newAppThemePaletteItem: AppThemePaletteItem, isDark: Boolean) {
        newAppThemePaletteItem.itemId = null
        newAppThemePaletteItem.isDark = isDark
        withContext(Dispatchers.IO) {
            DataBase.dbImpl.getAppThemePaletteDao().insert(newAppThemePaletteItem)
            currentAppThemePalettes = DataBase.dbImpl.getAppThemePaletteDao().getAllList(isDark)
        }

        if (isDark) {
            UserStorage.currentSelectedDarkAppThemePalette = 0
        } else {
            UserStorage.currentSelectedLightAppThemePalette = 0
        }
    }

    suspend fun deleteAppThemePalettes(newAppThemePaletteItem: IndexedValue<AppThemePaletteItem>, isDark: Boolean) {
        val itemId = newAppThemePaletteItem.value.itemId
        if (itemId != null && itemId > 0) {

        } else {
            return
        }
        withContext(Dispatchers.IO) {
            DataBase.dbImpl.getAppThemePaletteDao().delete(newAppThemePaletteItem.value)
        }
        if (isDark) {
            if (UserStorage.currentSelectedDarkAppThemePalette == newAppThemePaletteItem.index) {
                UserStorage.currentSelectedDarkAppThemePalette = -1
            }
        } else {
            if (UserStorage.currentSelectedLightAppThemePalette == newAppThemePaletteItem.index) {
                UserStorage.currentSelectedLightAppThemePalette = -1
            }
        }
    }
}