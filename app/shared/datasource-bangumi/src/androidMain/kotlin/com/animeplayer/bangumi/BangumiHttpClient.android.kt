package com.animeplayer.bangumi

import io.ktor.client.engine.*
import io.ktor.client.engine.okhttp.*

/**
 * Android平台的HTTP引擎实现
 * 使用OkHttp引擎
 */
actual fun getPlatformEngine(): HttpClientEngineFactory<HttpClientEngineConfig> = OkHttp
