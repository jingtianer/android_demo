package com.jingtian.composedemo.viewmodels

import androidx.collection.mutableLongListOf
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Snackbar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.jingtian.composedemo.ui.theme.physicalWindowInsetsPadding
import com.jingtian.composedemo.BuildKonfig
import com.jingtian.composedemo.base.AppThemeText
import com.jingtian.composedemo.dao.DataBase
import com.jingtian.composedemo.dao.model.Album
import com.jingtian.composedemo.dao.model.AlbumItem
import com.jingtian.composedemo.dao.model.FileInfo
import com.jingtian.composedemo.dao.model.FileType
import com.jingtian.composedemo.dao.model.ItemRank
import com.jingtian.composedemo.dao.model.LabelInfo
import com.jingtian.composedemo.dao.model.relation.AlbumItemRelation
import com.jingtian.composedemo.main.http.dao.HttpServerEntity
import com.jingtian.composedemo.main.remote.RemoteSftpFile
import com.jingtian.composedemo.main.remote.ServerStorage
import com.jingtian.composedemo.main.remote.ServerType
import com.jingtian.composedemo.main.remote.SftpServer
import com.jingtian.composedemo.multiplatform.MultiplatformFile
import com.jingtian.composedemo.multiplatform.logD
import com.jingtian.composedemo.multiplatform.logE
import com.jingtian.composedemo.ui.theme.LocalAppColorScheme
import com.jingtian.composedemo.ui.theme.LocalAppPalette
import com.jingtian.composedemo.utils.BitMapCachePool
import com.jingtian.composedemo.utils.CoroutineUtils
import com.jingtian.composedemo.utils.FileStorageUtils
import com.jingtian.composedemo.utils.FileStorageUtils.getFileIntrinsicSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

expect suspend fun traverseUri(
    album: Album,
    uri: MultiplatformFile,
    fileInfoList: MutableList<Triple<MultiplatformFile, FileInfo, AlbumItem>>,
    storeFile: Boolean,
    sendMessage: (String) -> Unit
)

fun albumViewModel() = AlbumViewModel


fun MutableLongState.notifyChange() {
    this.value += 1
}

@Composable
fun MutableLongState.observeAsState() : LongState = this

object AlbumViewModel : SingletonViewModel() {
    private const val TAG = "AlbumViewModel"

    val albumDao = DataBase.dbImpl.getAlbumDao()
    val albumItemDao = DataBase.dbImpl.getAlbumItemDao()
    suspend fun menuItems(): List<Album> = albumDao.getAllAlbum()

    suspend fun getLabelList(album: Album): List<String> {
        return DataBase.dbImpl.getAlbumItemDao().getLabelList(album.albumId ?: return listOf())
    }

    suspend fun getAllAlbumItem(album: Album): List<AlbumItemRelation> {
        return albumItemDao.getAllAlbumItemWithExtra(albumId = album.albumId ?: return listOf())
    }

    val albumListChange = mutableLongStateOf(0L)
    val albumServerListChange = mutableLongStateOf(0L)
    val albumNameChange = mutableLongStateOf(0L)
    val albumItemListChange = mutableLongStateOf(0L)
    val albumItemListDirtyMark = mutableStateMapOf<Long, Unit>()
    val imageInvalid = mutableLongStateOf(-1L)

    suspend fun getAlbumName(albumId: Long): Album {
        return albumDao.getAlbum(albumId)
    }

    fun addAlbum(album: Album) {
        CoroutineUtils.runIOTask({
            albumDao.insertAlbum(album)
//            albumDao.getAllAlbum().collect { Log.d(TAG, "addAlbum: ${it.map { "${it.albumId}, ${it.albumName}, ${it.createTime}" }.joinToString { "," }}") }
//            Log.d(TAG, "addAlbum: ${album.albumName}")
        }) {
            albumListChange.notifyChange()
            sendMessage("添加合集: ${album.albumName} 成功!")
        }
    }

