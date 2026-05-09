package com.animeplayer.ui.foundation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf

@Stable
val LocalPlatform = staticCompositionLocalOf {
    currentPlatform()
}
