package com.jingtian.composedemo.main.dialog

import AdaptiveColumn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.staggeredgrid.LazyHorizontalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.jingtian.composedemo.BuildKonfig
import com.jingtian.composedemo.base.AppThemeDialog
import com.jingtian.composedemo.base.AppThemeDialogState
import com.jingtian.composedemo.base.AppThemeText
import com.jingtian.composedemo.base.copy
import com.jingtian.composedemo.base.platformDialogProperties
import com.jingtian.composedemo.base.screenHeight
import com.jingtian.composedemo.base.screenWidth
import com.jingtian.composedemo.dao.model.Album
import com.jingtian.composedemo.dao.model.FileType
import com.jingtian.composedemo.dao.model.ItemRank
import com.jingtian.composedemo.main.drawer.ImmutableDrawerMenuItem
import com.jingtian.composedemo.main.labels.CheckableLabelView
import com.jingtian.composedemo.main.labels.EditableLabelView
import com.jingtian.composedemo.main.widget.RankChooser
import com.jingtian.composedemo.main.widget.ScoreChooser
import com.jingtian.composedemo.multiplatform.MultiplatformFile
import com.jingtian.composedemo.navigation.rememberDocumentPicker
import com.jingtian.composedemo.ui.theme.LocalAppPalette
import com.jingtian.composedemo.ui.theme.LocalAppUIConstants
import com.jingtian.composedemo.utils.BitMapCachePool
import com.jingtian.composedemo.utils.FileStorageUtils
import com.jingtian.composedemo.utils.dpValue
import com.jingtian.composedemo.utils.splitByWhiteSpace
import com.jingtian.composedemo.viewmodels.AlbumViewModel
import com.jingtian.composedemo.web.CommonWebView
import kotlinx.coroutines.launch
import kotlin.math.min
import com.jingtian.composedemo.base.resources.getPainter
import com.jingtian.composedemo.base.resources.DrawableIcon
import com.jingtian.composedemo.demonstration.gradient.addHorizontalEdgeMask
import com.jingtian.composedemo.main.labels.LocalLabelViewConfig
import com.jingtian.composedemo.main.remote.ServerStorage
import com.jingtian.composedemo.main.remote.ServerType
import com.jingtian.composedemo.main.remote.SftpServer
import com.jingtian.composedemo.main.remote.SftpServerDescView
import com.jingtian.composedemo.main.remote.toHolder
import com.jingtian.composedemo.main.widget.ScoreStar
import com.jingtian.composedemo.navigation.IDocumentPicker
import com.jingtian.composedemo.navigation.IDocumentTreePicker
import com.jingtian.composedemo.navigation.rememberDocumentTreePicker
import com.jingtian.composedemo.ui.theme.LayoutStyle
import com.jingtian.composedemo.ui.theme.LocalLayoutStyle
import com.jingtian.composedemo.ui.theme.appBackgroundV2
import com.jingtian.composedemo.ui.theme.clipDeviceRoundCorner
import com.jingtian.composedemo.ui.theme.deviceRoundCornerPaddings
import com.jingtian.composedemo.ui.theme.dialogSize
import com.jingtian.composedemo.ui.theme.editDialogSize
import com.jingtian.composedemo.utils.deviceRealDp
import com.jingtian.composedemo.viewmodels.albumViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.io.files.SystemFileSystem

private class AddItemDialogState(val album: Album) {

    var currentSelectedServer by mutableStateOf<SftpServer?>(null)
    val labelListState = LazyStaggeredGridState(0, 0)

    var pickedImage by mutableStateOf<ImageBitmap?>(null)
    var itemName by mutableStateOf("")
    var itemDesc by mutableStateOf("")
    var itemRank by mutableStateOf(ItemRank.NONE)
    val selectedTotalLabelList = mutableStateMapOf<String, String>()
    var itemScore by mutableFloatStateOf(0.0f)
    val itemLabel = mutableStateListOf<String>()
    val itemLabelSet = mutableStateMapOf<String, String>()
    var webSnapShotTaker: (suspend ()-> ImageBitmap)? by mutableStateOf(null)
    var serverList = ServerStorage.getStorage<SftpServer>(ServerType.SFTP).allServer()

    var selectedUri by mutableStateOf<MultiplatformFile?>(null)
    var imageResource by mutableStateOf(DrawableIcon.DrawableUploadToCloud)
    val viewModel: AlbumViewModel = albumViewModel()

    var currentSelectedAlbum by mutableStateOf(album)
    var selectedFileType by mutableStateOf<FileType?>(null)

