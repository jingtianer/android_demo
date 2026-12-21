package com.jingtian.composedemo.navigation

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.jingtian.composedemo.base.JumpOnPurposeMarkHolder
import com.jingtian.composedemo.base.app
import com.jingtian.composedemo.dao.model.FileInfo
import com.jingtian.composedemo.dao.model.FileType
import com.jingtian.composedemo.dao.model.relation.AlbumItemRelation
import com.jingtian.composedemo.main.playIntent
import com.jingtian.composedemo.main.route.IRouterController
import com.jingtian.composedemo.main.route.LocalRouterController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

class AlbumItemLauncher(
    val context: Context,
    val mainNavController: IRouterController,
    val scope: CoroutineScope,
    val launcher: ManagedActivityResultLauncher<Intent, ActivityResult>
) : IAlbumItemLauncher{
    override suspend fun launch(fileName: String, fileInfo: FileInfo) {
        JumpOnPurposeMarkHolder.isJumpOnPurpose.value = true
        scope.launch(Dispatchers.Main) {
            val timeoutJob = scope.launch(Dispatchers.Main) {
                withContext(Dispatchers.IO) {
                    delay(2000)
                }
                Toast.makeText(app, "创建intent超时 $fileName", Toast.LENGTH_SHORT).show()
            }
            val playIntent = withTimeoutOrNull(2000) {
                val playIntent = withContext(Dispatchers.IO) {
                    playIntent(context, fileName, fileInfo)
                }
                playIntent
            }
            if (playIntent != null) {
                timeoutJob.cancel()
                if (fileInfo.fileType == FileType.HTML) {
                    launcher.launch(playIntent)
                } else {
                    context.startActivity(playIntent)
                }
            }
        }
    }

    override suspend fun launch(albumItemRelation: AlbumItemRelation) {
        val fileName = albumItemRelation.albumItem.itemName
        val fileInfo = albumItemRelation.fileInfo
        when(fileInfo.fileType) {
            FileType.HTML -> {
                mainNavController.toWebView(fileInfo to fileInfo.getFileUri())
                return
            }
            FileType.IMAGE -> {
                mainNavController.toImageViewer(albumItemRelation)
                return
            }
            FileType.AUDIO -> {
                mainNavController.toAudioPlayer(albumItemRelation)
                return
            }
            FileType.VIDEO -> {
                mainNavController.toVideoPlayer(albumItemRelation)
                return
            }
            else -> {}
        }
        launch(fileName, fileInfo)
    }
}

@Composable
actual fun rememberAlbumLauncher(onResult: (Long)->Unit): IAlbumItemLauncher {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        onResult.invoke(result.resultCode.toLong())
    }
    val mainNavController = LocalRouterController.current
    return remember(mainNavController, onResult) {
        AlbumItemLauncher(context, mainNavController, scope, launcher)
    }
}