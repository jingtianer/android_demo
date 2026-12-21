package com.jingtian.composedemo.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideIn
import androidx.compose.animation.slideOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.PredictiveBackHandler
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputEventHandler
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jingtian.composedemo.ui.theme.physicalWindowInsets
import com.jingtian.composedemo.ui.theme.physicalWindowInsetsPadding
import com.jingtian.composedemo.BuildKonfig
import com.jingtian.composedemo.base.BackPressHandler
import com.jingtian.composedemo.base.JumpOnPurposeMarkHolder
import com.jingtian.composedemo.dao.DataBase
import com.jingtian.composedemo.dao.model.Album
import com.jingtian.composedemo.dao.model.FileInfo
import com.jingtian.composedemo.dao.model.FileType
import com.jingtian.composedemo.dao.model.relation.AlbumItemRelation
import com.jingtian.composedemo.demonstration.DemonstrationMain
import com.jingtian.composedemo.main.PredictiveBackVisualState.Companion.STATE_CANCEL
import com.jingtian.composedemo.main.PredictiveBackVisualState.Companion.STATE_END
import com.jingtian.composedemo.main.PredictiveBackVisualState.Companion.STATE_IDLE
import com.jingtian.composedemo.main.PredictiveBackVisualState.Companion.STATE_START
import com.jingtian.composedemo.main.drawer.MainDrawer
import com.jingtian.composedemo.main.gallery.Gallery
import com.jingtian.composedemo.main.gallery.GalleryStateHolder
import com.jingtian.composedemo.main.gallery.predictiveBackVisual
import com.jingtian.composedemo.main.http.dao.HttpServerEntity
import com.jingtian.composedemo.main.route.AudioPlayer
import com.jingtian.composedemo.main.viewer.ImagePlayer
import com.jingtian.composedemo.main.route.Drawer
import com.jingtian.composedemo.main.route.EmptyRouterController
import com.jingtian.composedemo.main.route.Feed
import com.jingtian.composedemo.main.route.Gallery
import com.jingtian.composedemo.main.route.HttpFeed
import com.jingtian.composedemo.main.route.IRouterController
import com.jingtian.composedemo.main.route.ImageViewer
import com.jingtian.composedemo.main.route.LocalRouterController
import com.jingtian.composedemo.main.route.MainRouterController
import com.jingtian.composedemo.main.route.Settings
import com.jingtian.composedemo.main.route.VideoPlayer
import com.jingtian.composedemo.main.route.WebView
import com.jingtian.composedemo.main.settings.SettingsPage
import com.jingtian.composedemo.main.viewer.AudioPlayer
import com.jingtian.composedemo.main.viewer.FileExtraInfoView
import com.jingtian.composedemo.main.viewer.FlowFeed
import com.jingtian.composedemo.main.viewer.HttpFeed
import com.jingtian.composedemo.main.viewer.VideoPlayer
import com.jingtian.composedemo.main.viewer.rememberImagePlayerState
import com.jingtian.composedemo.main.viewer.rememberUIVideoPlayerState
import com.jingtian.composedemo.main.widget.BackEventCompat
import com.jingtian.composedemo.main.widget.NavHostEnterTransitionCreator
import com.jingtian.composedemo.main.widget.NavHostExitTransitionCreator
import com.jingtian.composedemo.main.widget.ISimpleNavSeekHandler
import com.jingtian.composedemo.main.widget.NavEntry
import com.jingtian.composedemo.main.widget.SimpleNavHost
import com.jingtian.composedemo.main.widget.SimpleNavHostController
import com.jingtian.composedemo.main.widget.SimpleNavHostController.SimpleNavHostControllerImpl.EmptySimpleNavSeekHandler
import com.jingtian.composedemo.main.widget.NavHostSizeTransitionCreator
import com.jingtian.composedemo.main.widget.rememberSimpleNavHostController
import com.jingtian.composedemo.multiplatform.LowMemorySideEffect
import com.jingtian.composedemo.multiplatform.MultiplatformFile
import com.jingtian.composedemo.multiplatform.SoftRef
import com.jingtian.composedemo.ui.theme.DarkWrapper
import com.jingtian.composedemo.ui.theme.LocalAppColorScheme
import com.jingtian.composedemo.ui.theme.LocalAppPalette
import com.jingtian.composedemo.ui.theme.LocalNativeBackInvoker
import com.jingtian.composedemo.ui.theme.appBackground
import com.jingtian.composedemo.ui.theme.clipRouterPageDeviceRoundCorner
import com.jingtian.composedemo.utils.BitMapCachePool
import com.jingtian.composedemo.utils.CoroutineUtils
import com.jingtian.composedemo.utils.FileStorageUtils
import com.jingtian.composedemo.viewmodels.AlbumViewModel
import com.jingtian.composedemo.viewmodels.AuthSuccess
import com.jingtian.composedemo.viewmodels.AuthViewModel
import com.jingtian.composedemo.viewmodels.GlobalSnapBar
import com.jingtian.composedemo.viewmodels.albumViewModel
import com.jingtian.composedemo.viewmodels.authViewModel
import com.jingtian.composedemo.web.CommonWebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
expect fun rememberNativeBackInvoker(): (suspend () -> Unit)

