package com.animeplayer.bangumi

import com.animeplayer.bangumi.models.Anime
import com.animeplayer.bangumi.models.AnimeCharacter
import com.animeplayer.bangumi.models.AnimePerson
import com.animeplayer.bangumi.models.AnimeTag
import com.animeplayer.bangumi.models.Episode
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.serialization.JsonConvertException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.io.IOException

/**
 * Bangumi API内部数据模型
 */
@Serializable
private data class BangumiSubject(
    val id: Int,
    val name: String,
    val name_cn: String? = null,
    val image: String? = null,
    val images: BangumiImages? = null,
    val rating: Rating? = null,
    val summary: String? = null,
    val date: String? = null,
    val tags: List<BangumiTag> = emptyList(),
    val total_episodes: Int? = null,
    val air_date: String? = null
)

@Serializable
private data class BangumiImages(
    val large: String? = null,
    val common: String? = null,
    val medium: String? = null,
    val small: String? = null,
    val grid: String? = null
)

@Serializable
private data class Rating(
    val score: Double? = null,
    val total: Int? = null
)

@Serializable
private data class BangumiTag(
    val name: String,
    val count: Int = 0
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
 * Bangumi Next API 热门条目数据模型
 */
@Serializable
private data class TrendingResponse(
    val data: List<TrendingItem>,
    val total: Int = 0
)

@Serializable
private data class TrendingItem(
    val subject: TrendingSubject,
    val count: Int = 0
)

@Serializable
private data class TrendingSubject(
    val id: Int,
    val name: String,
    val nameCN: String? = null,
    val type: Int = 0,
    val info: String? = null,
    val rating: TrendingRating? = null,
    val locked: Boolean = false,
    val nsfw: Boolean = false,
    val images: TrendingImages? = null
)

@Serializable
private data class TrendingRating(
    val rank: Int? = null,
    val count: List<Int>? = null,
    val score: Double? = null,
    val total: Int? = null
)

@Serializable
private data class TrendingImages(
    val large: String? = null,
    val common: String? = null,
    val medium: String? = null,
    val small: String? = null,
    val grid: String? = null
)

/**
 * 人物信息数据模型
 */
@Serializable
private data class BangumiPerson(
    val id: Int,
    val name: String,
    val name_cn: String? = null,
    val image: String? = null
)

/**
 * 人物职位数据模型
 */
@Serializable
private data class BangumiPersonPosition(
    val id: Int,
    val name: String,
    val name_cn: String? = null
)

/**
 * 制作人员数据模型
 */
@Serializable
private data class BangumiSubjectPerson(
    val person: BangumiPerson,
    val position: BangumiPersonPosition
)

/**
 * 制作人员响应数据模型
 */
@Serializable
private data class BangumiSubjectPersonsResponse(
    val data: List<BangumiSubjectPerson>
)

/**
 * 角色数据模型
 */
@Serializable
private data class BangumiCharacter(
    val id: Int,
    val name: String,
    val name_cn: String? = null,
    val image: String? = null
)

/**
 * 角色演员数据模型
 */
@Serializable
private data class BangumiCharacterActor(
    val id: Int,
    val name: String,
    val name_cn: String? = null,
    val image: String? = null
)

/**
 * 角色关联数据模型
 */
@Serializable
private data class BangumiSubjectCharacter(
    val id: Int,
    val name: String,
    val name_cn: String? = null,
    val image: String? = null,
    val actors: List<BangumiCharacterActor> = emptyList()
)

/**
 * 角色响应数据模型
 */
@Serializable
private data class BangumiSubjectCharactersResponse(
    val data: List<BangumiSubjectCharacter>
)

/**
 * Bangumi API异常
 * @param message 错误信息
 * @param cause 原因
 */
sealed class BangumiApiException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class NetworkException(message: String, cause: Throwable? = null) : BangumiApiException(message, cause)
    class ServerException(message: String, cause: Throwable? = null) : BangumiApiException(message, cause)
    class ClientException(message: String, cause: Throwable? = null) : BangumiApiException(message, cause)
    class SerializationException(message: String, cause: Throwable? = null) : BangumiApiException(message, cause)
    class NotFoundException(message: String, cause: Throwable? = null) : BangumiApiException(message, cause)
}

/**
 * Bangumi API客户端
 * 用于获取动漫和剧集信息
 * @param httpClient Ktor HTTP客户端
 * @param apiBaseUrl API基础URL，默认为"https://api.bgm.tv"
 */
