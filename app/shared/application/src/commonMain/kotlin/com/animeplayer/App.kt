package com.animeplayer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.animeplayer.bangumi.BangumiApiClient
import com.animeplayer.favorite.FavoriteRepository
import com.animeplayer.favorite.storage.createFileStorage
import com.animeplayer.history.PlayHistory
import com.animeplayer.history.PlayHistoryRepo
import com.animeplayer.navigation.Screen
import com.animeplayer.source.VideoSource
import com.animeplayer.theme.AnimePlayerTheme
import com.animeplayer.ui.foundation.layout.desktopTitleBarPadding
import com.animeplayer.ui.foundation.layout.isCompactWidth
import com.animeplayer.ui.home.FavoriteListScreen
import com.animeplayer.ui.home.HomeContent
import com.animeplayer.ui.home.HomeScreenState
import com.animeplayer.ui.home.MineScreen
import com.animeplayer.ui.home.AnimeListScreen
import com.animeplayer.ui.home.EpisodeListScreen
import com.animeplayer.ui.home.AnimeDetailScreen
import com.animeplayer.ui.home.rememberHomeScreenState
import com.animeplayer.ui.player.FullscreenManager
import com.animeplayer.ui.player.LocalFullscreenManager
import com.animeplayer.ui.player.NoopFullscreenManager
import com.animeplayer.ui.player.PlayerScreen

/**
 * 主要标签页枚举
 * 定义四个主要功能页面：首页、推荐、收藏、我的
 */
enum class MainTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    /** 首页：URL输入和历史记录 */
    Home("首页", Icons.Filled.Home, Icons.Outlined.Home),
    /** 推荐：热门动漫列表 */
    Recommend("推荐", Icons.Filled.ThumbUp, Icons.Outlined.ThumbUp),
    /** 收藏：用户收藏的动漫 */
    Favorite("收藏", Icons.Filled.Favorite, Icons.Outlined.Favorite),
    /** 我的：个人中心 */
    Mine("我的", Icons.Filled.Person, Icons.Outlined.Person),
}

/**
 * 应用主入口组件
 * 实现自适应布局：窄屏使用底部导航栏，宽屏使用侧边导航栏
 *
 * @param fullscreenManager 全屏管理器实例，默认为 NoopFullscreenManager
 */
