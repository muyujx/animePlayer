package com.animeplayer.bangumi.models

import kotlinx.serialization.Serializable

/**
 * 动漫数据模型
 * @param id 动漫ID
 * @param title 动漫标题
 * @param titleCn 中文标题（可选）
 * @param coverUrl 封面图片URL（可选）
 * @param rating 评分（可选）
 * @param summary 简介（可选）
 */
@Serializable
data class Anime(
    val id: String,
    val title: String,
    val titleCn: String? = null,
    val coverUrl: String? = null,
    val rating: Double? = null,
    val summary: String? = null
)
