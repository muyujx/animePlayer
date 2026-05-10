package com.animeplayer.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animeplayer.filepicker.rememberVideoFilePicker
import com.animeplayer.history.PlayHistory
import com.animeplayer.source.VideoSource

/**
 * 主页标签页枚举
 */
enum class HomeScreenTab(val title: String) {
    /** URL输入和历史记录 */
    HOME("主页"),
    /** 热门推荐和收藏 */
    BANGUMI("番剧")
}

/**
 * 主页面组件
 * @param history 播放历史列表
 * @param homeScreenState 主页状态管理
 * @param onPlaySource 播放视频回调
 * @param onEpisodeClick 点击剧集回调
 * @param modifier 修饰符
 */
@Composable
fun HomeScreen(
    history: List<PlayHistory>,
    homeScreenState: HomeScreenState,
    onPlaySource: (VideoSource) -> Unit,
    onEpisodeClick: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var currentTab by remember { mutableStateOf(HomeScreenTab.HOME) }
    var url by remember { mutableStateOf("") }
    val pickFile = rememberVideoFilePicker { path ->
        onPlaySource(VideoSource.Local(path))
    }

    Column(modifier = modifier) {
        // 标签切换按钮
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            HomeScreenTab.entries.forEach { tab ->
                IconButton(onClick = { currentTab = tab }) {
                    Text(
                        text = tab.title,
                        color = if (currentTab == tab) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }

        when (currentTab) {
            HomeScreenTab.HOME -> {
                // 主页内容：URL输入和历史记录
                HomeContent(
                    history = history,
                    url = url,
                    onUrlChange = { url = it },
                    onPlayUrl = {
                        if (url.isNotBlank()) {
                            onPlaySource(VideoSource.Http(url.trim()))
                        }
                    },
                    onPickFile = { pickFile() },
                    onPlaySource = onPlaySource,
                    modifier = Modifier.weight(1f)
                )
            }
            HomeScreenTab.BANGUMI -> {
                // 番剧内容：热门推荐和收藏
                MainLayout(
                    trendingAnime = homeScreenState.trendingAnime,
                    favorites = homeScreenState.favorites,
                    selectedAnime = homeScreenState.selectedAnime,
                    episodes = homeScreenState.episodes,
                    isFavorite = homeScreenState.isFavorite,
                    onAnimeClick = { anime ->
                        homeScreenState.selectAnime(anime)
                    },
                    onEpisodeClick = { episode ->
                        homeScreenState.selectedAnime?.let { anime ->
                            onEpisodeClick(anime.id, episode.id)
                        }
                    },
                    onFavoriteClick = {
                        homeScreenState.toggleFavorite()
                    },
                    onRemoveFavorite = { animeId ->
                        homeScreenState.removeFavorite(animeId)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * 主页内容组件
 * @param history 播放历史列表
 * @param onPlaySource 播放视频回调
 * @param modifier 修饰符
 */
@Composable
fun HomeContent(
    history: List<PlayHistory>,
    onPlaySource: (VideoSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    var url by remember { mutableStateOf("") }
    val pickFile = rememberVideoFilePicker { path ->
        onPlaySource(VideoSource.Local(path))
    }

    HomeContent(
        history = history,
        url = url,
        onUrlChange = { url = it },
        onPlayUrl = {
            if (url.isNotBlank()) {
                onPlaySource(VideoSource.Http(url.trim()))
            }
        },
        onPickFile = { pickFile() },
        onPlaySource = onPlaySource,
        modifier = modifier,
    )
}

/**
 * 主页内容组件（内部实现）
 * @param history 播放历史列表
 * @param url URL输入值
 * @param onUrlChange URL输入变化回调
 * @param onPlayUrl 播放URL回调
 * @param onPickFile 选择文件回调
 * @param onPlaySource 播放视频回调
 * @param modifier 修饰符
 */
@Composable
private fun HomeContent(
    history: List<PlayHistory>,
    url: String,
    onUrlChange: (String) -> Unit,
    onPlayUrl: () -> Unit,
    onPickFile: () -> Unit,
    onPlaySource: (VideoSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = url,
                onValueChange = onUrlChange,
                label = { Text("Video URL") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            IconButton(
                onClick = onPlayUrl,
                enabled = url.isNotBlank(),
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Play URL")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPickFile) {
                Icon(Icons.Default.Add, contentDescription = "Open File")
            }
            Text("Open Local File")
        }

        if (history.isNotEmpty()) {
            Text(
                "Recent",
                style = MaterialTheme.typography.titleMedium,
            )
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(history) { item ->
                    val sourceUrl = when (val source = item.source) {
                        is VideoSource.Http -> source.url
                        is VideoSource.Local -> source.uri
                        is VideoSource.Bangumi -> "Bangumi动漫"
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