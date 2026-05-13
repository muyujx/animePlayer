package com.animeplayer.videosource.engine

import com.animeplayer.utils.logging.Logger
import com.animeplayer.videosource.model.EpisodeInfo
import com.animeplayer.videosource.model.PlayInfo
import com.animeplayer.videosource.model.SearchResult
import com.animeplayer.videosource.plugin.Plugin
import com.animeplayer.videosource.xpath.XPathEvaluator
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.encodeURLQueryComponent
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

/**
 * 网页视频源解析引擎
 *
 * 基于XPath选择器搜索番剧和解析剧集列表，视频地址通过 WebView（CEF）拦截提取。
 * 视频地址获取采用双策略：HTML 直接解密 + WebView 网络拦截。
 */
class WebMediaSourceEngine(
    private val httpClient: HttpClient,
    private val factoryProvider: () -> WebViewVideoExtractorFactory? = { null }
) {
    suspend fun search(plugin: Plugin, keyword: String): List<SearchResult> {
        val encodedKeyword = keyword.encodeURLQueryComponent()
        val searchUrl = plugin.searchURL.replace("@keyword", encodedKeyword)
        Logger.debug("WebMediaSourceEngine", "搜索: keyword=$keyword, 插件=${plugin.name}")

        return try {
            val html = fetchPageContent(searchUrl, plugin)
            val document = Jsoup.parse(html)
            val items = XPathEvaluator.select(document, plugin.searchList)

            Logger.debug("WebMediaSourceEngine", "搜索结果: ${items.size}个, HTML长度=${html.length}")
            if (items.isEmpty()) {
                Logger.debug("WebMediaSourceEngine", "搜索无结果, body.children=${document.body().children().size}")
            }

            items.mapNotNull { item ->
                val nameElement = if (plugin.searchName.isNotEmpty())
                    XPathEvaluator.select(item, plugin.searchName).firstOrNull() else item
                val name = nameElement?.text()?.trim() ?: item.text().trim()

                // 提取搜索结果URL
                val resultUrl = if (plugin.searchResult.isNotEmpty()) {
                    XPathEvaluator.extractAttribute(item, plugin.searchResult)
                        ?: XPathEvaluator.select(item, plugin.searchResult).firstOrNull()?.let { it.attr("href") }
                } else {
                    nameElement?.attr("href")
                }

                // 提取封面URL
                val coverUrl = if (plugin.searchCover.isNotEmpty()) {
                    var coverValue = XPathEvaluator.extractAttribute(item, plugin.searchCover)
                        ?: XPathEvaluator.select(item, plugin.searchCover).firstOrNull()?.let { coverElem ->
                            resolveImageSrc(coverElem)
                        }
                    // 处理 background-image:url('...') 格式
                    if (!coverValue.isNullOrEmpty() && coverValue.contains("url(")) {
                        val urlMatch = Regex("""url\(['"]?([^'")]+)['"]?\)""").find(coverValue)
                        coverValue = urlMatch?.groupValues?.getOrNull(1) ?: coverValue
                    }
                    if (!coverValue.isNullOrEmpty()) resolveUrl(plugin.baseUrl, coverValue) else null
                } else {
                    extractCoverFallback(item, plugin.baseUrl)
                }

                if (name.isNotEmpty() && !resultUrl.isNullOrEmpty()) {
                    val fullUrl = resolveUrl(plugin.baseUrl, resultUrl)
                    SearchResult(title = name, url = fullUrl, coverUrl = coverUrl)
                } else null
            }
        } catch (e: Exception) {
            Logger.error("WebMediaSourceEngine", "搜索失败: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getEpisodes(plugin: Plugin, detailUrl: String): List<EpisodeInfo> {
        Logger.debug("WebMediaSourceEngine", "获取剧集: detailUrl=$detailUrl, 插件=${plugin.name}")

        return try {
            val html = fetchPageContent(detailUrl, plugin)
            val document = Jsoup.parse(html)
            val roads = XPathEvaluator.select(document, plugin.chapterRoads)

            val episodes = roads.flatMap { road ->
                val links = XPathEvaluator.select(road, plugin.chapterResult)
                links.mapNotNull { element ->
                    val title = element.text().trim()
                    val url = resolveUrl(plugin.baseUrl, element.attr("href"))
                    val sort = extractEpisodeSort(title)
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

    suspend fun getPlayUrl(plugin: Plugin, playUrl: String): PlayInfo? {
        Logger.debug("WebMediaSourceEngine", "获取播放地址: playUrl=$playUrl")

        // 方案1: 尝试直接从HTML解析player_aaaa变量获取视频URL（苹果CMS）
        Logger.debug("WebMediaSourceEngine", "尝试从HTML直接解析视频URL...")
        val directUrl = tryGetPlayUrlFromHtml(plugin, playUrl)
        if (directUrl != null) {
            Logger.debug("WebMediaSourceEngine", "从HTML直接解析到视频URL: $directUrl")
            return PlayInfo(videoUrl = directUrl, referer = playUrl, headers = plugin.getMergedHeaders())
        }

        // 方案2: 直接从HTML中扫描匹配视频URL正则的内容（适用于iframe内嵌m3u8等）
        Logger.debug("WebMediaSourceEngine", "尝试从HTML直接扫描视频URL...")
        val scannedUrl = tryScanVideoUrlFromHtml(plugin, playUrl)
        if (scannedUrl != null) {
            Logger.debug("WebMediaSourceEngine", "从HTML直接扫描到视频URL: $scannedUrl")
            return PlayInfo(videoUrl = scannedUrl, referer = playUrl, headers = plugin.getMergedHeaders())
        }

        Logger.debug("WebMediaSourceEngine", "HTML解析未获取到视频URL，尝试WebView方案")

        // 方案3: 如果插件不支持WebView，直接返回null
        if (!plugin.useWebview) return null

        // 使用WebView拦截网络请求提取视频URL
        val factory = factoryProvider() ?: run {
            Logger.error("WebMediaSourceEngine", "WebViewVideoExtractorFactory 未配置")
            return null
        }
        val extractor = factory.create()

        val nestedUrlPattern = plugin.matchNestedUrlRegex?.let {
            try { Regex(it) } catch (e: Exception) {
                Logger.error("WebMediaSourceEngine", "嵌套URL正则无效: $it", e)
                null
            }
        }

        val videoUrl = extractor.extractVideoUrl(
            playUrl,
            plugin.matchVideoUrlRegex,
            nestedUrlPattern = nestedUrlPattern
        ) ?: return null
        Logger.debug("WebMediaSourceEngine", "提取到视频URL: $videoUrl")
        return PlayInfo(videoUrl = videoUrl, referer = playUrl, headers = plugin.getMergedHeaders())
    }

    // ==================== HTML直接解析 ====================

    /**
     * 直接从播放页面HTML中解析player_aaaa变量，解密并获取视频URL
     * 适用于苹果CMS模板的网站（如风铃动漫）
     */
    private suspend fun tryGetPlayUrlFromHtml(plugin: Plugin, playUrl: String): String? {
        return try {
            Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: 获取页面 $playUrl")
            val html = fetchPage(playUrl, plugin)
            Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: 页面长度=${html.length}")
            Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: 包含player_aaaa=${html.contains("player_aaaa")}")

            // 解析 player_aaaa 变量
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
            if (Regex(plugin.matchVideoUrlRegex).containsMatchIn(decryptedUrl)) {
                Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: URL是直接视频地址")
                return decryptedUrl
            }

            // 如果不是直接视频URL，尝试获取播放器页面解析m3u8
            Logger.debug("WebMediaSourceEngine", "tryGetPlayUrlFromHtml: URL不是视频地址，尝试获取播放器页面")
            val playerPageUrl = "${plugin.baseUrl}/player/?url=${java.net.URLEncoder.encode(decryptedUrl, "UTF-8")}"
            tryGetM3u8FromPlayerPage(plugin, playerPageUrl)
        } catch (e: Exception) {
            Logger.error("WebMediaSourceEngine", "tryGetPlayUrlFromHtml 异常: ${e.message}", e)
            null
        }
    }

    /**
     * 从播放页面HTML中直接扫描匹配视频URL的内容
     * 适用于 iframe src 中直接含有 m3u8/mp4 URL 的网站（如海星动漫）
     */
    private suspend fun tryScanVideoUrlFromHtml(plugin: Plugin, playUrl: String): String? {
        return try {
            val html = fetchPage(playUrl, plugin)
            val videoRegex = Regex(plugin.matchVideoUrlRegex)
            val match = videoRegex.find(html)
            if (match != null) {
                Logger.debug("WebMediaSourceEngine", "tryScanVideoUrlFromHtml: 扫描到视频URL: ${match.value}")
                match.value
            } else {
                null
            }
        } catch (e: Exception) {
            Logger.error("WebMediaSourceEngine", "tryScanVideoUrlFromHtml 异常: ${e.message}", e)
            null
        }
    }

    /**
     * 从播放器页面中提取m3u8视频地址
     */
    private suspend fun tryGetM3u8FromPlayerPage(plugin: Plugin, playerPageUrl: String): String? {
        return try {
            val response = httpClient.get(playerPageUrl) {
                header("Referer", plugin.getEffectiveReferer())
                plugin.getMergedHeaders().forEach { (k, v) -> header(k, v) }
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

                val decryptedUrl = decryptAesCbc(encryptedUrl, sessionKey)
                if (decryptedUrl != null && decryptedUrl.startsWith("http")) {
                    Logger.debug("WebMediaSourceEngine", "AES解密成功: $decryptedUrl")
                    return decryptedUrl
                }
                Logger.debug("WebMediaSourceEngine", "AES解密结果: ${decryptedUrl?.take(100)}")
            } else {
                Logger.debug("WebMediaSourceEngine", "未找到encryptedUrl或sessionKey")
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
     */
    private fun decryptAesCbc(ciphertextBase64: String, key: String): String? {
        return try {
            val data = base64DecodeBytes(ciphertextBase64)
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

    // ==================== 辅助方法 ====================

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

    private suspend fun fetchPageContent(url: String, plugin: Plugin): String {
        return fetchPage(url, plugin)
    }

    private suspend fun fetchPageWithCef(url: String): String {
        val factory = factoryProvider()
            ?: throw RuntimeException("WebViewVideoExtractorFactory 未配置，无法加载JS页面")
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

    private suspend fun fetchPage(url: String, plugin: Plugin): String {
        val headers = plugin.getMergedHeaders()
        val response = httpClient.get(url) {
            headers.forEach { (k, v) -> header(k, v) }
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

    /**
     * 从标题中提取剧集序号
     */
    private fun extractEpisodeSort(title: String): Int? {
        val patterns = listOf(
            Regex("""第\s*(?<ep>.+)\s*[话集]"""),
            Regex("""(?<ep>\d+(\.\d+)?)""")
        )
        for (p in patterns) {
            val m = p.find(title) ?: continue
            val ep = m.groups["ep"]?.value ?: m.value
            ep.toIntOrNull()?.let { return it }
            // 尝试提取数字部分（如 "01v2" → 1）
            Regex("""\d+""").find(ep)?.value?.toIntOrNull()?.let { return it }
        }
        return null
    }

    /**
     * 封面提取回退：尝试多个常见属性
     */
    private fun extractCoverFallback(item: Element, baseUrl: String): String? {
        // 尝试从 img 标签获取封面
        item.selectFirst("img")?.let {
            val src = it.attr("src").ifEmpty { it.attr("data-src") }
            if (src.isNotEmpty()) return resolveUrl(baseUrl, src)
        }
        // 尝试 data-original 属性（懒加载图片）
        item.selectFirst("[data-original]")?.let {
            val src = it.attr("data-original")
            if (src.isNotEmpty()) return resolveUrl(baseUrl, src)
        }
        return null
    }

    /**
     * 从img元素解析实际src（尝试多个属性）
     */
    private fun resolveImageSrc(element: Element): String? {
        val src = element.attr("src").ifEmpty { element.attr("data-src") }
        if (src.isNotEmpty()) return src
        val dataOriginal = element.attr("data-original")
        if (dataOriginal.isNotEmpty()) return dataOriginal
        return null
    }

}