    fun addHttpServer(httpServerEntity: HttpServerEntity) {
        CoroutineUtils.runIOTask({
            val dao = DataBase.dbImpl.getHttpServerDao()
            dao.addHttpServer(httpServerEntity)
//            albumDao.getAllAlbum().collect { Log.d(TAG, "addAlbum: ${it.map { "${it.albumId}, ${it.albumName}, ${it.createTime}" }.joinToString { "," }}") }
//            Log.d(TAG, "addAlbum: ${album.albumName}")
        }) {
            albumServerListChange.notifyChange()
            sendMessage("添加httpServer: ${httpServerEntity.serverName} 成功!")
        }
    }

    fun editHttpServer(httpServerEntity: HttpServerEntity) {
        CoroutineUtils.runIOTask({
            val dao = DataBase.dbImpl.getHttpServerDao()
            dao.updateHttpServer(httpServerEntity)
//            albumDao.getAllAlbum().collect { Log.d(TAG, "addAlbum: ${it.map { "${it.albumId}, ${it.albumName}, ${it.createTime}" }.joinToString { "," }}") }
//            Log.d(TAG, "addAlbum: ${album.albumName}")
        }) {
            albumServerListChange.notifyChange()
            sendMessage("编辑httpServer: ${httpServerEntity.serverName} 成功!")
        }
    }

    fun editAlbum(album: Album) {
        CoroutineUtils.runIOTask({
            albumDao.updateAlbum(album)
//            albumDao.getAllAlbum().collect { Log.d(TAG, "addAlbum: ${it.map { "${it.albumId}, ${it.albumName}, ${it.createTime}" }.joinToString { "," }}") }
//            Log.d(TAG, "addAlbum: ${album.albumName}")
        }) {
            albumNameChange.notifyChange()
            sendMessage("添加合集: ${album.albumName} 成功!")
        }
    }

    private var currentMessageDelayJob: Job? = null
    val currentBackgroundTask = mutableStateOf<String?>(null)

    fun sendMessage(message: String) {
        viewModelScope.launch(Dispatchers.Main) {
            currentMessageDelayJob?.cancel()
            currentMessageDelayJob = viewModelScope.launch(Dispatchers.Main) {
                currentBackgroundTask.value = message
                delay(2000)
                currentBackgroundTask.value = null
                currentMessageDelayJob = null
            }
        }
    }

    fun deleteServer(httpServerEntity: HttpServerEntity) {
        CoroutineUtils.runIOTask({
            val dao = DataBase.dbImpl.getHttpServerDao()
            dao.removeHttpServer(httpServerEntity)
        }) {
            albumServerListChange.notifyChange()
            sendMessage("删除server: ${httpServerEntity.serverName} 成功!")
        }
    }

    fun deleteAlbum(album: Album) {
        val albumId = album.albumId ?: return
        CoroutineUtils.runIOTask({
            val itemInfoList = albumItemDao.getAllAlbumItemListWithExtra(albumId)
            val files = itemInfoList.mapNotNull {
                it.albumItem.itemName to (it.fileInfo ?: return@mapNotNull null)
            }
            files.forEach {
                it.second.getFileUri()?.onDelete()
                FileStorageUtils.getStorage(it.second.fileType)?.delete(it.second.storageId)
                BitMapCachePool.invalid(it.second.storageId, it.second.fileType)
                sendMessage("正在删除文件: ${it.first}")
            }
            sendMessage("正在删除数据库记录")
            DataBase.dbImpl.getFileInfoDao().deleteAllFileInfo(files.map { it.second })
            val albumItemIds = itemInfoList.mapNotNull { it.albumItem.itemId }
            DataBase.dbImpl.getLabelInfoDao().deleteAllLabelOfAlbumItemIdList(albumItemIds)
            albumDao.deleteAlbum(album)
        }) {
            albumListChange.notifyChange()
            sendMessage("删除合集: ${album.albumName} 成功!")
        }
    }

    fun deleteItems(albumList: Collection<AlbumItemRelation>) {
        CoroutineUtils.runIOTask({
            for (albumItemRelation in albumList) {
                val fileInfo = albumItemRelation.fileInfo
                runCatching {
                    fileInfo.getFileUri()?.onDelete()
                    FileStorageUtils.getStorage(fileInfo.fileType).delete(fileInfo.storageId)
                    sendMessage("正在删除文件: ${albumItemRelation.albumItem.itemName}")
                }
            }
            sendMessage("正在删除数据库记录")
            DataBase.dbImpl.getFileInfoDao().deleteAllFileInfo(albumList.map { it.fileInfo })
            DataBase.dbImpl.getAlbumItemDao().deleteAllAlbumItemInList(albumList.map { it.albumItem })
            DataBase.dbImpl.getLabelInfoDao().deleteAllLabelOfAlbumItemIdList(albumList.mapNotNull { it.albumItem.itemId })
        }) {
            albumItemListChange.notifyChange()
            sendMessage("删除${albumList.size}个文件: 成功!")
        }
    }

