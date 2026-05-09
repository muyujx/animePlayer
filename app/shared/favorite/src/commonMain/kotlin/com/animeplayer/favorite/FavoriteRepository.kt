package com.animeplayer.favorite

import com.animeplayer.favorite.models.FavoriteAnime
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * 收藏数据访问层
 * 提供收藏的增删查功能，使用JSON文件存储
 */
class FavoriteRepository {
    private val favorites = mutableListOf<FavoriteAnime>()
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * 添加收藏
     * @param anime 要收藏的动漫
     */
    suspend fun addFavorite(anime: FavoriteAnime) = mutex.withLock {
        if (favorites.none { it.id == anime.id }) {
            favorites.add(anime)
            saveToFile()
        }
    }

    /**
     * 删除收藏
     * @param animeId 要取消收藏的动漫ID
     */
    suspend fun removeFavorite(animeId: String) = mutex.withLock {
        favorites.removeAll { it.id == animeId }
        saveToFile()
    }

    /**
     * 获取收藏列表
     * @return 收藏的动漫列表
     */
    suspend fun getFavorites(): List<FavoriteAnime> = mutex.withLock {
        return@withLock favorites.toList()
    }

    /**
     * 检查是否已收藏
     * @param animeId 动漫ID
     * @return 是否已收藏
     */
    suspend fun isFavorite(animeId: String): Boolean = mutex.withLock {
        return@withLock favorites.any { it.id == animeId }
    }

    /**
     * 从文件加载收藏数据
     */
    suspend fun loadFromFile() = mutex.withLock {
        try {
            val content = readFileContent()
            if (content.isNotBlank()) {
                val loaded = json.decodeFromString<List<FavoriteAnime>>(content)
                favorites.clear()
                favorites.addAll(loaded)
            }
        } catch (e: Exception) {
            // 忽略加载错误，使用空列表
        }
    }

    /**
     * 保存到文件
     */
    private suspend fun saveToFile() {
        try {
            val content = json.encodeToString(favorites.toList())
            writeFileContent(content)
        } catch (e: Exception) {
            // 忽略保存错误
        }
    }

    /**
     * 平台特定的文件读取方法
     * 需要由各平台实现
     */
    private suspend fun readFileContent(): String {
        // 需要平台特定实现
        return ""
    }

    /**
     * 平台特定的文件写入方法
     * 需要由各平台实现
     */
    private suspend fun writeFileContent(content: String) {
        // 需要平台特定实现
    }
}
