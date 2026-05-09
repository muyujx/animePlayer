package com.animeplayer.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class ExoPlayerController(private val context: Context) : PlayerController {

    private val exoPlayer = ExoPlayer.Builder(context).build()
    private val _state = MutableStateFlow(PlayerState())
    override val state: StateFlow<PlayerState> = _state

    private val scope = CoroutineScope(Dispatchers.Main)
    private var positionJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startPositionUpdates() else stopPositionUpdates()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    duration = if (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) {
                        exoPlayer.duration.coerceAtLeast(0L)
                    } else it.duration,
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(error = error.message ?: "Unknown error") }
        }
    }

    init {
        exoPlayer.addListener(listener)
        exoPlayer.playWhenReady = true
    }

    val player: ExoPlayer get() = exoPlayer

    override fun setMedia(source: String) {
        _state.update { PlayerState() }
        val uri = if (source.startsWith("content://") || source.startsWith("http")) {
            Uri.parse(source)
        } else {
            Uri.fromFile(File(source))
        }
        exoPlayer.setMediaItem(MediaItem.fromUri(uri))
        exoPlayer.prepare()
    }

    override fun play() = exoPlayer.play()
    override fun pause() = exoPlayer.pause()
    override fun seekTo(positionMs: Long) = exoPlayer.seekTo(positionMs)

    override fun release() {
        stopPositionUpdates()
        exoPlayer.removeListener(listener)
        exoPlayer.release()
    }

    private fun startPositionUpdates() {
        if (positionJob?.isActive == true) return
        positionJob = scope.launch {
            while (isActive) {
                _state.update { it.copy(currentPosition = exoPlayer.currentPosition.coerceAtLeast(0L)) }
                delay(200)
            }
        }
    }

    private fun stopPositionUpdates() {
        positionJob?.cancel()
        positionJob = null
    }
}