package com.animeplayer

import android.content.Context

/**
 * Android 平台上下文持有者
 * 用于在非 Activity 上下文中访问 Android Context
 */
object AndroidPlatformContext {
    var context: Context? = null
    
    fun init(context: Context) {
        this.context = context.applicationContext
    }
}
