package com.jingtian.composedemo.main.viewer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jingtian.composedemo.dao.model.relation.AlbumItemRelation
import com.jingtian.composedemo.demonstration.gradient.addHorizontalEdgeMask
import com.jingtian.composedemo.main.labels.LabelView
import com.jingtian.composedemo.main.labels.LocalLabelViewConfig
import com.jingtian.composedemo.main.widget.ScoreStar
import com.jingtian.composedemo.viewmodels.appThemeViewModel

@Composable
fun FileExtraInfoView(albumItemRelation: AlbumItemRelation, modifier: Modifier = Modifier.fillMaxWidth()) {
    val labelViewConfig = LocalLabelViewConfig.current
    Column(modifier = modifier) {
        val padding = 4.dp
        Text(
            albumItemRelation.albumItem.itemName,
            modifier = Modifier.fillMaxWidth().padding(horizontal = padding + labelViewConfig.outerHorizontalPadding).padding(bottom = padding),
            style = LocalTextStyle.current.copy(
                textAlign = TextAlign.Center,
                fontSize = 12.sp,
                fontWeight = FontWeight(700)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!albumItemRelation.albumItem.desc.isNullOrBlank()) {
            Text(
                albumItemRelation.albumItem.desc,
                modifier = Modifier.fillMaxWidth().padding(horizontal = padding + labelViewConfig.outerHorizontalPadding).padding(bottom = padding),
                style = LocalTextStyle.current.copy(
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp,
                    fontWeight = FontWeight(400)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val itemScore = albumItemRelation.albumItem.score
        ScoreStar(itemScore, modifier = Modifier.padding(horizontal = padding + labelViewConfig.outerHorizontalPadding).padding(bottom = padding))
        val itemLabel = albumItemRelation.labelInfos
        if (itemLabel.isNotEmpty()) {
            LazyRow(
                Modifier
                    .fillMaxWidth()
                    .addHorizontalEdgeMask(leftShadowWidthDp = padding + labelViewConfig.outerHorizontalPadding, rightShadowWidthDp = padding + labelViewConfig.outerHorizontalPadding)
                    .padding(bottom = padding),
                horizontalArrangement = Arrangement.Center,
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