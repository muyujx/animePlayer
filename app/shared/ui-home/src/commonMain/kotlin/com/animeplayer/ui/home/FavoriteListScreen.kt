package com.animeplayer.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animeplayer.bangumi.models.Anime
import com.animeplayer.favorite.models.FavoriteAnime
import com.animeplayer.ui.foundation.AsyncImage

/**
 * 收藏列表页面
 * @param favorites 收藏列表数据
 * @param onAnimeClick 点击动漫回调
 * @param onRemoveFavorite 移除收藏回调
 * @param modifier 修饰符
 */
@Composable
fun FavoriteListScreen(
    favorites: List<FavoriteAnime>,
    onAnimeClick: (Anime) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (favorites.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "暂无收藏",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(favorites) { favorite ->
                FavoriteItemCard(
                    favorite = favorite,
                    onClick = {
                        val anime = Anime(
                            id = favorite.id,
                            title = favorite.title,
                            titleCn = favorite.titleCn,
                            coverUrl = favorite.coverUrl,
                            rating = favorite.rating,
                            summary = favorite.summary
                        )
                        onAnimeClick(anime)
                    },
                    onRemove = { onRemoveFavorite(favorite.id) }
                )
            }
        }
    }
}

/**
 * 收藏列表项卡片组件
 * @param favorite 收藏动漫数据
 * @param onClick 点击回调
 * @param onRemove 移除收藏回调
 * @param modifier 修饰符
 */
@Composable
private fun FavoriteItemCard(
    favorite: FavoriteAnime,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // 封面图（左侧）
            favorite.coverUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = favorite.titleCn ?: favorite.title,
                    modifier = Modifier
                        .size(100.dp, 133.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop,
                )
                Spacer(modifier = Modifier.width(12.dp))
            }

            // 右侧信息
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // 标题
                Text(
                    text = favorite.titleCn?.takeIf { it.isNotBlank() } ?: favorite.title.takeIf { it.isNotBlank() } ?: "未知标题",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // 日文标题（如果有中文标题）
                if (favorite.titleCn?.isNotBlank() == true && favorite.title.isNotBlank() && favorite.title != favorite.titleCn) {
                    Text(
                        text = favorite.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 简介
                favorite.summary?.let { summary ->
                    if (summary.isNotBlank()) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 评分
                favorite.rating?.let { rating ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "★ $rating",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 删除按钮（右上角）
            IconButton(
                onClick = onRemove,
                modifier = Modifier.padding(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "取消收藏",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
