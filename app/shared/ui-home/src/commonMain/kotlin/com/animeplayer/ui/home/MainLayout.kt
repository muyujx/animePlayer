package com.animeplayer.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.animeplayer.bangumi.models.Anime
import com.animeplayer.bangumi.models.Episode
import com.animeplayer.favorite.models.FavoriteAnime

/**
 * 主页标签页枚举
 * @param title 标签页标题
 */
enum class HomeTab(val title: String) {
    HOT("热门推荐"),
    FAVORITE("我的收藏")
}

/**
 * 主页面布局组件
 * @param trendingAnime 热门动漫列表
 * @param favorites 收藏列表
 * @param selectedAnime 当前选中的动漫
 * @param episodes 当前选中动漫的剧集列表
 * @param isFavorite 当前动漫是否已收藏
 * @param onAnimeClick 点击动漫回调
 * @param onEpisodeClick 点击剧集回调
 * @param onFavoriteClick 点击收藏按钮回调
 * @param onRemoveFavorite 移除收藏回调
 * @param modifier 修饰符
 */
@Composable
fun MainLayout(
    trendingAnime: List<Anime>,
    favorites: List<FavoriteAnime>,
    selectedAnime: Anime?,
    episodes: List<Episode>,
    isFavorite: Boolean,
    onAnimeClick: (Anime) -> Unit,
    onEpisodeClick: (Episode) -> Unit,
    onFavoriteClick: () -> Unit,
    onRemoveFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(HomeTab.HOT) }

    Row(modifier = modifier) {
        // 左侧导航栏（桌面端）
        NavigationRail {
            NavigationRailItem(
                selected = selectedTab == HomeTab.HOT,
                onClick = { selectedTab = HomeTab.HOT },
                icon = { Icon(Icons.Default.Home, contentDescription = "热门推荐") },
                label = { Text("热门推荐") }
            )
            NavigationRailItem(
                selected = selectedTab == HomeTab.FAVORITE,
                onClick = { selectedTab = HomeTab.FAVORITE },
                icon = { Icon(Icons.Default.Favorite, contentDescription = "我的收藏") },
                label = { Text("我的收藏") }
            )
        }

        // 内容区域
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                HomeTab.HOT -> {
                    if (selectedAnime != null) {
                        // 显示剧集列表
                        EpisodeListScreen(
                            anime = selectedAnime,
                            episodes = episodes,
                            isFavorite = isFavorite,
                            onEpisodeClick = onEpisodeClick,
                            onFavoriteClick = onFavoriteClick
                        )
                    } else {
                        // 显示热门动漫列表
                        AnimeListScreen(
                            animeList = trendingAnime,
                            onAnimeClick = onAnimeClick
                        )
                    }
                }
                HomeTab.FAVORITE -> {
                    FavoriteListScreen(
                        favorites = favorites,
                        onAnimeClick = onAnimeClick,
                        onRemoveFavorite = onRemoveFavorite
                    )
                }
            }
        }
    }
}
