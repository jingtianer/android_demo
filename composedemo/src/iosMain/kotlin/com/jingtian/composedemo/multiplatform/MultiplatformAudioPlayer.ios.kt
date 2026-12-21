package com.jingtian.composedemo.multiplatform

import androidx.compose.runtime.LongState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.io.RawSource

actual class MultiplatformAudioPlayer {
    actual val state: StateFlow<PlayState>
        get() = TODO("Not yet implemented")
    actual val positionMs: LongState
        get() = TODO("Not yet implemented")
    actual val durationMs: LongState
        get() = TODO("Not yet implemented")

    actual fun setSource(pathOrUrl: String) {
    }

    actual fun play() {
    }

    actual fun pause() {
    }

    actual fun seekTo(ms: Long) {
    }

    actual fun release() {
    }

}

actual fun newMultiplatformAudioPlayer(): MultiplatformAudioPlayer {
    TODO("Not yet implemented")
}