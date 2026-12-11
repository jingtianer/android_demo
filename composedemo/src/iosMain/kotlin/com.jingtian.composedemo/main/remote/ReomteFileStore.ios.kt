package com.jingtian.composedemo.main.remote

import com.jingtian.composedemo.multiplatform.logD
import com.jingtian.composedemo.utils.CoroutineUtils
import com.jingtian.composedemo.utils.concurrency.RefMutexSet
import com.jingtian.composedemo.utils.ensureDir
import com.jingtian.composedemo.utils.ensureFileAndParentExists
import com.jingtian.composedemo.utils.ensureNotExist
import com.jingtian.composedemo.utils.exists
import com.jingtian.composedemo.utils.getFileCacheStorageRootDir
import com.jingtian.composedemo.utils.isFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

class RemoteFileStore(serverType: ServerType) {
    private val storageRoot = Path(getFileCacheStorageRootDir(), "remote/filestore/server_${serverType.type}")
    private val locks = RefMutexSet<String>()

    init {
        storageRoot.ensureDir()
    }

    suspend fun loadFile(originUri: Uri, server: SftpServer): Path {
        val iosServer = server as? IosSftpServer ?: return get(originUri).apply { ensureFileAndParentExists() }
        return withContext(Dispatchers.IO) {
            val realFile = get(originUri)
            val tmpFile = getTmp(originUri)
            locks.withPermit(originUri.raw) {
                if (realFile.exists() && realFile.isFile && fileSize(realFile) > 0L && !tmpFile.exists()) {
                    return@withPermit realFile
                }
                tmpFile.ensureFileAndParentExists()
                logD("SessionConnector") {
                    "开始下载: ${originUri.path}"
                }
                val downloadSuccess = iosServer.downloadFile(originUri.path, tmpFile.toString())
                logD("SessionConnector") {
                    "开始完成: downloadSuccess=$downloadSuccess, ${originUri.path}"
                }
                if (!downloadSuccess) {
                    return@withPermit tmpFile
                }
                realFile.ensureNotExist()
                SystemFileSystem.atomicMove(tmpFile, realFile)
                realFile
            }
        }
    }

    fun delete(originUri: Uri) {
        CoroutineUtils.runIOTask({
            locks.withPermit(originUri.raw) {
                get(originUri).ensureNotExist()
                getTmp(originUri).ensureNotExist()
            }
        })
    }

    fun get(originUri: Uri): Path {
        val fileName = originUri.lastPathSegment
        val path = originUri.path
        return Path(storageRoot, "${filePathHashCode(fileName, path)}_$fileName")
    }

    private fun getTmp(originUri: Uri): Path {
        val fileName = originUri.lastPathSegment
        val path = originUri.path
        return Path(storageRoot, "tmp_${filePathHashCode(fileName, path)}_$fileName")
    }

    private fun fileSize(path: Path): Long {
        return SystemFileSystem.metadataOrNull(path)?.size ?: 0L
    }

    private fun filePathHashCode(fileName: String, path: String): Long {
        var result = 17L
        result = 31L * result + path.hashCode()
        result = 31L * result + fileName.hashCode()
        return result
    }
}