class PredictiveBackVisualState {
    val anim = Animatable(initialValue = 1f)
    val progress = mutableFloatStateOf(0f)
    val swipeEdge = mutableIntStateOf(BackEventCompat.EDGE_RIGHT)
    val isEnable = mutableStateOf(false)
    val backState = mutableIntStateOf(STATE_IDLE)

    companion object {
        const val STATE_IDLE = 0
        const val STATE_START = 1
        const val STATE_END = 2
        const val STATE_CANCEL = 3
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun rememberPredictiveBackVisualState(
    state: PredictiveBackVisualState = remember { PredictiveBackVisualState() },
    isEnable: Boolean,
    animationSpec: (Float, Float) -> AnimationSpec<Float> = { targetValue: Float, currentValue: Float ->
        val leftAnimDuration = (abs(targetValue - currentValue) * 380).roundToInt()
        tween(
            durationMillis = leftAnimDuration,
            easing = FastOutSlowInEasing
        )
    },
    onPredicableBackFinish: suspend () -> Unit = {},
): State<Float> {
    val authViewModel = authViewModel()
    val isVisible by authViewModel.isVisible
    val isLocked by authViewModel.isLocked
    val anim = state.anim
    var backState by state.backState
    var progress by state.progress
    var swipeEdge by state.swipeEdge
    var enable by state.isEnable
    val externalScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleObserver = remember {
        object : DefaultLifecycleObserver {
            private fun resetState() {
                enable = true
                backState = STATE_IDLE
                progress = 0f
            }

            override fun onStart(owner: LifecycleOwner) {
                resetState()
            }

            override fun onResume(owner: LifecycleOwner) {
                resetState()
            }
        }
    }
    DisposableEffect(Unit) {
        lifecycleOwner.lifecycle.addObserver(observer = lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer = lifecycleObserver)
        }
    }
    PredictiveBackHandler(enabled = enable && isEnable) { backFlow ->
        try {
            progress = 0f
            backState = STATE_START
            backFlow.collect { event ->
                progress = event.progress
                swipeEdge = event.swipeEdge
            }
            progress = 1f
            backState = STATE_END
            enable = false
        } catch (e: CancellationException) {
            progress = 0f
            backState = STATE_CANCEL
            enable = true
            throw e
        } finally {

        }
    }
    LaunchedEffect(progress, isVisible, isLocked, backState) {
        if ((backState == STATE_CANCEL || backState == STATE_IDLE) && !isLocked && isVisible) {
            if (anim.value <= 0 || (anim.isRunning && anim.targetValue <= 0f)) {
                return@LaunchedEffect
            }
            if (backState == STATE_IDLE) {
                anim.snapTo(1f)
            }
            anim.animateTo(targetValue = 0f, animationSpec(0f, anim.value))
        } else if (isLocked || !isVisible || backState == STATE_END) {
//            if (anim.value >= 1f || (anim.isRunning && anim.targetValue >= 1f)) {
//                return@LaunchedEffect
//            }
            if (!isVisible) {
                anim.snapTo(1f)
            } else {
                anim.animateTo(targetValue = 1f, animationSpec = animationSpec(1f, anim.value))
            }
            if (backState == STATE_END) {
                withFrameNanos { }
                externalScope.launch(Dispatchers.Main) {
                    onPredicableBackFinish.invoke()
                }
            }
        } else {
            anim.snapTo(progress)
        }
    }
    return anim.asState()
}

@Composable
fun PasswordGuardedMain(onPasswordChecked: () -> Unit = {}) {
    if (BuildKonfig.isDemo) {
        DemonstrationMain()
        return
    }
    val authViewModel: AuthViewModel = authViewModel()
    var isVisible by authViewModel.isVisible
    val finalVisible by authViewModel.finalVisible

    fun doAuth() {
        authViewModel.login { authResult ->
            when (authResult) {
                is AuthSuccess -> {
                    onPasswordChecked()
                }
            }
        }
    }

    val lifecycleObserver = remember {
        object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                authViewModel.onStop(owner)
            }

            override fun onPause(owner: LifecycleOwner) {
                authViewModel.onPause(owner)
            }

            override fun onResume(owner: LifecycleOwner) {
                if (!JumpOnPurposeMarkHolder.isJumpOnPurpose.value) {
                    isVisible = false
                }
                authViewModel.onResume(owner)
                doAuth()
            }

            override fun onStart(owner: LifecycleOwner) {
                if (!JumpOnPurposeMarkHolder.isJumpOnPurpose.value) {
                    isVisible = false
                }
                authViewModel.onStart(owner)
            }
        }
    }
    Main(visible = finalVisible) {
        doAuth()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(Unit) {
        lifecycleOwner.lifecycle.addObserver(observer = lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer = lifecycleObserver)
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
class MainState(
    val naviController: SimpleNavHostController,
) {
    companion object {
        const val TRANSITION_ANIM_DURATION = 360
        const val ENTER_INITIAL_SCALE: Float = 0.8f
    }

    var menuItemsEntity by mutableStateOf(emptyList<Album>())
    var menuServersEntity by mutableStateOf(emptyList<HttpServerEntity>())
    var menuItemsEntityInitialized by mutableStateOf(false)
    val viewModel: AlbumViewModel = albumViewModel()
    var currentSelectedAlbum by mutableStateOf<IndexedValue<Album>?>(null)
    val albumListChange by viewModel.albumListChange
    val albumServerListChange by viewModel.albumServerListChange
    val galleryStateHolderMap = mutableStateMapOf<Long, SoftRef<GalleryStateHolder>>()

    val navBackStackEntry get() = naviController.currentBackStackEntry

    val galleryStateHolder
        get() = currentSelectedAlbum?.value?.albumId?.let {
            galleryStateHolderMap[it]?.get()
        }

    val isOnTop get() = navBackStackEntry == Gallery

    val isBackEnable: Boolean
        get() {
            val canClose = menuItemsEntity.isNotEmpty() || !isOnTop
            return if (!isOnTop) {
                navBackStackEntry == Drawer && !canClose
            } else {
                true
            }
        }

    val routerController = MainRouterController(naviController, this)

    val enterTransition: NavHostEnterTransitionCreator = { swipeEdge ->
        val orientation = when (swipeEdge) {
            BackEventCompat.EDGE_LEFT -> 1
            else -> -1
        }
        val scale = scaleIn(
            initialScale = ENTER_INITIAL_SCALE,
            animationSpec = tween(
                durationMillis = TRANSITION_ANIM_DURATION,
                easing = LinearEasing
            )
        )
        val slide = slideIn(
            animationSpec = tween(
                durationMillis = TRANSITION_ANIM_DURATION,
                easing = LinearEasing
            )
        ) { IntOffset(orientation * it.width, 0) }
        scale + slide
    }

    val sizeTransition: NavHostSizeTransitionCreator = { _ ->
        null
    }

    val navHostExitTransitionCreator: NavHostExitTransitionCreator = { swipeEdge ->
        val orientation = when (swipeEdge) {
            BackEventCompat.EDGE_LEFT -> 1
            else -> -1
        }
        val slide = slideOut(
            animationSpec = tween(
                durationMillis = TRANSITION_ANIM_DURATION,
                easing = LinearEasing
            ),
            targetOffset = {
                IntOffset(
                    orientation * it.width,
                    0
                )
            }
        )
        val scale = scaleOut(
            animationSpec = keyframes { // ios要用keyframe 大小才不会乱
                durationMillis = TRANSITION_ANIM_DURATION
                1f at 0
                ENTER_INITIAL_SCALE at TRANSITION_ANIM_DURATION
            },
            targetScale = ENTER_INITIAL_SCALE
        )
        slide + scale
    }

    var currentWebViewFile by mutableStateOf<Pair<FileInfo?, MultiplatformFile?>>(null to null)
    var currentImageViewer by mutableStateOf<AlbumItemRelation?>(null)
    var currentImageViewerFile by mutableStateOf<MultiplatformFile?>(null)
    var currentVideoPlayer by mutableStateOf<AlbumItemRelation?>(null)
    var currentAudioPlayer by mutableStateOf<AlbumItemRelation?>(null)
    var currentHttpFeed by mutableStateOf<Pair<HttpServerEntity, Album>?>(null)

    fun updateSelectedValue(list: List<Album>): IndexedValue<Album>? {
        val currentSelectedAlbum = currentSelectedAlbum
        if (currentSelectedAlbum != null) {
            val lastSelectedIndex = currentSelectedAlbum.index
            val lastSelectedAlbumId = currentSelectedAlbum.value.albumId
            val findId = list.withIndex().find { it.value.albumId == lastSelectedAlbumId }
            if (findId != null) {
                return findId
            }
            if (lastSelectedIndex < list.size) {
                return IndexedValue(lastSelectedIndex, list.get(lastSelectedIndex))
            }
            return list.asReversed().withIndex().firstOrNull()
        } else {
            return list.withIndex().firstOrNull()
        }
    }

    @Composable
    fun InstallSideEffects() {
        // 登录后拉取远端数据
        if (BuildKonfig.isRemote) {
            LaunchedEffect(Unit) {
                viewModel.refreshRemote()
            }
        }

        // 收到albumListChange通知 更新数据
        LaunchedEffect(albumListChange) {
            withContext(Dispatchers.IO) {
                val value = viewModel.menuItems()
                val nextSelectedAlbum = updateSelectedValue(value)
                withContext(Dispatchers.Main) {
                    menuItemsEntity = value
                    currentSelectedAlbum = nextSelectedAlbum
                    menuItemsEntityInitialized = true
                }
            }
        }

        LaunchedEffect(albumServerListChange) {
            withContext(Dispatchers.IO) {
                val serverList = DataBase.dbImpl.getHttpServerDao().getAllHttpServer()
                withContext(Dispatchers.Main) {
                    menuServersEntity = serverList
                }
            }
        }

        // 内存紧张信号
        LowMemorySideEffect(galleryStateHolderMap) {
            galleryStateHolderMap.clear()
            FileStorageUtils.onLowMem()
            BitMapCachePool.onLowMem()
        }

        // 导航栈变化 初始化完成
        LaunchedEffect(menuItemsEntityInitialized, isOnTop) {
            val canClose = menuItemsEntity.isNotEmpty() || !isOnTop
            if (!canClose && isOnTop && menuItemsEntityInitialized) {
                val noAlbumToast = "没有任何合集，先创建合集吧"
                if (viewModel.currentBackgroundTask.value?.equals(noAlbumToast) != true) {
                    viewModel.sendMessage(noAlbumToast)
                }
                naviController.navigateTo(Drawer)
            }
        }
    }
    val predictiveState: PredictiveBackVisualState = PredictiveBackVisualState()

    @Composable
    fun InstallBackHandlers(): State<Float> {
        val galleryBackEnable = galleryStateHolder?.backEnable ?: false
        val backEnable = galleryBackEnable
        BackPressHandler(backEnable) {
            if (galleryStateHolder?.onBackPressed() == true) {
                true
            } else {
                false
            }
        }
        val canClose = menuItemsEntity.isNotEmpty()
        val handlerByNavHost =
            !isOnTop && !(naviController.secondLastBackStackEntry == Gallery && !canClose)
        naviController.shouldHandleBack = handlerByNavHost
        val nativeBackInvoker = LocalNativeBackInvoker.current
        return rememberPredictiveBackVisualState(state = predictiveState, !handlerByNavHost && !backEnable) {
            nativeBackInvoker.invoke()
            authViewModel().lock()
        }
    }
}

@Composable
private fun rememberMainState(): MainState {
    val naviController = rememberSimpleNavHostController()
    return remember {
        MainState(naviController = naviController)
    }
}

@Composable
fun Main(
    visible: Boolean = true,
    onVisibleRequest: () -> Unit = {}
) {
    val mainState = rememberMainState()
    mainState.Main(visible, onVisibleRequest)
}

val LocalPredictiveVisual = compositionLocalOf(structuralEqualityPolicy()) { PredictiveBackVisualState() }

fun Modifier.consumeAllGesture(): Modifier {
    return Modifier.pointerInput(Unit) {
        awaitEachGesture {
            while (true) {
                awaitPointerEvent().changes.forEach { it.consume() }
            }
        }
    }
}

@Composable
private fun MainState.Main(
    visible: Boolean = true,
    onVisibleRequest: () -> Unit = {}
) {
    if (BuildKonfig.isDemo) {
        DemonstrationMain()
        return
    }
    val scope = rememberCoroutineScope()
    val predictiveBackVisualState = InstallBackHandlers()
    val modifier = if (visible) {
        Modifier.fillMaxSize()
    } else {
        Modifier.fillMaxSize().consumeAllGesture()
    }

    val density = LocalDensity.current

    CompositionLocalProvider(
        LocalRouterController provides routerController,
        LocalPredictiveVisual provides predictiveState,
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
                .predictiveBackVisual(predictiveBackVisualState = predictiveBackVisualState)
                .drawerGesture(naviController)
        ) {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                contentWindowInsets = physicalWindowInsets(ScaffoldDefaults.contentWindowInsets),
                snackbarHost = {
                    GlobalSnapBar()
                }
            ) { _ ->

                Gallery(
                    galleryStateHolderMap,
                    currentSelectedAlbum,
                    menuItemsEntity,
                    naviController
                )

                SimpleNavHost(
                    modifier = Modifier,
                    simpleNavHostController = naviController,
                    initialDestination = Gallery,
                    enterTransition = enterTransition,
                    exitTransition = navHostExitTransitionCreator,
                    sizeTransition = sizeTransition,
                    mapBuilder = remember(menuItemsEntity) {
                        {
                            composable(Gallery) {
                            }

                            composable(Settings) {
                                SettingsPage(naviController)
                            }

                            composable(Drawer) {
                                Drawer()
                            }

                            composable(WebView) { entry ->
                                WebView(entry)
                            }

                            composable(ImageViewer) {
                                val currentImageViewer = currentImageViewer
                                if (currentImageViewer != null) {
                                    ImagePlayer(
                                        state = rememberImagePlayerState(initialShowMask = false),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clipRouterPageDeviceRoundCorner(),
                                        uri = currentImageViewer
                                    )
                                } else {
                                    val currentImageViewerFile = currentImageViewerFile
                                    if (currentImageViewerFile != null) {
                                        ImagePlayer(
                                            state = rememberImagePlayerState(initialShowMask = false),
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clipRouterPageDeviceRoundCorner(),
                                            uri = currentImageViewerFile
                                        )
                                    }
                                }
                            }

                            composable(VideoPlayer) {
                                val currentVideoPlayer = currentVideoPlayer
                                if (currentVideoPlayer != null) {
                                    VideoPlayer(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clipRouterPageDeviceRoundCorner(),
                                        uri = currentVideoPlayer,
                                        uiVideoPlayerState = rememberUIVideoPlayerState(initialShowMask = false)
                                    )
                                }
                            }

                            composable(AudioPlayer) {
                                val currentAudioPlayer = currentAudioPlayer
                                if (currentAudioPlayer != null) {
                                    AudioPlayer(
                                        modifier = Modifier.fillMaxSize()
                                            .clipRouterPageDeviceRoundCorner(),
                                        albumItemRelation = currentAudioPlayer,
                                        onEditRequest = {}
                                    )
                                }
                            }

                            composable(Feed) {
                                galleryStateHolder?.let {
                                    FlowFeed(itemList = it.filteredItemListState, album = it.album.value, totalLabelList = it.totalLabelListState)
                                }
                            }

                            composable(HttpFeed) {
                                currentHttpFeed?.let { (server, album) ->
                                    HttpFeed(server, album)
                                }
                            }
                        }
                    }
                )
            }
            if (!visible) {
                Box(
                    modifier = Modifier.fillMaxSize()
                        .physicalWindowInsetsPadding(WindowInsets.systemGestures).pointerInput(Unit) {
                            detectTapGestures(onTap = {
                                onVisibleRequest()
                            })
                        })
            }
        }
    }

    InstallSideEffects()
}

