package com.animeplayer

import android.content.Context
import com.animeplayer.favorite.storage.FileStorage

/**
 * Android平台的应用初始化
 * 需要初始化FileStorage的Context
 */
actual fun initializePlatform() {
    // Android平台需要在Application或Activity中初始化FileStorage
    // 这里不做任何操作，由MainActivity负责初始化
}

/**
 * Android平台使用Context初始化FileStorage
 * @param context Android上下文
 */
fun initializeAndroidPlatform(context: Context) {
    FileStorage.init(context)
}