    fun moveItems(moveTo: Album, albumList: Collection<AlbumItemRelation>) {
        CoroutineUtils.runIOTask({
            val moveList =
                albumList.map { it.albumItem.also { it.albumId = moveTo.albumId ?: it.albumId } }
            DataBase.dbImpl.getAlbumItemDao().updateAllAlbumItem(moveList)
        }) {
            albumItemListChange.notifyChange()
            moveTo.albumId?.takeIf { it != DataBase.INVALID_ID }?.let {
                albumItemListDirtyMark[it] = Unit
            }
            sendMessage("移动${albumList.size}个文件: 成功!")
        }
    }

    fun addItem(
        album: Album,
        selectedUri: MultiplatformFile,
        itemName: String,
        itemRank: ItemRank,
        itemDesc: String,
        itemScore: Float,
        itemLabel: Set<String>,
        webSnapShot: ImageBitmap?,
        currentSelectedServer: SftpServer?,
    ) {
        val albumId = album.albumId ?: return
        val uri = selectedUri
        CoroutineUtils.runIOTask(block = block@{
            if (BuildKonfig.isRemote && currentSelectedServer != null) {
                val albumItem = AlbumItem(
                    itemName = itemName,
                    rank = itemRank,
                    desc = itemDesc,
                    score = itemScore,
                    albumId = albumId,
                    fileId = DataBase.INVALID_ID
                )
                val labelInfo =
                    itemLabel.map { LabelInfo(label = it, albumItemId = DataBase.INVALID_ID) }
                currentSelectedServer.uploadFileAndStore(
                    album,
                    this,
                    albumItem,
                    labelInfo,
                    webSnapShot,
                    uri,
                ) { success, errMsg ->
                    withContext(Dispatchers.Main) {
                        if (success) {
                            sendMessage("上传文件 ${album.albumName} 成功!")
//                            logD("addItem") { "addItem成功" }
                        } else {
                            sendMessage("addItem失败: $errMsg")
//                            logD("addItem") { "addItem失败: $errMsg" }
                        }
                        albumItemListChange.notifyChange()
                    }
                    currentSelectedServer.pushMetadata(this)
                }
                return@block false
            }
            val mediaType = selectedUri.mediaType()
            val imageStorage =
                FileStorageUtils.getStorage(mediaType) ?: return@block true
            val (nextId, _) = imageStorage.asyncStore(uri)
            val (width, height) = getFileIntrinsicSize(uri, mediaType)
            val file = FileInfo(
                storageId = nextId,
                filePath = selectedUri.path(),
                fileType = mediaType,
                intrinsicWidth = width,
                intrinsicHeight = height,
                extension = selectedUri.extension()
            )
            val fileId = DataBase.dbImpl.getFileInfoDao().insertFileInfo(file)
            val albumItem = AlbumItem(
                itemName = itemName,
                rank = itemRank,
                desc = itemDesc,
                score = itemScore,
                albumId = albumId,
                fileId = fileId
            )
            val albumItemId = DataBase.dbImpl.getAlbumItemDao().insertAlbumItem(albumItem)
            val labelInfo = itemLabel.map { LabelInfo(label = it, albumItemId = albumItemId) }
            DataBase.dbImpl.getLabelInfoDao().insertAllLabel(labelInfo)
            if (webSnapShot != null) {
                BitMapCachePool.saveThumbnail(file) { webSnapShot }
            }
            return@block true
        }, onFailure = {
            sendMessage("添加文件 ${album.albumName} 失败! ${it}")
            logE("addItem", "添加文件 ${album.albumName} 失败!", it)
        }) {
            if (it) {
                albumItemListChange.notifyChange()
                sendMessage("添加文件 ${album.albumName} 成功!")
            }
        }
    }

