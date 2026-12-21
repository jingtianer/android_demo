package com.jingtian.composedemo.main.viewer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.jingtian.composedemo.dao.model.FileInfo
import com.jingtian.composedemo.dao.model.relation.AlbumItemRelation
import com.jingtian.composedemo.main.settings.secondsToString
import com.jingtian.composedemo.main.widget.AppScrim
import com.jingtian.composedemo.multiplatform.MultiplatformAudioPlayer
import com.jingtian.composedemo.multiplatform.MultiplatformFile
import com.jingtian.composedemo.multiplatform.newMultiplatformAudioPlayer
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeGestures
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jingtian.composedemo.base.resources.DrawableIcon
import com.jingtian.composedemo.base.resources.getPainter
import com.jingtian.composedemo.ui.theme.DarkWrapper
import com.jingtian.composedemo.ui.theme.physicalWindowInsetsPadding
import com.jingtian.composedemo.utils.BitMapCachePool.calculateScaleFactor
import com.jingtian.composedemo.utils.BitMapCachePool.scale
import com.jingtian.composedemo.viewmodels.authViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToLong

class AudioPlayerState(val player: MultiplatformAudioPlayer) {
    var fileName: String by mutableStateOf("")
    var maskVisible: Boolean by mutableStateOf(false)
    val maskAlphaState = Animatable(initialValue = 0f)
    val maskAlpha by maskAlphaState.asState()
    var thumbnail: ImageBitmap? by mutableStateOf(null)
    val progressText by derivedStateOf {
        "${secondsToString(player.positionMs.value / 1000L) { "--" }} / ${secondsToString(player.durationMs.value / 1000L) { "--" }}"
    }

    val sliderValue by derivedStateOf {
        if (player.durationMs.longValue > 0 && player.positionMs.longValue > 0) {
            player.positionMs.longValue.toFloat() / player.durationMs.longValue
        } else {
            0f
        }
    }

    @Composable
    fun Install() {
        LaunchedEffect(maskVisible) {
            if (maskVisible) {
                maskAlphaState.animateTo(1f)
                delay(2000L)
                maskVisible = false
            } else {
                maskAlphaState.animateTo(0f)
            }
        }
    }
}

@Composable
fun rememberAudioPlayerState(): AudioPlayerState {
    val player = remember { newMultiplatformAudioPlayer() }
    DisposableEffect(Unit) {
        onDispose {
            player.release()
        }
    }
    return remember { AudioPlayerState(player) }
}

@Composable
fun AudioPlayer(
    playerState: AudioPlayerState = rememberAudioPlayerState(),
    modifier: Modifier,
    albumItemRelation: AlbumItemRelation,
    autoPlay: Boolean = true,
    onEditRequest: () -> Unit = {}
) {
    var file by remember { mutableStateOf<MultiplatformFile?>(null) }
    LaunchedEffect(albumItemRelation) {
        file = albumItemRelation.fileInfo.getFileUri()
        if (autoPlay) {
            playerState.player.play()
        }
    }
    var isAlive by remember { mutableStateOf(true) }
    val authViewModel = authViewModel()
    val visible by authViewModel.finalVisible
    LaunchedEffect(
        isAlive,
        visible,
    ) {
        if (isAlive && visible) {
            playerState.player.play()
        } else {
            playerState.player.pause()
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(Unit) {
        val observer = object : DefaultLifecycleObserver {
            override fun onPause(owner: LifecycleOwner) {
                isAlive = false
            }

            override fun onResume(owner: LifecycleOwner) {
                isAlive = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    AudioPlayer(
        state = playerState,
        modifier = modifier,
        fileName = albumItemRelation.albumItem.itemName,
        file = file ?: return,
        onEditRequest = onEditRequest,
        maskContent = {
            DarkWrapper {
                FileExtraInfoView(albumItemRelation = albumItemRelation)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioPlayer(
    state: AudioPlayerState = rememberAudioPlayerState(),
    modifier: Modifier,
    fileName: String? = null,
    file: MultiplatformFile,
    onEditRequest: () -> Unit = {},
    maskContent: @Composable (() -> Unit)? = null
) {
    val thumbnailSize = 160.dp
    val thumbnailSizePx = with(LocalDensity.current) { thumbnailSize.roundToPx() }
    LaunchedEffect(file) {
        state.thumbnail = null
        state.fileName = ""
        state.player.setSource(file.audioPlayUri())
        withContext(Dispatchers.Default) {
            state.fileName = fileName ?: file.fileName() ?: ""
            state.thumbnail = file.audioThumbnail()?.let { bitmap ->
                val scaleFactor = calculateScaleFactor(
                    bitmap.width,
                    bitmap.height,
                    thumbnailSizePx,
                    thumbnailSizePx
                )
                bitmap.scale(scaleFactor)
            }
        }
    }
    LaunchedEffect(file) {
        state.player.startCollectPosition()
    }
    state.Install()
    val sliderState = key(file) { rememberSliderState(state.sliderValue) }
    val sliderInteractionSource = remember { MutableInteractionSource() }
    val inSliderSeeking = sliderInteractionSource.collectIsDraggedAsState().value
    LaunchedEffect(inSliderSeeking, state.sliderValue) {
        if (!inSliderSeeking) {
            sliderState.value = state.sliderValue
        }
    }

    LaunchedEffect(inSliderSeeking, sliderState.value) {
        if (inSliderSeeking) {
            val duration = state.player.durationMs.longValue
            if (duration >= 0) {
                state.player.seekTo((sliderState.value * duration).roundToLong())
            }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(color = Color.Black).clickable(interactionSource = null, indication = null) {
        state.maskVisible = !state.maskVisible
    }) {
        Column(
            modifier = Modifier.fillMaxWidth().align(Alignment.Center).physicalWindowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val thumbnail = state.thumbnail
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail,
                    modifier = Modifier.size(thumbnailSize).aspectRatio(1f).clip(RoundedCornerShape(8.dp)),
                    contentDescription = ""
                )
            } else {
                Image(
                    painter = getPainter(DrawableIcon.DrawableMusic),
                    modifier = Modifier.size(thumbnailSize).aspectRatio(1f),
                    contentDescription = ""
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                state.fileName,
                color = Color.White,
                style = LocalTextStyle.current.copy(
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = state.progressText,
                color = Color.White,
            )
            Slider(
                state = sliderState,
                interactionSource = sliderInteractionSource,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
        }
        if (maskContent != null && state.maskVisible) {
            Box(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = state.maskAlpha }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            state.maskVisible = !state.maskVisible
                        },
                        onLongPress = {
                            onEditRequest()
                        }
                    )
                },
                contentAlignment = Alignment.BottomCenter
            ) {
                AppScrim()
                Box(modifier = Modifier.physicalWindowInsetsPadding(WindowInsets.safeDrawing)) {
                    maskContent()
                }
            }
        }
    }
}