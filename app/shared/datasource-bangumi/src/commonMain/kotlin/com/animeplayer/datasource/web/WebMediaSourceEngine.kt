package com.animeplayer.datasource.web

import com.animeplayer.utils.logging.Logger
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.encodeURLQueryComponent
import org.jsoup.Jsoup

/**
 * WebView视频提取器工厂接口
 */
interface WebViewVideoExtractorFactory {
    fun create(): WebViewVideoExtractor
}

/**
 * 网页视频源解析引擎
 *
 * CSS选择器搜索番剧和解析剧集列表，视频地址通过 WebView（CEF）拦截提取。
 */
class WebMediaSourceEngine(
    private val httpClient: HttpClient,
    private val factoryProvider: () -> WebViewVideoExtractorFactory? = { null }
) {
    suspend fun search(config: WebMediaSourceConfig, keyword: String): List<SearchResult> {
        val encodedKeyword = keyword.encodeURLQueryComponent()
        val searchUrl = config.searchUrl.replace("{keyword}", encodedKeyword)
        Logger.debug("WebMediaSourceEngine", "搜索: keyword=$keyword, 数据源=${config.name}, jsRequired=${config.requiresJavaScript}")

        return try {
            val html = fetchPageContent(searchUrl, config)
            val document = Jsoup.parse(html)
            val elements = document.select(config.searchResultSelector)

            Logger.debug("WebMediaSourceEngine", "搜索结果: ${elements.size}个, HTML长度=${html.length}")
            if (elements.isEmpty()) {
                // 打印完整HTML以便调试
                Logger.debug("WebMediaSourceEngine", "===== 完整HTML开始 =====")
                val chunkSize = 2000
                for (i in html.indices step chunkSize) {
                    val end = minOf(i + chunkSize, html.length)
                    Logger.debug("WebMediaSourceEngine", "HTML[$i..$end]: ${html.substring(i, end)}")
                }
                Logger.debug("WebMediaSourceEngine", "===== 完整HTML结束 =====")
                // 检查HTML中是否包含关键CSS类
                Logger.debug("WebMediaSourceEngine", "包含hl-one-list: ${html.contains("hl-one-list")}")
                Logger.debug("WebMediaSourceEngine", "包含hl-list-item: ${html.contains("hl-list-item")}")
                Logger.debug("WebMediaSourceEngine", "包含hl-item-thumb: ${html.contains("hl-item-thumb")}")
                // 诊断Jsoup解析问题
                Logger.debug("WebMediaSourceEngine", "Jsoup解析诊断:")
                Logger.debug("WebMediaSourceEngine", "  document.title: ${document.title()}")
                Logger.debug("WebMediaSourceEngine", "  document.body().children().size: ${document.body()?.children()?.size ?: "null"}")
                val allUl = document.select("ul")
                Logger.debug("WebMediaSourceEngine", "  document.select('ul').size: ${allUl.size}")
                val allDiv = document.select("div")
                Logger.debug("WebMediaSourceEngine", "  document.select('div').size: ${allDiv.size}")
                val allLi = document.select("li")
                Logger.debug("WebMediaSourceEngine", "  document.select('li').size: ${allLi.size}")
                // 尝试用不同方式查找
                val byClass = document.getElementsByClass("hl-one-list")
                Logger.debug("WebMediaSourceEngine", "  getElementsByClass('hl-one-list').size: ${byClass.size}")
                val byAttr = document.select("[class*=hl-one-list]")
                Logger.debug("WebMediaSourceEngine", "  select('[class*=hl-one-list]').size: ${byAttr.size}")
                // 打印body的前500字符
                val bodyHtml = document.body()?.html() ?: "null"
                Logger.debug("WebMediaSourceEngine", "  body.html前500: ${bodyHtml.take(500)}")
            }

            elements.mapNotNull { element ->
                val linkElement = if (config.searchResultLinkSelector.isNotEmpty())
                    element.selectFirst(config.searchResultLinkSelector) else element
                val title = element.text().trim()
                val relativeUrl = linkElement?.attr("href") ?: return@mapNotNull null
                val url = resolveUrl(config.baseUrl, relativeUrl)
                // 尝试从 img 标签获取封面，支持 src、data-src、data-original 属性
                val coverUrl = element.selectFirst("img")?.let {
                    val src = it.attr("src").ifEmpty { it.attr("data-src") }
                    if (src.isNotEmpty()) resolveUrl(config.baseUrl, src) else null
                } ?: element.selectFirst("[data-original]")?.let {
                    // 某些网站使用 data-original 属性进行图片懒加载（如 aafun.cc）
                    val src = it.attr("data-original")
                    if (src.isNotEmpty()) resolveUrl(config.baseUrl, src) else null
                }
                if (title.isNotEmpty() && url.isNotEmpty())
                    SearchResult(title = title, url = url, coverUrl = coverUrl) else null
            }
        } catch (e: Exception) {
            Logger.error("WebMediaSourceEngine", "搜索失败: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getEpisodes(config: WebMediaSourceConfig, detailUrl: String): List<EpisodeInfo> {
        Logger.debug("WebMediaSourceEngine", "获取剧集: detailUrl=$detailUrl, 数据源=${config.name}")

        return try {
            val html = fetchPageContent(detailUrl, config)
            val document = Jsoup.parse(html)
            val episodeLists = document.select(config.episodeListSelector)

            val episodes = episodeLists.flatMap { epList ->
                epList.select(config.episodeSelector).mapNotNull { element ->
                    val title = element.text().trim()
                    val url = resolveUrl(config.baseUrl, element.attr("href"))
                    val sort = extractEpisodeSort(title, config.matchEpisodeSortRegex)
                    if (title.isNotEmpty() && url.isNotEmpty())
                        EpisodeInfo(title = title, url = url, episodeSort = sort) else null
                }
            }

            Logger.debug("WebMediaSourceEngine", "剧集: ${episodes.size}个, HTML长度=${html.length}")
            if (episodes.isEmpty()) {
                Logger.debug("WebMediaSourceEngine", "剧集无结果，HTML前500: ${html.take(500)}")
            }
            episodes
        } catch (e: Exception) {
            Logger.error("WebMediaSourceEngine", "获取剧集失败: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getPlayUrl(config: WebMediaSourceConfig, playUrl: String): PlayInfo? {
        Logger.debug("WebMediaSourceEngine", "获取播放地址: playUrl=$playUrl")
        
        // 方案1: 尝试直接从HTML解析player_aaaa变量获取视频URL
        Logger.debug("WebMediaSourceEngine", "尝试从HTML直接解析视频URL...")
        val directUrl = tryGetPlayUrlFromHtml(config, playUrl)
        if (directUrl != null) {
            Logger.debug("WebMediaSourceEngine", "从HTML直接解析到视频URL: $directUrl")
            return PlayInfo(videoUrl = directUrl, referer = playUrl, headers = config.defaultHeaders)
        }
        Logger.debug("WebMediaSourceEngine", "HTML直接解析未获取到视频URL，尝试WebView方案")
        
        // 方案2: 使用WebView拦截网络请求提取视频URL
        val factory = factoryProvider() ?: run {
            Logger.error("WebMediaSourceEngine", "WebViewVideoExtractorFactory 未配置")
            return null
        }
        val extractor = factory.create()

        val nestedUrlPattern = config.matchNestedUrlRegex?.let {
            try { Regex(it) } catch (e: Exception) {
                Logger.error("WebMediaSourceEngine", "嵌套URL正则无效: $it", e)
                null
            }
        }

        val videoUrl = extractor.extractVideoUrl(
            playUrl,
            config.matchVideoUrlRegex,
            nestedUrlPattern = nestedUrlPattern
        ) ?: return null
        Logger.debug("WebMediaSourceEngine", "提取到视频URL: $videoUrl")
        return PlayInfo(videoUrl = videoUrl, referer = playUrl, headers = config.defaultHeaders)
    }

    /**
     * 直接从播放页面HTML中解析player_aaaa变量，解密并获取视频URL
     * 适用于苹果CMS模板的网站（如风铃动漫）
     */
    private suspend fun tryGetPlayUrlFromHtml(config: WebMediaSourceConfig, playUrl: String): String? {
        return try {
            Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: 获取页面 $playUrl")
            val html = fetchPage(playUrl, config)
            Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: 页面长度=${html.length}")
            Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: 包含player_aaaa=${html.contains("player_aaaa")}")
            Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: 包含var player=${html.contains("var player")}")
            
            // 解析 player_aaaa 变量（JSON包含嵌套{}，通过括号匹配提取完整JSON）
            val playerStart = html.indexOf("var player_aaaa=")
            val playerJson = if (playerStart >= 0) {
                val jsonStart = html.indexOf('{', playerStart)
                if (jsonStart >= 0) extractJsonObject(html, jsonStart) else null
            } else null
            if (playerJson == null) {
                Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: 未找到 player_aaaa 变量")
                return null
            }
            Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: playerJson前200=${playerJson.take(200)}")
            
            // 提取 encrypt 值
            val encryptMatch = Regex(""""encrypt"\s*:\s*(\d+)""").find(playerJson)
            if (encryptMatch == null) {
                Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: 未找到 encrypt")
                return null
            }
            val encrypt = encryptMatch.groupValues[1].toIntOrNull() ?: 0
            
            // 提取 url 值
            val urlMatch = Regex(""""url"\s*:\s*"([^"]+)"""").find(playerJson)
            if (urlMatch == null) {
                Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: 未找到 url")
                return null
            }
            val encryptedUrl = urlMatch.groupValues[1]
            Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: encrypt=$encrypt, encryptedUrl前100=${encryptedUrl.take(100)}")
            
            // 解密URL
            val decryptedUrl = when (encrypt) {
                1 -> java.net.URLDecoder.decode(encryptedUrl, "UTF-8")
                2 -> {
                    val base64Decoded = base64Decode(encryptedUrl)
                    java.net.URLDecoder.decode(base64Decoded, "UTF-8")
                }
                else -> encryptedUrl
            }
            
            Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: 解密后URL=$decryptedUrl")
            
            // 检查解密后的URL是否是直接的视频URL
            if (Regex(config.matchVideoUrlRegex).containsMatchIn(decryptedUrl)) {
                Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: URL是直接视频地址")
                return decryptedUrl
            }
            
            // 如果不是直接视频URL，尝试获取播放器页面解析m3u8
            Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: URL不是视频地址，尝试获取播放器页面")
            val playerPageUrl = "${config.baseUrl}/player/?url=${java.net.URLEncoder.encode(decryptedUrl, "UTF-8")}"
            Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: 播放器页面URL=$playerPageUrl")
            tryGetM3u8FromPlayerPage(config, playerPageUrl)
        } catch (e: Exception) {
            Logger.error("WebMediaSourceEngine", "tryGetPlayUrlFromHtml 异常: ${e.message}", e)
            null
        }
    }

    /**
     * 从播放器页面中提取m3u8视频地址
     */
    private suspend fun tryGetM3u8FromPlayerPage(config: WebMediaSourceConfig, playerPageUrl: String): String? {
        return try {
            val response = httpClient.get(playerPageUrl) {
                header("Referer", config.baseUrl + "/")
                config.defaultHeaders.forEach { (k, v) -> header(k, v) }
            }
            val html = response.bodyAsText()
            Logger.debug("WebMediaSourceEngine", "播放器页面HTML长度: ${html.length}")
            
            // 提取加密的视频URL和密钥
            val encryptedUrlMatch = Regex("""const\s+encryptedUrl\s*=\s*"([^"]+)"""").find(html)
            val sessionKeyMatch = Regex("""const\s+sessionKey\s*=\s*"([^"]+)"""").find(html)
            
            if (encryptedUrlMatch != null && sessionKeyMatch != null) {
                val encryptedUrl = encryptedUrlMatch.groupValues[1]
                val sessionKey = sessionKeyMatch.groupValues[1]
                Logger.debug("WebMediaSourceEngine", "找到加密URL和密钥: key=$sessionKey")
                
                // AES-CBC 解密
                val decryptedUrl = decryptAesCbc(encryptedUrl, sessionKey)
                if (decryptedUrl != null && decryptedUrl.startsWith("http")) {
                    Logger.debug("WebMediaSourceEngine", "AES解密成功: $decryptedUrl")
                    return decryptedUrl
                }
                Logger.debug("WebMediaSourceEngine", "AES解密结果: ${decryptedUrl?.take(100)}")
            } else {
                Logger.debug("WebMediaSourceEngine", "未找到encryptedUrl或sessionKey")
                // 回退：查找直接的m3u8 URL
                val m3u8Match = Regex("""(https?://[^\s"'<>]+\.m3u8[^\s"'<>]*)""").find(html)
                if (m3u8Match != null) return m3u8Match.groupValues[1]
            }
            null
        } catch (e: Exception) {
            Logger.error("WebMediaSourceEngine", "从播放器页面获取m3u8失败: ${e.message}", e)
            null
        }
    }

    /**
     * AES-CBC 解密（PKCS7填充）
     * 参考 aafun.cc 播放器页面的 decryptAES 函数
     */
    private fun decryptAesCbc(ciphertextBase64: String, key: String): String? {
        return try {
            val data = base64DecodeBytes(ciphertextBase64)
            // 前16字节是IV，其余是密文
            val iv = data.copyOfRange(0, 16)
            val encrypted = data.copyOfRange(16, data.size)
            
            val keyBytes = key.toByteArray(Charsets.UTF_8)
            val ivSpec = javax.crypto.spec.IvParameterSpec(iv)
            val keySpec = javax.crypto.spec.SecretKeySpec(keyBytes, "AES")
            
            val cipher = javax.crypto.Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(javax.crypto.Cipher.DECRYPT_MODE, keySpec, ivSpec)
            val decrypted = cipher.doFinal(encrypted)
            String(decrypted, Charsets.UTF_8)
        } catch (e: Exception) {
            Logger.error("WebMediaSourceEngine", "AES解密失败: ${e.message}")
            null
        }
    }

    /**
     * Base64解码为字节数组
     */
    private fun base64DecodeBytes(input: String): ByteArray {
        val table = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val cleaned = input.replace(Regex("[^A-Za-z0-9+/=]"), "")
        val output = mutableListOf<Byte>()
        var i = 0
        while (i < cleaned.length) {
            val a = table.indexOf(cleaned.getOrElse(i) { '=' }).let { if (it < 0) 0 else it }
            val b = table.indexOf(cleaned.getOrElse(i + 1) { '=' }).let { if (it < 0) 0 else it }
            val c = if (i + 2 < cleaned.length && cleaned[i + 2] != '=') table.indexOf(cleaned[i + 2]).let { if (it < 0) 0 else it } else -1
            val d = if (i + 3 < cleaned.length && cleaned[i + 3] != '=') table.indexOf(cleaned[i + 3]).let { if (it < 0) 0 else it } else -1
            output.add(((a shl 2) or (b shr 4)).toByte())
            if (c >= 0) output.add((((b and 0xF) shl 4) or (c shr 2)).toByte())
            if (d >= 0) output.add((((c and 3) shl 6) or d).toByte())
            i += 4
        }
        return output.toByteArray()
    }

    /**
     * 简单的Base64解码（兼容KMP）
     */
    private fun base64Decode(input: String): String {
        return try {
            val table = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
            val cleaned = input.replace(Regex("[^A-Za-z0-9+/=]"), "")
            val output = mutableListOf<Byte>()
            var i = 0
            while (i < cleaned.length) {
                val a = table.indexOf(cleaned.getOrElse(i) { '=' }).let { if (it < 0) 0 else it }
                val b = table.indexOf(cleaned.getOrElse(i + 1) { '=' }).let { if (it < 0) 0 else it }
                val c = if (i + 2 < cleaned.length && cleaned[i + 2] != '=') table.indexOf(cleaned[i + 2]).let { if (it < 0) 0 else it } else -1
                val d = if (i + 3 < cleaned.length && cleaned[i + 3] != '=') table.indexOf(cleaned[i + 3]).let { if (it < 0) 0 else it } else -1
                output.add(((a shl 2) or (b shr 4)).toByte())
                if (c >= 0) output.add((((b and 0xF) shl 4) or (c shr 2)).toByte())
                if (d >= 0) output.add((((c and 3) shl 6) or d).toByte())
                i += 4
            }
            output.toByteArray().decodeToString()
        } catch (e: Exception) {
            input
        }
    }

    /**
     * 从指定位置开始提取完整的JSON对象（通过括号匹配）
     */
    private fun extractJsonObject(html: String, startIndex: Int): String? {
        if (startIndex < 0 || startIndex >= html.length || html[startIndex] != '{') return null
        var depth = 0
        var inString = false
        var escape = false
        for (i in startIndex until html.length) {
            val c = html[i]
            if (escape) { escape = false; continue }
            if (c == '\\' && inString) { escape = true; continue }
            if (c == '"') { inString = !inString; continue }
            if (inString) continue
            if (c == '{') depth++
            if (c == '}') { depth--; if (depth == 0) return html.substring(startIndex, i + 1) }
        }
        return null
    }

    private suspend fun fetchPageContent(url: String, config: WebMediaSourceConfig): String {
        return if (config.requiresJavaScript) {
            fetchPageWithCef(url)
        } else {
            fetchPage(url, config)
        }
    }

    private suspend fun fetchPageWithCef(url: String): String {
        val factory = factoryProvider()
            ?: throw RuntimeException("WebViewVideoExtractorFactory 未配置，无法加载JS页面。\n请确保已设置 WebMediaSourceManager.webViewVideoExtractorFactory")
        val extractor = factory.create()
        Logger.debug("WebMediaSourceEngine", "使用WebView加载页面: $url")
        val html = extractor.loadPageContent(url)
        if (html == null) {
            Logger.error("WebMediaSourceEngine", "WebView加载页面失败: $url")
            throw RuntimeException("WebView加载页面失败: $url")
        }
        Logger.debug("WebMediaSourceEngine", "WebView加载页面成功, HTML长度: ${html.length}")
        return html
    }

    private suspend fun fetchPage(url: String, config: WebMediaSourceConfig): String {
        val response = httpClient.get(url) {
            config.defaultHeaders.forEach { (k, v) -> header(k, v) }
        }
        return response.bodyAsText()
    }

    private fun resolveUrl(baseUrl: String, relativeUrl: String): String {
        if (relativeUrl.startsWith("http")) return relativeUrl
        val base = baseUrl.trimEnd('/')
        return when {
            relativeUrl.startsWith("/") -> {
                val i = base.indexOf("/", base.indexOf("://") + 3)
                (if (i > 0) base.substring(0, i) else base) + relativeUrl
            }
            relativeUrl.startsWith("./") -> base + relativeUrl.removePrefix(".")
            else -> base.substring(0, base.lastIndexOf("/") + 1) + relativeUrl
        }
    }

    private fun extractEpisodeSort(title: String, pattern: String): Int? {
        val m = Regex(pattern).find(title) ?: return null
        val ep = m.groups["ep"]?.value ?: return null
        ep.toIntOrNull()?.let { return it }
        return Regex("""\d+""").find(ep)?.value?.toIntOrNull()
    }
}
