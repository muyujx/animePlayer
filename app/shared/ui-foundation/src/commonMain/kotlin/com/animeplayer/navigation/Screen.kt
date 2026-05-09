package com.animeplayer.navigation

import com.animeplayer.source.VideoSource

sealed class Screen {
    data object Home : Screen()
    data class Player(val source: VideoSource) : Screen()
}