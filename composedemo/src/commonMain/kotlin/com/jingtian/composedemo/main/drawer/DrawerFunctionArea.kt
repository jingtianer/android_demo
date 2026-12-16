package com.jingtian.composedemo.main.drawer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowColumn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.jingtian.composedemo.base.resources.DrawableIcon
import com.jingtian.composedemo.main.dialog.AddOrEditAlbumDialog
import com.jingtian.composedemo.base.resources.getPainter
import demoapp.composedemo.generated.resources.Res

import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jingtian.composedemo.BuildKonfig
import com.jingtian.composedemo.main.dialog.AddHttpServerDialog
import com.jingtian.composedemo.main.gallery.GalleryFunctionView
import com.jingtian.composedemo.main.gallery.GalleryFunctions
import com.jingtian.composedemo.main.widget.AdaptiveFlowRow
import com.jingtian.composedemo.main.widget.AdaptiveFlowRowMeasurePolicy
import com.jingtian.composedemo.navigation.rememberDocumentPicker
import com.jingtian.composedemo.navigation.rememberFileShare
import com.jingtian.composedemo.utils.share.ShareUtils
import com.jingtian.composedemo.viewmodels.AlbumViewModel
import com.jingtian.composedemo.viewmodels.AuthSkip
import com.jingtian.composedemo.viewmodels.AuthSuccess
import com.jingtian.composedemo.viewmodels.albumViewModel
import com.jingtian.composedemo.viewmodels.authViewModel
import kotlinx.coroutines.launch

@Composable
fun DrawerFunctionArea() {
    var dialogState by remember { mutableStateOf(false) }
    var dialogHttpState by remember { mutableStateOf(false) }
    AdaptiveFlowRow(
        adaptiveFlowRowMeasurePolicy = AdaptiveFlowRowMeasurePolicy.Grid(alignment = AdaptiveFlowRowMeasurePolicy.Grid.Alignment.FillLine),
        modifier = Modifier.fillMaxWidth()
    ) {
        DrawerFunctionView(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                dialogState = true
            },
            painter = getPainter(DrawableIcon.DrawableAdd),
            text = "添加合集",
        )

        ShareDrawerFunctions()

        if (BuildKonfig.isRemote) {
            val authViewModel = authViewModel()
            val viewModel: AlbumViewModel = albumViewModel()
            DrawerFunctionView(
                modifier = Modifier.fillMaxWidth(),
                GalleryFunctions.REFRESH_CIFS_FILE) {
                authViewModel.doAuth { authResult ->
                    when (authResult) {
                        is AuthSuccess, is AuthSkip -> {
                            viewModel.refreshRemote()
                        }
                    }
                }
            }
        }

        if (!BuildKonfig.isDesktop) {
            DrawerFunctionView(
                modifier = Modifier.fillMaxWidth() ,
                GalleryFunctions.ADD_HTTP) {
                dialogHttpState = true
            }
        }
    }

    if (dialogState) {
        AddOrEditAlbumDialog {
            dialogState = false
        }
    }

    if (dialogHttpState) {
        AddHttpServerDialog(httpServerEntity = null) {
            dialogHttpState = false
        }
    }
}

@Composable
fun ShareDrawerFunctions() {
    val viewModel: AlbumViewModel = albumViewModel()
    val scope = rememberCoroutineScope()
    val documentPicker = rememberDocumentPicker { uri->
        uri ?: return@rememberDocumentPicker
        scope.launch {
            ShareUtils.importSharedDb(viewModel, uri)
        }
    }
    val rememberShareLauncher = rememberFileShare({})
    DrawerFunctionView(modifier = Modifier.fillMaxWidth(), onClick = {
        scope.launch {
            rememberShareLauncher.launch(ShareUtils.shareDataBase())
        }
    }, painter = getPainter(DrawableIcon.DrawableUploadToCloud), text = "导出数据")
    DrawerFunctionView(modifier = Modifier.fillMaxWidth(), onClick = {
        scope.launch {
            documentPicker.launch(arrayOf("application/json"))
        }
    }, painter = getPainter(DrawableIcon.DrawableImportIcon), text = "导入数据")
}