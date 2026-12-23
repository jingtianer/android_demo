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
import com.jingtian.composedemo.dao.model.relation.AlbumItemRelation
import com.jingtian.composedemo.main.settings.secondsToString
import com.jingtian.composedemo.main.widget.AppScrim
import com.jingtian.composedemo.multiplatform.MultiplatformAudioPlayer
import com.jingtian.composedemo.multiplatform.MultiplatformFile
import com.jingtian.composedemo.multiplatform.newMultiplatformAudioPlayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jingtian.composedemo.base.resources.DrawableIcon
import com.jingtian.composedemo.base.resources.getPainter
import com.jingtian.composedemo.base.screenHeight
import com.jingtian.composedemo.base.screenWidth
import com.jingtian.composedemo.demonstration.gradient.addHorizontalEdgeMask
import com.jingtian.composedemo.multiplatform.PlayState
import com.jingtian.composedemo.ui.theme.DarkWrapper
import com.jingtian.composedemo.ui.theme.LayoutStyle
import com.jingtian.composedemo.ui.theme.LocalLayoutStyle
import com.jingtian.composedemo.ui.theme.physicalWindowInsets
import com.jingtian.composedemo.ui.theme.physicalWindowInsetsPadding
import com.jingtian.composedemo.utils.BitMapCachePool.calculateScaleFactor
import com.jingtian.composedemo.utils.BitMapCachePool.scale
import com.jingtian.composedemo.utils.UserStorage
import com.jingtian.composedemo.utils.deviceRealDp
import com.jingtian.composedemo.viewmodels.authViewModel
import com.kmpalette.bodyTextColor
import com.kmpalette.color
import com.kmpalette.palette.graphics.Palette
import com.kmpalette.rememberPaletteState
import com.kmpalette.titleTextColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToLong

