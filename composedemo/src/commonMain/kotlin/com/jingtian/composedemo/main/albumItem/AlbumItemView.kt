package com.jingtian.composedemo.main.albumItem

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.jingtian.composedemo.multiplatform.WeakRef
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jingtian.composedemo.BuildKonfig
import com.jingtian.composedemo.base.AppThemeText
import com.jingtian.composedemo.dao.DataBase
import com.jingtian.composedemo.dao.model.FileInfo
import com.jingtian.composedemo.dao.model.FileType
import com.jingtian.composedemo.dao.model.relation.AlbumItemRelation
import com.jingtian.composedemo.main.labels.LabelView
import com.jingtian.composedemo.main.widget.RankLabel
import com.jingtian.composedemo.main.widget.ScoreStar
import com.jingtian.composedemo.navigation.rememberAlbumLauncher
import com.jingtian.composedemo.ui.theme.LocalAppPalette
import com.jingtian.composedemo.ui.theme.LocalSecondaryTextStyle
import com.jingtian.composedemo.utils.BitMapCachePool
import com.jingtian.composedemo.utils.FileStorageUtils
import com.jingtian.composedemo.utils.dpValue
import com.jingtian.composedemo.utils.getOrPutRef
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.jingtian.composedemo.base.resources.getPainter
import com.jingtian.composedemo.base.resources.DrawableIcon
import com.jingtian.composedemo.base.resources.getAppCheckIcon
import com.jingtian.composedemo.demonstration.gradient.addHorizontalEdgeMask
import com.jingtian.composedemo.demonstration.gradient.addVerticalEdgeMask
import com.jingtian.composedemo.main.labels.LocalLabelViewConfig
import com.jingtian.composedemo.multiplatform.MultiplatformFile
import com.jingtian.composedemo.multiplatform.SoftRef
import com.jingtian.composedemo.multiplatform.logD
import com.jingtian.composedemo.utils.getOrPutSoftRef
import com.jingtian.composedemo.viewmodels.AlbumViewModel
import com.jingtian.composedemo.viewmodels.albumViewModel
import com.jingtian.composedemo.web.CommonWebView
import kotlinx.coroutines.IO

