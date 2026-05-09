package com.animeplayer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.animeplayer.ui.home.HomeScreen
import com.animeplayer.ui.home.MineScreen
import com.animeplayer.ui.home.rememberHomeScreenState
import com.animeplayer.ui.player.PlayerScreen

enum class TabItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    Home("首页", Icons.Filled.Home, Icons.Outlined.Home),
    Mine("我的", Icons.Filled.Person, Icons.Outlined.Person),
}

@Composable
fun App() {
    // 初始化平台特定配置
    initializePlatform()

    AnimePlayerTheme {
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
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            TabItem.entries.forEachIndexed { index, tab ->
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
                    when (TabItem.entries[currentTab]) {
                        TabItem.Home -> HomeScreen(
                            history = historyRepo.history,
                            homeScreenState = homeScreenState,
                            onPlaySource = { source ->
                                historyRepo.add(
                                    PlayHistory(
                                        title = when (source) {
                                            is VideoSource.Http -> source.url.substringAfterLast("/")
                                            is VideoSource.Local -> source.uri.substringAfterLast("/").substringAfterLast("\\")
                                            is VideoSource.Bangumi -> "Bangumi动漫"
                                        },
                                        source = source,
                                    )
                                )
                                currentScreen = Screen.Player(source)
                            },
                            onEpisodeClick = { animeId, episodeId ->
                                historyRepo.add(
                                    PlayHistory(
                                        title = "Bangumi动漫",
                                        source = VideoSource.Bangumi(animeId, episodeId),
                                    )
                                )
                                currentScreen = Screen.Player(VideoSource.Bangumi(animeId, episodeId))
                            },
                            modifier = Modifier.padding(padding),
                        )
                        TabItem.Mine -> MineScreen(
                            history = historyRepo.history,
                            onPlaySource = { source ->
                                currentScreen = Screen.Player(source)
                            },
                            modifier = Modifier.padding(padding),
                        )
                    }
                }
            } else {
                when (val screen = currentScreen) {
                    is Screen.Player -> {
                        PlayerScreen(
                            source = screen.source,
                            onBack = { currentScreen = null },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    else -> {}
                }
            }
        }
    }
}