package com.animeplayer.haixing

import com.animeplayer.bangumi.models.Episode
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 海星动漫搜索结果
 * @param id 动漫ID（如 "61cda"）
 * @param title 动漫标题
 * @param coverUrl 封面图片URL
 * @param status 状态（如 "第28集"）
 * @param type 类型（如 "奇幻 治愈 异世界"）
 * @param airDate 上映日期
 * @param summary 简介
 */
data class HaiXingAnime(
    val id: String,
    val title: String,
    val coverUrl: String? = null,
    val status: String? = null,
    val type: String? = null,
    val airDate: String? = null,
    val summary: String? = null
)

/**
 * 海星动漫剧集信息
 * @param title 剧集标题（如 "第1集"）
 * @param playUrl 播放页面URL
 * @param sourceIndex 播放源索引（0-5）
 * @param episodeIndex 集数索引（0-based）
 */
data class HaiXingEpisode(
    val title: String,
    val playUrl: String,
    val sourceIndex: Int,
    val episodeIndex: Int
)

/**
 * 海星动漫播放信息
 * @param videoUrl 视频流URL（m3u8等）
 * @param playerUrl 播放器页面URL
 * @param isValid 是否有效
 */
data class HaiXingPlayInfo(
    val videoUrl: String,
    val playerUrl: String? = null,
    val isValid: Boolean = true
)

/**
 * 海星动漫API客户端
 * 用于搜索动漫、获取剧集列表和视频播放地址
 *
 * 网站地址：https://www.haixingdmx.com
 *
 * @param httpClient Ktor HTTP客户端
 */
