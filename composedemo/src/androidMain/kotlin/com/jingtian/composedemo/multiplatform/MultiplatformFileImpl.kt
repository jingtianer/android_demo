package com.jingtian.composedemo.multiplatform

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.jingtian.composedemo.BuildKonfig
import com.jingtian.composedemo.base.app
import com.jingtian.composedemo.dao.AutoIncreaseIdAllocator
import com.jingtian.composedemo.dao.model.FileType
import com.jingtian.composedemo.utils.BitMapCachePool
import com.jingtian.composedemo.utils.SerializationUtils.toInputStream
import com.jingtian.composedemo.utils.concurrency.RefMutexSet
import com.jingtian.composedemo.utils.ensureDir
import com.jingtian.composedemo.utils.exists
import com.jingtian.composedemo.utils.getFileCacheStorageRootDir
import com.jingtian.composedemo.utils.uriToImageBitmap
import kotlinx.io.Buffer
import kotlinx.io.RawSource
import kotlinx.io.asInputStream
import kotlinx.io.asSource
import kotlinx.io.buffered
import kotlinx.io.files.Path
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Paths
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.utils.toKotlinxPath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream

open class MultiplatformFileImpl(private val uri: Uri, val canDelete: Boolean = false) : MultiplatformFile {
    companion object {
        private fun getFileNameFromUri(uri: Uri): String? {
            runCatching {
                // 方案1：直接通过ContentResolver查询DISPLAY_NAME
                val projection = arrayOf(MediaStore.MediaColumns.DISPLAY_NAME)
                val cursor: Cursor? = app.contentResolver.query(uri, projection, null, null, null)

                cursor?.use {
                    if (it.moveToFirst()) {
                        val nameIndex = it.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                        if (nameIndex != -1) {
                            return it.getString(nameIndex)
                        }
                    }
                }
            }

            // 方案2：如果上面的方式失败，尝试从Uri路径中提取
            return runCatching {
                when {
                    // 处理DocumentProvider
                    DocumentsContract.isDocumentUri(app, uri) -> {
                        val docId = DocumentsContract.getDocumentId(uri)
                        val split = docId.split(":")
                        if (split.size >= 2) split[1] else null
                    }
                    // 处理普通Uri
                    else -> uri.lastPathSegment
                }
            }.getOrNull()
        }

        /**
         * 从Content URI获取文件真实路径（适配媒体文件）
         */
        private fun getRealPathFromContentUri(context: Context, uri: Uri): String? {
            val projection = arrayOf(MediaStore.Images.Media.DATA)
            var cursor: Cursor? = null
            try {
                cursor = context.contentResolver.query(uri, projection, null, null, null)
                if (cursor != null && cursor.moveToFirst()) {
                    val columnIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
                    return cursor.getString(columnIndex)
                }
            } catch (e: java.lang.Exception) {
            } finally {
                cursor?.close()
            }
            return null
        }

        private fun Uri.isHidden(): Boolean {
            val file = safeToFile()
            if (file != null) {
                return file.let { it.exists() && it.isHidden }
            }
            val filePath = getRealPathFromContentUri(app, this)
            if (filePath != null) {
                return File(filePath).let { it.exists() && it.isHidden }
            }

            val fileName = getFileNameFromUri(this)
            if (fileName != null && fileName.startsWith(".")) {
                return true
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    val path: java.nio.file.Path = Paths.get(this.path)
                    return Files.isHidden(path)
                } catch (e: FileNotFoundException) {
                } catch (e: IOException) {
                }
            }
            return false
        }

        private fun getMediaType(uri: Uri): FileType {
            // 方式1：通过ContentResolver获取MIME类型（推荐，最可靠）
            val contentResolver: ContentResolver = app.contentResolver
            val mimeType = contentResolver.getType(uri)
            return when {
                // 判断是否为图片
                mimeType?.startsWith("image/") == true -> FileType.IMAGE
                // 判断是否为视频
                mimeType?.startsWith("video/") == true -> FileType.VIDEO
                mimeType?.startsWith("audio/") == true -> FileType.AUDIO
                mimeType?.startsWith("text/html") == true -> FileType.HTML
                // 方式2：兜底方案（通过文件扩展名判断，防止ContentResolver获取失败）
                else -> {
                    val extension = MimeTypeMap.getFileExtensionFromUrl(uri.toString())
                    val fallbackMimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
                    when {
                        fallbackMimeType?.startsWith("image/") == true -> FileType.IMAGE
                        fallbackMimeType?.startsWith("video/") == true -> FileType.VIDEO
                        fallbackMimeType?.startsWith("audio/") == true -> FileType.AUDIO
                        fallbackMimeType?.startsWith("text/html") == true -> FileType.HTML
                        else -> when {
                            extension.equals("jfif") -> FileType.IMAGE // 二进制先按照图片处理
                            else -> FileType.RegularFile
                        }
                    }
                }
            }
        }