    var openAlbumList by mutableStateOf(false)
    var openServerList by mutableStateOf(false)
    var addItemValue by mutableStateOf("")
    var isUploadingFile = mutableStateOf(false)

    fun sendBusyMessage(albumViewModel: AlbumViewModel) {
        albumViewModel.sendMessage("正在上传中 请稍后~")
    }
    fun importDocumentTreeAndUpload(albumViewModel: AlbumViewModel, onFinish:() -> Unit) {
        if (isUploadingFile.value) {
            sendBusyMessage(albumViewModel)
            return
        }
        val selectedUri = selectedUri
        if (selectedUri == null) {
            albumViewModel.sendMessage("还没有选择目录呢")
            return
        }
        val selectedServer = currentSelectedServer
        if (selectedServer == null) {
            albumViewModel.sendMessage("还没有选择服务器呢")
            return
        }
        isUploadingFile.value = true
        albumViewModel.uploadFiles(album, selectedServer, selectedUri, itemRank, itemDesc, itemScore, itemLabelSet.keys) {
            isUploadingFile.value = false
            onFinish()
        }
    }

    fun saveItem(scope: CoroutineScope, importDocumentTree: Boolean, onDismiss: () -> Unit) {
        if (isUploadingFile.value) {
            sendBusyMessage(viewModel)
            return
        }
        if (selectedUri == null || itemName.isBlank()) {
            viewModel.sendMessage("数据不合法，缺少文件或标题")
        }
        if (importDocumentTree) {
            if (BuildKonfig.isRemote && currentSelectedServer != null) {
                importDocumentTreeAndUpload(viewModel, onDismiss)
            } else {
                scope.launch {
                    selectedUri?.let { selectedUri->
                        viewModel.importFiles(currentSelectedAlbum, selectedUri, itemName, itemRank, itemDesc, itemScore, itemLabelSet.keys, currentSelectedServer)
                        onDismiss()
                    }
                }
            }

        } else {
            scope.launch {
                selectedUri?.let { selectedUri->
                    val webSnapShot = if (selectedFileType == FileType.HTML) {
                        webSnapShotTaker?.invoke()
                    } else {
                        null
                    }
                    viewModel.addItem(currentSelectedAlbum, selectedUri, itemName, itemRank, itemDesc, itemScore, itemLabelSet.keys, webSnapShot, currentSelectedServer)
                    onDismiss()
                }
            }
        }
    }

    fun pickImage(importDocumentTree: Boolean, multipleImagePickerLauncher: IDocumentPicker, documentTreePicker: IDocumentTreePicker) {
        if (isUploadingFile.value) {
            sendBusyMessage(viewModel)
            return
        }
        if (importDocumentTree) {
            documentTreePicker.launch(null)
        } else {
            multipleImagePickerLauncher.launch(FileType.mimes)
        }
    }

    suspend fun pickFileResult(scope: CoroutineScope, uri: MultiplatformFile?, imageDpSize: Float) {
        uri?.takeIf { !it.isHidden() } ?: return
//            println("AddItemDialog: onResult: uri ${uri.file}")
        when (uri.mediaType()) {
            FileType.IMAGE -> {
                BitMapCachePool.toBitMap(
                    scope,
                    uri,
                    maxWidth = imageDpSize.toInt()
                ) { _, bitmap ->
                    pickedImage = bitmap
                }
            }

            FileType.VIDEO -> {
                FileStorageUtils.getThumbnail(
                    FileType.VIDEO,
                    scope,
                    uri,
                    maxWidth = imageDpSize.toInt()
                ) { bitmap ->
                    pickedImage = bitmap
                }
            }

            FileType.AUDIO -> {
                imageResource = DrawableIcon.DrawableMusic
                pickedImage = null
                FileStorageUtils.getThumbnail(
                    FileType.AUDIO,
                    scope,
                    uri,
                    maxWidth = imageDpSize.toInt()
                ) { bitmap ->
                    pickedImage = bitmap
                }
            }

            FileType.HTML -> {
                imageResource = DrawableIcon.DrawableChrome
                pickedImage = null
                FileStorageUtils.getThumbnail(
                    FileType.HTML,
                    scope,
                    uri,
                    maxWidth = imageDpSize.toInt()
                ) { bitmap ->
                    pickedImage = bitmap
                }
            }

            FileType.RegularFile -> {
                imageResource = DrawableIcon.DrawableFile
                pickedImage = null
            }
        }
        if (itemName.isNullOrBlank()) {
            itemName = uri.fileName() ?: ""
        }
        selectedUri = uri
        selectedUri?.let { selectedUri ->
            selectedFileType = selectedUri.mediaType()
        }
    }
}

