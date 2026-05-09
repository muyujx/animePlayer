package com.animeplayer.ui.foundation.layout

import androidx.compose.runtime.Composable

@Suppress("NOTHING_TO_INLINE")
@Composable
inline fun isSystemInFullscreen(): Boolean = LocalPlatformWindow.current.isUndecoratedFullscreen