class HaiXingApiClient(
    private val httpClient: HttpClient
) {
    companion object {
        private const val BASE_URL = "https://www.haixingdmx.com"
        private const val MOBILE_BASE_URL = "https://m.haixingdmx.com"

        /**
         * 创建默认配置的HaiXingApiClient
         */
        fun createDefault(): HaiXingApiClient {
            return HaiXingApiClient(
                httpClient = HttpClient {
                    // 配置默认headers
                }
            )
        }
    }

    /**
     * 搜索动漫
     * @param keyword 搜索关键词
     * @return 搜索结果列表
     */
    suspend fun searchAnime(keyword: String): List<HaiXingAnime> {
        val results = mutableListOf<HaiXingAnime>()

        try {
            val response: String = httpClient.get("$BASE_URL/s_all") {
                parameter("kw", keyword)
            }.bodyAsText()

            // 解析HTML搜索结果
            // 格式：<a href="/view/{id}.html"><img src="{cover}" alt="{title}"></a>
            val viewPattern = Regex("""<a href="/view/([a-f0-9]+)\.html">""")
            val imgPattern = Regex("""<img[^>]+src="([^"]+)"[^>]*alt="([^"]*)"?>""")
            val titlePattern = Regex("""<h2>\s*<a[^>]+title="([^"]*)"?>""")
            val statusPattern = Regex("""<font color="red">([^<]+)</font>""")

            val lines = response.lines()
            var currentId: String? = null
            var currentCover: String? = null
            var currentTitle: String? = null
            var currentStatus: String? = null

            for (line in lines) {
                // 查找ID
                viewPattern.find(line)?.let { match ->
                    currentId = match.groupValues[1]
                }

                // 查找封面和标题
                imgPattern.find(line)?.let { match ->
                    currentCover = match.groupValues[1]
                    currentTitle = match.groupValues[2]
                }

                // 查找标题（h2标签）
                titlePattern.find(line)?.let { match ->
                    if (currentTitle.isNullOrBlank()) {
                        currentTitle = match.groupValues[1]
                    }
                }

                // 查找状态
                statusPattern.find(line)?.let { match ->
                    currentStatus = match.groupValues[1]
                }

                // 当收集到足够信息时，添加到结果
                if (currentId != null && currentTitle != null) {
                    results.add(
                        HaiXingAnime(
                            id = currentId!!,
                            title = currentTitle!!,
                            coverUrl = currentCover,
                            status = currentStatus
                        )
                    )
                    currentId = null
                    currentTitle = null
                    currentCover = null
                    currentStatus = null
                }
            }
        } catch (e: Exception) {
            // 搜索失败，返回空列表
            e.printStackTrace()
        }

        return results
    }

    /**
     * 获取动漫详情页的剧集列表
     * @param animeId 动漫ID
     * @param sourceIndex 播放源索引（0-5，默认0）
     * @return 剧集列表
     */
    suspend fun getEpisodes(animeId: String, sourceIndex: Int = 0): List<HaiXingEpisode> {
        val episodes = mutableListOf<HaiXingEpisode>()

        try {
            val response: String = httpClient.get("$BASE_URL/view/$animeId.html").bodyAsText()

            // 解析剧集列表
            // 格式：<a href="/play/{animeId}-{source}-{episode}.html" title="{title}">{title}</a>
            val episodePattern = Regex("""<a href="/play/$animeId-$sourceIndex-(\d+)\.html"[^>]*title="([^"]*)"?>""")

            for (match in episodePattern.findAll(response)) {
                val episodeIndex = match.groupValues[1].toIntOrNull() ?: continue
                val title = match.groupValues[2].ifBlank { "第${episodeIndex + 1}集" }

                episodes.add(
                    HaiXingEpisode(
                        title = title,
                        playUrl = "$BASE_URL/play/$animeId-$sourceIndex-$episodeIndex.html",
                        sourceIndex = sourceIndex,
                        episodeIndex = episodeIndex
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return episodes
    }

    /**
     * 获取视频播放地址
     *
     * 需要先访问播放页面获取cookies，然后调用playinfo API获取加密的播放信息，
     * 最后解密得到视频URL。
     *
     * @param animeId 动漫ID
     * @param sourceIndex 播放源索引（0-5）
     * @param episodeIndex 集数索引（0-based）
     * @return 播放信息，包含视频URL
     */
    suspend fun getPlayUrl(animeId: String, sourceIndex: Int, episodeIndex: Int): HaiXingPlayInfo? {
        try {
            // Step 1: 访问播放页面获取cookies
            val playPageResponse: HttpResponse = httpClient.get("$BASE_URL/play/$animeId-$sourceIndex-$episodeIndex.html")
            val cookies = playPageResponse.headers.getAll("Set-Cookie") ?: emptyList()

            // 解析cookies
            val cookieMap = mutableMapOf<String, String>()
            for (cookie in cookies) {
                val parts = cookie.split(";")[0].split("=", limit = 2)
                if (parts.size == 2) {
                    cookieMap[parts[0].trim()] = parts[1].trim()
                }
            }

            // Step 2: 获取服务器时间
            val serverTimeResponse: String = httpClient.get("$BASE_URL/time").bodyAsText()
            val serverTime = serverTimeResponse.trim().toLongOrNull() ?: System.currentTimeMillis() / 1000

            // Step 3: 计算额外的cookies（im, kr, m2t）
            val imShifted = (serverTime shr 18).toInt()
            val im = (((imShifted * 0xd + 0x113) * (imShifted % 0x21 + 0xb)) + (imShifted % 0x11 + 3)) % 0x387

            val krShifted = (serverTime shr 7).toInt()
            val kr = (((krShifted * 0xd + 0x113) * (krShifted % 0x21 + 0xb)) + (krShifted % 0x11 + 3)) % 0x387

            val m2tShifted = (System.currentTimeMillis() / 1000).toInt() shr 18
            val m2t = (((m2tShifted * 0x11 + 0xbd) * (m2tShifted % 0x3f + 0xf)) +
                    (m2tShifted % 0x1f + 0x21)) * (m2tShifted % 0x11 + 0x70) +
                    (m2tShifted % 0x7 + 0x43) + 0x17b

            cookieMap["im"] = im.toString()
            cookieMap["kr"] = kr.toString()
            cookieMap["m2t"] = m2t.toString()

            // Step 4: 调用playinfo API
            val cookieStr = cookieMap.entries.joinToString("; ") { "${it.key}=${it.value}" }
            val random = Math.random()

            val playinfoResponse: String = httpClient.get("$BASE_URL/playinfo") {
                parameter("aid", animeId)
                parameter("playindex", sourceIndex)
                parameter("epindex", episodeIndex)
                parameter("r", random)
                header("Cookie", cookieStr)
                header("Referer", "$BASE_URL/play/$animeId-$sourceIndex-$episodeIndex.html")
            }.bodyAsText()

            // Step 5: 解密响应
            val decoded = decodeResponse(playinfoResponse)

            // Step 6: 解析JSON
            // 格式: {"purl":"...","vurl":"https://...m3u8","inv":"0"}
            val json = Json { ignoreUnknownKeys = true }
            val playData = json.decodeFromString<HaiXingPlayData>(decoded)

            return HaiXingPlayInfo(
                videoUrl = playData.vurl,
                playerUrl = playData.purl?.let { "$BASE_URL$it" },
                isValid = playData.inv != "1"
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    /**
     * 解密海星动漫API响应
     *
     * 响应是hex编码的加密数据，需要解密才能得到JSON。
     * 解密算法：
     * 1. 将hex字符串每两个字符解析为一个字节
     * 2. 对每个字节进行变换：((val + 0x100000 - 0x943) + pos) % 0x100
     * 3. 其中pos是位置参数
     * 4. 将结果反转得到最终JSON
     *
     * @param encoded 加密的hex字符串
     * @return 解密后的JSON字符串
     */
    private fun decodeResponse(encoded: String): String {
        // 如果响应已经是JSON格式，直接返回
        if (encoded.contains("{")) {
            return encoded
        }

        val decoded = StringBuilder()
        val len = encoded.length
        val key = 0x943 // 2371

        var i = 0
        while (i < len) {
            // 解析hex对
            val hexPair = encoded.substring(i, minOf(i + 2, len))
            var value = hexPair.toInt(16)

            // 变换：(value + 1048576 - 2371 + position) % 256
            value = ((value + 0x100000 - key) + (len / 2 - 1 - i / 2)) % 0x100

            // 转换为字符并前置（反转效果）
            decoded.insert(0, value.toChar())

            i += 2
        }

        return decoded.toString()
    }
}

/**
 * 海星动漫播放数据（JSON反序列化用）
 */
@Serializable
private data class HaiXingPlayData(
    val purl: String? = null,
    val vurl: String,
    val inv: String = "0"
)