        fun getMediaTypeByExtension(extension: String): FileType {
            val fallbackMimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
            return when {
                fallbackMimeType?.startsWith("image/") == true -> FileType.IMAGE
                fallbackMimeType?.startsWith("video/") == true -> FileType.VIDEO
                fallbackMimeType?.startsWith("audio/") == true -> FileType.AUDIO
                fallbackMimeType?.startsWith("text/html") == true -> FileType.HTML
                else -> when {
                    extension.equals("jfif") -> FileType.IMAGE // 二进制先按照图片处理
                    else -> FileType.RegularFile
                }
            }
        }

        @JvmStatic
        protected fun getVideoThumbnail(videoUri: Uri): Bitmap? {
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(app, videoUri)
                // 获取第一帧作为封面
                retriever.frameAtTime.toImmutable()
            } catch (e: Exception) {
                e.printStackTrace()
                null
            } finally {
                try {
                    retriever.release()
                } catch (e: Exception) {
                }
            }
        }

        @JvmStatic
        protected fun getAudioThumbnail(uri: Uri): Bitmap? {
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(app, uri)
                val coverBytes = retriever.embeddedPicture
                coverBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }.toImmutable()
            } catch (e: Exception) {
                e.printStackTrace()
                null
            } finally {
                retriever.release()
            }
        }

        @JvmStatic
        protected fun getImageRatio(uri: Uri): Pair<Int, Int> {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true // 只获取尺寸，不加载像素
            }
            val (width, height) =  app.contentResolver.openInputStream(uri)?.use { `is`->
                // 第一步：仅解码边界，获取图片原始宽高
                BitmapFactory.decodeStream(`is`, null, options)
                options.outWidth to options.outHeight
            } ?: (-1 to -1)
            return width to height
        }

        private fun Uri.safeToFile(): File? {
            return if ("file".equals(scheme, ignoreCase = true)) {
                path?.let { File(it) }
            } else {
                null
            }
        }
    }

    open suspend fun getUri(): Uri = uri

    private val fileName: String? by lazy {
        getFileNameFromUri(uri)
    }

    override suspend fun fileName(): String? {
        return fileName
    }

    private val isHidden: Boolean by lazy {
        uri.isHidden()
    }

    override suspend fun isHidden(): Boolean {
        return isHidden
    }

    private val mediaType: FileType by lazy {
        getMediaType(uri)
    }

    override suspend fun mediaType(): FileType {
        return mediaType
    }

    private val inputStream: RawSource?
        get() {
            val isr = app.contentResolver.openInputStream(uri) ?: return null
            return InputStreamRawSource(isr)
        }

    override suspend fun inputStream(): RawSource? {
        return inputStream
    }

    override suspend fun fileStoreInputStream(): RawSource? {
        return inputStream
    }

    private val videoThumbnail: ImageBitmap?
        get() = getVideoThumbnail(uri)?.asImageBitmap()

    override suspend fun imageThumbnail(scaleFactor: Int): ImageBitmap? {
        return inputStream()?.let {
            uriToImageBitmap(it, scaleFactor)
        }
    }

    override suspend fun videoThumbnail(): ImageBitmap? {
        return videoThumbnail
    }

    private val audioThumbnail: ImageBitmap?
        get() = getAudioThumbnail(uri)?.asImageBitmap()

    override suspend fun audioThumbnail(): ImageBitmap? {
        return audioThumbnail
    }

    private val imageRatio: Pair<Int, Int> by lazy {
        getImageRatio(uri)
    }

    override suspend fun imageRatio(): Pair<Int, Int> {
        return imageRatio
    }

    private val file: kotlinx.io.files.Path?
        get() = uri.safeToFile()?.absolutePath?.let { Path(it) }

    override suspend fun file(): Path? {
        return file
    }

    private val extension: String by lazy {
        fileName?.let { fileName->
            val index = (fileName.lastIndexOf(".") + 1).takeIf { it >= 0 && it < fileName.length } ?: return@let ""
            fileName.substring(index)
        } ?: ""
    }

    override suspend fun extension(): String {
        return extension
    }

    private val path: String
        get() = fileName ?: "/"

    override suspend fun path(): String {
        return path
    }

    override suspend fun platformFile(): io.github.vinceglb.filekit.PlatformFile? {
        return io.github.vinceglb.filekit.PlatformFile(uri.toString())
    }

    override suspend fun isSameFile(other: MultiplatformFile): Boolean {
        if (other is MultiplatformFileImpl) {
            return uri == other.uri
        }
        return super.isSameFile(other)
    }

    override suspend fun onDelete() {
        if (canDelete) {
            uri.safeToFile()?.let {
                it.delete()
            }
        }
        AndroidUriCacheUtils.delete(uri)
    }

    private suspend fun copyToTmp(): Path {
        return AndroidUriCacheUtils.get(uri)
    }

    override suspend fun audioPlayUri(): String {
        return MultiplatformFile.defaultAudioPlayUri(file() ?: copyToTmp())
    }

