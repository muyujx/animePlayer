package com.animeplayer.player

import kotlinx.coroutines.flow.StateFlow

interface PlayerController {
    val state: StateFlow<PlayerState>
    fun setMedia(source: String)
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun release()
}