@Composable
fun AddItemDialog(album: Album, totalLabelList: List<String>, albumData: List<Album>, onDismiss: () -> Unit) {
    val addItemDialogState = remember(album) { AddItemDialogState(album) }
    addItemDialogState.AddItemDialog(totalLabelList, albumData, importDocumentTree = false, onDismiss)
}

@Composable
fun ImportDocumentTreeDialog(album: Album, totalLabelList: List<String>, albumData: List<Album>, onDismiss: () -> Unit) {
    val addItemDialogState = remember(album) { AddItemDialogState(album) }
    addItemDialogState.AddItemDialog(totalLabelList, albumData, importDocumentTree = true, onDismiss)
}

@Composable
private fun AddItemDialogState.AddItemDialog(totalLabelList: List<String>, albumData: List<Album>, importDocumentTree: Boolean = false, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val imageWidth = min(
        min(
            screenWidth(),
            screenHeight()
        ) / 2, 180f
    ).dp.deviceRealDp()

    val imageDpSize = imageWidth.dpValue()
    val multipleImagePickerLauncher = rememberDocumentPicker(
        onResult = { uri: MultiplatformFile? ->
            scope.launch {
                pickFileResult(scope, uri, imageDpSize)
            }
        }
    )

    val documentTreePicker = rememberDocumentTreePicker { uri->
        uri ?: return@rememberDocumentTreePicker
        scope.launch {
            pickFileResult(scope, uri, imageDpSize)
        }
    }

    val appThemeDialogState = remember { AppThemeDialogState() }
    AppThemeDialog(
        state = appThemeDialogState,
        modifier = Modifier
            .editDialogSize()
            .wrapContentHeight(),
        onDismissRequest = onDismiss,
        properties = platformDialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
        onNegative = {
            if (isUploadingFile.value) {
                sendBusyMessage(viewModel)
            } else {
                it.hide()
            }
        },
        onPositive = { saveItem(scope, importDocumentTree) { appThemeDialogState.hide() } }
    ) { paddingValues, actionButtons ->val labelViewConfig = LocalLabelViewConfig.current
        val direction = LocalLayoutDirection.current
        val localLayoutStyle = LocalLayoutStyle.current
        val startPadding = 4.dp + labelViewConfig.outerHorizontalPadding + when(localLayoutStyle) {
            LayoutStyle.SinglePage-> {
                paddingValues.calculateStartPadding(direction)
            }
            LayoutStyle.MultiPage-> {
                0.dp
            }
        }
        val endPadding = 4.dp + paddingValues.calculateEndPadding(direction) + labelViewConfig.outerHorizontalPadding
        Box {
            AdaptiveColumn(
                Modifier
                    .then(
                        when(localLayoutStyle) {
                            LayoutStyle.SinglePage-> {
                                Modifier.padding(top = imageWidth / 2)
                            }
                            LayoutStyle.MultiPage-> {
                                Modifier.padding(start = imageWidth / 2)
                            }
                        }
                    )
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .clipDeviceRoundCorner()
                    .appBackgroundV2(0.2f)
                    .then(
                        when(localLayoutStyle) {
                            LayoutStyle.SinglePage-> {
                                Modifier.padding(top = imageWidth / 2)
                            }
                            LayoutStyle.MultiPage-> {
                                Modifier.padding(start = imageWidth / 2)
                            }
                        }
                    )
                    .padding(paddingValues.copy(direction, start = 0.dp, end = 0.dp))
            ) {
                OutlinedTextField(itemName, { value ->
                    itemName = value
                }, modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = startPadding, end = endPadding), label = {
                    AppThemeText("文件名称")
                }, maxLines = Int.MAX_VALUE, enabled = false
                )

                OutlinedTextField(itemDesc, { value ->
                    itemDesc = value
                }, modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = startPadding, end = endPadding), label = {
                    AppThemeText("文件描述")
                }, maxLines = Int.MAX_VALUE, enabled = !isUploadingFile.value
                )

                AppThemeText("选择合集: ${currentSelectedAlbum.albumName}",
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (isUploadingFile.value) {
                                sendBusyMessage(viewModel)
                                return@clickable
                            }
                            openAlbumList = !openAlbumList
                        }
                        .padding(start = startPadding, end = endPadding, top = 10.dp, bottom = 10.dp))

                if (openAlbumList) {
                    (albumData.indices).forEach { index ->
                        val item = albumData[index]
                        ImmutableDrawerMenuItem(
                            item = item,
                            modifier = Modifier.fillMaxWidth(),
                            isSelected = currentSelectedAlbum.albumId == item.albumId,
                            outerModifier = Modifier.padding(start = startPadding, end = endPadding)
                        ) {
                            currentSelectedAlbum = item
                            openAlbumList = false
                        }
                    }
                }

                if (BuildKonfig.isRemote) {
                    AppThemeText("选择server: ${currentSelectedServer?.serverName ?: "None"}",
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isUploadingFile.value) {
                                    sendBusyMessage(viewModel)
                                    return@clickable
                                }
                                openServerList = !openServerList
                            }
                            .padding(start = startPadding, end = endPadding, top = 10.dp, bottom = 10.dp))
                }

                if (BuildKonfig.isRemote && openServerList) {
                    serverList.forEach { (_, server)->
                        Box(
                            modifier = Modifier
                                .clipDeviceRoundCorner()
                                .background(
                                    color = if (server.serverId == currentSelectedServer?.serverId) {
                                        LocalAppPalette.current.labelChecked
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .padding(deviceRoundCornerPaddings())
                        ) {
                            SftpServerDescView(
                                sftpServer = server.toHolder(),
                                onClick = {
                                    if (currentSelectedServer != null && currentSelectedServer?.serverId == server.serverId) {
                                        currentSelectedServer = null
                                    } else {
                                        currentSelectedServer = server
                                    }
                                    openServerList = false
                                },
                                onLongPress = {

                                }
                            )
                        }
                    }
                }

                Column(Modifier.fillMaxWidth().padding(start = startPadding, end = endPadding)) {
                    if (isUploadingFile.value) {
                        ScoreStar(itemScore, modifier = Modifier, height = 30.dp)
                    } else {
                        ScoreChooser(itemScore) { score->
                            itemScore = score
                        }
                    }
                    Spacer(Modifier.height(4.dp))

                    RankChooser(itemRank) { value->
                        if (isUploadingFile.value) {
                            sendBusyMessage(viewModel)
                            return@RankChooser
                        }
                        itemRank = value
                    }
                    Spacer(Modifier.height(4.dp))
                }

                var maxWidth by remember { mutableStateOf(0.dp) }
                val density = LocalDensity.current
                LazyHorizontalStaggeredGrid(
                    rows = StaggeredGridCells.FixedSize(labelViewConfig.viewHeightWithMargins),
                    state = labelListState,
                    modifier = Modifier
                        .addHorizontalEdgeMask(leftShadowWidthDp = startPadding, rightShadowWidthDp = endPadding)
                        .weight(1f, minHeight = labelViewConfig.viewHeightWithMargins * 3, maxHeight = labelViewConfig.viewHeightWithMargins * 3)
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .onSizeChanged { with(density) { maxWidth = it.width.toDp() - startPadding - endPadding + labelViewConfig.outerHorizontalPadding + labelViewConfig.outerHorizontalPadding } },
                    contentPadding = PaddingValues(start = startPadding - labelViewConfig.outerHorizontalPadding, end = endPadding - labelViewConfig.outerHorizontalPadding)
                ) {
                    item {
                        EditableLabelView(label = addItemValue, modifier = if (maxWidth.value > 0) Modifier.widthIn(max = maxWidth) else Modifier, enableEdit = true, onRemove = {
                            if (isUploadingFile.value) {
                                sendBusyMessage(viewModel)
                                return@EditableLabelView
                            }
                            val addLabelList = addItemValue
                                .trim()
                                .splitByWhiteSpace()
                                .toSet()
                                .filter { it !in itemLabelSet.keys }
                            itemLabelSet.putAll(addLabelList.map { it to it })
                            itemLabel.addAll(0, addLabelList)
                            scope.launch {
                                labelListState.scrollToItem(0, 0)
                            }
                            addItemValue = ""
                        }, onValueChange = { value ->
                            if (isUploadingFile.value) {
                                sendBusyMessage(viewModel)
                                return@EditableLabelView
                            }
                            addItemValue = value
                        })
                    }
                    items(
                        totalLabelList.size,
                        key = { index -> totalLabelList[index] }) { index ->
                        val item = totalLabelList[index]
                        val isChecked = selectedTotalLabelList.containsKey(item)
                        CheckableLabelView(label = item, isChecked = isChecked) {
                            if (isUploadingFile.value) {
                                sendBusyMessage(viewModel)
                                return@CheckableLabelView
                            }
                            if (it && !itemLabelSet.containsKey(item)) {
                                itemLabelSet[item] = item
                                itemLabel.add(0, item)
                                scope.launch {
                                    labelListState.scrollToItem(0, 0)
                                }
                            } else if (!it && itemLabelSet.containsKey(item)) {
                                itemLabelSet.remove(item)
                                itemLabel.remove(item)
                            }
                            if (it) {
                                selectedTotalLabelList[item] = item
                            } else {
                                selectedTotalLabelList.remove(item)
                            }
                        }
                    }
                }
                LazyHorizontalStaggeredGrid(
                    rows = StaggeredGridCells.FixedSize(labelViewConfig.viewHeightWithMargins),
                    Modifier
                        .addHorizontalEdgeMask(leftShadowWidthDp = startPadding, rightShadowWidthDp = endPadding)
                        .height(labelViewConfig.viewHeightWithMargins)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = startPadding - labelViewConfig.outerHorizontalPadding, end = endPadding - labelViewConfig.outerHorizontalPadding)
                ) {
                    items(itemLabel.size, key = { index: Int ->
                        itemLabel[index]
                    }) { index: Int ->
                        val item = itemLabel[index]
                        EditableLabelView(label = item, enableEdit = false, onRemove = {
                            if (isUploadingFile.value) {
                                sendBusyMessage(viewModel)
                                return@EditableLabelView
                            }
                            itemLabel.remove(item)
                            itemLabelSet.remove(item)
                            selectedTotalLabelList.remove(item)
                        }, onValueChange =  { })
                    }
                }
                Spacer(Modifier.height(4.dp))
                Column(
                    Modifier
                        .padding(start = startPadding, end = endPadding)
                        .fillMaxWidth()
                ) {
                    actionButtons()
                }
            }

            val currentPickedImage = pickedImage
            val density = LocalDensity.current
            @Composable
            fun imageModifier(outline: Boolean = true) : Modifier {
                val strokeColor = LocalAppPalette.current.strokeColor
                val outlineShape = RoundedCornerShape(12.dp)
                val strokeOutline = outlineShape.createOutline(size = with(density) { imageWidth.toPx().let { Size(it, it) } }, layoutDirection = LocalLayoutDirection.current, density = density)
                return Modifier
                    .align(when(localLayoutStyle) {
                        LayoutStyle.SinglePage -> {
                            Alignment.TopCenter
                        }
                        LayoutStyle.MultiPage -> {
                            Alignment.CenterStart
                        }
                    })
                    .size(imageWidth)
                    .drawWithContent {
                        drawContent()
                        if (outline) {
                            drawOutline(
                                outline = strokeOutline,
                                color = strokeColor,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                    .clip(RoundedCornerShape(12.dp))
            }

            if (currentPickedImage != null) {
                Image(
                    bitmap = currentPickedImage,
                    contentDescription = "上传照片",
                    imageModifier()
                        .clickable {
                            if (isUploadingFile.value) {
                                sendBusyMessage(viewModel)
                                return@clickable
                            }
                            pickImage(importDocumentTree, multipleImagePickerLauncher, documentTreePicker)
                        },
                    contentScale = ContentScale.Crop
                )
            } else if (selectedFileType == FileType.HTML && selectedUri != null) {
                val density = LocalDensity.current
                val imageWidthPx = with(density) {
                    imageWidth.roundToPx()
                }
                CommonWebView(
                    imageModifier()
                        .clickable {
                            if (isUploadingFile.value) {
                                sendBusyMessage(viewModel)
                                return@clickable
                            }
                            pickImage(importDocumentTree, multipleImagePickerLauncher, documentTreePicker)
                        },
                    selectedUri,
                    false,
                    width = imageWidthPx,
                    height = imageWidthPx,
                ) {
                    initForSnapshot(imageWidthPx, imageWidthPx, false)
                    webSnapShotTaker = suspend {
                        this.takeSnapshot()
                    }
                }
            } else {
                Image(
                    painter = getPainter(imageResource),
                    contentDescription = "上传照片",
                    imageModifier(outline = false)
                        .clickable {
                            if (isUploadingFile.value) {
                                sendBusyMessage(viewModel)
                                return@clickable
                            }
                            pickImage(importDocumentTree, multipleImagePickerLauncher, documentTreePicker)
                        },
                    contentScale = ContentScale.FillWidth
                )
            }
        }
    }
}