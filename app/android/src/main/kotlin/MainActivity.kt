package com.animeplayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.animeplayer.App
import com.animeplayer.videosource.engine.WebMediaSourceManager
import com.animeplayer.videosource.plugin.setPluginResourceLoader
import java.io.IOException

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 初始化 Android 平台配置
        initializeAndroidPlatform(this)
        // 初始化 Android 平台上下文
        AndroidPlatformContext.init(this)
        // 设置插件资源加载器（从 assets 读取 plugins.json）
        setPluginResourceLoader { path ->
            try { assets.open(path).bufferedReader().readText() } catch (_: IOException) { null }
        }
        // 设置 WebView 视频提取器工厂
        WebMediaSourceManager.webViewVideoExtractorFactory = AndroidWebViewVideoExtractorFactory()
        
        // 创建全屏管理器
        val fullscreenManager = AndroidFullscreenManager(this)
        
        enableEdgeToEdge()
        setContent {
            App(fullscreenManager = fullscreenManager)
        }
    }
}
