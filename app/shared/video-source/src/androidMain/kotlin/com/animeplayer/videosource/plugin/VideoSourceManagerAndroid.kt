package com.animeplayer.videosource.plugin

/**
 * Android 平台：先尝试 ClassLoader，失败后回退到可注入的 assets 加载器。
 */
private var resourceLoader: ((String) -> String?)? = null

fun setPluginResourceLoader(loader: (String) -> String?) {
    resourceLoader = loader
}

actual fun readPluginFile(path: String): String? {
    try {
        javaClass.classLoader?.getResourceAsStream(path)?.use { stream ->
            return stream.bufferedReader().readText()
        }
    } catch (_: Exception) {}
    return resourceLoader?.invoke(path)
}

private val javaClass = object {}.javaClass
