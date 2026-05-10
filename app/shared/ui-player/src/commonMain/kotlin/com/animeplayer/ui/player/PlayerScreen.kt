package com.animeplayer.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animeplayer.bangumi.models.Anime
import com.animeplayer.bangumi.models.Episode
import com.animeplayer.player.PlayerSurface
import com.animeplayer.player.rememberPlayerController
import com.animeplayer.source.VideoSource
import com.animeplayer.util.formatDuration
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
                localError = "正在从海星动漫获取播放地址..."

                try {
                    // 通过海星动漫获取播放地址
                    val playInfo = HaiXingVideoSource.getPlayUrlFromBangumi(
                        animeId = source.animeId,
                        episodeId = source.episodeId,
                        animeName = source.animeName,
                        episodeSort = source.episodeSort
                    )

                    if (playInfo != null && playInfo.isValid) {
                        Logger.debug("PlayerScreen", "获取到视频URL: ${playInfo.videoUrl}")
                        localError = null
                        controller.setMedia(playInfo.videoUrl)
                    } else {
                        Logger.debug("PlayerScreen", "未找到有效的播放地址")
                        localError = "未找到该集的播放地址"
                    }
                } catch (e: Exception) {
                    Logger.debug("PlayerScreen", "获取播放地址失败: ${e.message}")
                    localError = "获取播放地址失败: ${e.message}"
                }
            }
            is VideoSource.HaiXing -> {
                Logger.debug("PlayerScreen", "海星动漫源，animeId=${source.animeId}, episodeIndex=${source.episodeIndex}")
                localError = "正在获取播放地址..."

                try {
                    val playInfo = HaiXingVideoSource.getPlayUrl(
                        animeId = source.animeId,
                        sourceIndex = source.sourceIndex,
                        episodeIndex = source.episodeIndex
                    )

                    if (playInfo != null && playInfo.isValid) {
                        Logger.debug("PlayerScreen", "获取到视频URL: ${playInfo.videoUrl}")
                        localError = null
                        controller.setMedia(playInfo.videoUrl)
                    } else {
                        Logger.debug("PlayerScreen", "未找到有效的播放地址")
                        localError = "未找到该集的播放地址"
                    }
                } catch (e: Exception) {
                    Logger.debug("PlayerScreen", "获取播放地址失败: ${e.message}")
                    localError = "获取播放地址失败: ${e.message}"
                }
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

    // 判断是否有错误（本地错误或播放器错误）
    val hasError = localError != null || state.error != null

    // 当有错误时，自动隐藏控制栏的定时器不应生效
    LaunchedEffect(controlsVisible, hasError) {
        Logger.debug("PlayerScreen", "LaunchedEffect(controlsVisible, hasError) 执行, controlsVisible=$controlsVisible, hasError=$hasError")
        if (controlsVisible && !hasError) {
            delay(3000)
            controlsVisible = false
        }
    }

    // 有错误时强制显示顶部栏（返回按钮）和底部栏
    val topBarVisible = controlsVisible || hasError
    val bottomBarVisible = controlsVisible || hasError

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
                // 左侧：播放器区域
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    // 顶部：返回按钮 + 集数名称（有错误时始终显示）
                    PlayerTopBar(
                        title = currentEpisodeName ?: "",
                        onBack = onBack,
                        visible = topBarVisible
                    )

                    // 中间：播放器（垂直居中）
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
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
                                onControlsVisibleChange = { controlsVisible = it }
                            )
                        }
                    }

                    // 底部：播放控制按钮（有错误时始终显示）
                    PlayerBottomBar(
                        state = state,
                        visible = bottomBarVisible,
                        onPlayPause = {
                            if (state.isPlaying) controller.pause() else controller.play()
                        },
                        onSeek = { fraction ->
                            controller.seekTo((fraction * state.duration).toLong())
                        }
                    )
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
                // 顶部：返回按钮 + 集数名称（有错误时始终显示）
                PlayerTopBar(
                    title = currentEpisodeName ?: "",
                    onBack = onBack,
                    visible = topBarVisible
                )

                // 播放器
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
                            onControlsVisibleChange = { controlsVisible = it }
                        )
                    }
                }

                // 底部：播放控制按钮（有错误时始终显示）
                PlayerBottomBar(
                    state = state,
                    visible = bottomBarVisible,
                    onPlayPause = {
                        if (state.isPlaying) controller.pause() else controller.play()
                    },
                    onSeek = { fraction ->
                        controller.seekTo((fraction * state.duration).toLong())
                    }
                )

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
 * 播放器内容组件（仅视频画面）
 */
@Composable
private fun PlayerContent(
    source: VideoSource,
    controller: com.animeplayer.player.PlayerController,
    state: com.animeplayer.player.PlayerState,
    controlsVisible: Boolean,
    localError: String?,
    onControlsVisibleChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val errorMessage = localError ?: state.error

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
    }
}

/**
 * 顶部栏：返回按钮 + 集数名称
 */
@Composable
private fun PlayerTopBar(
    title: String,
    onBack: () -> Unit,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x80000000))
                .statusBarsPadding()
                .padding(vertical = 4.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = Color.White
                )
            }
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 16.dp)
            )
        }
    }
}

/**
 * 底部栏：进度条 + 播放控制按钮
 */
@Composable
private fun PlayerBottomBar(
    state: com.animeplayer.player.PlayerState,
    visible: Boolean,
    onPlayPause: () -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xAA000000))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // 进度条
            if (state.duration > 0) {
                Slider(
                    value = if (state.duration > 0) state.currentPosition.toFloat() / state.duration.toFloat() else 0f,
                    onValueChange = onSeek,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // 控制按钮和时间
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPlayPause) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (state.isPlaying) "暂停" else "播放",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "${formatDuration(state.currentPosition)} / ${formatDuration(state.duration)}",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (state.isBuffering) {
                    Text("缓冲中...", color = Color.White, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
