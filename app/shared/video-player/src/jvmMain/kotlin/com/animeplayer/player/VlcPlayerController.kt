package com.animeplayer.player

import com.animeplayer.utils.logging.Logger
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
            Logger.debug("VlcPlayerController", "playing 事件触发")
            _state.update { it.copy(isPlaying = true, isBuffering = false) }
            startPositionUpdates()
        }

        override fun paused(mediaPlayer: MediaPlayer) {
            Logger.debug("VlcPlayerController", "paused 事件触发")
            _state.update { it.copy(isPlaying = false) }
            stopPositionUpdates()
        }

        override fun stopped(mediaPlayer: MediaPlayer) {
            Logger.debug("VlcPlayerController", "stopped 事件触发")
            _state.update { it.copy(isPlaying = false) }
            stopPositionUpdates()
        }

        override fun buffering(mediaPlayer: MediaPlayer, newCache: Float) {
            Logger.debug("VlcPlayerController", "buffering 事件触发, newCache=$newCache")
            _state.update { it.copy(isBuffering = newCache < 100f) }
        }

        override fun error(mediaPlayer: MediaPlayer) {
            Logger.error("VlcPlayerController", "error 事件触发")
            _state.update { it.copy(error = "Playback error") }
        }

        override fun lengthChanged(mediaPlayer: MediaPlayer, newLength: Long) {
            Logger.debug("VlcPlayerController", "lengthChanged 事件触发, newLength=$newLength")
            _state.update { it.copy(duration = newLength.coerceAtLeast(0L)) }
        }

        override fun finished(mediaPlayer: MediaPlayer) {
            Logger.debug("VlcPlayerController", "finished 事件触发")
            _state.update { it.copy(isPlaying = false) }
            stopPositionUpdates()
        }
    }

    init {
        Logger.debug("VlcPlayerController", "初始化开始")
        mediaPlayer.events().addMediaPlayerEventListener(listener)
        Logger.debug("VlcPlayerController", "初始化完成, MediaPlayerEventListener 已添加")
    }

    val surfaceComponent: EmbeddedMediaPlayerComponent get() = component

    override fun setMedia(source: String) {
        Logger.debug("VlcPlayerController", "setMedia 调用, source=$source")
        _state.update { PlayerState() }
        Logger.debug("VlcPlayerController", "状态已重置, 开始播放")
        mediaPlayer.media().play(source)
        Logger.debug("VlcPlayerController", "mediaPlayer.media().play() 调用完成")
    }

    override fun play() {
        Logger.debug("VlcPlayerController", "play() 调用")
        mediaPlayer.controls().play()
    }
    
    override fun pause() {
        Logger.debug("VlcPlayerController", "pause() 调用")
        mediaPlayer.controls().pause()
    }
    
    override fun seekTo(positionMs: Long) {
        Logger.debug("VlcPlayerController", "seekTo() 调用, positionMs=$positionMs")
        mediaPlayer.controls().setTime(positionMs)
    }

    override fun release() {
        Logger.debug("VlcPlayerController", "release() 调用")
        stopPositionUpdates()
        mediaPlayer.events().removeMediaPlayerEventListener(listener)
        component.release()
        Logger.debug("VlcPlayerController", "release() 完成")
    }

    private fun startPositionUpdates() {
        Logger.debug("VlcPlayerController", "startPositionUpdates() 调用")
        if (positionJob?.isActive == true) {
            Logger.debug("VlcPlayerController", "positionJob 已存在且活跃, 跳过")
            return
        }
        positionJob = scope.launch {
            Logger.debug("VlcPlayerController", "positionJob 启动")
            while (isActive) {
                val time = mediaPlayer.status().time()
                if (time >= 0) {
                    _state.update { it.copy(currentPosition = time) }
                }
                delay(200)
            }
            Logger.debug("VlcPlayerController", "positionJob 结束")
        }
    }

    private fun stopPositionUpdates() {
        Logger.debug("VlcPlayerController", "stopPositionUpdates() 调用")
        positionJob?.cancel()
        positionJob = null
    }
}
