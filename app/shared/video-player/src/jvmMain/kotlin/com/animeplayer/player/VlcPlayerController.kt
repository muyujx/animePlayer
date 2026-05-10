package com.animeplayer.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.launch
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import uk.co.caprica.vlcj.player.component.EmbeddedMediaPlayerComponent

class VlcPlayerController : PlayerController {

    private val component = EmbeddedMediaPlayerComponent()
    private val mediaPlayer = component.mediaPlayer()
    private val _state = MutableStateFlow(PlayerState())
    override val state: StateFlow<PlayerState> = _state

    private val scope = CoroutineScope(Dispatchers.Swing)
    private var positionJob: Job? = null

    private val listener = object : MediaPlayerEventAdapter() {
        override fun playing(mediaPlayer: MediaPlayer) {
            _state.update { it.copy(isPlaying = true, isBuffering = false) }
            startPositionUpdates()
        }

        override fun paused(mediaPlayer: MediaPlayer) {
            _state.update { it.copy(isPlaying = false) }
            stopPositionUpdates()
        }

        override fun stopped(mediaPlayer: MediaPlayer) {
            _state.update { it.copy(isPlaying = false) }
            stopPositionUpdates()
        }

        override fun buffering(mediaPlayer: MediaPlayer, newCache: Float) {
            _state.update { it.copy(isBuffering = newCache < 100f) }
        }

        override fun error(mediaPlayer: MediaPlayer) {
            _state.update { it.copy(error = "Playback error") }
        }

        override fun lengthChanged(mediaPlayer: MediaPlayer, newLength: Long) {
            _state.update { it.copy(duration = newLength.coerceAtLeast(0L)) }
        }

        override fun finished(mediaPlayer: MediaPlayer) {
            _state.update { it.copy(isPlaying = false) }
            stopPositionUpdates()
        }
    }

    init {
        mediaPlayer.events().addMediaPlayerEventListener(listener)
    }

    val surfaceComponent: EmbeddedMediaPlayerComponent get() = component

    override fun setMedia(source: String) {
        _state.update { PlayerState() }
        mediaPlayer.media().play(source)
    }

    override fun play() = mediaPlayer.controls().play()
    override fun pause() = mediaPlayer.controls().pause()
    override fun seekTo(positionMs: Long) = mediaPlayer.controls().setTime(positionMs)

    override fun release() {
        stopPositionUpdates()
        mediaPlayer.events().removeMediaPlayerEventListener(listener)
        component.release()
    }

    private fun startPositionUpdates() {
        if (positionJob?.isActive == true) return
        positionJob = scope.launch {
            while (isActive) {
                val time = mediaPlayer.status().time()
                if (time >= 0) {
                    _state.update { it.copy(currentPosition = time) }
                }
                delay(200)
            }
        }
    }

    private fun stopPositionUpdates() {
        positionJob?.cancel()
        positionJob = null
    }
}
