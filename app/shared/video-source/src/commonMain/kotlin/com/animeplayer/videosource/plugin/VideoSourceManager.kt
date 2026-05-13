package com.animeplayer.videosource.plugin

import com.animeplayer.utils.logging.Logger
import kotlinx.serialization.json.Json

/**
 * 插件管理器
 *
 * 从 resources/videoSources.json 加载所有视频源配置。
 */
object VideoSourceManager {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private var plugins: List<Plugin> = emptyList()
    private var initialized = false

    fun getAll(): List<Plugin> { ensureInitialized(); return plugins }
    fun getByName(name: String): Plugin? { ensureInitialized(); return plugins.find { it.name == name } }
    fun getDefault(): Plugin? { ensureInitialized(); return plugins.firstOrNull() }

    fun setPlugins(list: List<Plugin>) {
        plugins = list
        initialized = true
        Logger.debug("VideoSourceManager", "已加载 ${plugins.size} 个视频源: ${plugins.map { it.name }}")
    }

    private fun ensureInitialized() {
        if (!initialized) {
            val content = try { readPluginFile("videoSources.json") } catch (_: Exception) { null }
            if (content != null) {
                try {
                    val list = json.decodeFromString<List<Plugin>>(content)
                    setPlugins(list)
                } catch (e: Exception) {
                    Logger.error("VideoSourceManager", "videoSources.json 解析失败: ${e.message}", e)
                    plugins = emptyList()
                    initialized = true
                }
            } else {
                Logger.error("VideoSourceManager", "未找到 videoSources.json，无可用视频源")
                plugins = emptyList()
                initialized = true
            }
        }
    }
}

expect fun readPluginFile(path: String): String?
