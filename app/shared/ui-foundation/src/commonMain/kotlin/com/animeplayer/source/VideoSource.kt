package com.animeplayer.source

sealed class VideoSource {
    data class Http(val url: String) : VideoSource()
    data class Local(val uri: String) : VideoSource()
}