class AlbumItemViewStateHolder(
    val viewModel: AlbumViewModel,
    val albumItemRelation: AlbumItemRelation,
    val size: Dp,
    val padding: Dp,
    val currentSelectedItem: SnapshotStateMap<Long, AlbumItemRelation>,
    val enterEditState: MutableState<Boolean>,
    val itemSelectStateChangeState: MutableState<Long>,
    val showEditDialogState: MutableState<AlbumItemRelation?>
) {
    var imageBitmap by mutableStateOf<ImageBitmap?>(null)
    var itemName by mutableStateOf(albumItemRelation.albumItem.itemName)
    var itemDesc by mutableStateOf(albumItemRelation.albumItem.desc)
    var itemRank by mutableStateOf(albumItemRelation.albumItem.rank)
    var itemScore by mutableFloatStateOf(albumItemRelation.albumItem.score)
    var itemLabel by mutableStateOf(albumItemRelation.labelInfos)
    var imageResource: DrawableIcon? by mutableStateOf(DrawableIcon.DrawableLoadFailed)
    var intrinsicRatio by mutableFloatStateOf(
        albumItemRelation.fileInfo.aspectRatio()
    )

    init {
//        Log.d("jingtian", "initHolder: ${albumItemRelation.fileInfo.fileType.name}, ${albumItemRelation.fileInfo.storageId}")
    }

    private fun FileInfo.aspectRatio(): Float {
        return (this.intrinsicWidth.toFloat() / this.intrinsicHeight.toFloat()).takeIf {
            this.intrinsicHeight > 0 && this.intrinsicWidth > 0
        } ?: 1f
    }

    private fun ImageBitmap.aspectRatio(): Float {
        return (this.width.toFloat() / this.height.toFloat()).takeIf {
            this.width > 0 && this.height > 0
        } ?: 1f
    }

    var webViewUri: MultiplatformFile? by mutableStateOf(null)

    suspend fun fetchImage(scope: CoroutineScope, density: Density) {
//        Log.d("jingtian", "fetchImage: ${albumItemRelation.fileInfo.fileType.name}, ${albumItemRelation.fileInfo.storageId}")
        withContext(Dispatchers.IO) {
            val uri = albumItemRelation.fileInfo.getFileUri() ?: return@withContext
            val fileType = albumItemRelation.fileInfo.fileType
            when (fileType) {
                FileType.IMAGE -> {
                    val (_, image) = BitMapCachePool.loadImage(
                        albumItemRelation.fileInfo,
                        with(density) {
                            size.roundToPx()
                        },
                    )
                    val bitmap = image
                    withContext(Dispatchers.Main) {
                        imageBitmap = bitmap
                        bitmap?.aspectRatio()?.let {
                            viewModel.updateAspectRatio(albumItemRelation.fileInfo, bitmap.width, bitmap.height)
                            intrinsicRatio = it
                        }
                    }
                }

                FileType.VIDEO -> {
                    FileStorageUtils.getThumbnail(
                        albumItemRelation.fileInfo,
                        scope, uri,
                        maxWidth = with(density) {
                            size.roundToPx()
                        },
                    ) { bitmap ->
                        imageBitmap = bitmap
                        bitmap?.aspectRatio()?.let {
                            viewModel.updateAspectRatio(albumItemRelation.fileInfo, bitmap.width, bitmap.height)
                            intrinsicRatio = it
                        }
                    }
                }

                FileType.AUDIO -> {
                    imageResource = DrawableIcon.DrawableMusic
                    FileStorageUtils.getThumbnail(
                        albumItemRelation.fileInfo,
                        scope, uri,
                        maxWidth = with(density) {
                            size.roundToPx()
                        },
                    ) { bitmap ->
                        imageBitmap = bitmap
                        bitmap?.aspectRatio()?.let {
                            viewModel.updateAspectRatio(albumItemRelation.fileInfo, bitmap.width, bitmap.height)
                            intrinsicRatio = it
                        }
                    }
                }

                FileType.RegularFile -> {
                    intrinsicRatio = 1f
                    viewModel.updateAspectRatio(albumItemRelation.fileInfo, 1, 1)
                    imageResource = DrawableIcon.DrawableFile
                    imageBitmap = null
                }

                FileType.HTML -> {
                    intrinsicRatio = 1f
                    viewModel.updateAspectRatio(albumItemRelation.fileInfo, 1, 1)
                    imageResource = DrawableIcon.DrawableChrome
                    imageBitmap = null
                    FileStorageUtils.getThumbnail(
                        albumItemRelation.fileInfo,
                        scope, uri,
                        maxWidth = with(density) {
                            size.roundToPx()
                        },
                    ) { bitmap ->
                        imageBitmap = bitmap
                        if (bitmap == null && BuildKonfig.isAndroid) {
                            imageResource = null
                            webViewUri = uri
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumItemView(
    albumViewMap: SnapshotStateMap<Triple<Long, Long, Long>, SoftRef<AlbumItemViewStateHolder>>,
    albumItemRelation: AlbumItemRelation,
    size: Dp,
    padding: Dp,
    gallerySearchEnabled: Boolean,
    currentSelectedItem: SnapshotStateMap<Long, AlbumItemRelation>,
    enterEditState: MutableState<Boolean>,
    itemSelectStateChangeState: MutableState<Long>,
    showEditDialogState: MutableState<AlbumItemRelation?>
) {
    val itemId = Triple(albumItemRelation.albumItem.itemId ?: DataBase.INVALID_ID, albumItemRelation.albumItem.fileId, albumItemRelation.fileInfo.storageId) ?: return
    val viewModel: AlbumViewModel = albumViewModel()
    val stateHolder = remember(itemId) {
        albumViewMap.getOrPutSoftRef(itemId) {
//                Log.d("jingtian", "AlbumItemView: getOrPut ${itemId}, ${albumViewMap.hashCode()}")
            AlbumItemViewStateHolder(
                viewModel,
                albumItemRelation,
                size,
                padding,
                currentSelectedItem,
                enterEditState,
                itemSelectStateChangeState,
                showEditDialogState
            )
        }
    }
    CompositionLocalProvider(
        LocalLabelViewConfig provides LocalLabelViewConfig.current.copy(
            fontSize = 13.sp,
            innerVerticalPadding = 1.dp,
            viewHeight = 24.dp
        )
    ) {
        stateHolder.AlbumItemView(isInSearchMode = gallerySearchEnabled)
    }
}

@Composable
fun AlbumItemViewStateHolder.AlbumItemView(isInSearchMode: Boolean) {
    val labelViewConfig = LocalLabelViewConfig.current
    val verticalPadding = 3.dp
    val scope = rememberCoroutineScope()
    val itemId = albumItemRelation.albumItem.itemId ?: DataBase.INVALID_ID
    val isSelected = currentSelectedItem.containsKey(itemId)
    val density = LocalDensity.current
    LaunchedEffect(this, density) {
        fetchImage(scope, density)
    }

    val showItemName = isInSearchMode || when(albumItemRelation.fileInfo.fileType) {
        FileType.IMAGE, FileType.VIDEO -> false
        else -> true
    }

    val fileTypeIcon = when (albumItemRelation.fileInfo.fileType) {
        FileType.IMAGE -> DrawableIcon.DrawablePicIcon
        FileType.VIDEO -> DrawableIcon.DrawableVideoIcon
        FileType.AUDIO -> DrawableIcon.DrawableMusicIcon
        FileType.HTML -> DrawableIcon.DrawableWebIcon
        FileType.RegularFile -> DrawableIcon.DrawableDocIcon
    }

    val albumItemLauncher = rememberAlbumLauncher { result->
        if (result.toInt() == -1) {
            scope.launch {
                fetchImage(scope, density)
            }
        }
    }

    val imageInvalid = viewModel.imageInvalid

    LaunchedEffect(imageInvalid.value) {
        if (imageInvalid.value == this@AlbumItemView.albumItemRelation.fileInfo.storageId) {
            scope.launch {
                fetchImage(scope, density)
                viewModel.imageInvalid.value = DataBase.INVALID_ID
            }
        }
    }
    val itemWidth = remember { mutableIntStateOf(0) }
    Column(Modifier
        .fillMaxWidth()
        .onSizeChanged {
            itemWidth.value = it.width
        }
        .pointerInput(this@AlbumItemView) {
            detectTapGestures(onLongPress = {
//                enterEditState.value = true
//                itemSelectStateChangeState.value += 1
                showEditDialogState.value = albumItemRelation
            },
                onTap = {
                    if (enterEditState.value) {
                        val itemId = albumItemRelation.albumItem.itemId ?: DataBase.INVALID_ID
                        if (currentSelectedItem.containsKey(itemId)) {
                            currentSelectedItem.remove(itemId)
                        } else {
                            currentSelectedItem[itemId] = albumItemRelation
                        }
                        itemSelectStateChangeState.value += 1
                    } else {
//                        println("AlbumItemView: click: ${albumItemRelation.albumItem.itemName}")
                        scope.launch {
                            albumItemLauncher.launch(albumItemRelation)
                        }
                        scope.launch(Dispatchers.IO) {
                            fetchImage(scope, density)
                        }
                    }
                })
        }
        .background(
            color = if (isSelected) LocalAppPalette.current.labelChecked else LocalAppPalette.current.galleryCardBg,
            shape = RoundedCornerShape(padding * 2)
        )
        .clip(RoundedCornerShape(padding * 2))) {

        val currentPickedImage = imageBitmap

        if (enterEditState.value || true) {
            Box(Modifier.fillMaxWidth()) {
                Icon(
                    painter = getPainter(fileTypeIcon),
                    contentDescription = "文件类型图标",
                    modifier = Modifier
                        .padding(vertical = 3.dp)
                        .size(18.dp)
                        .align(Alignment.Center)
                )
                if (enterEditState.value) {
                    Icon(painter = getAppCheckIcon(isSelected), contentDescription = "复选框",
                        Modifier
                            .padding(3.dp)
                            .align(Alignment.CenterEnd)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                color = if (isSelected) {
                                    LocalAppPalette.current.labelChecked
                                } else {
                                    Color.Transparent
                                },
                            )
                            .clickable {
                                if (isSelected) {
                                    currentSelectedItem.remove(itemId)
                                } else {
                                    currentSelectedItem[itemId] = albumItemRelation
                                }
                                itemSelectStateChangeState.value += 1
                            }
                    )
                }
            }
        }
        val hasCardBottom = isInSearchMode || itemDesc.isNotBlank() || itemLabel.isNotEmpty() || showItemName
        val showScore = itemScore > 0
        val scoreHeight = 18.dp
        Box(
            Modifier.fillMaxWidth()
        ) {
            Box(Modifier
                .clip(RoundedCornerShape(padding * 2)).fillMaxWidth().then(
                if (showScore) {
                    Modifier.addVerticalEdgeMask(leftShadowWidthDp = 0.dp, rightShadowWidthDp = scoreHeight)
                } else {
                    Modifier
                }
            )) {
                val imageResource = imageResource
                if (currentPickedImage != null) {
                    Image(
                        bitmap = currentPickedImage,
                        contentDescription = "文件缩略图",
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(intrinsicRatio)
                            .align(Alignment.Center),
                        contentScale = ContentScale.Crop
                    )
                } else if (imageResource != null) {
                    Image(
                        painter = getPainter(imageResource),
                        contentDescription = "文件缩略图",
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(intrinsicRatio)
                            .padding(horizontal = 6.dp)
                            .align(Alignment.Center),
                        contentScale = ContentScale.FillWidth
                    )
                } else if (webViewUri != null) {
                    val density = LocalDensity.current
                    CommonWebView(Modifier
                        .size(with(density) {
                            itemWidth.value.toDp()
                        })
                        .align(Alignment.Center),
                        width = itemWidth.value,
                        height = itemWidth.value,
                        file = webViewUri,
                        enabled = false
                    )
                }
                RankLabel(modifier = Modifier.align(Alignment.TopEnd).padding(top = 3.dp, end = 3.dp), itemRank = itemRank, textHeight = 18.dp, shape = RoundedCornerShape(padding * 2))
            }
            Column(modifier = Modifier.align(Alignment.BottomCenter)) {
                if (showScore) {
                    ScoreStar(itemScore, modifier = Modifier.offset(y = scoreHeight / 2).padding(bottom = verticalPadding, start = padding + labelViewConfig.innerHorizontalPadding, end = padding + labelViewConfig.innerHorizontalPadding), height = scoreHeight)
                }
            }
        }

        if (showScore) {
            Spacer(modifier = Modifier.height(scoreHeight / 2))
        }

        if (hasCardBottom) {
            Spacer(modifier = Modifier.height(verticalPadding))
        }

        if (isInSearchMode || showItemName) {
            AppThemeText(
                itemName,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(bottom = verticalPadding, start = padding + labelViewConfig.innerHorizontalPadding, end = padding + labelViewConfig.innerHorizontalPadding),
                maxLines = 2,
                style = LocalTextStyle.current.copy(
                    textAlign = TextAlign.Start,
                    fontSize = 12.sp,
                    fontWeight = FontWeight(700)
                ),
                overflow = TextOverflow.Ellipsis
            )
            if (itemDesc.isBlank() && itemLabel.isEmpty()) {
                Spacer(Modifier.height(2.dp))
            }
        }

        if (itemDesc.isNotBlank()) {
            OutlinedTextField(
                itemDesc,
                { value ->
                    itemDesc = value
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = verticalPadding, start = padding + labelViewConfig.innerHorizontalPadding, end = padding + labelViewConfig.innerHorizontalPadding),
                label = {
                    AppThemeText("评论")
                },
                maxLines = Int.MAX_VALUE,
                enabled = false,
                textStyle = LocalSecondaryTextStyle.current
            )
        }

        if (itemLabel.isNotEmpty()) {
            LazyRow(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = verticalPadding)
                    .addHorizontalEdgeMask(leftShadowWidthDp = padding + labelViewConfig.innerHorizontalPadding, rightShadowWidthDp = padding + labelViewConfig.innerHorizontalPadding),
                contentPadding = PaddingValues(horizontal = padding)
            ) {
                items(itemLabel.size, key = { index: Int ->
                    itemLabel[index].label
                }) { index: Int ->
                    LabelView(itemLabel[index].label)
                }
            }
        }
    }
}