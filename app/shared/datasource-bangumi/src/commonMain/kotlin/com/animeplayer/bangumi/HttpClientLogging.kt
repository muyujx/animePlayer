package com.animeplayer.bangumi

import com.animeplayer.utils.logging.Logger
import io.ktor.client.*
import io.ktor.client.engine.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.client.plugins.*
import io.ktor.utils.io.*

/**
 * 安装HTTP错误日志到HttpClient配置
 * 拦截HTTP响应异常并记录日志
 */
fun HttpClientConfig<*>.installHttpErrorLogging() {
    HttpResponseValidator {
        handleResponseExceptionWithRequest { exception, request ->
            Logger.error("HttpClient", "HTTP请求异常: ${request.url}, 错误: ${exception.message}", exception)
        }
    }
}

/**
 * 带连接级异常日志的HttpClientEngine包装器
 * 捕获DNS解析失败、连接超时等网络层异常并记录日志
 */
@OptIn(InternalAPI::class)
class LoggingHttpClientEngine(private val delegate: HttpClientEngine) : HttpClientEngine by delegate {
    override suspend fun execute(data: HttpRequestData): HttpResponseData {
        return try {
            delegate.execute(data)
        } catch (e: Exception) {
            Logger.error("HttpClient", "网络请求失败: ${data.url}, 错误: ${e.message}", e)
            throw e
        }
    }
}
