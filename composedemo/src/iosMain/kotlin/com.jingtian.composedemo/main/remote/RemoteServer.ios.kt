package com.jingtian.composedemo.main.remote

import androidx.compose.ui.graphics.ImageBitmap
import cocoapods.NMSSHT7.NMSFTPFile
import cocoapods.NMSSHT7.NMSSHSession
import com.jingtian.composedemo.dao.DataBase
import com.jingtian.composedemo.dao.model.Album
import com.jingtian.composedemo.dao.model.AlbumItem
import com.jingtian.composedemo.dao.model.FileInfo
import com.jingtian.composedemo.dao.model.LabelInfo
import com.jingtian.composedemo.multiplatform.MultiplatformFile
import com.jingtian.composedemo.multiplatform.logD
import com.jingtian.composedemo.utils.Base64Utils
import com.jingtian.composedemo.utils.BitMapCachePool
import com.jingtian.composedemo.utils.FileStorageUtils
import com.jingtian.composedemo.utils.concurrency.ConcurrentHashMap
import com.jingtian.composedemo.utils.concurrency.RefMutexMap
import com.jingtian.composedemo.utils.concurrency.ResourcePool
import com.jingtian.composedemo.viewmodels.AlbumViewModel
import com.jingtian.composedemo.viewmodels.AuthParams
import com.jingtian.composedemo.viewmodels.AuthSuccess
import com.jingtian.composedemo.viewmodels.albumViewModel
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import kotlinx.serialization.KSerializer
import platform.Foundation.writeToFile
import platform.posix.pthread_self
import platform.posix.pthread_t
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

actual fun createSftpServer(
    serverName: String,
    serverId: String,
    userName: String,
    port: Int,
    ip: String,
    password: String,
    passwordIv: String?,
    path: String,
): SftpServer = IosSftpServer(
    serverName = serverName,
    serverId = serverId,
    userName = userName,
    port = port,
    ip = ip,
    password = password,
    passwordIv = passwordIv,
    path = path,
)

actual fun sftpServerImplSerializer(): KSerializer<out SftpServer> = IosSftpServer.serializer()

@kotlinx.serialization.Serializable
class IosSftpServer : SftpServer {
    constructor(
        serverName: String = "新建: ${Random.nextLong(0, Long.MAX_VALUE)}",
        serverId: String = "",
        userName: String = "",
        port: Int = 22,
        ip: String = "localhost",
        password: String = "",
        passwordIv: String? = null,
        path: String = "/",
    ) : super(serverName, serverId, userName, port, ip, password, passwordIv, path)


