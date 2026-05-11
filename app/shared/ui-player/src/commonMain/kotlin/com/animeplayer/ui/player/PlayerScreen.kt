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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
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
import com.animeplayer.datasource.web.WebMediaSourceManager
import com.animeplayer.player.PlayerSurface
import com.animeplayer.player.rememberPlayerController
import com.animeplayer.source.VideoSource
import com.animeplayer.util.formatDuration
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
    val controller = rememberPlayerController()
    val state by controller.state.collectAsState()
    var controlsVisible by remember { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { controller.release() }
    }

    LaunchedEffect(source) {
        localError = null
        when (source) {
            is VideoSource.Http -> {
                controller.setMedia(source.url)
            }
            is VideoSource.Local -> {
                controller.setMedia(source.uri)
            }
            is VideoSource.Bangumi -> {
                localError = "正在获取播放地址..."

                try {
                    val webSourceManager = WebMediaSourceManager()
                    source.sourceName?.let { name ->
                        webSourceManager.setCurrentSourceByName(name)
                    }
                    val currentSourceName = webSourceManager.getCurrentSource().name
                    localError = "正在从${currentSourceName}获取播放地址..."

                    val playInfo = source.animeName?.let { animeName ->
                        webSourceManager.getPlayUrlByEpisode(
                            animeName = animeName,
                            episodeSort = source.episodeSort ?: 1
                        )
                    }

                    if (playInfo != null) {
                        localError = null
                        controller.setMedia(playInfo.videoUrl)
                    } else {
                        localError = "未找到该集的播放地址"
                    }
                } catch (e: Exception) {
                    localError = "获取播放地址失败: ${e.message}"
                }
            }
            is VideoSource.Web -> {
                localError = "正在获取播放地址..."

                try {
                    val webSourceManager = WebMediaSourceManager()
                    source.sourceName?.let { name ->
                        webSourceManager.setCurrentSourceByName(name)
                    }
                    val currentSourceName = webSourceManager.getCurrentSource().name
                    localError = "正在从${currentSourceName}获取播放地址..."

                    val playInfo = webSourceManager.getPlayUrlByEpisode(
                        animeName = source.animeName,
                        episodeSort = source.episodeSort ?: 1
                    )

                    if (playInfo != null) {
                        localError = null
                        controller.setMedia(playInfo.videoUrl)
                    } else {
                        localError = "未找到该集的播放地址"
                    }
                } catch (e: Exception) {
                    localError = "获取播放地址失败: ${e.message}"
                }
            }
        }
    }

    LaunchedEffect(controlsVisible) {
        if (controlsVisible) {
            delay(3000)
            controlsVisible = false
        }
    }

    // 获取当前剧集信息
    val currentEpisodeId = when (source) {
        is VideoSource.Bangumi -> source.episodeId
        else -> ""
    }
    val currentEpisodeName = when (source) {
        is VideoSource.Bangumi -> {
            if (episodes.isNotEmpty()) {
                episodes.find { it.id == currentEpisodeId }?.let { it.titleCn ?: it.title }
            } else {
                source.animeName
            }
        }
        is VideoSource.Web -> source.animeName
        else -> null
    }

    // 判断是否有错误
    val hasError = localError != null || state.error != null

    // 当有错误时，自动隐藏控制栏的定时器不应生效
    LaunchedEffect(controlsVisible, hasError) {
        if (controlsVisible && !hasError) {
            delay(3000)
            controlsVisible = false
        }
    }

    // 有错误时强制显示控制UI
    val overlayVisible = controlsVisible || hasError

    // 计算上一集/下一集
    val airedEpisodes = anime?.airedEpisodes
    val filteredEpisodes = if (airedEpisodes != null && airedEpisodes > 0) {
        episodes.filter { it.sort <= airedEpisodes }.sortedBy { it.sort }
    } else {
        episodes.sortedBy { it.sort }
    }
    val currentSort = filteredEpisodes.find { it.id == currentEpisodeId }?.sort
    val prevEpisode = currentSort?.let { sort -> filteredEpisodes.lastOrNull { it.sort < sort } }
    val nextEpisode = currentSort?.let { sort -> filteredEpisodes.firstOrNull { it.sort > sort } }

    // 全屏管理
    val fullscreenManager = LocalFullscreenManager.current
    var isFullscreen by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val containerMaxHeight = maxHeight
        val isWideScreen = maxWidth > 800.dp

        // 全屏模式：只显示播放器，占满整个屏幕
        if (isFullscreen) {
            Box(modifier = Modifier.fillMaxSize()) {
                PlayerVideoContent(
                    source = source,
                    controller = controller,
                    state = state,
                    localError = localError,
                    controlsVisible = controlsVisible,
                    onControlsVisibleChange = { controlsVisible = it }
                )
                PlayerOverlayTopBar(
                    title = currentEpisodeName ?: "",
                    onBack = {
                        isFullscreen = false
                        fullscreenManager.exitFullscreen()
                    },
                    visible = overlayVisible,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
                PlayerOverlayBottomBar(
                    state = state,
                    visible = overlayVisible,
                    onPlayPause = {
                        if (state.isPlaying) controller.pause() else controller.play()
                    },
                    onSeek = { fraction ->
                        controller.seekTo((fraction * state.duration).toLong())
                    },
                    onPrevEpisode = prevEpisode?.let { ep -> { onEpisodeClick(ep) } },
                    onNextEpisode = nextEpisode?.let { ep -> { onEpisodeClick(ep) } },
                    hasPrev = prevEpisode != null,
                    hasNext = nextEpisode != null,
                    isFullscreen = true,
                    onFullscreenToggle = {
                        isFullscreen = false
                        fullscreenManager.exitFullscreen()
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        } else if (isWideScreen) {
            // PC端：左右分栏，播放器占更大比例
            Row(modifier = Modifier.fillMaxSize()) {
                // 左侧：播放器区域
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    // 播放器 + 控制UI叠加（使用fillMaxSize让播放器更大）
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        ) {
                            PlayerVideoContent(
                                source = source,
                                controller = controller,
                                state = state,
                                localError = localError,
                                controlsVisible = controlsVisible,
                                onControlsVisibleChange = { controlsVisible = it }
                            )
                            PlayerOverlayTopBar(
                                title = currentEpisodeName ?: "",
                                onBack = onBack,
                                visible = overlayVisible,
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                            PlayerOverlayBottomBar(
                                state = state,
                                visible = overlayVisible,
                                onPlayPause = {
                                    if (state.isPlaying) controller.pause() else controller.play()
                                },
                                onSeek = { fraction ->
                                    controller.seekTo((fraction * state.duration).toLong())
                                },
                                onPrevEpisode = prevEpisode?.let { ep -> { onEpisodeClick(ep) } },
                                onNextEpisode = nextEpisode?.let { ep -> { onEpisodeClick(ep) } },
                                hasPrev = prevEpisode != null,
                                hasNext = nextEpisode != null,
                                isFullscreen = false,
                                onFullscreenToggle = {
                                    isFullscreen = true
                                    fullscreenManager.enterFullscreen()
                                },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }

                // 右侧：番剧信息面板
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
            // 移动端：播放器居中显示，下方番剧信息
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // 播放器区域
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    // 视频内容
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    ) {
                        PlayerVideoContent(
                            source = source,
                            controller = controller,
                            state = state,
                            localError = localError,
                            controlsVisible = controlsVisible,
                            onControlsVisibleChange = { controlsVisible = it }
                        )
                    }
                    // 顶部标题栏在最顶部
                    PlayerOverlayTopBar(
                        title = currentEpisodeName ?: "",
                        onBack = onBack,
                        visible = overlayVisible,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
                // 底部控制栏在视频下方，不重叠
                PlayerBottomControlBar(
                    state = state,
                    onPlayPause = {
                        if (state.isPlaying) controller.pause() else controller.play()
                    },
                    onSeek = { fraction ->
                        controller.seekTo((fraction * state.duration).toLong())
                    },
                    onPrevEpisode = prevEpisode?.let { ep -> { onEpisodeClick(ep) } },
                    onNextEpisode = nextEpisode?.let { ep -> { onEpisodeClick(ep) } },
                    hasPrev = prevEpisode != null,
                    hasNext = nextEpisode != null,
                    onFullscreenToggle = {
                        isFullscreen = true
                        fullscreenManager.enterFullscreen()
                    }
                )

                // 下方：番剧信息面板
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
}

/**
 * 播放器视频内容（视频画面 + 加载/错误状态）
 */
@Composable
private fun PlayerVideoContent(
    source: VideoSource,
    controller: com.animeplayer.player.PlayerController,
    state: com.animeplayer.player.PlayerState,
    localError: String?,
    controlsVisible: Boolean,
    onControlsVisibleChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val errorMessage = localError ?: state.error

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 视频画面
        if (errorMessage == null) {
            PlayerSurface(
                controller = controller,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onControlsVisibleChange(!controlsVisible) }
            )
        }

        // 加载指示器
        if (state.isBuffering && !state.isPlaying && errorMessage == null) {
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color.White
            )
        }

        // 错误信息
        errorMessage?.let { error ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onControlsVisibleChange(!controlsVisible) },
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
 * 顶部叠加栏：返回按钮 + 集数名称
 */
@Composable
private fun PlayerOverlayTopBar(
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
 * 底部叠加栏：进度条 + 播放/暂停 + 上一集/下一集 + 全屏
 */
@Composable
private fun PlayerOverlayBottomBar(
    state: com.animeplayer.player.PlayerState,
    visible: Boolean,
    onPlayPause: () -> Unit,
    onSeek: (Float) -> Unit,
    onPrevEpisode: (() -> Unit)?,
    onNextEpisode: (() -> Unit)?,
    hasPrev: Boolean,
    hasNext: Boolean,
    isFullscreen: Boolean,
    onFullscreenToggle: () -> Unit,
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
                .padding(horizontal = 12.dp, vertical = 6.dp)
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

            // 控制按钮行
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 左侧：上一集 + 播放/暂停 + 下一集
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 上一集
                    IconButton(
                        onClick = { onPrevEpisode?.invoke() },
                        enabled = hasPrev
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "上一集",
                            tint = if (hasPrev) Color.White else Color.Gray,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // 播放/暂停
                    IconButton(onClick = onPlayPause) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (state.isPlaying) "暂停" else "播放",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    // 下一集
                    IconButton(
                        onClick = { onNextEpisode?.invoke() },
                        enabled = hasNext
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "下一集",
                            tint = if (hasNext) Color.White else Color.Gray,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // 中间：时间
                Text(
                    "${formatDuration(state.currentPosition)} / ${formatDuration(state.duration)}",
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall
                )

                // 右侧：缓冲提示 + 全屏按钮
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.isBuffering) {
                        Text("缓冲中...", color = Color.White, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    IconButton(onClick = onFullscreenToggle) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = if (isFullscreen) "退出全屏" else "全屏",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 底部控制栏（竖屏模式，不叠加在视频上）
 * 显示在视频下方，包含进度条、播放/暂停、上一集/下一集、全屏按钮
 */
@Composable
private fun PlayerBottomControlBar(
    state: com.animeplayer.player.PlayerState,
    onPlayPause: () -> Unit,
    onSeek: (Float) -> Unit,
    onPrevEpisode: (() -> Unit)?,
    onNextEpisode: (() -> Unit)?,
    hasPrev: Boolean,
    hasNext: Boolean,
    onFullscreenToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black)
            .padding(horizontal = 12.dp, vertical = 6.dp)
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

        // 控制按钮行
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 左侧：上一集 + 播放/暂停 + 下一集
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 上一集
                IconButton(
                    onClick = { onPrevEpisode?.invoke() },
                    enabled = hasPrev
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "上一集",
                        tint = if (hasPrev) Color.White else Color.Gray,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // 播放/暂停
                IconButton(onClick = onPlayPause) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isPlaying) "暂停" else "播放",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                // 下一集
                IconButton(
                    onClick = { onNextEpisode?.invoke() },
                    enabled = hasNext
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "下一集",
                        tint = if (hasNext) Color.White else Color.Gray,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // 中间：时间
            Text(
                "${formatDuration(state.currentPosition)} / ${formatDuration(state.duration)}",
                color = Color.White,
                style = MaterialTheme.typography.bodySmall
            )

            // 右侧：缓冲提示 + 全屏按钮
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.isBuffering) {
                    Text("缓冲中...", color = Color.White, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                IconButton(onClick = onFullscreenToggle) {
                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = "全屏",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
