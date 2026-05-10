package com.animeplayer.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.animeplayer.bangumi.models.Anime
import com.animeplayer.bangumi.models.Episode
import com.animeplayer.player.PlayerSurface
import com.animeplayer.player.rememberPlayerController
import com.animeplayer.source.VideoSource
import com.animeplayer.utils.logging.Logger
import kotlinx.coroutines.delay

/**
 * 播放页面
 * 支持响应式布局：
 * - PC端（宽度 > 800dp）：左右分栏，左侧播放器，右侧番剧信息
 * - 移动端（宽度 ≤ 800dp）：上下分栏，顶部播放器，下方番剧信息
 */
@Composable
fun PlayerScreen(
    source: VideoSource,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    anime: Anime? = null,
    episodes: List<Episode> = emptyList(),
    onEpisodeClick: (Episode) -> Unit = {}
) {
    Logger.debug("PlayerScreen", "PlayerScreen 开始初始化")

    val controller = rememberPlayerController()
    Logger.debug("PlayerScreen", "PlayerController 已创建: ${controller::class.simpleName}")

    val state by controller.state.collectAsState()
    Logger.debug("PlayerScreen", "PlayerState 已收集: isPlaying=${state.isPlaying}, isBuffering=${state.isBuffering}, error=${state.error}")

    var controlsVisible by remember { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        Logger.debug("PlayerScreen", "DisposableEffect 注册")
        onDispose {
            Logger.debug("PlayerScreen", "DisposableEffect onDispose 调用")
            controller.release()
        }
    }

    LaunchedEffect(source) {
        Logger.debug("PlayerScreen", "LaunchedEffect(source) 开始执行, source=$source")
        localError = null
        when (source) {
            is VideoSource.Http -> {
                Logger.debug("PlayerScreen", "设置 HTTP 媒体: ${source.url}")
                controller.setMedia(source.url)
            }
            is VideoSource.Local -> {
                Logger.debug("PlayerScreen", "设置本地媒体: ${source.uri}")
                controller.setMedia(source.uri)
            }
            is VideoSource.Bangumi -> {
                Logger.debug("PlayerScreen", "Bangumi 源，animeId=${source.animeId}, episodeId=${source.episodeId}")
                // TODO: 从 Bangumi API 获取实际播放链接
                localError = "Bangumi播放功能暂未实现"
            }
        }
        Logger.debug("PlayerScreen", "LaunchedEffect(source) 执行完成")
    }

    LaunchedEffect(controlsVisible) {
        Logger.debug("PlayerScreen", "LaunchedEffect(controlsVisible) 执行, controlsVisible=$controlsVisible")
        if (controlsVisible) {
            delay(3000)
            controlsVisible = false
        }
    }

    // 获取当前剧集ID和名称
    val currentEpisodeId = when (source) {
        is VideoSource.Bangumi -> source.episodeId
        else -> ""
    }
    val currentEpisodeName = if (source is VideoSource.Bangumi && episodes.isNotEmpty()) {
        episodes.find { it.id == currentEpisodeId }?.let { it.titleCn ?: it.title }
    } else {
        null
    }
    Logger.debug("PlayerScreen", "当前剧集: id=$currentEpisodeId, name=$currentEpisodeName")

    Logger.debug("PlayerScreen", "开始渲染布局")
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val isWideScreen = maxWidth > 800.dp
        Logger.debug("PlayerScreen", "屏幕宽度: $maxWidth, isWideScreen: $isWideScreen")

        if (isWideScreen) {
            // PC端：左右分栏
            Logger.debug("PlayerScreen", "使用左右分栏布局")
            Row(modifier = Modifier.fillMaxSize()) {
                // 左侧：播放器（垂直居中，黑色背景，覆盖整个左侧）
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    ) {
                        PlayerContent(
                            source = source,
                            controller = controller,
                            state = state,
                            controlsVisible = controlsVisible,
                            localError = localError,
                            episodeName = currentEpisodeName,
                            onBack = onBack,
                            onControlsVisibleChange = { controlsVisible = it }
                        )
                    }
                }

                // 右侧：番剧信息面板（仅 Bangumi 源显示）
                if (source is VideoSource.Bangumi && anime != null) {
                    BangumiInfoPanel(
                        anime = anime,
                        episodes = episodes,
                        currentEpisodeId = currentEpisodeId,
                        onEpisodeClick = onEpisodeClick,
                        modifier = Modifier
                            .width(360.dp)
                            .fillMaxSize()
                            .statusBarsPadding()
                    )
                }
            }
        } else {
            // 移动端：上下分栏
            Logger.debug("PlayerScreen", "使用上下分栏布局")
            Column(modifier = Modifier.fillMaxSize()) {
                // 顶部：播放器
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    ) {
                        PlayerContent(
                            source = source,
                            controller = controller,
                            state = state,
                            controlsVisible = controlsVisible,
                            localError = localError,
                            episodeName = currentEpisodeName,
                            onBack = onBack,
                            onControlsVisibleChange = { controlsVisible = it }
                        )
                    }
                }

                // 下方：番剧信息面板（仅 Bangumi 源显示）
                if (source is VideoSource.Bangumi && anime != null) {
                    BangumiInfoPanel(
                        anime = anime,
                        episodes = episodes,
                        currentEpisodeId = currentEpisodeId,
                        onEpisodeClick = onEpisodeClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }
    Logger.debug("PlayerScreen", "PlayerScreen 渲染完成")
}

