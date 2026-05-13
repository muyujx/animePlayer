package com.animeplayer.bangumi

import io.ktor.client.*
import io.ktor.client.engine.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

/**
 * 获取平台特定的HTTP引擎工厂
 * JVM使用CIO引擎，Android使用OkHttp引擎
 */
expect fun getPlatformEngine(): HttpClientEngineFactory<HttpClientEngineConfig>

/**
 * Bangumi HTTP客户端配置
 * 提供配置好的HttpClient实例，统一安装网络错误日志插件
 */
object BangumiHttpClient {
    /**
     * 创建配置好的HttpClient
     * @return 配置好的HttpClient实例
     */
    fun create(): HttpClient {
        @Suppress("UNCHECKED_CAST")
        val engine = LoggingHttpClientEngine(
            (getPlatformEngine() as HttpClientEngineFactory<HttpClientEngineConfig>).create { }
        )
        return HttpClient(engine) {
            installHttpErrorLogging()
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                })
            }
        }
    }
}
