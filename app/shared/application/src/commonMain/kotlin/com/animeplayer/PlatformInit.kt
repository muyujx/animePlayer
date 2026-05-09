package com.animeplayer

/**
 * 平台特定的应用初始化
 * JVM不需要特殊初始化，Android需要初始化FileStorage的Context
 */
expect fun initializePlatform()