    suspend fun importFiles(album: Album, fileInfoList: MutableList<Pair<FileInfo, AlbumItem>>, sftpServer: SftpServer? = null) {
        withContext(Dispatchers.IO) {
            val idList =
                DataBase.dbImpl.getFileInfoDao().insertAllFileInfo(fileInfoList.map { it.first })
            val albumItemList =
                fileInfoList.mapIndexed { index: Int, pair: Pair<FileInfo, AlbumItem> ->
                    pair.second.also {
                        it.fileId = idList[index]
                    }
                }
            DataBase.dbImpl.getAlbumItemDao().insertAllAlbumItem(albumItemList)
            if (sftpServer != null) {
                sftpServer.pullMetadata(this@AlbumViewModel) { success, errMsg ->
                    notifyAlbumItemListChange("远程批量导入 ${album.albumName} 成功!")
                }
            } else {
                notifyAlbumItemListChange("远程批量导入 ${album.albumName} 成功!")
            }
        }
    }

    private suspend fun notifyAlbumItemListChange(text: String) {
        withContext(Dispatchers.Main) {
            albumItemListChange.notifyChange()
            sendMessage(text)
        }
    }

    suspend fun importFile(album: Album, fileInfo: FileInfo, albumItem: AlbumItem, labelList: List<LabelInfo>) {
        withContext(Dispatchers.IO) {
            val fileId = DataBase.dbImpl.getFileInfoDao().insertFileInfo(fileInfo)
            albumItem.fileId = fileId
            val albumId = DataBase.dbImpl.getAlbumItemDao().insertAlbumItem(albumItem)
            labelList.forEach {
                it.albumItemId = albumId
            }
            DataBase.dbImpl.getLabelInfoDao().insertAllLabel(labelList)
        }
        withContext(Dispatchers.Main) {
            albumItemListChange.notifyChange()
            sendMessage("导入 ${album.albumName} 成功!")
        }
    }

    suspend fun importFileList(album: Album, fileList: List<Triple<FileInfo, AlbumItem, List<LabelInfo>>>) {
        withContext(Dispatchers.IO) {
            val fileIdList = DataBase.dbImpl.getFileInfoDao().insertFileInfoList(fileList.map { it.first })
            val albumId = DataBase.dbImpl.getAlbumItemDao().insertAllAlbumItem(fileList.mapIndexed { idx, value->
                value.second.apply {
                    fileId = fileIdList[idx]
                }
            })
            DataBase.dbImpl.getLabelInfoDao().insertAllLabel(fileList.flatMapIndexed { idx, value->
                value.third.onEach {
                    it.albumItemId = albumId[idx]
                }
            })
        }
        withContext(Dispatchers.Main) {
            albumItemListChange.notifyChange()
            sendMessage("批量导入 ${album.albumName} 成功!")
        }
    }

    fun uploadFiles(album: Album, server: SftpServer, uri: MultiplatformFile, onFinish: () -> Unit) {
        CoroutineUtils.runIOTask({
            val fileInfoList: MutableList<Triple<MultiplatformFile, FileInfo, AlbumItem>> = mutableListOf()
            traverseUri(album, uri, fileInfoList, false, ::sendMessage)
//            sendMessage("批量导入: 正在写入数据库")
//            val idList =
//                DataBase.dbImpl.getFileInfoDao().insertAllFileInfo(fileInfoList.map { it.first })
//            val albumItemList =
//                fileInfoList.mapIndexed { index: Int, pair: Pair<FileInfo, AlbumItem> ->
//                    pair.second.also {
//                        it.fileId = idList[index]
//                    }
//                }
//            DataBase.dbImpl.getAlbumItemDao().insertAllAlbumItem(albumItemList)
            sendMessage("批量导入: 开始上传服务器")
            server.uploadFileListAndStore(album, this, fileInfoList) { success, errmsg->
                onFinish()
                uri.onStoreFinish()
                albumItemListChange.notifyChange()
                if (success) {
                    sendMessage("批量导入 ${uri.fileName()} 成功!")
                } else {
                    sendMessage("批量导入 ${uri.fileName()} 失败!")
                }
            }
        }, onFailure = {
            onFinish()
            albumItemListChange.notifyChange()
            sendMessage("批量导入 ${uri.fileName()} 失败!")
        }) {
//            onFinish()
//            albumItemListChange.notifyChange()
//            sendMessage("批量导入 ${uri.fileName()} 成功!")
        }
    }

