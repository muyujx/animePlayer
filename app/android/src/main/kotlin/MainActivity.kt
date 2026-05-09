package com.animeplayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.animeplayer.App
import com.animeplayer.initializeAndroidPlatform

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 初始化 Android 平台配置
        initializeAndroidPlatform(this)
        enableEdgeToEdge()
        setContent {
            App()
        }
    }
}
