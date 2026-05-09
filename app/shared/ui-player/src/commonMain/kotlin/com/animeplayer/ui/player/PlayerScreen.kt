package com.animeplayer.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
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
import com.animeplayer.player.PlayerSurface
import com.animeplayer.player.rememberPlayerController
import com.animeplayer.source.VideoSource
import kotlinx.coroutines.delay

@Composable
fun PlayerScreen(
    source: VideoSource,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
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
            is VideoSource.Http -> controller.setMedia(source.url)
            is VideoSource.Local -> controller.setMedia(source.uri)
            is VideoSource.Bangumi -> {
                // TODO: 从 Bangumi API 获取实际播放链接
                // 暂时显示错误提示
                localError = "Bangumi播放功能暂未实现"
            }
        }
    }

    LaunchedEffect(controlsVisible) {
        if (controlsVisible) {
            delay(3000)
            controlsVisible = false
        }
    }

    val title = when (source) {
        is VideoSource.Http -> source.url.substringAfterLast("/")
        is VideoSource.Local -> source.uri.substringAfterLast("/").substringAfterLast("\\")
        is VideoSource.Bangumi -> "Bangumi动漫"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        PlayerSurface(
            controller = controller,
            modifier = Modifier
                .fillMaxSize()
                .clickable { controlsVisible = !controlsVisible },
        )

        if (state.isBuffering && !state.isPlaying) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color.White,
            )
        }

        val errorMessage = localError ?: state.error
        errorMessage?.let { error ->
            Box(
                modifier = Modifier.align(Alignment.Center),
                contentAlignment = Alignment.Center,
            ) {
                Text(error, color = Color.White, style = MaterialTheme.typography.bodyLarge)
            }
        }

        PlayerControls(
            title = title,
            state = state,
            visible = controlsVisible,
            onBack = onBack,
            onPlayPause = {
                if (state.isPlaying) controller.pause() else controller.play()
            },
            onSeek = { fraction ->
                controller.seekTo((fraction * state.duration).toLong())
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}