class SliderStateWrapper(
    initialSliderValue: Float,
    private val onSeek: (Float) -> Unit,
    private val onFinish: (Float) -> Unit = {},
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {

    @OptIn(ExperimentalMaterial3Api::class)
    val sliderState = SliderState(
        value = initialSliderValue,
        steps = 0,
        onValueChangeFinished = ::finish,
        valueRange = valueRange,
    )

    val sliderInteractionSource = MutableInteractionSource()

    @OptIn(ExperimentalMaterial3Api::class)
    fun seek() {
        onSeek(sliderState.value)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    fun finish() {
        seek()
        onFinish(sliderState.value)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun Install(sliderValue: Float) {
        val inSliderSeeking = sliderInteractionSource.collectIsDraggedAsState().value
        LaunchedEffect(inSliderSeeking, sliderValue) {
            if (!inSliderSeeking) {
                sliderState.value = sliderValue
            }
        }

        LaunchedEffect(inSliderSeeking, sliderState.value) {
            if (inSliderSeeking) {
                seek()
            }
        }
    }
}

class AudioPlayerState(val player: MultiplatformAudioPlayer) {
    var fileName: String by mutableStateOf("")
    var maskVisible: Boolean by mutableStateOf(false)
    private val maskAlphaState = Animatable(initialValue = 0f)
    val maskAlpha by maskAlphaState.asState()
    private val thumbnailAnimState = Animatable(initialValue = 0f)
    val thumbnailAnim by thumbnailAnimState.asState()
    var thumbnail: ImageBitmap? by mutableStateOf(null)
    val progressText by derivedStateOf {
        "${secondsToString(player.positionMs.value / 1000L) { if ( player.positionMs.value >= 0) "00:00" else "--" }} / ${secondsToString(player.durationMs.value / 1000L) { "--" }}"
    }
    var isPlaying by mutableStateOf(false)

    private val sliderValue = derivedStateOf {
        if (player.durationMs.longValue > 0 && player.positionMs.longValue > 0) {
            player.positionMs.longValue.toFloat() / player.durationMs.longValue
        } else {
            0f
        }
    }

    private var sliderStateWrapper = SliderStateWrapper(initialSliderValue = sliderValue.value, onSeek = { value->
        val duration = player.durationMs.longValue
        if (duration >= 0) {
            player.seekTo((value * duration).roundToLong())
        }
    })

    @OptIn(ExperimentalMaterial3Api::class)
    val sliderState get() = sliderStateWrapper.sliderState
    val sliderInteractionSource get() = sliderStateWrapper.sliderInteractionSource

    var thumbColor by mutableStateOf(Color.White.copy(alpha = 0.8f))
    var activeTrackColor by mutableStateOf(Color.White.copy(alpha = 0.4f))
    var inactiveTrackColor by mutableStateOf(Color.Black.copy(alpha = 0.6f))

    fun resetColor(light: Boolean) {
        if (light) {
            thumbColor = Color.White.copy(alpha = 0.8f)
            activeTrackColor = Color.White.copy(alpha = 0.4f)
            inactiveTrackColor = Color.Black.copy(alpha = 0.6f)
        } else {
            thumbColor = Color.Black.copy(alpha = 0.8f)
            activeTrackColor = Color.Black.copy(alpha = 0.4f)
            inactiveTrackColor = Color.White.copy(alpha = 0.6f)
        }
    }

    companion object {
        private const val PALETTE_MAIN_COLOR_MAX_L = 0.85f
        private const val PALETTE_MAIN_COLOR_MIN_L = 0.2f
    }

    fun updateSwatch(palette: Palette) {
        val swatch = palette.swatches.sortedByDescending { it.population }.firstOrNull {
            it.hsl[2] in PALETTE_MAIN_COLOR_MIN_L..PALETTE_MAIN_COLOR_MAX_L
        } ?: palette.swatches.minByOrNull { abs(it.hsl[2] - 0.5) } ?: palette.dominantSwatch
        if (swatch == null) {
            resetColor(light = true)
            return
        }
        val l = swatch.hsl[2]
        if (l > PALETTE_MAIN_COLOR_MAX_L) {
            resetColor(light = true)
        } else if (l < PALETTE_MAIN_COLOR_MIN_L) {
            resetColor(light = false)
        } else {
            thumbColor = thumbColor(swatch)
            activeTrackColor = activeTrackColor(swatch)
            inactiveTrackColor = inactiveTrackColor(swatch)
        }
    }

    private fun thumbColor(swatch: Palette.Swatch): Color {
        val hsl = swatch.hsl
        val l = mapValue(hsl[2], PALETTE_MAIN_COLOR_MIN_L, PALETTE_MAIN_COLOR_MAX_L, 0.6f, 0.9f)
        return Color.hsl(hsl[0], hsl[1], l)
    }

    private fun activeTrackColor(swatch: Palette.Swatch): Color {
        val hsl = swatch.hsl
        val l = mapValue(hsl[2], PALETTE_MAIN_COLOR_MIN_L, PALETTE_MAIN_COLOR_MAX_L, 0.5f, 0.8f)
        return Color.hsl(hsl[0], hsl[1], l)
    }

    private fun inactiveTrackColor(swatch: Palette.Swatch): Color {
        val hsl = swatch.hsl
        val l = mapValue(hsl[2], PALETTE_MAIN_COLOR_MIN_L, PALETTE_MAIN_COLOR_MAX_L, 0.2f, 0.4f)
        return Color.hsl(hsl[0], hsl[1], l)
    }

    private fun mapValue(value: Float, inMin: Float, inMax: Float, outMin: Float, outMax: Float): Float {
        return outMin + (value - inMin) / (inMax - inMin) * (outMax - outMin)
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
        val playerState = player.state.collectAsState().value
        LaunchedEffect(playerState) {
            isPlaying = playerState == PlayState.Playing
            when (playerState) {
                is PlayState.Completed -> {

                }

                is PlayState.Error -> {}
                PlayState.Idle -> {}
                PlayState.Paused -> {}
                PlayState.Playing -> {
                    isPlaying = true
                    while (true) {
                        thumbnailAnimState.animateTo(
                            1f,
                            animationSpec = tween(durationMillis = 20000, easing = LinearEasing)
                        )
                        thumbnailAnimState.snapTo(0f)
                    }
                }

                PlayState.Preparing -> {}
            }

        }
        sliderStateWrapper.Install(sliderValue.value)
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
    playInBackground: Boolean = UserStorage.canPlayBackground,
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
    if (!playInBackground) {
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

@Composable
fun AudioPlayerScaffold(
    modifier: Modifier,
    thumbnail: @Composable (Dp, Dp) -> Unit,
    control: @Composable ColumnScope.(Dp, Dp) -> Unit
) {

    val layoutDirection = LocalLayoutDirection.current

    val windowInsets = physicalWindowInsets(WindowInsets.safeDrawing).asPaddingValues()
    val topPadding = windowInsets.calculateTopPadding()
    val bottomPadding = windowInsets.calculateBottomPadding()
    val startPadding = windowInsets.calculateStartPadding(layoutDirection)
    val endPadding = windowInsets.calculateEndPadding(layoutDirection)

    val maxPadding = max(max(max(topPadding, bottomPadding), max(startPadding, endPadding)), 20.dp)
    val minSize = min(screenWidth(), screenHeight()).dp.deviceRealDp()
    val layoutStyle = LocalLayoutStyle.current
    when(layoutStyle) {
        LayoutStyle.SinglePage -> {
            Column(modifier.fillMaxWidth().padding(vertical = maxPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = maxPadding).size(minSize * 0.8f)) {
                    thumbnail(0.dp, 0.dp)
                }
                Spacer(Modifier.height(36.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    control(maxPadding, maxPadding)
                }
            }
        }
        LayoutStyle.MultiPage -> {
            Row(
                modifier.fillMaxWidth().padding(vertical = maxPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val maxSize = (screenWidth().dp.deviceRealDp() - 200.dp - maxPadding - maxPadding - 20.dp)
                Box(Modifier.padding(start = maxPadding).size(minSize * 1.2f).sizeIn(maxWidth = maxSize, maxHeight = maxSize)) {
                    thumbnail(0.dp, 0.dp)
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    control(20.dp, maxPadding)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioPlayer(
    state: AudioPlayerState = rememberAudioPlayerState(),
    modifier: Modifier,
    fileName: String? = null,
    file: MultiplatformFile,
    playbackEnabled: Boolean = true,
    onEditRequest: () -> Unit = {},
    maskContent: @Composable (() -> Unit)? = null
) {
    LaunchedEffect(file) {
        state.thumbnail = null
        state.fileName = ""
        state.sliderState.value = 0f
        state.player.setSource(file.audioPlayUri())
        withContext(Dispatchers.Default) {
            state.fileName = fileName ?: file.fileName() ?: ""
            state.thumbnail = file.audioThumbnail()
        }
    }
    val paletteState = rememberPaletteState()
    LaunchedEffect(state.thumbnail) {
        paletteState.generate(state.thumbnail ?: return@LaunchedEffect)
        state.updateSwatch(paletteState.palette ?: return@LaunchedEffect)
    }

    LaunchedEffect(file) {
        state.player.startCollectPosition()
    }
    state.Install()
    Box(
        modifier = modifier.fillMaxSize().background(color = Color.Black)
            .clickable(interactionSource = null, indication = null) {
                state.maskVisible = !state.maskVisible
            }.clipToBounds()) {
        val thumbnail = state.thumbnail
        if (thumbnail != null) {
            Image(
                bitmap = thumbnail,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(40.dp),
                contentDescription = ""
            )
        }
        AudioPlayerScaffold(
            modifier = Modifier.align(Alignment.Center),
            thumbnail = { startPadding, endPadding ->
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().padding(start = startPadding, end = endPadding).aspectRatio(1f).clip(CircleShape)
                            .graphicsLayer { rotationZ = state.thumbnailAnim * 360 },
                        contentDescription = ""
                    )
                } else {
                    Image(
                        painter = getPainter(DrawableIcon.DrawableMusic),
                        modifier = Modifier.fillMaxSize().padding(start = startPadding, end = endPadding).aspectRatio(1f),
                        contentDescription = ""
                    )
                }
            },
            control = { startPadding, endPadding ->
                Text(
                    state.fileName,
                    color = Color.White,
                    style = LocalTextStyle.current.copy(
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(start = startPadding / 2, end = endPadding / 2).addHorizontalEdgeMask(leftShadowWidthDp = startPadding / 2, rightShadowWidthDp = startPadding / 2).basicMarquee(iterations = Int.MAX_VALUE).padding(start = startPadding / 2, end = endPadding / 2),
                    overflow = TextOverflow.Visible
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = state.progressText,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(start = startPadding, end = endPadding).fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = startPadding, end = endPadding)) {
                    MediaSlider(
                        state = state.sliderState,
                        interactionSource = state.sliderInteractionSource,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        colors = SliderDefaults.colors().copy(
                            thumbColor = state.thumbColor,
                            activeTrackColor = state.activeTrackColor,
                            inactiveTrackColor = state.inactiveTrackColor
                        )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        modifier = Modifier.size(16.dp)
                            .clickable(enabled = playbackEnabled, interactionSource = null, indication = null) {
                                if (state.isPlaying) {
                                    state.player.pause()
                                } else {
                                    state.player.play()
                                }
                            },
                        painter = getPainter(if (state.isPlaying) DrawableIcon.DrawablePause else DrawableIcon.DrawablePlaying),
                        contentDescription = "playToggle",
                        tint = state.thumbColor
                    )
                }
            }
        )
        if (maskContent != null && (state.maskVisible || state.maskAlpha > 0)) {
            Box(
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = state.maskAlpha }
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

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun MediaSlider(
    state: SliderState,
    modifier: Modifier = Modifier.fillMaxWidth().height(10.dp),
    enabled: Boolean = true,
    colors: SliderColors = SliderDefaults.colors().copy(
        thumbColor = Color.White.copy(alpha = 0.8f),
        activeTrackColor = Color.White.copy(alpha = 0.4f),
        inactiveTrackColor = Color.Black.copy(alpha = 0.6f)
    ),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    thumb: @Composable (SliderState) -> Unit = {
        AppThemeThumb(
            interactionSource = interactionSource,
            colors = colors,
            thumbSize = 10.dp
        )
    },
    track: @Composable (SliderState) -> Unit = { sliderState ->
        SliderDefaults.Track(
            colors = colors,
            modifier = Modifier.height(6.dp),
            enabled = enabled,
            sliderState = sliderState,
            drawStopIndicator = null,
            thumbTrackGapSize = 0.dp
        )
    },
) {
    Slider(state, modifier, enabled, colors, interactionSource, thumb, track)
}

@Composable
fun AppThemeThumb(
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
    colors: SliderColors,
    thumbSize: Dp = 10.dp,
) {
    val size = thumbSize
    val modifier = if (size.value < 20) {
        modifier.size(20.dp).padding((20.dp - size) / 2)
    } else {
        modifier.size(size)
    }
    Spacer(
        modifier
            .hoverable(interactionSource = interactionSource)
            .background(color = colors.thumbColor, shape = CircleShape)
    )
}