//    override fun toString(): String {
//        return "fileName=$fileName, isHidden=$isHidden, mediaType=$mediaType, extension=$extension, file=$file, uri=$uri"
//    }
}

object AndroidUriCacheUtils {
    private val locks = RefMutexSet<String>()

    private val storageRootDir: Path = Path(getFileCacheStorageRootDir(), "uri-cache")

    init {
        storageRootDir.ensureDir()
    }

    private fun getStorePath(id: Long): File {
        return File(Path(storageRootDir, id.toString()).toString())
    }

    private fun getTmpStorePath(id: Long): File {
        return File(Path(storageRootDir, "tmp_${id}").toString())
    }

    suspend fun delete(uri: Uri) {
        withContext(Dispatchers.IO) {
            val urlString = uri.toString()
            locks.tryWithPermit(urlString) {
                val id = AutoIncreaseIdAllocator.get(urlString)
                getStorePath(id).delete()
                getTmpStorePath(id).delete()
            }
        }
    }

    suspend fun get(uri: Uri): Path {
        val urlString = uri.toString()
        return withContext(Dispatchers.IO) {
            locks.withPermit(urlString) {
                val id = AutoIncreaseIdAllocator.get(urlString)
                val storagePath = getStorePath(id)
                val tmpStoragePath = getStorePath(id)
                if (storagePath.exists() && storagePath.length() > 0 && !tmpStoragePath.exists()) {
                    return@withPermit storagePath.toKotlinxPath()
                }
                app.contentResolver.openInputStream(uri)?.buffered()?.use { `is`->
                    FileOutputStream(tmpStoragePath).use {  os->
                        `is`.copyTo(os)
                        os.flush()
                    }
                }
                tmpStoragePath.renameTo(storagePath)
                return@withPermit storagePath.toKotlinxPath()
            }
        }
    }
}

private class InputStreamRawSource(
    private val input: InputStream
) : RawSource {

    override fun readAtMostTo(sink: Buffer, byteCount: Long): Long {
        require(byteCount >= 0) { "byteCount < 0: $byteCount" }
        if (byteCount == 0L) return 0L

        val toRead = byteCount.coerceAtMost(DEFAULT_BUFFER_SIZE.toLong()).toInt()
        val buffer = ByteArray(toRead)
        val read = input.read(buffer)
        if (read == -1) return -1L

        sink.write(buffer, 0, read)
        return read.toLong()
    }

    override fun close() {
        input.close()
    }

    companion object {
        private const val DEFAULT_BUFFER_SIZE = 8 * 1024
    }
}

fun Bitmap?.toImmutable(): Bitmap? {
    return if (this != null && this.isMutable) {
        return this.copy(this.config ?: Bitmap.Config.ARGB_8888, false)
    } else {
        this
    }
}
