package com.jingtian.composedemo.multiplatform

import androidx.compose.runtime.LongState
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.mutableLongStateOf
import com.jingtian.composedemo.multiplatform.PlayState
import kotlinx.cinterop.BetaInteropApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioFile
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioTime
import platform.AVFAudio.AVAudioFormat
import platform.Foundation.NSURL
import platform.Foundation.NSFileManager
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.value
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.refTo

// 假设 PlayState 是 common 里定义的，和 Android 保持一致
// sealed class PlayState {
//     object Idle : PlayState()
//     object Preparing : PlayState()
//     object Playing : PlayState()
//     object Paused : PlayState()
//     data class Completed(val positionMs: Long) : PlayState()
//     data class Error(val message: String) : PlayState()
// }

actual class MultiplatformAudioPlayer {
    private val _state = MutableStateFlow<PlayState>(PlayState.Idle)
    private val _positionMs = mutableLongStateOf(-1L)
    private var _durationMs = mutableLongStateOf(-1L)
    private var pendingPlaying = false

    actual val state: StateFlow<PlayState> = _state
    actual val positionMs: LongState = _positionMs
    actual val durationMs: LongState = _durationMs

    private val engine = AVAudioEngine()
    private val playerNode = AVAudioPlayerNode()
    private var audioFile: AVAudioFile? = null
    private var fileSampleRate: Double = 0.0
    private var totalFrames: Long = 0L
    private var currentStartFrame: Long = 0L

    init {
        engine.attachNode(playerNode)
        engine.connect(playerNode, engine.outputNode, null)
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun startEngineIfNeeded(): Boolean {
        if (engine.running) return true
        return memScoped {
            val errorVar = alloc<ObjCObjectVar<platform.Foundation.NSError?>>()
            val errorPtr: CPointer<ObjCObjectVar<platform.Foundation.NSError?>> = errorVar.ptr
            val ok = engine.startAndReturnError(errorPtr)
            if (!ok) {
                val err = errorVar.value
                _state.value = PlayState.Error(err?.localizedDescription ?: "engine start failed")
            }
            ok
        }
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    actual fun setSource(pathOrUrl: String) {
        _durationMs.longValue = -1
        audioFile = null
        totalFrames = 0L
        currentStartFrame = 0L
        _state.value = PlayState.Preparing

        val url: NSURL = if (pathOrUrl.startsWith("http")) {
            // 这里是本地文件分支；网络 URL 要改用 AVPlayer，这个实现不支持网络流
            _state.value = PlayState.Error("network url not supported by AVAudioPlayerNode variant")
            return
        } else if (pathOrUrl.startsWith("file://")) {
            NSURL.URLWithString(pathOrUrl) ?: return
        } else {
            NSURL.fileURLWithPath(pathOrUrl)
        }

        val file = memScoped {
            val errorVar = alloc<ObjCObjectVar<platform.Foundation.NSError?>>()
            val file = AVAudioFile(forReading = url, error = errorVar.ptr)
            if (errorVar.value != null) {
                val err = errorVar.value
                _state.value = PlayState.Error(err?.localizedDescription ?: "open audio file failed")
                pendingPlaying = false
                return
            }
            file
        }
        audioFile = file
        val format = file.processingFormat
        fileSampleRate = format.sampleRate
        totalFrames = file.length
        val durationSec = totalFrames.toDouble() / fileSampleRate
        _durationMs.longValue = (durationSec * 1000.0).toLong()

        if (pendingPlaying) {
            play()
        } else {
            _state.value = PlayState.Paused
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    actual fun play() {
        val file = audioFile ?: run {
            pendingPlaying = true
            return
        }
        if (!startEngineIfNeeded()) return

        if (playerNode.isPlaying()) {
            return
        }

        // 从 currentStartFrame 继续播放
        val frameCount = totalFrames - currentStartFrame
        if (frameCount <= 0) {
            _state.value = PlayState.Completed(_durationMs.longValue)
            pendingPlaying = false
            return
        }

        playerNode.scheduleSegment(
            file = file,
            startingFrame = currentStartFrame.convert(),
            frameCount = frameCount.convert(),
            atTime = null,
            completionCallbackType = 0,
            completionHandler = { callbackType ->
                // 播放完成回调，切回主线程/状态更新
                if (callbackType == 0L) {
                    _state.value = PlayState.Completed(_durationMs.longValue)
                    pendingPlaying = false
                }
            }
        )
        playerNode.play()
        _state.value = PlayState.Playing
        pendingPlaying = false
    }

    actual fun pause() {
        if (!playerNode.isPlaying()) return
        // 记录当前帧位置，用于下次继续
        val nodeTime = playerNode.lastRenderTime ?: return
        val playerTime = playerNode.playerTimeForNodeTime(nodeTime) ?: return
        val sec = playerTime.sampleTime.toDouble() / fileSampleRate
        currentStartFrame = (sec * fileSampleRate).toLong()
        playerNode.pause()
        pendingPlaying = false
        _state.value = PlayState.Paused
    }

    actual fun seekTo(ms: Long) {
        val durMs = _durationMs.longValue
        if (ms < 0 || (durMs > 0 && ms > durMs)) return
        val sec = ms / 1000.0
        currentStartFrame = (sec * fileSampleRate).toLong()
        _positionMs.longValue = ms

        // 如果正在播放，重新 schedule 从新位置开始
        if (playerNode.isPlaying()) {
            playerNode.stop()
            play()
        }
    }

    actual fun release() {
        pendingPlaying = false
        playerNode.stop()
        engine.stop()
        engine.reset()
        audioFile = null
        _state.value = PlayState.Completed(_positionMs.longValue)
        _durationMs.longValue = -1
    }

    actual suspend fun startCollectPosition() {
        while (true) {
            if (playerNode.isPlaying()) {
                val nodeTime = playerNode.lastRenderTime
                if (nodeTime != null) {
                    val playerTime = playerNode.playerTimeForNodeTime(nodeTime)
                    if (playerTime != null) {
                        val sec = playerTime.sampleTime.toDouble() / fileSampleRate
                        _positionMs.longValue = (sec * 1000.0).toLong()
                    }
                }
            } else {
                _positionMs.longValue = -1
            }
            delay(1000L)
        }
    }
}

actual fun newMultiplatformAudioPlayer(): MultiplatformAudioPlayer {
    return MultiplatformAudioPlayer()
}
