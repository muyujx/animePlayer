package com.animeplayer.videosource.plugin

/**
 * JVM/Desktop 平台：从 classpath 读取资源文件
 */
actual fun readPluginFile(path: String): String? {
    return try {
        VideoSourceManager::class.java.classLoader.getResourceAsStream(path)?.use { stream ->
            stream.bufferedReader().readText()
        }
    } catch (e: Exception) {
        null
    }
}