class BangumiApiClient(
    private val httpClient: HttpClient,
    private val apiBaseUrl: String = "https://api.bgm.tv"
) {
    companion object {
        private const val DEFAULT_API_BASE = "https://api.bgm.tv"

        /**
         * 创建使用默认配置的BangumiApiClient
         * @param apiBaseUrl API基础URL，默认为"https://api.bgm.tv"
         * @return BangumiApiClient实例
         */
        fun createDefault(apiBaseUrl: String = DEFAULT_API_BASE): BangumiApiClient {
            return BangumiApiClient(
                httpClient = BangumiHttpClient.create(),
                apiBaseUrl = apiBaseUrl
            )
        }
    }

    /**
     * 获取热门动漫列表
     * @param limit 返回数量限制，默认20
     * @return 动漫列表
     * @throws BangumiApiException 当API调用失败时
     */
    suspend fun getTrendingAnime(limit: Int = 20): List<Anime> {
        return try {
            val response: List<BangumiSubject> = httpClient.get("$apiBaseUrl/v0/search/subjects") {
                parameter("type", 2) // 2 = anime
                parameter("sort", "heat") // 按热度排序
                parameter("limit", limit)
            }.body()

            response.map { subject -> mapSubjectToAnime(subject) }
        } catch (e: ClientRequestException) {
            throw BangumiApiException.ClientException("获取热门动漫列表失败: ${e.message}", e)
        } catch (e: ServerResponseException) {
            throw BangumiApiException.ServerException("服务器错误: ${e.message}", e)
        } catch (e: IOException) {
            throw BangumiApiException.NetworkException("网络连接失败: ${e.message}", e)
        } catch (e: JsonConvertException) {
            throw BangumiApiException.SerializationException("数据解析失败: ${e.message}", e)
        }
    }

    /**
     * 从 Bangumi Next API 获取热门番剧列表
     * @param limit 返回数量限制，默认20，最大100
     * @return 番剧列表
     * @throws BangumiApiException 当API调用失败时
     */
    suspend fun getTrendingFromNext(limit: Int = 20): List<Anime> {
        return try {
            val nextApiBaseUrl = "https://next.bgm.tv"
            val response: TrendingResponse = httpClient.get("$nextApiBaseUrl/p1/trending/subjects") {
                parameter("type", 2) // 2 = anime
                parameter("limit", limit)
            }.body()

            response.data.map { item -> mapTrendingSubjectToAnime(item.subject) }
        } catch (e: ClientRequestException) {
            throw BangumiApiException.ClientException("获取热门番剧列表失败: ${e.message}", e)
        } catch (e: ServerResponseException) {
            throw BangumiApiException.ServerException("服务器错误: ${e.message}", e)
        } catch (e: IOException) {
            throw BangumiApiException.NetworkException("网络连接失败: ${e.message}", e)
        } catch (e: JsonConvertException) {
            throw BangumiApiException.SerializationException("数据解析失败: ${e.message}", e)
        }
    }

    /**
     * 获取动漫详情
     * @param animeId 动漫ID
     * @return 动漫详情
     * @throws BangumiApiException 当API调用失败时
     */
    suspend fun getAnimeDetails(animeId: String): Anime {
        return try {
            val subject: BangumiSubject = httpClient.get("$apiBaseUrl/v0/subjects/$animeId").body()

            // 获取制作人员
            val persons = try {
                val personsResponse: BangumiSubjectPersonsResponse =
                    httpClient.get("$apiBaseUrl/v0/subjects/$animeId/persons").body()
                personsResponse.data.map { mapSubjectPersonToAnimePerson(it) }
            } catch (e: Exception) {
                emptyList()
            }

            // 获取角色
            val characters = try {
                val charactersResponse: BangumiSubjectCharactersResponse =
                    httpClient.get("$apiBaseUrl/v0/subjects/$animeId/characters").body()
                charactersResponse.data.map { mapSubjectCharacterToAnimeCharacter(it) }
            } catch (e: Exception) {
                emptyList()
            }

            // 获取剧集列表来计算已放送集数
            val episodes = try {
                getEpisodes(animeId)
            } catch (e: Exception) {
                emptyList()
            }

            // 计算已放送集数（有名字的剧集数）
            val airedEpisodes = episodes.count { episode ->
                val title = episode.titleCn ?: episode.title
                title.isNotBlank()
            }

            mapSubjectToAnime(subject, persons, characters, airedEpisodes)
        } catch (e: ClientRequestException) {
            if (e.response.status.value == 404) {
                throw BangumiApiException.NotFoundException("动漫不存在: $animeId", e)
            }
            throw BangumiApiException.ClientException("获取动漫详情失败: ${e.message}", e)
        } catch (e: ServerResponseException) {
            throw BangumiApiException.ServerException("服务器错误: ${e.message}", e)
        } catch (e: IOException) {
            throw BangumiApiException.NetworkException("网络连接失败: ${e.message}", e)
        } catch (e: JsonConvertException) {
            throw BangumiApiException.SerializationException("数据解析失败: ${e.message}", e)
        }
    }

    /**
     * 获取剧集列表
     * @param animeId 动漫ID
     * @return 剧集列表
     * @throws BangumiApiException 当API调用失败时
     */
    suspend fun getEpisodes(animeId: String): List<Episode> {
        return try {
            val response: BangumiEpisodeResponse = httpClient.get("$apiBaseUrl/v0/episodes") {
                parameter("subject_id", animeId)
                parameter("type", 0) // 0 = 正片
            }.body()

            response.data.map { episode -> mapEpisodeToEpisode(episode) }
        } catch (e: ClientRequestException) {
            if (e.response.status.value == 404) {
                throw BangumiApiException.NotFoundException("动漫剧集不存在: $animeId", e)
            }
            throw BangumiApiException.ClientException("获取剧集列表失败: ${e.message}", e)
        } catch (e: ServerResponseException) {
            throw BangumiApiException.ServerException("服务器错误: ${e.message}", e)
        } catch (e: IOException) {
            throw BangumiApiException.NetworkException("网络连接失败: ${e.message}", e)
        } catch (e: JsonConvertException) {
            throw BangumiApiException.SerializationException("数据解析失败: ${e.message}", e)
        }
    }

    /**
     * 获取剧集播放地址
     * @param animeId 动漫ID
     * @param episodeId 剧集ID
     * @return 播放地址URL
     * @throws NotImplementedError Bangumi API不直接提供播放地址，需要实现具体的播放地址获取逻辑
     */
    suspend fun getEpisodePlayUrl(animeId: String, episodeId: String): String {
        // Bangumi API不直接提供播放地址，需要实现具体的播放地址获取逻辑
        // TODO: 实现真实的播放地址获取逻辑，可能需要：
        // 1. 解析Bangumi的播放页面
        // 2. 使用其他数据源获取播放地址
        // 3. 调用第三方API
        throw NotImplementedError("Bangumi API不直接提供播放地址，需要实现具体的播放地址获取逻辑")
    }

    /**
     * 将BangumiSubject映射为Anime
     * @param subject BangumiSubject数据模型
     * @param persons 制作人员列表
     * @param characters 角色列表
     * @param airedEpisodes 已放送集数
     * @return Anime数据模型
     */
    private fun mapSubjectToAnime(
        subject: BangumiSubject,
        persons: List<AnimePerson> = emptyList(),
        characters: List<AnimeCharacter> = emptyList(),
        airedEpisodes: Int = 0
    ): Anime {
        // 优先使用 images 对象中的图片，其次使用 image 字段
        val coverUrl = subject.images?.large
            ?: subject.images?.common
            ?: subject.images?.medium
            ?: subject.image?.let { image ->
                when {
                    image.startsWith("http") -> image
                    image.startsWith("//") -> "https:$image"
                    image.startsWith("/") -> "https://lain.bgm.tv$image"
                    else -> "https://lain.bgm.tv/$image"
                }
            }
        return Anime(
            id = subject.id.toString(),
            title = subject.name,
            titleCn = subject.name_cn,
            coverUrl = coverUrl,
            rating = subject.rating?.score,
            ratingCount = subject.rating?.total,
            summary = subject.summary,
            airDate = subject.date?.take(7), // 取年月部分
            totalEpisodes = subject.total_episodes,
            airedEpisodes = airedEpisodes,
            tags = subject.tags.map { AnimeTag(it.name, it.count) },
            persons = persons,
            characters = characters
        )
    }

    /**
     * 将TrendingSubject映射为Anime
     * @param subject TrendingSubject数据模型
     * @return Anime数据模型
     */
    private fun mapTrendingSubjectToAnime(subject: TrendingSubject): Anime {
        return Anime(
            id = subject.id.toString(),
            title = subject.name,
            titleCn = subject.nameCN,
            coverUrl = subject.images?.large ?: subject.images?.common ?: subject.images?.medium,
            rating = subject.rating?.score,
            ratingCount = subject.rating?.total,
            summary = null
        )
    }

    /**
     * 将BangumiSubjectPerson映射为AnimePerson
     * @param subjectPerson BangumiSubjectPerson数据模型
     * @return AnimePerson数据模型
     */
    private fun mapSubjectPersonToAnimePerson(subjectPerson: BangumiSubjectPerson): AnimePerson {
        return AnimePerson(
            id = subjectPerson.person.id.toString(),
            name = subjectPerson.person.name,
            nameCn = subjectPerson.person.name_cn,
            imageUrl = subjectPerson.person.image,
            position = subjectPerson.position.name_cn ?: subjectPerson.position.name
        )
    }

    /**
     * 将BangumiSubjectCharacter映射为AnimeCharacter
     * @param subjectCharacter BangumiSubjectCharacter数据模型
     * @return AnimeCharacter数据模型
     */
    private fun mapSubjectCharacterToAnimeCharacter(subjectCharacter: BangumiSubjectCharacter): AnimeCharacter {
        return AnimeCharacter(
            id = subjectCharacter.id.toString(),
            name = subjectCharacter.name,
            nameCn = subjectCharacter.name_cn,
            imageUrl = subjectCharacter.image,
            actors = subjectCharacter.actors.map { actor ->
                AnimePerson(
                    id = actor.id.toString(),
                    name = actor.name,
                    nameCn = actor.name_cn,
                    imageUrl = actor.image,
                    position = "配音"
                )
            }
        )
    }

    /**
     * 将BangumiEpisode映射为Episode
     * @param episode BangumiEpisode数据模型
     * @return Episode数据模型
     */
    private fun mapEpisodeToEpisode(episode: BangumiEpisode): Episode {
        return Episode(
            id = episode.id.toString(),
            title = episode.name,
            titleCn = episode.name_cn,
            duration = episode.duration,
            sort = episode.sort
        )
    }
}
