package com.jingtian.composedemo.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.jingtian.composedemo.base.JumpOnPurposeMarkHolder
import com.jingtian.composedemo.dao.model.FileInfo
import com.jingtian.composedemo.dao.model.FileType
import com.jingtian.composedemo.dao.model.relation.AlbumItemRelation
import com.jingtian.composedemo.main.route.IRouterController
import com.jingtian.composedemo.main.route.LocalRouterController
import com.jingtian.composedemo.multiplatform.MultiplatformFileImpl
import com.jingtian.composedemo.multiplatform.logD
import com.jingtian.composedemo.utils.exists
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentInteractionController
import platform.UIKit.UIDocumentInteractionControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject

class AlbumItemLauncher(val scope: CoroutineScope, val mainNavController: IRouterController) : IAlbumItemLauncher {

    private suspend fun openFile(filePath: Path, file: FileInfo) {
//        logD("AlbumItemLauncher") { "openFile: file:${filePath.name}, ${filePath.exists()}, ${filePath}" }
//        println("openFile: file: $filePath")
        JumpOnPurposeMarkHolder.isJumpOnPurpose.value = true
        // 1. 创建文档控制器
        val docController = UIDocumentInteractionController()

        docController.setURL(NSURL.fileURLWithPath(filePath.toString()))

        docController.delegate = OpenFileDelegate()
        docController.presentPreviewAnimated(true)
    }

    override suspend fun launch(fileName: String, fileInfo: FileInfo) {
        scope.launch(Dispatchers.Main) {
            val timeoutCancel = atomic(false)
            scope.launch {
                delay(2000)
                timeoutCancel.value = true
            }
            val filePath = withContext(Dispatchers.IO) {
                (fileInfo.getFileUri() as? MultiplatformFileImpl)?.file() ?: return@withContext null
            }
            if (filePath != null && !timeoutCancel.value) {
                when(fileInfo.fileType) {
                    FileType.HTML -> openFile(filePath, fileInfo)
                    else -> openFile(filePath, fileInfo)
                }
            }
        }
    }

    override suspend  fun launch(albumItemRelation: AlbumItemRelation) {
        val fileInfo = albumItemRelation.fileInfo
        val name = albumItemRelation.albumItem.itemName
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
            else -> {

            }
        }
        launch(name, fileInfo)
    }
}

@Composable
actual fun rememberAlbumLauncher(onResult: (Long)->Unit): IAlbumItemLauncher {
    val scope = rememberCoroutineScope()
    val mainNavController = LocalRouterController.current
    return remember {
        AlbumItemLauncher(scope, mainNavController)
    }
}

class OpenFileDelegate : NSObject(), UIDocumentInteractionControllerDelegateProtocol {

    override fun documentInteractionControllerViewControllerForPreview(controller: UIDocumentInteractionController): UIViewController {
        return UIApplication.sharedApplication.keyWindow?.rootViewController!!
    }
}
