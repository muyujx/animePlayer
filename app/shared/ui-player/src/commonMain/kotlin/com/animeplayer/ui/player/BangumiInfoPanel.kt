package com.animeplayer.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StarHalf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.animeplayer.bangumi.models.Anime
import com.animeplayer.bangumi.models.Episode
import com.animeplayer.ui.foundation.AsyncImage

/**
 * Bangumi 番剧信息面板
 * @param anime 番剧信息
 * @param episodes 剧集列表
 * @param currentEpisodeId 当前播放的剧集ID
 * @param onEpisodeClick 剧集点击回调
 * @param modifier Modifier
 */
@Composable
fun BangumiInfoPanel(
    anime: Anime,
    episodes: List<Episode>,
    currentEpisodeId: String,
    onEpisodeClick: (Episode) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxSize(),
        shape = RectangleShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 番剧封面和基本信息
            item {
                BangumiHeader(anime = anime)
            }

            // 剧集列表标题
            item {
                Text(
                    text = "剧集列表",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // 剧集列表（只显示已放送的集数）
            val airedCount = anime.airedEpisodes
            val filteredEpisodes = if (airedCount != null && airedCount > 0) {
                episodes.filter { it.sort <= airedCount }.sortedBy { it.sort }
            } else {
                episodes.sortedBy { it.sort }
            }
            items(filteredEpisodes) { episode ->
                EpisodeItem(
                    episode = episode,
                    isCurrentEpisode = episode.id == currentEpisodeId,
                    onClick = { onEpisodeClick(episode) }
                )
            }
        }
    }
}

/**
 * 番剧头部信息（封面、名称、评分）
 */
@Composable
private fun BangumiHeader(
    anime: Anime,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 封面图片（保持 2:3 比例，和详情页一致）
        anime.coverUrl?.let { coverUrl ->
            val imageWidth = 140.dp
            Box(
                modifier = Modifier
                    .width(imageWidth)
                    .height(imageWidth * 1.4f)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = anime.titleCn ?: anime.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }

        // 番剧名称
        Text(
            text = anime.titleCn ?: anime.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        // 评分（五角星 + 评分数字 + 评分人数）
        anime.rating?.let { rating ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 评分数字
                Text(
                    text = String.format("%.1f", rating),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // 五角星（5个）
                FiveRatingStars(
                    score = rating.toInt(),
                    color = MaterialTheme.colorScheme.primary
                )

                // 评分人数
                anime.ratingCount?.let { count ->
                    Text(
                        text = "${count}人评分",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 放送信息
        anime.airDate?.let { airDate ->
            Text(
                text = "放送日期: $airDate",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 五角星评分组件（5个星星，对应 0-10 分）
 * 与详情页保持一致：满星、半星、空星（边框）
 * @param score 评分（0-10）
 * @param starSize 星星大小
 * @param color 星星颜色
 * @param modifier 修饰符
 */
@Composable
private fun FiveRatingStars(
    score: Int,
    starSize: Dp = 20.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val emptyStarColor = color.copy(alpha = 0.3f)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy((-1).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = when {
                score >= 2 -> Icons.Rounded.Star
                score == 1 -> Icons.AutoMirrored.Rounded.StarHalf
                else -> Icons.Rounded.StarOutline
            },
            contentDescription = null,
            tint = if (score >= 1) color else emptyStarColor,
            modifier = Modifier.size(starSize)
        )
        Icon(
            imageVector = when {
                score >= 4 -> Icons.Rounded.Star
                score == 3 -> Icons.AutoMirrored.Rounded.StarHalf
                else -> Icons.Rounded.StarOutline
            },
            contentDescription = null,
            tint = if (score >= 3) color else emptyStarColor,
            modifier = Modifier.size(starSize)
        )
        Icon(
            imageVector = when {
                score >= 6 -> Icons.Rounded.Star
                score == 5 -> Icons.AutoMirrored.Rounded.StarHalf
                else -> Icons.Rounded.StarOutline
            },
            contentDescription = null,
            tint = if (score >= 5) color else emptyStarColor,
            modifier = Modifier.size(starSize)
        )
        Icon(
            imageVector = when {
                score >= 8 -> Icons.Rounded.Star
                score == 7 -> Icons.AutoMirrored.Rounded.StarHalf
                else -> Icons.Rounded.StarOutline
            },
            contentDescription = null,
            tint = if (score >= 7) color else emptyStarColor,
            modifier = Modifier.size(starSize)
        )
        Icon(
            imageVector = when {
                score >= 10 -> Icons.Rounded.Star
                score == 9 -> Icons.AutoMirrored.Rounded.StarHalf
                else -> Icons.Rounded.StarOutline
            },
            contentDescription = null,
            tint = if (score >= 9) color else emptyStarColor,
            modifier = Modifier.size(starSize)
        )
    }
}

/**
 * 单个剧集项
 */
@Composable
private fun EpisodeItem(
    episode: Episode,
    isCurrentEpisode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentEpisode) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            }
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 播放图标
            if (isCurrentEpisode) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "正在播放",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            // 剧集信息
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = episode.titleCn ?: episode.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isCurrentEpisode) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                episode.duration?.let { duration ->
                    Text(
                        text = duration,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 集数标签
            Text(
                text = "第${episode.sort}集",
                style = MaterialTheme.typography.labelMedium,
                color = if (isCurrentEpisode) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}
