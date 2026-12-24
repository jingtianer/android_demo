@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.jingtian.composedemo.multiplatform

import androidx.compose.runtime.LongState
import androidx.compose.runtime.mutableLongStateOf
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.AVFAudio.*
import platform.AVFoundation.*
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeCompare
import platform.CoreMedia.CMTimeMake
import platform.Foundation.*
import platform.MediaPlayer.MPChangePlaybackPositionCommandEvent
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyDefaultPlaybackRate
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommand
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandEvent
import platform.MediaPlayer.MPRemoteCommandHandlerStatusCommandFailed
import platform.MediaPlayer.MPRemoteCommandHandlerStatusNoActionableNowPlayingItem
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess
import platform.darwin.NSObjectProtocol
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import com.jingtian.composedemo.BuildKonfig
import kotlinx.coroutines.yield

actual class MultiplatformAudioPlayer {
    private val _state = MutableStateFlow<PlayState>(PlayState.Idle)
    private val _positionMs = mutableLongStateOf(-1L)
    private val _durationMs = mutableLongStateOf(-1L)
    actual val state: StateFlow<PlayState> = _state
    actual val positionMs: LongState = _positionMs
    actual val durationMs: LongState = _durationMs

    private val player by lazy { AVPlayer() }
    private val session by lazy { AVAudioSession.sharedInstance() }
    private var item: AVPlayerItem? = null
    private var lastSource: String? = null
    private var sourceTitle = "Audio"
    private var publishedNowPlayingInfo: Map<Any?, *>? = null
    private var pendingPlaying = false
    private var pendingSeek = false
    private var seeking = false
    private var seekGeneration = 0
    private var completedSeekTargetMs: Long? = null
    private var completedSeekPositionMs: Long? = null
    private var interrupted = false
    private var sessionActive = false
    private var isReleased = false
    private val notifications = mutableListOf<NSObjectProtocol>()
    private val itemNotifications = mutableListOf<NSObjectProtocol>()
    // All players share one serial executor, including audio-session handover.
    private val scope = CoroutineScope(SupervisorJob() + playerDispatcher)
    private val requestedSource = MutableStateFlow<String?>(null)
    private val releaseRequested = MutableStateFlow(false)
    private var stateJob: Job? = null
    private var positionJob: Job? = null

    init {
        scope.launch { initialize() }
    }

    private fun initialize() {
        timeCost("init") {
            player.actionAtItemEnd = AVPlayerActionAtItemEndPause
            observe(AVAudioSessionInterruptionNotification, session, notifications) { notification ->
                when ((notification.userInfo?.get(AVAudioSessionInterruptionTypeKey) as? NSNumber)?.unsignedIntegerValue) {
                    AVAudioSessionInterruptionTypeBegan -> {
                        if (activePlayer === this) {
                            interrupted = true
                            updatePosition()
                            player.pause()
                            sessionActive = false
                            _state.value = PlayState.Paused
                            updateNowPlayingInfo()
                        }
                    }
                    AVAudioSessionInterruptionTypeEnded -> {
                        if (activePlayer === this && interrupted) {
                            interrupted = false
                            val options = (notification.userInfo?.get(AVAudioSessionInterruptionOptionKey) as? NSNumber)
                                ?.unsignedIntegerValue ?: 0uL
                            if (pendingPlaying && options and AVAudioSessionInterruptionOptionShouldResume != 0uL) {
                                startPlaybackIfNeeded()
                            } else {
                                pauseNow()
                            }
                        }
                    }
                }
            }
            observe(AVAudioSessionRouteChangeNotification, session, notifications) { notification ->
                val reason = (notification.userInfo?.get(AVAudioSessionRouteChangeReasonKey) as? NSNumber)
                    ?.unsignedIntegerValue
                if (activePlayer === this && reason == AVAudioSessionRouteChangeReasonOldDeviceUnavailable) {
                    pauseNow()
                }
            }
        }
    }

    actual fun setSource(pathOrUrl: String) {
        timeCost("setSource") {
            if (releaseRequested.value || requestedSource.value == pathOrUrl) return
            requestedSource.value = pathOrUrl
            scope.launch {
                // Skip superseded requests before doing any native work.
                if (releaseRequested.value || requestedSource.value != pathOrUrl || (lastSource == pathOrUrl && item != null)) {
                    return@launch
                }
                _positionMs.longValue = 0L
                lastSource = pathOrUrl
                replaceSource(pathOrUrl)
            }
        }
    }

    private fun replaceSource(source: String) {
        timeCost("replaceSource") {
            if (releaseRequested.value || requestedSource.value != source) return
            player.pause()
            // Replace directly once the new item is ready; avoid detaching twice.
            clearItem(detachPlayer = false)
            _durationMs.longValue = -1L
            _state.value = PlayState.Preparing
            val url = when {
                source.isBlank() -> null
                source.startsWith("http://", ignoreCase = true) ||
                        source.startsWith("https://", ignoreCase = true) ||
                        source.startsWith("file://", ignoreCase = true) -> NSURL.URLWithString(source)
                else -> NSURL.fileURLWithPath(source)
            }
            if (url == null) {
                fail("Invalid audio source")
                return
            }
            sourceTitle = url.lastPathComponent?.takeIf { it.isNotBlank() } ?: "Audio"
            val newItem = timeCost("createPlayerItem") { AVPlayerItem.playerItemWithURL(url) }
            // Native creation cannot be cancelled halfway through. Never publish an obsolete result.
            if (releaseRequested.value || requestedSource.value != source) return
            item = newItem
            pendingSeek = _positionMs.longValue > 0L
            observe(AVPlayerItemDidPlayToEndTimeNotification, newItem, itemNotifications) {
                if (ownsCurrentSource(newItem) && !pendingSeek && !seeking) {
                    completePlayback()
                }
            }
            observe(AVPlayerItemFailedToPlayToEndTimeNotification, newItem, itemNotifications) {
                if (ownsCurrentSource(newItem)) {
                    val error = it.userInfo?.get(AVPlayerItemFailedToPlayToEndTimeErrorKey) as? NSError
                    fail(error?.localizedDescription ?: newItem.error?.localizedDescription ?: "Audio playback failed")
                }
            }
            timeCost("replaceCurrentItem") { player.replaceCurrentItemWithPlayerItem(newItem) }
            if (activePlayer === this) claimNowPlaying()
            startPlaybackIfNeeded()
            startStateObservation()
            updateNowPlayingInfo()
        }
    }

    actual fun play() {
        if (releaseRequested.value) return
        scope.launch {
            if (!releaseRequested.value) playNow()
        }
    }

    private fun playNow() {
        timeCost("play") {
            if (isReleased) return
            if (activePlayer === this && pendingPlaying && !interrupted) return
            if (activePlayer !== this) {
                val previous = activePlayer
                if (previous != null) {
                    previous.updatePosition()
                    previous.player.pause()
                    previous.pendingPlaying = false
                    previous.interrupted = false
                    if (previous._state.value !is PlayState.Completed && previous._state.value !is PlayState.Error) {
                        previous._state.value = PlayState.Paused
                    }
                    previous.updateNowPlayingInfo()
                    // The audio session belongs to the app; hand it over without deactivating it.
                    sessionActive = previous.sessionActive
                    previous.sessionActive = false
                }
                activePlayer = this
            }
            interrupted = false
            pendingPlaying = true
            if (_state.value is PlayState.Completed || _state.value is PlayState.Error) {
                _positionMs.longValue = 0L
                lastSource?.let { replaceSource(it) }
                return
            }
            claimNowPlaying()
            startPlaybackIfNeeded()
            startStateObservation()
            updateNowPlayingInfo()
        }
    }

    private fun ownsCurrentSource(currentItem: AVPlayerItem? = item): Boolean {
        timeCost("ownCurrentSource") {
            return !isReleased && lastSource == requestedSource.value && currentItem != null &&
                    item == currentItem && player.currentItem == currentItem
        }
    }

    private fun startStateObservation() {
        timeCost("startStateObservation") {
            val currentItem = item ?: return
            if (stateJob?.isActive == true) {
                syncStateFromPlayer()
                return
            }
            // Native item readiness and buffering are asynchronous, even before position collection starts.
            stateJob = scope.launch {
                while (isActive && !isReleased && !releaseRequested.value && item === currentItem) {
                    syncStateFromPlayer()
                    if (_state.value is PlayState.Completed || _state.value is PlayState.Error) break
                    if (!pendingPlaying && currentItem.status != AVPlayerItemStatusUnknown) break
                    delay(200L)
                }
            }
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun startPlaybackIfNeeded() {
        timeCost("startPlaybackIfNeeded") {
            if (releaseRequested.value || !ownsCurrentSource() || activePlayer !== this || !pendingPlaying || interrupted) return
            if (!sessionActive) {
                val error = memScoped {
                    val errorVar = alloc<ObjCObjectVar<NSError?>>()
                    errorVar.value = null
                    if (!session.setCategory(AVAudioSessionCategoryPlayback, errorVar.ptr)) {
                        return@memScoped errorVar.value?.localizedDescription ?: "Audio session configuration failed"
                    }
                    if (!session.setActive(true, errorVar.ptr)) {
                        return@memScoped errorVar.value?.localizedDescription ?: "Audio session activation failed"
                    }
                    null
                }
                if (error != null) {
                    fail(error)
                    return
                }
                sessionActive = true
            }
            if (!pendingSeek && !seeking && player.rate == 0f) player.play()
        }
    }

    private fun syncStateFromPlayer() {
//        timeCost("syncStateFromPlayer") {
            if (!ownsCurrentSource() || _state.value is PlayState.Completed || _state.value is PlayState.Error) return
            val currentItem = item ?: return
            val previousState = _state.value
            when (currentItem.status) {
                AVPlayerItemStatusFailed -> fail(currentItem.error?.localizedDescription ?: "Audio preparation failed")
                AVPlayerItemStatusUnknown -> _state.value = PlayState.Preparing
                AVPlayerItemStatusReadyToPlay -> {
                    updateDuration()
                    if (pendingSeek) {
                        pendingSeek = false
                        performSeek(_positionMs.longValue.coerceAtLeast(0L))
                    }
                    if (completeIfAtEnd()) return
                    _state.value = when {
                        activePlayer !== this || !pendingPlaying || interrupted -> PlayState.Paused
                        seeking || player.timeControlStatus == AVPlayerTimeControlStatusWaitingToPlayAtSpecifiedRate -> PlayState.Preparing
                        player.timeControlStatus == AVPlayerTimeControlStatusPlaying -> PlayState.Playing
                        else -> PlayState.Preparing
                    }
                }
            }
            if (_state.value != previousState) updatePosition()
            updateNowPlayingInfo()
//        }
    }

    actual fun pause() {
        if (releaseRequested.value) return
        scope.launch {
            if (!releaseRequested.value) pauseNow()
        }
    }

    private fun pauseNow() {
        timeCost("pause") {
            if (isReleased) return
            if (pendingPlaying || activePlayer === this) {
                updatePosition()
                player.pause()
                relinquishSession()
            }
            if (_state.value !is PlayState.Completed && _state.value !is PlayState.Error) {
                _state.value = PlayState.Paused
            }
            updateNowPlayingInfo()
        }
    }

    actual fun seekTo(ms: Long) {
        if (releaseRequested.value) return
        scope.launch {
            if (!releaseRequested.value) seekToNow(ms)
        }
    }

    private fun seekToNow(ms: Long) {
        timeCost("seekTo") {
            if (isReleased || ms < 0L || (_durationMs.longValue >= 0L && ms > _durationMs.longValue)) return
            if ((pendingSeek || seeking) && _positionMs.longValue == ms) return
            if (!pendingSeek && !seeking && ownsCurrentSource()) {
                val seconds = CMTimeGetSeconds(player.currentTime())
                if (seconds.isFinite() && seconds >= 0.0) {
                    val position = (seconds * 1000.0).toLong()
                    // A precise native seek can land between milliseconds; reuse its actual result.
                    if (position == ms || (completedSeekTargetMs == ms && completedSeekPositionMs == position)) {
                        return
                    }
                }
            }
            _positionMs.longValue = ms
            if (_state.value is PlayState.Completed) _state.value = PlayState.Paused
            if (item?.status != AVPlayerItemStatusReadyToPlay) {
                pendingSeek = true
                updateNowPlayingInfo()
                return
            }
            performSeek(ms)
        }
    }

    private fun performSeek(ms: Long) {
        timeCost("performSeek") {
            val currentItem = item ?: return
            val generation = ++seekGeneration
            seeking = true
            updateNowPlayingInfo()
            player.seekToTime(CMTimeMake(ms, 1000), CMTimeMake(0, 1000), CMTimeMake(0, 1000)) { finished ->
                scope.launch {
                    if (!releaseRequested.value && ownsCurrentSource(currentItem) && seekGeneration == generation) {
                        seeking = false
                        if (finished) {
                            val seconds = CMTimeGetSeconds(player.currentTime())
                            completedSeekTargetMs = ms
                            completedSeekPositionMs = if (seconds.isFinite() && seconds >= 0.0) {
                                (seconds * 1000.0).toLong()
                            } else {
                                null
                            }
                            updatePosition()
                        }
                        startPlaybackIfNeeded()
                        syncStateFromPlayer()
                    }
                }
            }
        }
    }

    private fun updateDuration() {
//        timeCost("updateDuration") {
            if (!ownsCurrentSource()) return
            val seconds = item?.let { CMTimeGetSeconds(it.duration) } ?: return
            if (seconds.isFinite() && seconds >= 0.0) _durationMs.longValue = (seconds * 1000.0).toLong()
//        }
    }

    private fun updatePosition() {
        timeCost("updatePosition") {
            if (!ownsCurrentSource() || pendingSeek || seeking ||
                _state.value is PlayState.Completed || _state.value is PlayState.Error
            ) return
            if (completeIfAtEnd()) return
            val seconds = CMTimeGetSeconds(player.currentTime())
            if (seconds.isFinite() && seconds >= 0.0) {
                val position = (seconds * 1000.0).toLong()
                val duration = _durationMs.longValue
                _positionMs.longValue = if (duration >= 0L) position.coerceAtMost(duration) else position
                updateNowPlayingInfo()
            }
        }
    }

    private fun completeIfAtEnd(): Boolean {
        timeCost("completeIfAtEnd") {
            if (!ownsCurrentSource() || pendingSeek || seeking) return false
            val currentItem = item ?: return false
            if (currentItem.status != AVPlayerItemStatusReadyToPlay) return false
            val duration = currentItem.duration
            val durationSeconds = CMTimeGetSeconds(duration)
            val position = player.currentTime()
            val positionSeconds = CMTimeGetSeconds(position)
            if (durationSeconds.isFinite() && durationSeconds > 0.0 &&
                positionSeconds.isFinite() && CMTimeCompare(position, duration) >= 0
            ) {
                completePlayback()
                return true
            }
            return false
        }
    }

    private fun completePlayback() {
        timeCost("completePlayback") {
            if (!ownsCurrentSource() || _state.value is PlayState.Completed || _state.value is PlayState.Error) return
            updateDuration()
            player.pause()
            ++seekGeneration
            pendingSeek = false
            seeking = false
            val duration = _durationMs.longValue
            val seconds = CMTimeGetSeconds(player.currentTime())
            _positionMs.longValue = when {
                duration >= 0L -> duration
                seconds.isFinite() && seconds >= 0.0 -> (seconds * 1000.0).toLong()
                else -> _positionMs.longValue.coerceAtLeast(0L)
            }
            _state.value = PlayState.Completed(_positionMs.longValue)
            relinquishSession()
            updateNowPlayingInfo()
        }
    }

    private fun fail(message: String) {
        timeCost("fail") {
            player.pause()
            _durationMs.longValue = -1L
            _state.value = PlayState.Error(message)
            relinquishSession()
            clearNowPlaying()
        }
    }

    private fun claimNowPlaying() {
        timeCost("claimNowPlaying") {
            if (!ownsCurrentSource() || nowPlayingPlayer === this) return
            nowPlayingPlayer = this
            publishedNowPlayingInfo = null
            registerRemoteCommands()
        }
    }

    private fun updateNowPlayingInfo() {
//        timeCost("updateNowPlayingInfo") {
            if (isReleased || nowPlayingPlayer !== this || !ownsCurrentSource()) return
            val info = mutableMapOf<Any?, Any>(
                MPMediaItemPropertyTitle to sourceTitle,
                MPNowPlayingInfoPropertyElapsedPlaybackTime to (_positionMs.longValue.coerceAtLeast(0L) / 1000.0),
                MPNowPlayingInfoPropertyPlaybackRate to if (
                    _state.value == PlayState.Playing && activePlayer === this && pendingPlaying &&
                    !pendingSeek && !seeking && !interrupted
                ) 1.0 else 0.0,
                MPNowPlayingInfoPropertyDefaultPlaybackRate to 1.0,
            )
            val duration = _durationMs.longValue
            remoteTarget.value = RemoteTarget(this, lastSource ?: return, duration)
            if (duration >= 0L) info[MPMediaItemPropertyPlaybackDuration] = duration / 1000.0
            if (publishedNowPlayingInfo != info) {
                val seekCommand = MPRemoteCommandCenter.sharedCommandCenter().changePlaybackPositionCommand
                if (seekCommand.enabled != (duration > 0L)) seekCommand.enabled = duration > 0L
                MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = info
                publishedNowPlayingInfo = info
            }
//        }
    }

    private fun clearNowPlaying() {
        timeCost("clearNowPlaying") {
            if (nowPlayingPlayer !== this) return
            nowPlayingPlayer = null
            remoteTarget.value = null
            publishedNowPlayingInfo = null
            MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
            remoteCommandTargets.forEach { (command, target) -> command.removeTarget(target) }
            remoteCommandTargets.clear()
        }
    }

    private fun relinquishSession() {
        timeCost("relinquishSession") {
            pendingPlaying = false
            interrupted = false
            if (activePlayer === this) {
                activePlayer = null
                if (sessionActive) {
                    session.setActive(false, AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation, null)
                }
            }
            sessionActive = false
        }
    }

    private fun observe(
        name: String?,
        source: Any,
        tokens: MutableList<NSObjectProtocol>,
        block: (NSNotification) -> Unit,
    ) {
        timeCost("observe") {
            tokens += NSNotificationCenter.defaultCenter.addObserverForName(name, source, null) { notification ->
                scope.launch {
                    if (!isReleased && !releaseRequested.value && notification != null) block(notification)
                }
            }
        }
    }

    private fun clearItem(detachPlayer: Boolean = true) {
        timeCost("clearItem") {
            stateJob?.cancel()
            stateJob = null
            ++seekGeneration
            seeking = false
            completedSeekTargetMs = null
            completedSeekPositionMs = null
            itemNotifications.forEach { NSNotificationCenter.defaultCenter.removeObserver(it) }
            itemNotifications.clear()
            if (detachPlayer) player.replaceCurrentItemWithPlayerItem(null)
            item = null
        }
    }

    actual fun release() {
        if (!releaseRequested.compareAndSet(false, true)) return
        scope.launch { releaseNow() }
    }

    private fun releaseNow() {
        timeCost("release") {
            if (isReleased) return
            updatePosition()
            isReleased = true
            player.pause()
            relinquishSession()
            clearNowPlaying()
            clearItem()
            scope.cancel()
            notifications.forEach { NSNotificationCenter.defaultCenter.removeObserver(it) }
            notifications.clear()
            _durationMs.longValue = -1L
            _state.value = PlayState.Completed(_positionMs.longValue.coerceAtLeast(0L))
        }
    }

    actual suspend fun startCollectPosition() = withContext(playerDispatcher) {
        if (isReleased || releaseRequested.value) return@withContext
        val job = positionJob?.takeIf { it.isActive } ?: scope.launch {
            while (isActive && !isReleased) {
                if (activePlayer === this@MultiplatformAudioPlayer &&
                    player.timeControlStatus == AVPlayerTimeControlStatusPlaying
                ) {
                    updatePosition()
                }
                delay(1000L)
            }
        }.also { positionJob = it }
        job.join()
    }

    companion object {
        private val playerDispatcher = Dispatchers.Default.limitedParallelism(1)
        private data class RemoteTarget(val owner: MultiplatformAudioPlayer, val source: String, val durationMs: Long)
        private val remoteTarget = MutableStateFlow<RemoteTarget?>(null)
        private var activePlayer: MultiplatformAudioPlayer? = null
        // Keep the system controls attached to the last played item while it is paused or completed.
        private var nowPlayingPlayer: MultiplatformAudioPlayer? = null
        private val remoteCommandTargets = mutableListOf<Pair<MPRemoteCommand, Any>>()

        private fun registerRemoteCommands() {
            timeCost("registerRemoteCommands") {
                if (remoteCommandTargets.isNotEmpty()) return
                val commands = MPRemoteCommandCenter.sharedCommandCenter()
                registerRemoteCommand(commands.playCommand) { owner, _ -> owner.playNow() }
                registerRemoteCommand(commands.pauseCommand) { owner, _ -> owner.pauseNow() }
                registerRemoteCommand(commands.togglePlayPauseCommand) { owner, _ ->
                    if (owner.pendingPlaying && !owner.interrupted) owner.pauseNow() else owner.playNow()
                }
                registerRemoteCommand(commands.changePlaybackPositionCommand) { owner, event ->
                    val seconds = (event as? MPChangePlaybackPositionCommandEvent)?.positionTime
                    if (seconds != null && seconds.isFinite() && seconds >= 0.0) {
                        owner.seekToNow((seconds * 1000.0).toLong())
                    }
                }
            }
        }

        private fun registerRemoteCommand(
            command: MPRemoteCommand,
            action: (MultiplatformAudioPlayer, MPRemoteCommandEvent?) -> Unit,
        ) {
            timeCost("registerRemoteCommand") {
                command.enabled = true
                val isSeekCommand = command == MPRemoteCommandCenter.sharedCommandCenter().changePlaybackPositionCommand
                val target = command.addTargetWithHandler { event ->
                    // Native callbacks can arrive on any thread; read only the published snapshot here.
                    val target = remoteTarget.value
                    val owner = target?.owner
                    if (owner == null || owner.releaseRequested.value || owner.requestedSource.value != target.source) {
                        MPRemoteCommandHandlerStatusNoActionableNowPlayingItem
                    } else if (isSeekCommand &&
                        (event !is MPChangePlaybackPositionCommandEvent || !event.positionTime.isFinite() ||
                                event.positionTime < 0.0 || target.durationMs <= 0L ||
                                event.positionTime * 1000.0 > target.durationMs)
                    ) {
                        MPRemoteCommandHandlerStatusCommandFailed
                    } else {
                        owner.scope.launch {
                            if (!owner.releaseRequested.value && nowPlayingPlayer === owner && owner.ownsCurrentSource() && owner.lastSource == target.source) {
                                action(owner, event)
                            }
                        }
                        MPRemoteCommandHandlerStatusSuccess
                    }
                }
                remoteCommandTargets += command to target
            }
        }

        @OptIn(ExperimentalTime::class)
        private inline fun <T> timeCost(tag: String, block: () -> T): T {
            if (!BuildKonfig.isDebug) {
                return block()
            }
            val startTime = Clock.System.now().toEpochMilliseconds()
            val ret = block()
            val duration = Clock.System.now().toEpochMilliseconds() - startTime
            logD("MultiplatformAudioPlayer") {
                "[$tag] timeCost: $duration"
            }
            return ret
        }

        suspend fun preload() { // dummy
            withContext(playerDispatcher) {
                yield()
            }
        }
    }
}

actual fun newMultiplatformAudioPlayer(): MultiplatformAudioPlayer = MultiplatformAudioPlayer()
