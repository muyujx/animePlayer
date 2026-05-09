package com.animeplayer.bangumi

import io.ktor.client.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

/**
 * Bangumi HTTP客户端配置
 * 提供配置好的HttpClient实例
 */
object BangumiHttpClient {
    /**
     * 创建配置好的HttpClient
     * @return 配置好的HttpClient实例
     */
    fun create(): HttpClient {
        return HttpClient {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                })
            }
        }
    }
}
