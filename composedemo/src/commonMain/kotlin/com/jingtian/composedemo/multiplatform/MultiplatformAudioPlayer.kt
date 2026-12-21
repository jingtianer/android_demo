package com.jingtian.composedemo.multiplatform
import androidx.compose.runtime.LongState
import androidx.compose.runtime.State
import kotlinx.coroutines.flow.StateFlow
import kotlinx.io.RawSink
import kotlinx.io.RawSource

sealed interface PlayState {
    object Idle : PlayState
    object Preparing : PlayState
    object Playing : PlayState
    object Paused : PlayState
    data class Completed(val ms: Long) : PlayState
    data class Error(val msg: String) : PlayState
}

expect class MultiplatformAudioPlayer {
    val state: StateFlow<PlayState>
    val positionMs: LongState
    val durationMs: LongState

    fun setSource(pathOrUrl: String)
    fun play()
    fun pause()
    fun seekTo(ms: Long)
    fun release()
    suspend fun startCollectPosition()
}

expect fun newMultiplatformAudioPlayer(): MultiplatformAudioPlayer