/**
 * 播放器内容组件
 */
@Composable
private fun PlayerContent(
    source: VideoSource,
    controller: com.animeplayer.player.PlayerController,
    state: com.animeplayer.player.PlayerState,
    controlsVisible: Boolean,
    localError: String?,
    episodeName: String?,
    onBack: () -> Unit,
    onControlsVisibleChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val errorMessage = localError ?: state.error

    // 确定显示的标题
    val displayTitle = when {
        episodeName != null -> episodeName
        source is VideoSource.Http -> source.url.substringAfterLast("/")
        source is VideoSource.Local -> source.uri.substringAfterLast("/").substringAfterLast("\\")
        else -> ""
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 只有在没有错误时才渲染播放器表面
        if (errorMessage == null) {
            Logger.debug("PlayerScreen", "准备渲染 PlayerSurface")
            PlayerSurface(
                controller = controller,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onControlsVisibleChange(!controlsVisible) }
            )
            Logger.debug("PlayerScreen", "PlayerSurface 渲染完成")
        } else {
            Logger.debug("PlayerScreen", "跳过 PlayerSurface 渲染，存在错误: $errorMessage")
        }

        // 加载指示器
        if (state.isBuffering && !state.isPlaying && errorMessage == null) {
            Logger.debug("PlayerScreen", "显示加载指示器")
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color.White
            )
        }

        // 错误信息
        errorMessage?.let { error ->
            Logger.debug("PlayerScreen", "显示错误信息: $error")
            Box(
                modifier = Modifier.align(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = error,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        // 播放控制
        Logger.debug("PlayerScreen", "准备渲染 PlayerControls")
        PlayerControls(
            title = displayTitle,
            state = state,
            visible = controlsVisible,
            onBack = onBack,
            onPlayPause = {
                Logger.debug("PlayerScreen", "播放/暂停按钮点击, 当前状态: isPlaying=${state.isPlaying}")
                if (state.isPlaying) controller.pause() else controller.play()
            },
            onSeek = { fraction ->
                Logger.debug("PlayerScreen", "seek 操作: fraction=$fraction, duration=${state.duration}")
                controller.seekTo((fraction * state.duration).toLong())
            },
            modifier = Modifier.fillMaxSize()
        )
        Logger.debug("PlayerScreen", "PlayerControls 渲染完成")
    }
}
