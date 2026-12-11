package com.jingtian.composedemo.main.labels

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.jingtian.composedemo.base.AppThemeBasicTextField
import com.jingtian.composedemo.base.AppThemeText
import com.jingtian.composedemo.base.resources.DrawableIcon
import com.jingtian.composedemo.ui.theme.LocalAppPalette
import com.jingtian.composedemo.base.resources.getPainter
import com.jingtian.composedemo.base.screenWidth

@Composable
fun LabelViewImpl(label: String, modifier: Modifier = Modifier, editable: Boolean = false, enableEdit: Boolean = false, checkable: Boolean = false, isChecked: Boolean = false, onRemove: ()->Unit = {}, onCheckStateChange: (Boolean) -> Unit = {}, onValueChange: (String)->Unit = {}) {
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
        return if (isChecked) {
            this.clip(RoundedCornerShape(4.dp)).background(
                color = LocalAppPalette.current.labelChecked,
            )
        } else {
            this.clip(RoundedCornerShape(4.dp)).background(
                color = LocalAppPalette.current.labelUnChecked,
            )
        }
    }
    fun Modifier.viewHeight(): Modifier {
        return if (editable) {
            this.height(26.dp)
        } else {
            this.height(24.dp)
        }
    }
    val fontSize = if (editable) {
        16.sp
    } else {
        14.sp
    }
    Row(
        modifier
            .padding(2.dp)
            .viewHeight()
            .viewBackground()
            .wrapContentWidth()
            .onClickListener(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (editable && enableEdit) {
            AppThemeBasicTextField(
                label,
                onValueChange = onValueChange,
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .align(Alignment.CenterVertically)
                    .weight(1f, fill = false),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = fontSize,
                    color = LocalAppPalette.current.labelTextColor
                ),
                maxLines = 1,
                hint = "新建标签"
            )
        } else {
            AppThemeText(
                label,
                Modifier
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .align(Alignment.CenterVertically)
                    .wrapContentSize(),
                style = LocalTextStyle.current.copy(
                    fontSize = fontSize,
                    color = LocalAppPalette.current.labelTextColor
                )
            )
        }
        if (editable) {
            Spacer(Modifier.padding(2.dp))
            Image(
                painter = if (enableEdit) getPainter(DrawableIcon.DrawableAddGreen)
                    else getPainter(DrawableIcon.DrawableClose),
                contentDescription = if (enableEdit) "添加标签" else "删除标签",
                Modifier
                    .padding(end = 4.dp)
                    .size(16.dp)
                    .align(Alignment.CenterVertically)
                    .clickable(indication = null, interactionSource = null) { onRemove() },
            )
        }
    }
}