    inner class SessionConnector {

        val viewModel = albumViewModel()
        val logger: (String, String) -> Unit =
            { tag, msg -> viewModel.sendMessage("[$tag]: $msg"); logD(tag) { msg } }

        @OptIn(ExperimentalForeignApi::class)
        fun newSession(): NMSSHSession? {
            val newSession = runCatching {
                logger("SessionConnector", "开始连接 SFTP $userName@$ip:$port")
                val created =
                    NMSSHSession.connectToHost(ip, port = port.toLong(), withUsername = userName)
                if (!created.connected) {
                    logger(
                        "SessionConnector",
                        "session连接失败 ${created.lastError?.localizedDescription ?: ""}"
                    )
                    return null
                }
                val decryptedPassword = runCatching {
                    Base64Utils.decrypt(password)
                }.getOrElse {
                    password
                }
                if (!created.authenticateByPassword(decryptedPassword)) {
                    val error = created.lastError?.localizedDescription ?: ""
                    created.disconnect()
                    logger("SessionConnector", "密码认证失败 $error")
                    return null
                }
                created
            }.getOrElse {
                logger("SessionConnector", "session创建失败 $it")
                null
            }
//            logger("SessionConnector", "session创建成功")
            return newSession
        }


        @OptIn(ExperimentalForeignApi::class)
        var session: ResourcePool<pthread_t, NMSSHSession?> = ResourcePool(
            capacity = 10,
            onRelease = { threadId, session ->
//                logger(
//                    "SessionConnector",
//                    "开始回收: thread=$threadId"
//                )
                // 不能回收 一回收就各种连接出错
//                if (session.checkAlive()) {
//                    session.disconnect()
//                }
            })

        @OptIn(ExperimentalForeignApi::class, ExperimentalContracts::class)
        suspend inline fun <T> use(block: (NMSSHSession?) -> T): T {
            contract {
                callsInPlace(block, InvocationKind.AT_MOST_ONCE)
            }
            val threadId = pthread_self() ?: return block(null)
            return session.withPermit(
                threadId,
                creator = {
//                    logger(
//                        "SessionConnector",
//                        "开始创建: thread=$threadId"
//                    )
                    newSession()
                }) { cur ->
                var ret = cur
                repeat(2) {
                    if (ret.checkAlive()) {
                        return@repeat
                    } else {
//                        logger("SessionConnector", "threadId=$threadId, retry")
//                        ret?.disconnect()
                        ret = newSession()
                    }
                }
                block(ret) to ret
            }
        }

//        @OptIn(ExperimentalForeignApi::class)
//        val session = RefMutexMap<pthread_t, NMSSHSession?>()
//
//        @OptIn(ExperimentalForeignApi::class, ExperimentalContracts::class)
//        suspend inline fun <T> use(block: (NMSSHSession?) -> T): T {
//            contract {
//                callsInPlace(block, InvocationKind.AT_MOST_ONCE)
//            }
//            val threadId = pthread_self() ?: return block(null)
//            return session.withPermit(threadId, creator = { logger("SessionConnector", "开始创建: thread=$threadId"); newSession() }) { cur->
//                var ret = cur
//                repeat(2) {
//                    if (ret.checkAlive()) {
//                        return@repeat
//                    } else {
//                        logger("SessionConnector", "threadId=$threadId, retry")
////                        ret?.disconnect()
//                        ret = newSession()
//                    }
//                }
//                block(ret) to ret
//            }
//        }

//        @OptIn(ExperimentalForeignApi::class)
//        private val sessionPool = arrayListOf<NMSSHSession>()

//        @OptIn(ExperimentalForeignApi::class)
//        fun newRef(): ArcAutoReleaseReference<NMSSHSession?> {
//            return ArcAutoReleaseReference(
//                onRelease = {
//                    it?.let { sessionPool.add(it) }
//                    logger("SessionConnector", "session release")
//                },
//                creator = {
//                    logger("SessionConnector", "newSession")
//                    sessionPool.removeLastOrNull() ?: newSession()
//                }
//            )
//        }

        @OptIn(ExperimentalForeignApi::class, ExperimentalContracts::class)
        fun NMSSHSession?.checkAlive(): Boolean {
            contract {
                returns(true) implies (this@checkAlive != null)
            }
            return this != null && this.connected && this.authorized && this.sftp.let { it.connected || it.connect() }
        }
    }

    private val connector by lazy { SessionConnector() }