    fun importFiles(
        album: Album,
        uri: MultiplatformFile,
        itemName: String,
        itemRank: ItemRank,
        itemDesc: String,
        itemScore: Float,
        itemLabel: Set<String>,
        currentSelectedServer: SftpServer?,
    ) {
        CoroutineUtils.runIOTask({
            val fileInfoList: MutableList<Triple<MultiplatformFile, FileInfo, AlbumItem>> = mutableListOf()
            traverseUri(album, uri, fileInfoList, true, ::sendMessage)
            sendMessage("批量导入: 正在写入数据库")
            val idList =
                DataBase.dbImpl.getFileInfoDao().insertAllFileInfo(fileInfoList.map { it.second })
            val albumItemList =
                fileInfoList.mapIndexed { index: Int, pair: Triple<MultiplatformFile, FileInfo, AlbumItem> ->
                    pair.third.also {
                        it.rank = itemRank
                        it.desc = itemDesc
                        it.score = itemScore
                        it.fileId = idList[index]
                    }
                }
            val insertedAlbumItemIdList = DataBase.dbImpl.getAlbumItemDao().insertAllAlbumItem(albumItemList)
            val insertLabel = insertedAlbumItemIdList.flatMap { albumItemId->
                itemLabel.map { label-> LabelInfo(albumItemId = albumItemId, label = label) }
            }
            DataBase.dbImpl.getLabelInfoDao().insertAllLabel(insertLabel)
        }) {
            albumItemListChange.notifyChange()
            sendMessage("批量导入 ${uri.fileName()} 成功!")
        }
    }

    fun importFiles(album: Album, uri: MultiplatformFile) {
        CoroutineUtils.runIOTask({
            val fileInfoList: MutableList<Triple<MultiplatformFile, FileInfo, AlbumItem>> = mutableListOf()
            traverseUri(album, uri, fileInfoList, true, ::sendMessage)
            sendMessage("批量导入: 正在写入数据库")
            val idList =
                DataBase.dbImpl.getFileInfoDao().insertAllFileInfo(fileInfoList.map { it.second })
            val albumItemList =
                fileInfoList.mapIndexed { index: Int, pair: Triple<MultiplatformFile, FileInfo, AlbumItem> ->
                    pair.third.also {
                        it.fileId = idList[index]
                    }
                }
            DataBase.dbImpl.getAlbumItemDao().insertAllAlbumItem(albumItemList)
        }) {
            albumItemListChange.notifyChange()
            sendMessage("批量导入 ${uri.fileName()} 成功!")
        }
    }

    fun updateAspectRatio(fileInfo: FileInfo, newWidth: Int, newHeight: Int) {
        if (fileInfo.intrinsicWidth == newWidth && fileInfo.intrinsicHeight == newHeight) {
            return
        }
        fileInfo.intrinsicWidth = newWidth
        fileInfo.intrinsicHeight = newHeight
        CoroutineUtils.runIOTask({
            DataBase.dbImpl.getFileInfoDao().updateFileInfo(fileInfo)
        })
    }

