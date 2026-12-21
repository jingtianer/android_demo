package com.jingtian.composedemo.multiplatform

import android.app.Notification
import android.content.ComponentName
import android.content.Intent
import androidx.compose.runtime.LongState
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.mutableLongStateOf
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.jingtian.composedemo.base.app
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import androidx.media3.session.MediaController

import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.coroutines.Job

actual class MultiplatformAudioPlayer {
    private val _state = MutableStateFlow<PlayState>(PlayState.Idle)
    private val _positionMs = mutableLongStateOf(-1L)
    private val _durationMs = mutableLongStateOf(-1L)
    private var pendingPlaying = false
    actual val state: StateFlow<PlayState> = _state
    actual val positionMs: LongState = _positionMs
    actual val durationMs: LongState = _durationMs

    private var controller: MediaController? = null
    private var lastSource: String? = null
    private var pendingSeek = false

    private val controllerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncStateFromPlayer(player)
        }

        override fun onPlayerError(error: PlaybackException) {
            if (controller?.let { ownsCurrentSource(it) } != true) return
            _state.value = PlayState.Error(error.message ?: "Unknown")
            pendingPlaying = false
            _durationMs.longValue = -1
            logD("MultiplatformAudioPlayer") {
                "[${this.hashCode()}] error: ${error.message}"
            }
        }

        override fun onPlayerErrorChanged(error: PlaybackException?) {
            if (controller?.let { ownsCurrentSource(it) } != true) return
            _durationMs.longValue = -1
            if (error == null) {
                _state.value = PlayState.Idle
            } else {
                _state.value = PlayState.Error(error.message ?: "Unknown")
            }
            if (error != null) pendingPlaying = false
            logD("MultiplatformAudioPlayer") {
                "[${this.hashCode()}] onPlayerErrorChanged: ${error?.message}"
            }
        }

        override fun onPlayWhenReadyChanged(
            playWhenReady: Boolean,
            reason: Int
        ) {
            val controller = controller ?: return
            if (!ownsCurrentSource(controller)) {
                return
            }
            if (!playWhenReady &&
                reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS
            ) {
                // 因失去音频焦点而取消播放意愿
                syncStateFromPlayer(controller)
                pendingPlaying = false
            }
        }

        override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
            val controller = controller ?: return
            if (!ownsCurrentSource(controller)) {
                return
            }
            when (playbackSuppressionReason) {
                Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS -> {
                    // 暂时失去焦点，播放被抑制
                    syncStateFromPlayer(controller)
                    pendingPlaying = false
                }
                Player.PLAYBACK_SUPPRESSION_REASON_NONE -> {
                    // 抑制解除；是否正在播放还要看 isPlaying
                    syncStateFromPlayer(controller)
                }
            }
        }
    }

    init {
        startService()
        connectSession()
    }

    private fun connectSession() {
        val token = SessionToken(
            app,
            ComponentName(app, MusicPlayService::class.java)
        )
        val future = controllerFuture ?: MediaController.Builder(app, token).buildAsync().also {
            controllerFuture = it
        }
        future.addListener({
            if (isReleased) {
                return@addListener
            }
            val ctrl = try {
                future.get()
            } catch (error: Exception) {
                pendingPlaying = false
                _state.value = PlayState.Error(error.cause?.message ?: error.message ?: "Connection failed")
                return@addListener
            }
            controller = ctrl
            ctrl.addListener(controllerListener)
            logD("MultiplatformAudioPlayer") {
                "[${this.hashCode()}] connectSession: ready: pendingPlaying=$pendingPlaying, _positionMs=${_positionMs.longValue}"
            }
            if (activePlayer === this) {
                applySourceAndPlay(ctrl)
            }
        }, Runnable::run)
    }

    private fun ownsCurrentSource(player: Player): Boolean {
        return activePlayer === this && lastSource != null &&
            player.currentMediaItem?.mediaId == lastSource
    }

    private fun applySourceAndPlay(player: Player) {
        val source = lastSource ?: return
        if (activePlayer !== this || isReleased) return
        val restart = _state.value is PlayState.Completed || _state.value is PlayState.Error
        if (player.currentMediaItem?.mediaId != source || restart) {
            val position = if (restart) 0L else _positionMs.longValue.coerceAtLeast(0L)
            player.setMediaItem(MediaItem.Builder().setUri(source).setMediaId(source).build(), position)
            player.prepare()
            pendingSeek = false
        } else {
            if (pendingSeek) {
                player.seekTo(_positionMs.longValue.coerceAtLeast(0L))
                pendingSeek = false
            }
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }
        }
        if (pendingPlaying) {
            player.play()
        }
        syncStateFromPlayer(player)
    }

    private fun syncStateFromPlayer(player: Player) {
        if (!ownsCurrentSource(player)) return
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
                _positionMs.longValue = player.currentPosition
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
                    "[${this.hashCode()}] onEvents: ready: pendingPlaying=$pendingPlaying, currentPosition=${player.currentPosition}"
                }
                _durationMs.longValue = player.duration
                if (pendingPlaying) {
                    _state.value = PlayState.Playing
                    pendingPlaying = false
                    player.play()
                } else if (player.isPlaying) {
                    _state.value = PlayState.Playing
                } else {
                    _state.value = PlayState.Paused
                }
                _positionMs.longValue = player.currentPosition
            }
        }
    }

    actual fun setSource(pathOrUrl: String) {
        if (isReleased) return
        logD("MultiplatformAudioPlayer") {
            "[${this.hashCode()}] setSource: controller notReady"
        }
        if (lastSource != pathOrUrl) {
            _positionMs.longValue = 0L
        }
        lastSource = pathOrUrl
        _durationMs.longValue = -1
        _state.value = PlayState.Preparing
        if (activePlayer === this) {
            controller?.let { applySourceAndPlay(it) }
        }
    }

    actual fun play() {
        if (isReleased) return
        val previous = activePlayer
        if (previous !== this) {
            previous?.controller?.let { player ->
                if (previous.ownsCurrentSource(player)) {
                    previous._positionMs.longValue = player.currentPosition
                }
            }
            previous?.pendingPlaying = false
            previous?._state?.value = PlayState.Paused
            // All instances use one controller, so commands share the same session queue.
            (controller ?: previous?.controller)?.pause()
            activePlayer = this
            pendingSeek = true
        }
        pendingPlaying = true
        val ctrl = controller ?: run {
            logD("MultiplatformAudioPlayer") {
                "[${this.hashCode()}] play: controller notReady"
            }
            return
        }
        applySourceAndPlay(ctrl)
        logD("MultiplatformAudioPlayer") {
            "[${this.hashCode()}] play: ready: ${ctrl.playbackState == Player.STATE_READY}"
        }
    }

    actual fun pause() {
        pendingPlaying = false
        val ctrl = controller
        if (activePlayer === this) {
            if (ctrl != null && ownsCurrentSource(ctrl)) {
                _positionMs.longValue = ctrl.currentPosition
            }
            activePlayer = null
            ctrl?.pause()
        }
        _state.value = PlayState.Paused
        logD("MultiplatformAudioPlayer") {
            "[${this.hashCode()}] pause: ${ctrl?.playbackState == Player.STATE_READY}"
        }
    }
    actual fun seekTo(ms: Long) {
        if (isReleased || ms < 0) return
        val controller = controller ?: run {
            _positionMs.longValue = ms
            pendingSeek = true
            logD("MultiplatformAudioPlayer") {
                "[${this.hashCode()}] seekTo: controller not ready ms=${ms}"
            }
            return
        }
        if (!ownsCurrentSource(controller)) {
            _positionMs.longValue = ms
            pendingSeek = true
            return
        }
        val dur = controller.contentDuration
        if (ms >= 0 && ms <= dur) {

        } else {
            return
        }
        _positionMs.longValue = ms
        controller.seekTo(ms)
        logD("MultiplatformAudioPlayer") {
            "[${this.hashCode()}] seekTo: ms=${ms}, ${controller.playbackState == Player.STATE_READY}"
        }
    }

    var isReleased = false
    actual fun release() {
        if (isReleased) return
        isReleased = true
        pendingPlaying = false
        val ctrl = controller
        if (activePlayer === this) {
            if (ctrl != null && ownsCurrentSource(ctrl)) {
                _positionMs.longValue = ctrl.currentPosition
            }
            activePlayer = null
            ctrl?.stop()
        }
        ctrl?.removeListener(controllerListener)
        controller = null
        _durationMs.longValue = -1
        _state.value = PlayState.Completed(_positionMs.longValue.coerceAtLeast(0L))
        stopService()
    }

    actual suspend fun startCollectPosition() {
        while (!isReleased) {
            val controller = controller
            if (controller != null && ownsCurrentSource(controller) && controller.isPlaying) {
                _positionMs.longValue = controller.currentPosition
            }
            delay(1000L)
        }
    }

    fun startService() {
        synchronized(serviceLock) {
            val cnt = insCount++
            if (cnt == 0) {
                app.startService(Intent(app, MusicPlayService::class.java))
            }
        }
    }

    fun stopService() {
        synchronized(serviceLock) {
            val cnt = --insCount
            if (cnt == 0) {
                controllerFuture?.let { MediaController.releaseFuture(it) }
                controllerFuture = null
                activePlayer = null
                app.stopService(Intent(app, MusicPlayService::class.java))
            }
        }
    }

    companion object {
        private var controllerFuture: ListenableFuture<MediaController>? = null
        private var activePlayer: MultiplatformAudioPlayer? = null
        val serviceLock = SynchronizedObject()
        var insCount = 0
    }
}

actual fun newMultiplatformAudioPlayer(): MultiplatformAudioPlayer {
    return MultiplatformAudioPlayer()
}

class MusicPlayService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .build()
        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        mediaSession?.player?.release()
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        pauseAllPlayersAndStopSelf()
    }
}