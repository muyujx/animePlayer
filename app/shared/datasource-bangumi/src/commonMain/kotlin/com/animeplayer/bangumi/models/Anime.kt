package com.animeplayer.bangumi.models

import kotlinx.serialization.Serializable

/**
 * 动漫数据模型
 * @param id 动漫ID
 * @param title 动漫标题
 * @param titleCn 中文标题（可选）
 * @param coverUrl 封面图片URL（可选）
 * @param rating 评分（可选）
 * @param ratingCount 评分人数（可选）
 * @param summary 简介（可选）
 * @param airDate 放送日期，格式如 "2026-04"（可选）
 * @param totalEpisodes 总集数（可选）
 * @param airedEpisodes 已放送集数（可选）
 * @param tags 标签列表（可选）
 * @param persons 制作人员列表（可选）
 * @param characters 角色列表（可选）
 */
@Serializable
data class Anime(
    val id: String,
    val title: String,
    val titleCn: String? = null,
    val coverUrl: String? = null,
    val rating: Double? = null,
    val ratingCount: Int? = null,
    val summary: String? = null,
    val airDate: String? = null,
    val totalEpisodes: Int? = null,
    val airedEpisodes: Int? = null,
    val tags: List<AnimeTag> = emptyList(),
    val persons: List<AnimePerson> = emptyList(),
    val characters: List<AnimeCharacter> = emptyList()
)

/**
 * 动漫标签
 * @param name 标签名称
 * @param count 标签数量
 */
@Serializable
data class AnimeTag(
    val name: String,
    val count: Int = 0
)

/**
 * 制作人员
 * @param id 人员ID
 * @param name 人员名称
 * @param nameCn 中文名称（可选）
 * @param imageUrl 头像URL（可选）
 * @param position 职位
 */
@Serializable
data class AnimePerson(
    val id: String,
    val name: String,
    val nameCn: String? = null,
    val imageUrl: String? = null,
    val position: String
)

/**
 * 角色信息
 * @param id 角色ID
 * @param name 角色名称
 * @param nameCn 中文名称（可选）
 * @param imageUrl 头像URL（可选）
 * @param actors 配音演员列表
 */
@Serializable
data class AnimeCharacter(
    val id: String,
    val name: String,
    val nameCn: String? = null,
    val imageUrl: String? = null,
    val actors: List<AnimePerson> = emptyList()
)
