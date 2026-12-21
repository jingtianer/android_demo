package com.jingtian.composedemo.multiplatform

import androidx.compose.ui.graphics.ImageBitmap
import com.jingtian.composedemo.dao.model.FileType
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.io.RawSource
import kotlinx.io.Source
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray

interface MultiplatformFile {
    suspend fun fileName(): String?

    suspend fun isHidden(): Boolean

    suspend fun mediaType(): FileType

    suspend fun extension(): String

    suspend fun inputStream(): RawSource?

    suspend fun fileStoreInputStream(): RawSource?

    suspend fun imageThumbnail(scaleFactor: Int): ImageBitmap?

    suspend fun videoThumbnail(): ImageBitmap?

    suspend fun audioThumbnail(): ImageBitmap?

    suspend fun imageRatio(): Pair<Int, Int>

    suspend fun file(): Path?

    suspend fun path(): String

    suspend fun platformFile(): PlatformFile? {
        return PlatformFile(file() ?: Path(path()))
    }

    suspend fun onDelete() {}

    fun onStoreFinish() {}

    companion object {
        suspend fun defaultAudioPlayUri(multiplatformFile: MultiplatformFile): String {
            return defaultAudioPlayUri(multiplatformFile.file() ?: Path(multiplatformFile.path()))
        }

        fun defaultAudioPlayUri(path: Path): String {
            return "file://${SystemFileSystem.resolve(path)}"
        }
    }

    suspend fun audioPlayUri(): String {
        return defaultAudioPlayUri(this)
    }

    suspend fun isSameFile(other: MultiplatformFile): Boolean {
        return this.file() == other.file()
    }
}

/**
 * 将 `RawSource?` 转成一次性使用的 `ByteArray?`，方便和只接受 `InputStream` 的平台 API 交互。
 */
fun RawSource?.readAllBytesOrNull(): ByteArray? {
    val raw = this ?: return null
    raw.use {
        val source: Source = raw.buffered()
        return source.readByteArray()
    }
}

interface IMultiplatformFileFactory {
    fun fromFile(contentRaw: ByteArray, extension: String?): MultiplatformFile?

    fun shareFile(file: Path): MultiplatformFile
}

expect fun getMultiplatformFileFactory() : IMultiplatformFileFactory