@Composable
private fun MainState.Drawer() {
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .fillMaxHeight()
            .fillMaxWidth()
            .clipRouterPageDeviceRoundCorner()
            .background(LocalAppColorScheme.current.background)
            .physicalWindowInsetsPadding(
                WindowInsets.navigationBars.only(
                    WindowInsetsSides.Vertical + WindowInsetsSides.Start
                )
            )
    ) {
        MainDrawer(menuItemsEntity, menuServersEntity, onAlbumSelected = { index, album ->
            currentSelectedAlbum = IndexedValue(index, album)
            scope.launch {
                routerController.toGallery()
            }
        })
    }
}

@Composable
fun MainState.WebView(entry: NavEntry) {
    var snapShotTaker: suspend () -> Unit by remember { mutableStateOf({}) }
    CommonWebView(
        modifier = Modifier.fillMaxSize().clipRouterPageDeviceRoundCorner().appBackground().physicalWindowInsetsPadding(
            WindowInsets.systemBars
        ), currentWebViewFile.second
    ) {
        snapShotTaker = {
            val storageId = currentWebViewFile.first?.storageId ?: DataBase.INVALID_ID
            val uriExtension = currentWebViewFile.first?.extension
            val bitmap = this.takeSnapshot()
            CoroutineUtils.runIOTask({
                BitMapCachePool.invalid(storageId, FileType.HTML)
                BitMapCachePool.saveThumbnail(
                    FileInfo(
                        storageId = storageId,
                        fileType = FileType.HTML,
                        extension = uriExtension ?: "html"
                    )
                ) {
                    bitmap
                }
            }) {
                viewModel.imageInvalid.value = storageId
            }
        }
    }
    entry.callback = snapShotTaker
}

