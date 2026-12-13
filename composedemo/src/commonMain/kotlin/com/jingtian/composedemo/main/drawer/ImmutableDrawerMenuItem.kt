package com.jingtian.composedemo.main.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jingtian.composedemo.base.AppThemeText
import com.jingtian.composedemo.dao.model.Album
import com.jingtian.composedemo.ui.theme.LocalAppPalette
import com.jingtian.composedemo.ui.theme.clipDeviceRoundCorner
import com.jingtian.composedemo.ui.theme.deviceRoundCornerPaddings

@Composable
fun ImmutableDrawerMenuItem(
    item: Album,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    outerModifier: Modifier = Modifier,
    onItemClick: () -> Unit
) {
    Box(
        outerModifier
            .wrapContentSize()
            .padding(vertical = 4.dp)
            .clipDeviceRoundCorner()
            .clickable { onItemClick() }
            .then(if (isSelected) {
                Modifier
                    .background(color = LocalAppPalette.current.labelChecked)
            } else {
                Modifier
            })
            .padding(vertical = 8.dp)
            .padding(deviceRoundCornerPaddings())) {
        AppThemeText(item.albumName, modifier)
    }
}