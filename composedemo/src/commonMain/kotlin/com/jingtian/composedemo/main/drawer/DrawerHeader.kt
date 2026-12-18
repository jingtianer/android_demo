package com.jingtian.composedemo.main.drawer

import androidx.compose.foundation.Image
import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jingtian.composedemo.ui.theme.physicalWindowInsetsPadding
import com.jingtian.composedemo.base.AppThemeBasicTextField
import com.jingtian.composedemo.base.AppThemeText
import com.jingtian.composedemo.base.resources.DrawableIcon
import com.jingtian.composedemo.dao.DataBase
import com.jingtian.composedemo.dao.model.DEFAULT_DESC
import com.jingtian.composedemo.dao.model.DEFAULT_USER_NAME
import com.jingtian.composedemo.dao.model.FileType
import com.jingtian.composedemo.multiplatform.MultiplatformFile
import com.jingtian.composedemo.navigation.rememberAlbumLauncher
import com.jingtian.composedemo.navigation.rememberImagePicker
import com.jingtian.composedemo.ui.theme.LocalAppPalette
import com.jingtian.composedemo.ui.theme.LocalSecondaryTextStyle
import com.jingtian.composedemo.ui.theme.goldenRatio
import com.jingtian.composedemo.utils.BitMapCachePool
import com.jingtian.composedemo.utils.CoroutineUtils
import com.jingtian.composedemo.utils.FileStorageUtils
import com.jingtian.composedemo.utils.UserStorage
import com.jingtian.composedemo.utils.dpValue

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sqrt
import com.jingtian.composedemo.base.resources.getPainter
import com.jingtian.composedemo.base.screenHeight
import com.jingtian.composedemo.base.screenWidth
import com.jingtian.composedemo.main.route.LocalRouterController
import com.jingtian.composedemo.ui.theme.LayoutStyle
import com.jingtian.composedemo.ui.theme.LocalLayoutStyle
import com.jingtian.composedemo.utils.deviceRealDp
import kotlinx.coroutines.IO
import kotlin.math.min