@Composable
fun App(
    fullscreenManager: FullscreenManager = NoopFullscreenManager()
) {
    // 初始化平台特定配置
    initializePlatform()

    AnimePlayerTheme {
        CompositionLocalProvider(LocalFullscreenManager provides fullscreenManager) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
            var currentTab by remember { mutableIntStateOf(0) }
            var currentScreen by remember { mutableStateOf<Screen?>(null) }
            val historyRepo = remember { PlayHistoryRepo() }

            // 初始化 Bangumi API 客户端和收藏仓库
            val bangumiApiClient = remember { BangumiApiClient.createDefault() }
            val favoriteRepository = remember { FavoriteRepository(createFileStorage()) }
            val homeScreenState = rememberHomeScreenState(
                bangumiApiClient = bangumiApiClient,
                favoriteRepository = favoriteRepository
            )

            if (currentScreen == null) {
                // 判断是否为紧凑宽度（手机竖屏）
                val isCompact = isCompactWidth()

                if (isCompact) {
                    // 窄屏：使用底部导航栏
                    Scaffold(
                        bottomBar = {
                            NavigationBar {
                                MainTab.entries.forEachIndexed { index, tab ->
                                    NavigationBarItem(
                                        icon = {
                                            Icon(
                                                if (currentTab == index) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.title,
                                            )
                                        },
                                        label = { Text(tab.title) },
                                        selected = currentTab == index,
                                        onClick = { currentTab = index },
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    ) { padding ->
                        MainTabContent(
                            currentTab = currentTab,
                            historyRepo = historyRepo,
                            homeScreenState = homeScreenState,
                            onPlaySource = { source ->
                                historyRepo.add(
                                    PlayHistory(
                                        title = when (source) {
                                            is VideoSource.Http -> source.url.substringAfterLast("/")
                                            is VideoSource.Local -> source.uri.substringAfterLast("/").substringAfterLast("\\")
                                            is VideoSource.Bangumi -> "Bangumi动漫"
                                            is VideoSource.Web -> source.animeName
                                        },
                                        source = source,
                                    )
                                )
                                currentScreen = Screen.Player(source)
                            },
                            onEpisodeClick = { animeId: String, episodeId: String ->
                                historyRepo.add(
                                    PlayHistory(
                                        title = "Bangumi动漫",
                                        source = VideoSource.Bangumi(animeId, episodeId),
                                    )
                                )
                                currentScreen = Screen.Player(VideoSource.Bangumi(animeId, episodeId))
                            },
                            onNavigateToDetail = { animeId: String ->
                                homeScreenState.selectAnime(homeScreenState.trendingAnime.find { it.id == animeId }!!)
                                currentScreen = Screen.Detail(animeId)
                            },
                            modifier = Modifier.padding(padding),
                        )
                    }
                } else {
                    // 宽屏：使用侧边导航栏
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            modifier = Modifier.desktopTitleBarPadding(),
                        ) {
                            MainTab.entries.forEachIndexed { index, tab ->
                                NavigationRailItem(
                                    selected = currentTab == index,
                                    onClick = { currentTab = index },
                                    icon = {
                                        Icon(
                                            if (currentTab == index) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.title,
                                        )
                                    },
                                    label = { Text(tab.title) },
                                )
                            }
                        }
                        MainTabContent(
                            currentTab = currentTab,
                            historyRepo = historyRepo,
                            homeScreenState = homeScreenState,
                            onPlaySource = { source: VideoSource ->
                                historyRepo.add(
                                    PlayHistory(
                                        title = when (source) {
                                            is VideoSource.Http -> source.url.substringAfterLast("/")
                                            is VideoSource.Local -> source.uri.substringAfterLast("/").substringAfterLast("\\")
                                            is VideoSource.Bangumi -> "Bangumi动漫"
                                            is VideoSource.Web -> source.animeName
                                        },
                                        source = source,
                                    )
                                )
                                currentScreen = Screen.Player(source)
                            },
                            onEpisodeClick = { animeId: String, episodeId: String ->
                                historyRepo.add(
                                    PlayHistory(
                                        title = "Bangumi动漫",
                                        source = VideoSource.Bangumi(animeId, episodeId),
                                    )
                                )
                                currentScreen = Screen.Player(VideoSource.Bangumi(animeId, episodeId))
                            },
                            onNavigateToDetail = { animeId: String ->
                                homeScreenState.selectAnime(homeScreenState.trendingAnime.find { it.id == animeId }!!)
                                currentScreen = Screen.Detail(animeId)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                when (val screen = currentScreen) {
                    is Screen.Detail -> {
                        // 动漫详情页面 - 使用 selectedAnime 获取最新数据
                        val anime = homeScreenState.selectedAnime
                        if (anime != null) {
                            AnimeDetailScreen(
                                anime = anime,
                                episodes = homeScreenState.episodes,
                                isFavorite = homeScreenState.isFavorite,
                                isLoading = homeScreenState.isLoading,
                                errorMessage = homeScreenState.errorMessage,
                                onEpisodeClick = { episode ->
                                    val animeName = anime.titleCn ?: anime.title
                                    historyRepo.add(
                                        PlayHistory(
                                            title = animeName,
                                            source = VideoSource.Bangumi(anime.id, episode.id, animeName = animeName),
                                        )
                                    )
                                    currentScreen = Screen.Player(
                                        source = VideoSource.Bangumi(anime.id, episode.id, animeName = animeName),
                                        animeId = anime.id
                                    )
                                },
                                onFavoriteClick = {
                                    homeScreenState.toggleFavorite()
                                },
                                onBack = {
                                    homeScreenState.clearSelection()
                                    currentScreen = null
                                },
                                onHome = {
                                    homeScreenState.clearSelection()
                                    currentScreen = null
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            // 如果没有选中的动漫，返回首页
                            currentScreen = null
                        }
                    }
                    is Screen.Player -> {
                        // 获取番剧信息（仅 Bangumi 源）
                        val isBangumiSource = screen.source is VideoSource.Bangumi
                        
                        // 如果是 Bangumi 源但没有选中的动漫，尝试加载
                        LaunchedEffect(screen.source) {
                            if (isBangumiSource && homeScreenState.selectedAnime == null) {
                                val bangumiSource = screen.source as VideoSource.Bangumi
                                homeScreenState.loadAnimeDetails(bangumiSource.animeId)
                            }
                        }
                        
                        val anime = if (isBangumiSource) {
                            homeScreenState.selectedAnime
                        } else {
                            null
                        }
                        val episodes = if (isBangumiSource) {
                            homeScreenState.episodes
                        } else {
                            emptyList()
                        }

                        PlayerScreen(
                            source = screen.source,
                            onBack = {
                                // 返回到详情页（如果有animeId）或首页
                                val returnAnimeId = screen.animeId
                                if (returnAnimeId != null) {
                                    homeScreenState.loadAnimeDetails(returnAnimeId)
                                    currentScreen = Screen.Detail(returnAnimeId)
                                } else {
                                    currentScreen = null
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                            anime = anime,
                            episodes = episodes,
                            onEpisodeClick = { episode ->
                                // 换集时更新播放源，保留animeId用于返回
                                if (isBangumiSource && anime != null) {
                                    val animeName = anime.titleCn ?: anime.title
                                    historyRepo.add(
                                        PlayHistory(
                                            title = animeName,
                                            source = VideoSource.Bangumi(anime.id, episode.id, animeName = animeName),
                                        )
                                    )
                                    currentScreen = Screen.Player(
                                        source = VideoSource.Bangumi(anime.id, episode.id, animeName = animeName),
                                        animeId = screen.animeId
                                    )
                                }
                            }
                        )
                    }
                    else -> {}
                }
            }
        }
    }
    }
}

/**
 * 主要标签页内容组件
 * 根据当前选中的标签页显示对应内容
 *
 * @param currentTab 当前选中的标签页索引
 * @param historyRepo 播放历史仓库
 * @param homeScreenState 主页状态管理
 * @param onPlaySource 播放视频回调
 * @param onEpisodeClick 点击剧集回调
 * @param onNavigateToDetail 导航到详情页回调
 * @param modifier 修饰符
 */
@Composable
fun MainTabContent(
    currentTab: Int,
    historyRepo: PlayHistoryRepo,
    homeScreenState: HomeScreenState,
    onPlaySource: (VideoSource) -> Unit,
    onEpisodeClick: (String, String) -> Unit,
    onNavigateToDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 应用桌面端标题栏padding，避免内容被系统标题栏覆盖
    val contentModifier = modifier.desktopTitleBarPadding()

    when (MainTab.entries[currentTab]) {
        MainTab.Home -> {
            // 首页：热门番剧
            HomeContent(
                homeScreenState = homeScreenState,
                onPlaySource = onPlaySource,
                onAnimeClick = { anime -> onNavigateToDetail(anime.id) },
                modifier = contentModifier,
            )
        }
        MainTab.Recommend -> {
            // 推荐：热门动漫列表
            if (homeScreenState.selectedAnime != null) {
                // 显示剧集列表
                EpisodeListScreen(
                    anime = homeScreenState.selectedAnime!!,
                    episodes = homeScreenState.episodes,
                    isFavorite = homeScreenState.isFavorite,
                    onEpisodeClick = { episode ->
                        homeScreenState.selectedAnime?.let { anime ->
                            onEpisodeClick(anime.id, episode.id)
                        }
                    },
                    onFavoriteClick = {
                        homeScreenState.toggleFavorite()
                    },
                    modifier = contentModifier,
                )
            } else {
                // 显示热门动漫列表
                AnimeListScreen(
                    animeList = homeScreenState.trendingAnime,
                    onAnimeClick = { anime ->
                        homeScreenState.selectAnime(anime)
                    },
                    modifier = contentModifier,
                )
            }
        }
        MainTab.Favorite -> {
            // 收藏：收藏列表
            FavoriteListScreen(
                favorites = homeScreenState.favorites,
                onAnimeClick = { anime ->
                    homeScreenState.selectAnime(anime)
                },
                onRemoveFavorite = { animeId ->
                    homeScreenState.removeFavorite(animeId)
                },
                modifier = contentModifier,
            )
        }
        MainTab.Mine -> {
            // 我的：个人中心
            MineScreen(
                history = historyRepo.history,
                onPlaySource = onPlaySource,
                modifier = contentModifier,
            )
        }
    }
}