class DrawerGestureState(
    private val naviController: SimpleNavHostController,
    private val paddings: State<Rect>,
) {
    private var seekHandler: ISimpleNavSeekHandler? =
        null// by mutableStateOf<ISimpleNavSeekHandler?>(null)
    private var seekProgress = 0f
    private var firstEventOffsetX = -1f
    private var firstEventOffsetY = -1f
    private var isPush = true
    private var isDragInSafeArea: Boolean = false
    private val velocityTracker = VelocityTracker()

    private fun PointerInputScope.ensureCurrentSeekHandler(): ISimpleNavSeekHandler {
        seekHandler?.let { return it }
        if ((naviController.currentBackStackEntry == Feed || naviController.currentBackStackEntry == VideoPlayer) && firstEventOffsetY > size.height * 0.5) {
            return EmptySimpleNavSeekHandler(Feed)
        }
        isPush = naviController.currentBackStackEntry == Gallery
        val target = if (isPush) {
            if (seekProgress <= 0) {
                Feed
            } else {
                Drawer
            }
        } else {
            naviController.secondLastBackStackEntry ?: Gallery
        }
        return naviController.seekHandler(target).also {
            seekHandler = it
        }
    }

    fun handler(): PointerInputEventHandler {
        return PointerInputEventHandler {
            detectDragGestures(
                onDragStart = {
                    seekProgress = 0f
                    firstEventOffsetX = -1f
                    firstEventOffsetY = -1f
                    isDragInSafeArea = false
                    velocityTracker.resetTracking()
                },
                onDragEnd = {
                    val revoke = if (abs(seekProgress) >= 0.3) {
                        false
                    } else {
                        val velocity = velocityTracker.calculateVelocity().x
                        if (abs(velocity) >= viewConfiguration.minimumFlingVelocity && !((velocity >= 0) xor (seekProgress >= 0f))) {
                            false
                        } else {
                            true
                        }
                    }
                    if (revoke) {
                        ensureCurrentSeekHandler().revoke()
                    } else {
                        ensureCurrentSeekHandler().finish()
                    }
//                    logD("seekHandler") {
//                        "seekProgress=$seekProgress, calculateVelocity=${velocityTracker.calculateVelocity()}, flingVelocity=$flingVelocity"
//                    }
                    seekHandler = null
                    seekProgress = 0f
                    firstEventOffsetX = -1f
                    firstEventOffsetY = -1f
                    isDragInSafeArea = false
                    velocityTracker.resetTracking()
                },
                onDragCancel = {
                    ensureCurrentSeekHandler().revoke()
                    seekHandler = null
                    seekProgress = 0f
                    firstEventOffsetX = -1f
                    firstEventOffsetY = -1f
                    isDragInSafeArea = false
                    velocityTracker.resetTracking()
                },
                onDrag = { change: PointerInputChange, dragAmount: Offset ->
                    if (firstEventOffsetX == -1f || firstEventOffsetY == -1f) {
                        firstEventOffsetX = change.position.x
                        firstEventOffsetY = change.position.y
                        if (firstEventOffsetX !in paddings.value.left..size.width - paddings.value.right || firstEventOffsetY !in paddings.value.top..size.height - paddings.value.bottom) {
                            isDragInSafeArea = false
                            return@detectDragGestures
                        }
                        isDragInSafeArea = true
                    }
                    if (!isDragInSafeArea) {
                        return@detectDragGestures
                    }
                    val currentSeekProgress = (seekProgress + dragAmount.x / size.width.toFloat())
                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                    if (seekProgress == 0f) {
                        seekProgress = currentSeekProgress.coerceIn(-1f, 1f)
                        ensureCurrentSeekHandler().init()
                    } else if (seekProgress > 0f && currentSeekProgress > 0f) {
                        seekProgress = currentSeekProgress.coerceIn(0f, 1f)
                    } else if (seekProgress < 0f && currentSeekProgress < 0f) {
                        seekProgress = currentSeekProgress.coerceIn(-1f, 0f)
                    }
                    val handler = ensureCurrentSeekHandler()
                    handler.seekTo(
                        abs(seekProgress), if ((seekProgress <= 0) xor isPush) {
                            BackEventCompat.EDGE_RIGHT
                        } else {
                            BackEventCompat.EDGE_LEFT
                        }
                    )
                }
            )
        }
    }


}

@Composable
private fun Modifier.drawerGesture(naviController: SimpleNavHostController): Modifier {
    if (naviController.currentBackStackEntry == WebView) {
        return this
    }
    val windowInsets = physicalWindowInsets(WindowInsets.systemGestures)
    val ltr = LocalLayoutDirection.current
    val density = LocalDensity.current
    val paddings = rememberUpdatedState(
        Rect(
            left = windowInsets.getLeft(density, ltr).toFloat(),
            top = windowInsets.getTop(density).toFloat(),
            right = windowInsets.getRight(density, ltr).toFloat(),
            bottom = windowInsets.getBottom(density).toFloat(),
        )
    )
    val drawerGestureState = remember(naviController) {
        DrawerGestureState(naviController, paddings)
    }
    return this.pointerInput(Unit, drawerGestureState.handler())
}
