package com.animeplayer.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.animeplayer.bangumi.BangumiApiClient
import com.animeplayer.bangumi.models.Anime
import com.animeplayer.bangumi.models.Episode
import com.animeplayer.favorite.FavoriteRepository
import com.animeplayer.favorite.models.FavoriteAnime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 主页状态管理类
 * 管理热门动漫、收藏、剧集等状态
 * @param bangumiApiClient Bangumi API客户端
 * @param favoriteRepository 收藏数据仓库
 * @param coroutineScope 协程作用域
 */
@Stable
class HomeScreenState(
    private val bangumiApiClient: BangumiApiClient,
    private val favoriteRepository: FavoriteRepository,
    private val coroutineScope: CoroutineScope
) {
    /** 热门动漫列表 */
    var trendingAnime by mutableStateOf<List<Anime>>(emptyList())
        private set

    /** 收藏列表 */
    var favorites by mutableStateOf<List<FavoriteAnime>>(emptyList())
        private set

    /** 当前选中的动漫 */
    var selectedAnime by mutableStateOf<Anime?>(null)
        private set

    /** 当前选中动漫的剧集列表 */
    var episodes by mutableStateOf<List<Episode>>(emptyList())
        private set

    /** 当前动漫是否已收藏 */
    var isFavorite by mutableStateOf(false)
        private set

    /** 是否正在加载 */
    var isLoading by mutableStateOf(false)
        private set

    /** 错误信息 */
    var errorMessage by mutableStateOf<String?>(null)
        private set

    /**
     * 初始化数据
     */
    fun initialize() {
        loadTrendingAnime()
        loadFavorites()
    }

    /**
     * 加载热门动漫列表（使用 Bangumi Next API）
     */
    fun loadTrendingAnime() {
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                trendingAnime = bangumiApiClient.getTrendingFromNext()
            } catch (e: Exception) {
                errorMessage = "加载热门动漫失败: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    /**
     * 加载收藏列表
     */
    fun loadFavorites() {
        coroutineScope.launch {
            try {
                favoriteRepository.loadFromFile()
                favorites = favoriteRepository.getFavorites()
            } catch (e: Exception) {
                errorMessage = "加载收藏列表失败: ${e.message}"
            }
        }
    }

    /**
     * 选择动漫并加载剧集
     * @param anime 选中的动漫
     */
    fun selectAnime(anime: Anime) {
        selectedAnime = anime
        loadAnimeDetails(anime.id, anime.coverUrl)
        checkFavoriteStatus(anime.id)
    }

    /**
     * 加载动漫详情和剧集列表
     * @param animeId 动漫ID
     * @param coverUrl 可选的封面URL（从排行页面点击时传递）
     */
    fun loadAnimeDetails(animeId: String, coverUrl: String? = null) {
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            try {
                // 保存原始的封面 URL（优先使用传入的，其次使用已有的）
                val originalCoverUrl = coverUrl ?: selectedAnime?.coverUrl

                // 获取剧集列表
                val episodeList = bangumiApiClient.getEpisodes(animeId)
                episodes = episodeList

                // 计算已放送集数（有名字的剧集数）
                val airedEpisodes = episodeList.count { episode ->
                    val title = episode.titleCn ?: episode.title
                    title.isNotBlank()
                }

                // 获取动漫详情
                val details = bangumiApiClient.getAnimeDetails(animeId)

                // 更新已放送集数，保留原始封面 URL（如果 API 返回的为空）
                // 规范化标题：titleCn 为空时用 title 填充，两者都为空给默认值
                selectedAnime = details.copy(
                    airedEpisodes = airedEpisodes,
                    coverUrl = details.coverUrl ?: originalCoverUrl,
                    titleCn = details.titleCn?.takeIf { it.isNotBlank() }
                        ?: details.title.takeIf { it.isNotBlank() },
                    title = details.title.takeIf { it.isNotBlank() }
                        ?: details.titleCn?.takeIf { it.isNotBlank() }
                        ?: "未知标题"
                )
            } catch (e: Exception) {
                errorMessage = "加载动漫详情失败: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    /**
     * 返回动漫列表
     */
    fun clearSelection() {
        selectedAnime = null
        episodes = emptyList()
        isFavorite = false
    }

    /**
     * 检查收藏状态
     * @param animeId 动漫ID
     */
    private fun checkFavoriteStatus(animeId: String) {
        coroutineScope.launch {
            try {
                isFavorite = favoriteRepository.isFavorite(animeId)
            } catch (e: Exception) {
                // 忽略检查收藏状态错误
            }
        }
    }

    /**
     * 切换收藏状态
     */
    fun toggleFavorite() {
        val anime = selectedAnime ?: return
        coroutineScope.launch {
            try {
                if (isFavorite) {
                    favoriteRepository.removeFavorite(anime.id)
                } else {
                    val favoriteAnime = FavoriteAnime(
                        id = anime.id,
                        title = anime.title,
                        titleCn = anime.titleCn,
                        coverUrl = anime.coverUrl,
                        rating = anime.rating,
                        summary = anime.summary,
                        addedAt = System.currentTimeMillis()
                    )
                    favoriteRepository.addFavorite(favoriteAnime)
                }
                isFavorite = !isFavorite
                favorites = favoriteRepository.getFavorites()
            } catch (e: Exception) {
                errorMessage = "操作收藏失败: ${e.message}"
            }
        }
    }

    /**
     * 移除收藏
     * @param animeId 动漫ID
     */
    fun removeFavorite(animeId: String) {
        coroutineScope.launch {
            try {
                favoriteRepository.removeFavorite(animeId)
                favorites = favoriteRepository.getFavorites()
                if (selectedAnime?.id == animeId) {
                    isFavorite = false
                }
            } catch (e: Exception) {
                errorMessage = "移除收藏失败: ${e.message}"
            }
        }
    }
}

/**
 * 创建并记住HomeScreenState实例
 * @param bangumiApiClient Bangumi API客户端
 * @param favoriteRepository 收藏数据仓库
 * @return HomeScreenState实例
 */
@Composable
fun rememberHomeScreenState(
    bangumiApiClient: BangumiApiClient,
    favoriteRepository: FavoriteRepository
): HomeScreenState {
    val coroutineScope = rememberCoroutineScope()
    val state = remember(bangumiApiClient, favoriteRepository) {
        HomeScreenState(
            bangumiApiClient = bangumiApiClient,
            favoriteRepository = favoriteRepository,
            coroutineScope = coroutineScope
        )
    }
    LaunchedEffect(state) {
        state.initialize()
    }
    return state
}
