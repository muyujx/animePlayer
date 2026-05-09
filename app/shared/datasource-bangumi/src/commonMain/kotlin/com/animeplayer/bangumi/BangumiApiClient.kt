package com.animeplayer.bangumi

import com.animeplayer.bangumi.models.Anime
import com.animeplayer.bangumi.models.Episode
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import kotlinx.serialization.Serializable

/**
 * Bangumi API内部数据模型
 */
@Serializable
private data class BangumiSubject(
    val id: Int,
    val name: String,
    val name_cn: String? = null,
    val image: String? = null,
    val rating: Rating? = null,
    val summary: String? = null
)

@Serializable
private data class Rating(
    val score: Double? = null
)

@Serializable
private data class BangumiEpisode(
    val id: Int,
    val name: String,
    val name_cn: String? = null,
    val duration: String? = null,
    val sort: Int
)

@Serializable
private data class BangumiEpisodeResponse(
    val data: List<BangumiEpisode>
)

/**
 * Bangumi API客户端
 * 用于获取动漫和剧集信息
 * @param httpClient Ktor HTTP客户端
 */
class BangumiApiClient(
    private val httpClient: HttpClient
) {
    companion object {
        private const val API_BASE = "https://api.bgm.tv"
    }

    /**
     * 获取热门动漫列表
     * @param limit 返回数量限制，默认20
     * @return 动漫列表
     */
    suspend fun getTrendingAnime(limit: Int = 20): List<Anime> {
        val response: List<BangumiSubject> = httpClient.get("$API_BASE/v0/search/subjects") {
            parameter("type", 2) // 2 = anime
            parameter("sort", "heat") // 按热度排序
            parameter("limit", limit)
        }.body()

        return response.map { subject ->
            Anime(
                id = subject.id.toString(),
                title = subject.name,
                titleCn = subject.name_cn,
                coverUrl = subject.image,
                rating = subject.rating?.score,
                summary = subject.summary
            )
        }
    }

    /**
     * 获取动漫详情
     * @param animeId 动漫ID
     * @return 动漫详情
     */
    suspend fun getAnimeDetails(animeId: String): Anime {
        val subject: BangumiSubject = httpClient.get("$API_BASE/v0/subjects/$animeId").body()

        return Anime(
            id = subject.id.toString(),
            title = subject.name,
            titleCn = subject.name_cn,
            coverUrl = subject.image,
            rating = subject.rating?.score,
            summary = subject.summary
        )
    }

    /**
     * 获取剧集列表
     * @param animeId 动漫ID
     * @return 剧集列表
     */
    suspend fun getEpisodes(animeId: String): List<Episode> {
        val response: BangumiEpisodeResponse = httpClient.get("$API_BASE/v0/episodes") {
            parameter("subject_id", animeId)
            parameter("type", 0) // 0 = 正片
        }.body()

        return response.data.map { episode ->
            Episode(
                id = episode.id.toString(),
                title = episode.name,
                titleCn = episode.name_cn,
                duration = episode.duration,
                sort = episode.sort
            )
        }
    }

    /**
     * 获取剧集播放地址
     * @param animeId 动漫ID
     * @param episodeId 剧集ID
     * @return 播放地址URL
     * @note Bangumi不直接提供播放地址，这里返回一个占位URL
     * 实际实现中可能需要解析Bangumi的播放地址或使用其他数据源
     */
    suspend fun getEpisodePlayUrl(animeId: String, episodeId: String): String {
        // Bangumi不直接提供播放地址，这里返回一个占位URL
        // 实际实现中可能需要解析Bangumi的播放地址或使用其他数据源
        return "https://example.com/play/$animeId/$episodeId"
    }
}