package com.animeplayer.history

import com.animeplayer.source.VideoSource

data class PlayHistory(
    val title: String,
    val source: VideoSource,
    val lastPosition: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
)

class PlayHistoryRepo {
    private val _history = mutableListOf<PlayHistory>()
    val history: List<PlayHistory> get() = _history.toList()

    fun add(item: PlayHistory) {
        _history.removeAll { it.title == item.title }
        _history.add(0, item)
        if (_history.size > 50) _history.removeLast()
    }
}