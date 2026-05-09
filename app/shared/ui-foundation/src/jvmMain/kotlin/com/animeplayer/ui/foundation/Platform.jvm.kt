package com.animeplayer.ui.foundation

actual fun currentPlatform(): Platform {
    val osName = System.getProperty("os.name").lowercase()
    return when {
        osName.contains("win") -> Platform.Windows
        osName.contains("mac") -> Platform.MacOS
        osName.contains("linux") -> Platform.Linux
        else -> Platform.Windows
    }
}
