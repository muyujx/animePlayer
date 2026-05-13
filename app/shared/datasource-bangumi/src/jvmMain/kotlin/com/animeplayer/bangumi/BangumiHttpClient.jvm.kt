package com.animeplayer.bangumi

import io.ktor.client.engine.*
import io.ktor.client.engine.cio.*

/**
 * JVM平台的HTTP引擎实现
 * 使用CIO引擎
 */
actual fun getPlatformEngine(): HttpClientEngineFactory<HttpClientEngineConfig> = CIO
