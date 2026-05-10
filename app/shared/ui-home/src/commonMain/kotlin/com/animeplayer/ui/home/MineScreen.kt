package com.animeplayer.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animeplayer.history.PlayHistory
import com.animeplayer.source.VideoSource

/**
 * 我的页面组件
 * @param history 播放历史列表
 * @param onPlaySource 播放视频回调
 * @param modifier 修饰符
 */
@Composable
fun MineScreen(
    history: List<PlayHistory>,
    onPlaySource: (VideoSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (history.isEmpty()) {
            Text(
                "暂无播放记录",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(history) { item ->
                    val sourceUrl = when (val source = item.source) {
                        is VideoSource.Http -> source.url
                        is VideoSource.Local -> source.uri
                        is VideoSource.Bangumi -> "Bangumi: ${source.animeId}"
                        is VideoSource.HaiXing -> "海星动漫: ${source.animeId}"
                    }
                    ListItem(
                        headlineContent = { Text(item.title) },
                        supportingContent = { Text(sourceUrl) },
                        modifier = Modifier.clickable { onPlaySource(item.source) },
                    )
                }
            }
        }
    }
}