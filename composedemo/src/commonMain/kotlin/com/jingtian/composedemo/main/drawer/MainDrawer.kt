package com.jingtian.composedemo.main.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jingtian.composedemo.base.AppThemeHorizontalDivider
import com.jingtian.composedemo.base.AppDrawerBottomFunctionLine
import com.jingtian.composedemo.base.resources.DrawableIcon
import com.jingtian.composedemo.base.resources.getPainter
import com.jingtian.composedemo.dao.DataBase
import com.jingtian.composedemo.dao.model.Album
import com.jingtian.composedemo.demonstration.gradient.addHorizontalEdgeMask
import com.jingtian.composedemo.demonstration.gradient.addVerticalEdgeMask
import com.jingtian.composedemo.main.http.dao.HttpServerEntity
import com.jingtian.composedemo.main.route.LocalRouterController
import com.jingtian.composedemo.ui.theme.LayoutStyle
import com.jingtian.composedemo.ui.theme.LocalAppUIConstants
import com.jingtian.composedemo.ui.theme.LocalLayoutStyle
import com.jingtian.composedemo.ui.theme.appBackground
import com.jingtian.composedemo.ui.theme.physicalWindowInsetsPadding
import com.jingtian.composedemo.utils.UserStorage.DESIRED_DEVICE_WIDTH
import com.jingtian.composedemo.utils.deviceRealDp
import kotlinx.coroutines.launch

@Composable
fun MainDrawerScaffold(
    modifier: Modifier,
    header: @Composable () -> Unit,
    content: LazyListScope.() -> Unit,
    footer: @Composable () -> Unit,
) {
    val localLayoutStyle = LocalLayoutStyle.current
    when (localLayoutStyle) {
        LayoutStyle.SinglePage -> {
            Column(modifier = modifier) {
                LazyColumn(
                    modifier = Modifier.weight(1f)
                        .addVerticalEdgeMask(leftShadowWidthDp = 12.dp, rightShadowWidthDp = 12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    item {
                        header()
                        AppThemeHorizontalDivider(
                            modifier = Modifier
                                .height(1.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                        )
                    }
                    content()
                }
                footer()
            }
        }

        LayoutStyle.MultiPage -> {
            Row(modifier = modifier) {
                Column(modifier = Modifier.width(LocalAppUIConstants.current.leftPageWidth.dp.deviceRealDp()).fillMaxHeight()) {
                    LazyColumn(
                        modifier = Modifier.weight(1f)
                            .fillMaxHeight()
                            .addVerticalEdgeMask(leftShadowWidthDp = 12.dp, rightShadowWidthDp = 12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        item {
                            header()
                        }
                    }
                    AppThemeHorizontalDivider(
                        modifier = Modifier
                            .height(1.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                    )
                    footer()
                }
                LazyColumn(
                    modifier = Modifier.weight(1f)
                        .fillMaxHeight()
                        .addVerticalEdgeMask(leftShadowWidthDp = 12.dp, rightShadowWidthDp = 12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun MainDrawer(
    albumData: List<Album>,
    serverList: List<HttpServerEntity>,
    onAlbumSelected: (Int, Album) -> Unit,
) {
    val navController = LocalRouterController.current
    val scope = rememberCoroutineScope()
    MainDrawerScaffold(
        modifier =
            Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .appBackground()
                .physicalWindowInsetsPadding(WindowInsets.safeDrawing),
        header = {
            DrawerHeader()
        },
        content = {
            items(
                albumData.size,
                key = { index: Int ->
                    (albumData[index].albumId ?: DataBase.INVALID_ID) to albumData[index].albumName
                }) { index ->
                val item = albumData[index]
                DrawerMenuItem(
                    item,
                    showLeadingIcon = serverList.size + albumData.size == 1 || serverList.isNotEmpty()
                ) {
                    onAlbumSelected(index, item)
                }
            }

            items(
                serverList.size,
                key = { index -> serverList[index].serverId ?: DataBase.INVALID_ID }
            ) { index ->
                val item = serverList[index]
                DrawerServerItem(
                    item,
                    showLeadingIcon = serverList.size + albumData.size == 1 || albumData.isNotEmpty()
                ) { album ->
                    scope.launch {
                        navController.toHttpServerFeed(item, album)
                    }
                }
            }
        },
        footer = {
            val routerController = LocalRouterController.current
            val scope = rememberCoroutineScope()
            DrawerFunctionView(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    scope.launch {
                        routerController.toSettings()
                    }
                },
                painter = getPainter(DrawableIcon.DrawableSettings),
                text = "设置",
            )
            AppDrawerBottomFunctionLine()
        }
    )
}