package com.animeplayer.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animeplayer.bangumi.models.Anime
import com.animeplayer.source.VideoSource

/**
 * 主页内容组件
 * @param homeScreenState 主页状态管理
 * @param onPlaySource 播放视频回调
 * @param onAnimeClick 点击番剧回调
 * @param modifier 修饰符
 */
@Composable
fun HomeContent(
    homeScreenState: HomeScreenState,
    onPlaySource: (VideoSource) -> Unit,
    onAnimeClick: (Anime) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 热门番剧网格
        Text(
            "热门番剧",
            style = MaterialTheme.typography.titleMedium,
        )
        TrendingAnimeGrid(
            animeList = homeScreenState.trendingAnime,
            onAnimeClick = onAnimeClick,
            isLoading = homeScreenState.isLoading,
            errorMessage = homeScreenState.errorMessage,
            modifier = Modifier.weight(1f)
        )
    }
}
