package com.animeplayer.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.animeplayer.bangumi.models.Anime
import com.animeplayer.ui.foundation.AsyncImage

/**
 * 动漫列表页面
 * @param animeList 动漫列表数据
 * @param onAnimeClick 点击动漫回调
 * @param modifier 修饰符
 */
@Composable
fun AnimeListScreen(
    animeList: List<Anime>,
    onAnimeClick: (Anime) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(animeList) { anime ->
            AnimeItem(
                anime = anime,
                onClick = { onAnimeClick(anime) }
            )
        }
    }
}

/**
 * 动漫列表项组件
 * @param anime 动漫数据
 * @param onClick 点击回调
 * @param modifier 修饰符
 */
@Composable
private fun AnimeItem(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp)
        ) {
            // 动漫封面
            anime.coverUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = anime.titleCn ?: anime.title,
                    modifier = Modifier
                        .size(80.dp)
                        .padding(end = 16.dp),
                    contentScale = ContentScale.Crop,
                )
            }

            // 动漫信息
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = anime.titleCn ?: anime.title,
                    style = MaterialTheme.typography.titleMedium
                )

                anime.rating?.let { rating ->
                    Text(
                        text = "评分: $rating",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                anime.summary?.let { summary ->
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2
                    )
                }
            }
        }
    }
}
