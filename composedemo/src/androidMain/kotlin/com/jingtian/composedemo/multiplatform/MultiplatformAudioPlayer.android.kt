package com.jingtian.composedemo.multiplatform

import androidx.compose.runtime.LongState
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.mutableLongStateOf
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.jingtian.composedemo.base.app
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

actual class MultiplatformAudioPlayer {
    private val _state = MutableStateFlow<PlayState>(PlayState.Idle)
    private val _positionMs = mutableLongStateOf(-1L)
    private var _durationMs = mutableLongStateOf(-1L)
    private var pendingPlaying = false
    actual val state: StateFlow<PlayState> = _state
    actual val positionMs: LongState = _positionMs
    actual val durationMs: LongState = _durationMs

    private val player: ExoPlayer = ExoPlayer.Builder(app).build()

    init {
        player.addListener(object :Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                logD("MultiplatformAudioPlayer") {
                    "[${this.hashCode()}] onEvent: ${player.playbackSuppressionReason}"
                }

                when(player.playbackState) {
                    Player.STATE_BUFFERING -> {
                        _state.value = PlayState.Preparing
                        logD("MultiplatformAudioPlayer") {
                            "[${this.hashCode()}] onEvents: buffering"
                        }
                    }

                    Player.STATE_ENDED -> {
                        _state.value = PlayState.Completed(_durationMs.longValue)
                        pendingPlaying = false
                        logD("MultiplatformAudioPlayer") {
                            "[${this.hashCode()}] onEvents: end"
                        }
                    }

                    Player.STATE_IDLE -> {
                        _state.value = PlayState.Idle
                        _durationMs.longValue = -1
                        logD("MultiplatformAudioPlayer") {
                            "[${this.hashCode()}] onEvents: idle"
                        }
                    }

                    Player.STATE_READY -> {
                        logD("MultiplatformAudioPlayer") {
                            "[${this.hashCode()}] onEvents: ready: pendingPlaying=$pendingPlaying"
                        }
                        _durationMs.longValue = player.duration
                        if (pendingPlaying) {
                            _state.value = PlayState.Playing
                            pendingPlaying = false
                            player.play()
                        } else if (player.isPlaying) {
                            _state.value = PlayState.Playing
                        }
                        _positionMs.longValue = player.currentPosition
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                super.onPlayerError(error)
                _state.value = PlayState.Error(error.message ?: "Unknown")
                pendingPlaying = false
                _durationMs.longValue = -1
                logD("MultiplatformAudioPlayer") {
                    "[${this.hashCode()}] error: ${error.message}"
                }
            }

            override fun onPlayerErrorChanged(error: PlaybackException?) {
                super.onPlayerErrorChanged(error)
                _durationMs.longValue = -1
                if (error == null) {
                    _state.value = PlayState.Idle
                } else {
                    _state.value = PlayState.Error(error.message ?: "Unknown")
                }
                pendingPlaying = false
                logD("MultiplatformAudioPlayer") {
                    "[${this.hashCode()}] onPlayerErrorChanged: ${error?.message}"
                }
            }
        })
    }

    private var lastSource : String? = null

    actual fun setSource(pathOrUrl: String) {
        lastSource = pathOrUrl
        _durationMs.longValue = -1
        player.setMediaItem(MediaItem.fromUri(pathOrUrl))
        player.prepare()
        _state.value = PlayState.Preparing
        logD("MultiplatformAudioPlayer") {
            "[${this.hashCode()}] setSource: $pathOrUrl, pendingPlaying=$pendingPlaying"
        }
        if (pendingPlaying) {
            pendingPlaying = false
            player.play()
        }
    }

    actual fun play() {
        lastSource?.let { lastSource->
            when(state.value) {
                is PlayState.Completed, is PlayState.Error, PlayState.Idle -> {
                    setSource(lastSource)
                }
                else -> {

                }
            }
        }
        player.play()
        if (player.playbackState == Player.STATE_READY) {
            _state.value = PlayState.Playing
            pendingPlaying = false
        } else {
            pendingPlaying = true
        }
        logD("MultiplatformAudioPlayer") {
            "[${this.hashCode()}] play: ready: ${player.playbackState == Player.STATE_READY}"
        }
    }

    actual fun pause() {
        player.pause()
        pendingPlaying = false
        _state.value = PlayState.Paused
        logD("MultiplatformAudioPlayer") {
            "[${this.hashCode()}] pause: ${player.playbackState == Player.STATE_READY}"
        }
    }

    actual fun seekTo(ms: Long) {
        if (ms >= 0 && ms <= player.contentDuration) {

        } else {
            return
        }
        _positionMs.longValue = ms
        player.seekTo(ms)
        logD("MultiplatformAudioPlayer") {
            "[${this.hashCode()}] seekTo: ms=${ms}, ${player.playbackState == Player.STATE_READY}"
        }
    }

    actual fun release() {
        _durationMs.longValue = -1
        pendingPlaying = false
        player.stop()
        _state.value = PlayState.Completed(player.currentPosition)
        player.release()
        logD("MultiplatformAudioPlayer") {
            "[$${this.hashCode()}] release:"
        }
    }

    actual suspend fun startCollectPosition() {
        while (true) {
            if (player.isPlaying) {
                _positionMs.longValue = player.currentPosition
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