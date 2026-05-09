package com.animeplayer.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animeplayer.history.PlayHistory
import com.animeplayer.source.VideoSource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MineScreen(
    history: List<PlayHistory>,
    onPlaySource: (VideoSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("我的") })
        },
        modifier = modifier,
    ) { padding ->
        if (history.isEmpty()) {
            Text(
                "暂无播放记录",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(history) { item ->
                    val sourceUrl = when (val source = item.source) {
                        is VideoSource.Http -> source.url
                        is VideoSource.Local -> source.uri
                        is VideoSource.Bangumi -> "Bangumi: ${source.animeId}"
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