@Composable
fun DrawerHeader() {
    var userName by remember { mutableStateOf(DEFAULT_USER_NAME) }
    var userDesc by remember { mutableStateOf(DEFAULT_DESC) }
    var userAvatarImage by remember { mutableStateOf<ImageBitmap?>(null) }

    val avatarSize = when (LocalLayoutStyle.current) {
        LayoutStyle.SinglePage -> {
            (min(screenWidth(), screenHeight()).dp * goldenRatio * goldenRatio).deviceRealDp()
        }
        LayoutStyle.MultiPage -> {
            (min(screenWidth(), screenHeight()).dp * goldenRatio * goldenRatio).deviceRealDp() / 2
        }
    }
    val borderSize = 2.dp
    val iconSize = avatarSize / 8f

    val scope = rememberCoroutineScope()
    var editUserInfoJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) {
        val innerUserInfo = UserStorage.userInstance
        userName = innerUserInfo.userName
        userDesc = innerUserInfo.userDesc
    }
    val imageDpSize = avatarSize.dpValue()
    LaunchedEffect(Unit) {
        val fileInfo = UserStorage.userInstance.userAvatar
        val bitmap = withContext(Dispatchers.IO) {
            val (_, image) = BitMapCachePool.loadImage(
                fileInfo,
                imageDpSize.toInt(),
                imageDpSize.toInt()
            )
            image
        }
        userAvatarImage = bitmap
    }
    val multipleImagePickerLauncher = rememberImagePicker { uri: MultiplatformFile?->
        scope.launch(Dispatchers.IO) {
            uri?.takeIf { !it.isHidden() } ?: return@launch
            val imageStorage = FileStorageUtils.getStorage(FileType.IMAGE) ?: return@launch
            val currentUser = UserStorage.userInstance
            val currentImageId =
                currentUser.userAvatar.storageId.takeIf { it != DataBase.INVALID_ID }
            val (nextId, _) = if (currentImageId != null) {
                BitMapCachePool.invalid(currentImageId, FileType.IMAGE)
                imageStorage.asyncStore(oldId = currentImageId, uri = uri)
            } else {
                imageStorage.asyncStore(uri)
            }
            currentUser.userAvatar.storageId = nextId
            currentUser.userAvatar.fileType = FileType.IMAGE
            currentUser.userAvatar.extension = uri.extension()
            currentUser.userAvatar.filePath = uri.path()
            UserStorage.userInstance = currentUser
            val (_, image) = BitMapCachePool.loadImage(
                currentUser.userAvatar,
                imageDpSize.toInt(),
                imageDpSize.toInt()
            )
            val bitmap = image
            withContext(Dispatchers.Main) {
                userAvatarImage = bitmap
            }
        }
    }

    var enableEdit by remember { mutableStateOf(false) }

    fun onUserNameChange(value: String) {
        val userInstance = UserStorage.userInstance
        userInstance.userName = value
        userName = value
        editUserInfoJob?.cancel()
        editUserInfoJob = CoroutineUtils.runIOTask({
            UserStorage.userInstance = userInstance
        })
    }

    fun onUserDescChange(value: String) {
        val userInstance = UserStorage.userInstance
        userInstance.userDesc = value
        userDesc = value
        editUserInfoJob?.cancel()
        editUserInfoJob = CoroutineUtils.runIOTask({
            UserStorage.userInstance = userInstance
        })
    }

    fun pickImage() {
        multipleImagePickerLauncher.launch()
    }

    fun circleOffset(Res: Dp, r: Dp, halfBorder: Dp): Dp {
        return Res * (1 - sqrt(.5f)) - r + halfBorder * sqrt(0.5f)
    }
    val mainNavController = LocalRouterController.current

    Column(
        Modifier
            .fillMaxWidth()
    ) {
        val currentUserAvatarImage = userAvatarImage
        val imageModifier = Modifier
            .size(avatarSize, avatarSize)
            .clip(CircleShape)
            .border(borderSize, LocalAppPalette.current.strokeColor, CircleShape)
            .clickable {
                if (enableEdit) {
                    pickImage()
                } else {
                    scope.launch {
                        mainNavController.toImageViewer(UserStorage.userInstance.userAvatar.getFileUri() ?: return@launch)
                    }
                }
            }

        Box(
            Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp)
        ) {
            Row {
                Box {
                    if (currentUserAvatarImage == null) {
                        Image(
                            painter = getPainter(DrawableIcon.DrawableUser),
                            contentDescription = "头像",
                            modifier = imageModifier,
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Image(
                            bitmap = currentUserAvatarImage,
                            contentDescription = "头像",
                            modifier = imageModifier,
                            contentScale = ContentScale.Crop,
                        )
                    }
                    if (enableEdit) {
                        Image(
                            painter = getPainter(DrawableIcon.DrawableEdit),
                            contentDescription = "编辑用户信息",
                            Modifier
                                .size(iconSize, iconSize)
                                .clickable {
                                    enableEdit = !enableEdit
                                }
                                .align(Alignment.BottomEnd)
                                .clickable(interactionSource = null, indication = null) {
                                    if (enableEdit) {
                                        pickImage()
                                    } else {
                                        scope.launch {
                                            mainNavController.toImageViewer(UserStorage.userInstance.userAvatar.getFileUri() ?: return@launch)
                                        }
                                    }
                                }
                                .offset(
                                    -circleOffset(
                                        avatarSize / 2f, iconSize / 2f, borderSize / 2f
                                    ),
                                    -circleOffset(avatarSize / 2f, iconSize / 2f, borderSize / 2f)
                                )
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.align(Alignment.CenterVertically)) {
                    CompositionLocalProvider(
                        LocalTextStyle provides LocalTextStyle.current.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight(600),
                        )
                    ) {
                        if (enableEdit) {
                            AppThemeBasicTextField(
                                value = userName,
                                onValueChange = { value ->
                                    onUserNameChange(value)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 2,
                                hint = "输入用户名",
                            )
                        } else {
                            AppThemeText(
                                text = userName,
                                modifier = Modifier.fillMaxWidth(),
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 2,
                                hint = "输入用户名",
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    CompositionLocalProvider(
                        LocalTextStyle provides LocalSecondaryTextStyle.current.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight(600),
                        )
                    ) {

                        if (enableEdit) {
                            AppThemeBasicTextField(
                                value = userDesc,
                                onValueChange = { value ->
                                    onUserDescChange(value)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 2,
                                hint = "输入个性签名",
                            )
                        } else {
                            AppThemeText(
                                text = userDesc,
                                modifier = Modifier.fillMaxWidth(),
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 2,
                                hint = "输入个性签名",
                            )
                        }
                    }
                }
            }
            Image(
                painter = if (enableEdit) {
                        getPainter(DrawableIcon.DrawableClose)
                    } else {
                        getPainter(DrawableIcon.DrawableEdit)
                    },
                contentDescription = "编辑用户信息",
                Modifier
                    .size(16.dp)
                    .clickable(interactionSource = null, indication = null) {
                        enableEdit = !enableEdit
                    }
                    .align(Alignment.BottomEnd)
            )
        }
        DrawerFunctionArea()
    }
}