    suspend fun updateItem(
        albumItemRelation: AlbumItemRelation,
        selectedUri: MultiplatformFile,
        selectedFileType: FileType,
        itemName: String,
        itemRank: ItemRank,
        itemDesc: String,
        itemScore: Float,
        itemLabel: Set<String>,
        targetAlbumId: Long?,
        webBitmap: ImageBitmap?
    ) {
        val album = albumItemRelation.albumItem
        val albumId = targetAlbumId ?: album.albumId
        val uri = selectedUri
        val mediaType = selectedFileType
        val oldUri = albumItemRelation.fileInfo.getFileUri()

        CoroutineUtils.runIOTask({
            val (nextId, _) = if (oldUri == null || !uri.isSameFile(oldUri)) {
                val storage = FileStorageUtils.getStorage(mediaType)
                if (oldUri != null) {
                    albumItemRelation.fileInfo.getFileUri()?.onDelete()
                    val oldMediaType = albumItemRelation.fileInfo.fileType
                    BitMapCachePool.invalid(albumItemRelation.fileInfo.storageId, oldMediaType)
                    if (mediaType == oldMediaType) {
                        if (albumItemRelation.fileInfo.storageId != DataBase.INVALID_ID) {
                            storage.asyncStore(oldId = albumItemRelation.fileInfo.storageId, uri = uri)
                        } else {
                            storage.asyncStore(uri)
                        }
                    } else {
                        val oldStorage = FileStorageUtils.getStorage(oldMediaType)
                        oldStorage.delete(albumItemRelation.fileInfo.storageId)
                        storage.asyncStore(uri)
                    }
                } else {
                    storage.asyncStore(uri)
                }
            } else {
                albumItemRelation.fileInfo.storageId to null
            }

            val (width, height) = getFileIntrinsicSize(uri, mediaType)
            val file = FileInfo(
                id = albumItemRelation.fileInfo?.id,
                storageId = nextId,
                filePath = selectedUri.path(),
                fileType = mediaType,
                intrinsicWidth = width,
                intrinsicHeight = height,
                extension = selectedUri.extension(),
            )
            DataBase.dbImpl.getFileInfoDao().updateFileInfo(file)
            val albumItemId = albumItemRelation.albumItem.itemId ?: DataBase.INVALID_ID
            val fileId = albumItemRelation.fileInfo?.id ?: DataBase.INVALID_ID
            val albumItem = AlbumItem(
                itemName = itemName,
                rank = itemRank,
                desc = itemDesc,
                score = itemScore,
                albumId = albumId,
                fileId = fileId,
                itemId = albumItemId,
            )
            DataBase.dbImpl.getAlbumItemDao().updateAlbumItem(albumItem)
            DataBase.dbImpl.getLabelInfoDao().deleteAllLabel(albumItemId)
            DataBase.dbImpl.getLabelInfoDao()
                .insertAllLabel(itemLabel.map { LabelInfo(albumItemId = albumItemId, label = it) })

            if (selectedFileType == FileType.HTML) {
                BitMapCachePool.saveThumbnail(file) { webBitmap }
            }
        }) {
            albumItemListChange.notifyChange()
            if (targetAlbumId != null && targetAlbumId != DataBase.INVALID_ID) {
                albumItemListDirtyMark[targetAlbumId] = Unit
            }
            sendMessage("更新文件 ${album.itemName} 成功!")
            if (BuildKonfig.isRemote && uri is RemoteSftpFile) {
                uri.getServerInstance().pushMetadata(this)
            }
        }
    }

    fun refreshRemote() {
        if (!BuildKonfig.isRemote) {
            return
        }
        CoroutineUtils.runIOTask({
            for (sftpServer in ServerStorage.getStorage<SftpServer>(ServerType.SFTP).allServer()) {
                sftpServer.value.pullMetadata(this)
            }
        }) {
            sendMessage("更新完成")
        }
    }
}

@Composable
fun GlobalSnapBar() {
    val snackBarMessage by albumViewModel().currentBackgroundTask
    var showSnackBar by remember { mutableStateOf(snackBarMessage != null) }
    var showSnackBarAnim by remember { mutableStateOf(true) }

    LaunchedEffect(snackBarMessage) {
        if (showSnackBar && snackBarMessage.isNullOrBlank()) {
            showSnackBarAnim = true
        } else if (!showSnackBar && !snackBarMessage.isNullOrBlank()) {
            showSnackBarAnim = true
        } else {
            showSnackBarAnim = false
        }
        showSnackBar = !snackBarMessage.isNullOrBlank()
    }
    AnimatedVisibility(
        visible = showSnackBar,
        enter = if (showSnackBarAnim) fadeIn() + expandIn() else EnterTransition.None,
        exit = if (showSnackBarAnim) shrinkOut() + fadeOut() else ExitTransition.None,
    ) {
        Snackbar(
            modifier = Modifier.padding(8.dp).physicalWindowInsetsPadding(WindowInsets.ime)
        ) {
            AppThemeText(
                snackBarMessage ?: "",
                style = LocalTextStyle.current.copy(color = LocalAppColorScheme.current.background),
                maxLines = 1
            )
        }
    }
}