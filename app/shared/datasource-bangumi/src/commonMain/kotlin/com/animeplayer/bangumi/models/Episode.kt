package com.animeplayer.bangumi.models

import kotlinx.serialization.Serializable

/**
 * 剧集数据模型
 * @param id 剧集ID
 * @param title 剧集标题
 * @param titleCn 中文标题（可选）
 * @param duration 时长（可选）
 * @param sort 排序号
 */
@Serializable
data class Episode(
    val id: String,
    val title: String,
    val titleCn: String? = null,
    val duration: String? = null,
    val sort: Int
)
