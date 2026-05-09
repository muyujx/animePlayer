package com.animeplayer.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animeplayer.bangumi.models.Anime
import com.animeplayer.bangumi.models.Episode

/**
 * 剧集列表页面
 * @param anime 动漫信息
 * @param episodes 剧集列表
 * @param isFavorite 是否已收藏
 * @param onEpisodeClick 点击剧集回调
 * @param onFavoriteClick 点击收藏按钮回调
 * @param modifier 修饰符
 */
@Composable
fun EpisodeListScreen(
    anime: Anime,
    episodes: List<Episode>,
    isFavorite: Boolean,
    onEpisodeClick: (Episode) -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        // 动漫信息
        AnimeInfo(anime = anime)

        // 收藏按钮
        FavoriteButton(
            isFavorite = isFavorite,
            onClick = onFavoriteClick
        )

        // 剧集列表
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(episodes) { episode ->
                EpisodeItem(
                    episode = episode,
                    onClick = { onEpisodeClick(episode) }
                )
            }
        }
    }
}

/**
 * 动漫信息展示组件
 * @param anime 动漫数据
 * @param modifier 修饰符
 */
@Composable
private fun AnimeInfo(
    anime: Anime,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = anime.titleCn ?: anime.title,
                style = MaterialTheme.typography.headlineMedium
            )

            anime.rating?.let { rating ->
                Text(
                    text = "评分: $rating",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            anime.summary?.let { summary ->
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3
                )
            }
        }
    }
}

/**
 * 收藏按钮组件
 * @param isFavorite 是否已收藏
 * @param onClick 点击回调
 * @param modifier 修饰符
 */
@Composable
private fun FavoriteButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.padding(16.dp)
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = if (isFavorite) "取消收藏" else "收藏",
            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * 剧集列表项组件
 * @param episode 剧集数据
 * @param onClick 点击回调
 * @param modifier 修饰符
 */
@Composable
private fun EpisodeItem(
    episode: Episode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 剧集序号
            Text(
                text = "${episode.sort}",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(end = 16.dp)
            )

            // 剧集信息
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = episode.titleCn ?: episode.title,
                    style = MaterialTheme.typography.titleMedium
                )

                episode.duration?.let { duration ->
                    Text(
                        text = "时长: $duration",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
