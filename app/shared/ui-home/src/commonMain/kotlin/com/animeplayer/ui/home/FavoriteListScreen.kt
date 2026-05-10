package com.animeplayer.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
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
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(favorites) { favorite ->
            FavoriteItem(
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

/**
 * 收藏列表项组件
 * @param favorite 收藏动漫数据
 * @param onClick 点击回调
 * @param onRemove 移除收藏回调
 * @param modifier 修饰符
 */
@Composable
private fun FavoriteItem(
    favorite: FavoriteAnime,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 动漫封面
            favorite.coverUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = favorite.titleCn ?: favorite.title,
                    modifier = Modifier
                        .size(60.dp)
                        .padding(end = 16.dp),
                    contentScale = ContentScale.Crop,
                )
            }

            // 动漫信息
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = favorite.titleCn ?: favorite.title,
                    style = MaterialTheme.typography.titleMedium
                )

                favorite.rating?.let { rating ->
                    Text(
                        text = "评分: $rating",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // 删除按钮
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "删除收藏"
                )
            }
        }
    }
}