    @OptIn(ExperimentalForeignApi::class)
    override suspend fun importFiles(viewModel: AlbumViewModel, album: Album) {
        withContext(Dispatchers.IO) {
            connector.use { activeSession ->
                activeSession ?: return@withContext
                val albumId = album.albumId ?: return@withContext
                val pathSet = DataBase.dbImpl.getAlbumItemDao()
                    .getAllAlbumItemWithExtra(albumId)
                    .map { it.fileInfo.filePath }
                    .toSet()

                runCatching {
                    val fileInfoList = mutableListOf<Pair<FileInfo, AlbumItem>>()
                    traverseEntry(activeSession, viewModel, pathSet, path, album, fileInfoList)
                    viewModel.sendMessage("正在写入数据库")
                    viewModel.importFiles(album, fileInfoList, this@IosSftpServer)
                }.getOrElse {
                    viewModel.sendMessage("导入失败 $it")
                }
            }
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private suspend fun traverseEntry(
        activeSession: NMSSHSession,
        viewModel: AlbumViewModel,
        pathSet: Set<String>,
        root: String,
        album: Album,
        fileInfoList: MutableList<Pair<FileInfo, AlbumItem>>,
    ) {
        val entries = activeSession.sftp.contentsOfDirectoryAtPath(root) ?: return
        for (item in entries) {
            val entry = item as? NMSFTPFile ?: continue
            val filename = entry.filename
            if (filename == "." || filename == ".." || isComposeDemoMetadata(
                    root,
                    entry.filename
                )
            ) {
                continue
            }
            viewModel.sendMessage("导入: $filename: $root")
            val entryPath = joinRemotePath(root, filename)
            if (entry.isDirectory) {
                traverseEntry(activeSession, viewModel, pathSet, entryPath, album, fileInfoList)
            } else {
                readFile(viewModel, pathSet, root, entry.filename, album, fileInfoList)
            }
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private suspend fun readFile(
        viewModel: AlbumViewModel,
        pathSet: Set<String>,
        root: String,
        entry: String,
        album: Album,
        fileInfoList: MutableList<Pair<FileInfo, AlbumItem>>?,
    ): Pair<FileInfo, AlbumItem>? {
        val uri = RemoteUriUtils.fromSftpEntry(this, root, entry)
        if (uri.isHidden() || pathSet.contains(uri.path())) {
            return null
        }

        val type = uri.mediaType()
        val fileName = uri.fileName() ?: ""
        val (fileStorageId, _) = FileStorageUtils.getStorage(type).asyncStore(uri)
        val (width, height) = -1 to -1 //FileStorageUtils.getFileIntrinsicSize(uri, type)
        val fileInfo = FileInfo(
            storageId = fileStorageId,
            fileType = type,
            filePath = uri.path(),
            intrinsicWidth = width,
            intrinsicHeight = height,
            extension = uri.extension(),
        )
        val albumItem =
            AlbumItem(itemName = fileName, albumId = album.albumId ?: DataBase.INVALID_ID)
        viewModel.sendMessage("正在导入: $fileName")
        return (fileInfo to albumItem).also {
            fileInfoList?.add(it)
        }
    }

    override fun getInitializedCipher(): AuthParams = AuthParams()

    override fun onUpdateAuthSuccess(authResult: AuthSuccess) {
        val encodedPassword = Base64Utils.encrypt(this.password)
        this.password = encodedPassword
        this.passwordIv = ""
    }

    override fun onAddSftpServerAuthSuccess(authResult: AuthSuccess) {
        val encodedPassword = Base64Utils.encrypt(this.password)
        this.password = encodedPassword
        this.passwordIv = ""
    }


    override fun getDecryptCipher(server: SftpServer): AuthParams = AuthParams()

    @OptIn(ExperimentalForeignApi::class)
    override suspend fun deleteFiles(files: List<RemoteSftpFile>) {
        withContext(Dispatchers.IO) {
            connector.use { activeSession ->
                files.forEach { file ->
                    activeSession ?: return@use
                    runCatching {
                        activeSession.sftp.removeFileAtPath(file.path())
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    suspend fun downloadFile(path: String, localPath: String): Boolean =
        withContext(Dispatchers.IO) {
            connector.use { activeSession ->
                runCatching { activeSession?.sftp?.contentsAtPath(path) }
                    .getOrNull()
                    ?.writeToFile(localPath, atomically = true)
                    ?: false
            }
        }

    @OptIn(ExperimentalForeignApi::class, ExperimentalTime::class)
    override suspend fun uploadFileAndStore(
        album: Album,
        albumViewModel: AlbumViewModel,
        albumItem: AlbumItem,
        labelInfoList: List<LabelInfo>,
        webSnapshot: ImageBitmap?,
        uri: MultiplatformFile,
        onResult: suspend (success: Boolean, errMsg: String?) -> Unit
    ) {
        connector.use { activeSession ->
            if (activeSession == null) {
                onResult(false, "connection 创建失败")
                return
            }
            val uploadedFileList = uploadFileInner(
                activeSession = activeSession,
                album = album,
                albumViewModel = albumViewModel,
                fileUploadInfoList = listOf(
                    FileUploadInfo(
                        labelInfoList,
                        webSnapshot,
                        albumItem,
                        uri
                    )
                ),
                onResult = onResult,
            )
            val uploadedFile = uploadedFileList.firstOrNull() ?: return
            try {
                albumViewModel.importFile(
                    album,
                    uploadedFile.first,
                    uploadedFile.second,
                    uploadedFile.third
                )
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, "写入数据库失败: $e")
            }
        }
    }

    @OptIn(ExperimentalForeignApi::class, ExperimentalTime::class)
    override suspend fun uploadFileListAndStore(
        album: Album,
        albumViewModel: AlbumViewModel,
        albumItem: MutableList<Triple<MultiplatformFile, FileInfo, AlbumItem>>,
        onResult: suspend (success: Boolean, errMsg: String?) -> Unit
    ) {
        connector.use { activeSession ->
            if (activeSession == null) {
                onResult(false, "connection 创建失败")
                return
            }
            try {
                val uploadedFileList = uploadFileInner(
                    activeSession = activeSession,
                    album = album,
                    albumViewModel = albumViewModel,
                    fileUploadInfoList = albumItem.map { (uri, _, albumItem) ->
                        FileUploadInfo(listOf(), null, albumItem, uri)
                    },
                    onResult = { _, _ -> },
                )
                albumViewModel.importFileList(album, uploadedFileList)
                if (uploadedFileList.size == albumItem.size) {
                    onResult(true, null)
                } else {
                    onResult(false, "部分文件上传失败")
                }
            } catch (e: Exception) {
                onResult(false, "写入数据库失败: $e")
            }
        }
    }

    data class FileUploadInfo(
        val labelInfoList: List<LabelInfo>,
        val webSnapshot: ImageBitmap?,
        val albumItem: AlbumItem,
        val uri: MultiplatformFile,
    )

    @OptIn(ExperimentalForeignApi::class, ExperimentalTime::class)
    private suspend fun uploadFileInner(
        activeSession: NMSSHSession,
        album: Album,
        albumViewModel: AlbumViewModel,
        fileUploadInfoList: List<FileUploadInfo>,
        onResult: suspend (success: Boolean, errMsg: String?) -> Unit,
    ): List<Triple<FileInfo, AlbumItem, List<LabelInfo>>> {
        ensureSftpDir(activeSession, path)
        val progressUpdater = ProgressUpdater.createProgressUpdater(
            albumViewModel,
            fileUploadInfoList.size
        ) { progressStr -> "上传中: $progressStr" }
        return fileUploadInfoList.mapIndexedNotNull { index, fileUploadInfo ->
            val (labelInfoList, webSnapshot, albumItem, uri) = fileUploadInfo
            if (uri is RemoteSftpFile) {
                onResult(false, "文件: ${uri.path()}已经是RemoteFile了")
                return@mapIndexedNotNull null
            }

            val fileName = fileNameAddSuffix(
                albumItem.itemName,
                "_${Clock.System.now().toEpochMilliseconds()}_${albumItem.hashCode()}"
            )
            val targetFile = joinRemotePath(this.path, fileName)
            val uploadSuccess = runCatching {
                if (activeSession.sftp.fileExistsAtPath(targetFile)) {
                    onResult(false, "文件名冲突")
                    return@runCatching false
                }
                val writeSuccess =
                    activeSession.sftp.writeFileAtPath(uri.path(), targetFile) { progressNS ->
                        val progress = progressNS.toLong()
                        progressUpdater(progress, index)
                        true
                    }
                if (!writeSuccess) {
                    onResult(false, "文件上传失败")
                    return@runCatching false
                }
                true
            }.getOrElse { e ->
                onResult(false, "文件拷贝发生错误: ${e.message}")
                false
            }

            withContext(Dispatchers.Main) {
                uri.onStoreFinish()
            }
            if (!uploadSuccess) {
                return@mapIndexedNotNull null
            }

            val fileInfo = readFile(albumViewModel, setOf(), path, fileName, album, null)
            if (fileInfo == null) {
                onResult(false, "文件创建失败: readFile")
                return@mapIndexedNotNull null
            }
            albumItem.wire(fileInfo.second) { that ->
                this.itemName = that.itemName
            }
            BitMapCachePool.saveThumbnail(fileInfo.first) { webSnapshot }
            Triple(fileInfo.first, albumItem, labelInfoList)
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    override suspend fun readMetadata(viewModel: AlbumViewModel): String {
        connector.use { activeSession ->
            activeSession ?: return ""
            val metadataPath = metadataStorePath()
            val metadataFileName = metadataFilename()
//        if (!ensureSftpDir(activeSession, metadataPath)) {
//            viewModel.sendMessage("readMetadata: 目录创建失败")
//            return ""
//        }
            ensureSftpDir(activeSession, metadataPath)
            val targetFile = joinRemotePath(metadataPath, metadataFileName)
            val metadataExist = activeSession.sftp.fileExistsAtPath(targetFile)
            if (metadataExist) {
                val metadataFileContent = runCatching {
                    val progressUpdater = ProgressUpdater.createProgressUpdater(
                        viewModel,
                        1
                    ) { progressStr -> "正在下载: $metadataFileName $progressStr" }
                    val metadataFileContent =
                        activeSession.sftp.contentsAtPath(targetFile) { progressNS, progressNS1 ->
                            val progress = progressNS.toLong()
                            progressUpdater(progress, 0)
                            true
                        }?.let {
                            it.bytes?.readBytes(it.length.toInt())?.decodeToString()
                        }
                    metadataFileContent
                }.onFailure {
                    viewModel.sendMessage("下载$metadataFileName 失败: $it")
                }.getOrDefault(null)
                return metadataFileContent ?: ""
            }
            return ""
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    override suspend fun writeMetadata(viewModel: AlbumViewModel, shareFilePath: Path): Boolean {
        connector.use { activeSession ->
            activeSession ?: return false

            val metadataPath = metadataStorePath()
            val metadataFileName = metadataFilename()
            val targetFile = joinRemotePath(metadataPath, metadataFileName)
//        if (!ensureSftpDir(activeSession, metadataPath)) {
//            viewModel.sendMessage("上传$metadataFileName 失败，远程目录创建失败")
//            return false
//        }
            ensureSftpDir(activeSession, metadataPath)
            val progressUpdater = ProgressUpdater.createProgressUpdater(
                viewModel,
                1
            ) { progressStr -> "正在上传: $metadataFileName $progressStr" }
            val success = runCatching {
                val success = activeSession.sftp.writeFileAtPath(
                    shareFilePath.toString(),
                    targetFile
                ) { progressNS ->
                    val progress = progressNS.toLong()
                    progressUpdater.invoke(progress, 0)
                    true
                }
                if (!success) {
                    viewModel.sendMessage("上传$metadataFileName 失败: 未知原因")
                }
                success
            }.onFailure {
                viewModel.sendMessage("上传$metadataFileName 失败: $it")
            }.getOrDefault(false)
//        activeSession.disconnect()
            return success
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
fun ensureSftpDir(sftp: NMSSHSession, remoteDir: String): Boolean {
    if (remoteDir.isEmpty()) return true
    if (sftp.sftp.fileExistsAtPath(remoteDir)) {
//        logD("ensureSftpDir") {
//            "remoteDir=$remoteDir, fileExistsAtPath=true"
//        }
        return true
    }
    val lastSlashIndex = remoteDir.lastIndexOf('/')
    if (lastSlashIndex <= 0) {
        return sftp.sftp.createDirectoryAtPath(remoteDir).also {
//            logD("ensureSftpDir") {
//                "remoteDir=$remoteDir, createDir=$it"
//            }
        }
    }
    val parentDir = remoteDir.substring(0, lastSlashIndex)
    if (!ensureSftpDir(sftp, parentDir)) {
        return false
    }
    return sftp.sftp.createDirectoryAtPath(remoteDir).also {
//        logD("ensureSftpDir") {
//            "remoteDir=$remoteDir, createDir=$it"
//        }
    }
}
