package com.jingtian.composedemo.main.labels

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.jingtian.composedemo.base.AppThemeBasicTextField
import com.jingtian.composedemo.base.AppThemeText
import com.jingtian.composedemo.base.resources.DrawableIcon
import com.jingtian.composedemo.ui.theme.LocalAppPalette
import com.jingtian.composedemo.base.resources.getPainter
import com.jingtian.composedemo.base.screenWidth
import com.jingtian.composedemo.main.route.EmptyRouterController
import com.jingtian.composedemo.main.route.IRouterController

data class LabelViewConfig(
    val viewHeight: Dp = 26.dp,
    val outerHorizontalPadding: Dp = 2.dp,
    val outerVerticalPadding: Dp = 2.dp,
    val innerHorizontalPadding: Dp = 4.dp,
    val innerVerticalPadding: Dp = 2.dp,
    val cornerRadius: Dp = 4.dp,
    val endIconSize: Dp = 16.dp,
    val fontSize: TextUnit = 16.sp,
    val endIconPadding: PaddingValues = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
) {
    val viewHeightWithMargins: Dp = viewHeight + outerVerticalPadding + outerVerticalPadding
}

val LocalLabelViewConfig = compositionLocalOf(structuralEqualityPolicy()) { LabelViewConfig() }

@Composable
fun LabelViewImpl(label: String, modifier: Modifier = Modifier, editable: Boolean = false, enableEdit: Boolean = false, checkable: Boolean = false, isChecked: Boolean = false, onRemove: ()->Unit = {}, onCheckStateChange: (Boolean) -> Unit = {}, onValueChange: (String)->Unit = {}) {
    val viewConfig: LabelViewConfig = LocalLabelViewConfig.current
    fun Modifier.onClickListener(): Modifier {
        return if (checkable) {
            this.clickable {
                onCheckStateChange(!isChecked)
            }
        } else {
            this
        }
    }
    @Composable
    fun Modifier.viewBackground(): Modifier {
        return this.clip(RoundedCornerShape(viewConfig.cornerRadius)).background(
            color = if (isChecked) {
                LocalAppPalette.current.labelChecked
            } else {
                LocalAppPalette.current.labelUnChecked
            },
        )
    }
    @Composable
    fun RowScope.TailingBox() {
        Image(
            painter = if (enableEdit) getPainter(DrawableIcon.DrawableAddGreen)
            else getPainter(DrawableIcon.DrawableClose),
            contentDescription = if (enableEdit) "添加标签" else "删除标签",
            contentScale = ContentScale.Inside,
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .padding(viewConfig.endIconPadding)
                .size(viewConfig.endIconSize)
                .clickable(indication = null, interactionSource = null) { onRemove() },
        )
    }
    if (editable && enableEdit) {
        AppThemeBasicTextField(
            value = label,
            onValueChange = onValueChange,
            modifier = modifier
                .padding(horizontal = viewConfig.outerHorizontalPadding, vertical = viewConfig.outerVerticalPadding)
                .height(viewConfig.viewHeight)
                .viewBackground()
                .wrapContentWidth()
                .onClickListener()
                .padding(horizontal = viewConfig.innerHorizontalPadding, vertical = viewConfig.innerVerticalPadding),
            textStyle = LocalTextStyle.current.copy(
                fontSize = viewConfig.fontSize,
                color = LocalAppPalette.current.labelTextColor
            ),
            maxLines = 1,
            hint = if (enableEdit) "新建标签" else null,
            tailingBox = {
                TailingBox()
            }
        )
    } else if (editable && !enableEdit) {
        Row(
            modifier
                .padding(horizontal = viewConfig.outerHorizontalPadding, vertical = viewConfig.outerVerticalPadding)
                .height(viewConfig.viewHeight)
                .viewBackground()
                .wrapContentWidth()
                .onClickListener()
                .padding(horizontal = viewConfig.innerHorizontalPadding, vertical = viewConfig.innerVerticalPadding)
                .wrapContentSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                modifier = Modifier.wrapContentWidth(),
                style = LocalTextStyle.current.copy(
                    fontSize = viewConfig.fontSize,
                    color = LocalAppPalette.current.labelTextColor
                )
            )
            TailingBox()
        }
    } else {
        Text(
            text = label,
            modifier
                .padding(horizontal = viewConfig.outerHorizontalPadding, vertical = viewConfig.outerVerticalPadding)
                .height(viewConfig.viewHeight)
                .viewBackground()
                .wrapContentWidth()
                .onClickListener()
                .padding(horizontal = viewConfig.innerHorizontalPadding, vertical = viewConfig.innerVerticalPadding)
                .wrapContentSize(),
            style = LocalTextStyle.current.copy(
                fontSize = viewConfig.fontSize,
                color = LocalAppPalette.current.labelTextColor
            )
        )
    }
}