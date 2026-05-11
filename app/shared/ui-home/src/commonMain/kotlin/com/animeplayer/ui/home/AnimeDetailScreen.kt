package com.animeplayer.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.StarHalf
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.animeplayer.bangumi.models.Anime
import com.animeplayer.bangumi.models.AnimeCharacter
import com.animeplayer.bangumi.models.AnimePerson
import com.animeplayer.bangumi.models.Episode
import com.animeplayer.ui.foundation.AsyncImage

/**
 * 动漫详情页面
 * 参考 animeko 的布局风格
 *
 * @param anime 动漫信息
 * @param episodes 剧集列表
 * @param isFavorite 是否已收藏
 * @param isLoading 是否正在加载
 * @param errorMessage 错误信息
 * @param onEpisodeClick 点击剧集回调
 * @param onFavoriteClick 点击收藏按钮回调
 * @param onBack 返回按钮回调
 * @param onHome 返回首页按钮回调
 * @param modifier 修饰符
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnimeDetailScreen(
    anime: Anime,
    episodes: List<Episode>,
    isFavorite: Boolean,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onEpisodeClick: (Episode) -> Unit,
    onFavoriteClick: () -> Unit,
    onBack: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    Row {
                        // 返回上一页按钮
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回"
                            )
                        }
                        // 返回首页按钮
                        IconButton(onClick = onHome) {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "首页"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        modifier = modifier
    ) { padding ->
        when {
            isLoading -> {
                // 加载中状态
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            errorMessage != null -> {
                // 错误状态
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            else -> {
                // 正常内容
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 封面和基本信息（参考 animeko 布局）
                    item {
                        AnimeDetailHeader(
                            anime = anime,
                            isFavorite = isFavorite,
                            onFavoriteClick = onFavoriteClick
                        )
                    }

                    // 剧集列表标题（放在简介上面）
                    if (episodes.isNotEmpty()) {
                        item {
                            Text(
                                text = "剧集列表",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }

                    // 剧集列表（横向排列）
                    if (episodes.isNotEmpty()) {
                        item {
                            EpisodeGrid(
                                episodes = episodes,
                                onEpisodeClick = onEpisodeClick
                            )
                        }
                    }

                    // 简介
                    anime.summary?.let { summary ->
                        if (summary.isNotBlank()) {
                            item {
                                AnimeSummary(summary = summary)
                            }
                        }
                    }

                    // 角色列表
                    if (anime.characters.isNotEmpty()) {
                        item {
                            PersonSection(
                                title = "角色",
                                persons = anime.characters.flatMap { character ->
                                    character.actors.map { actor ->
                                        PersonDisplayInfo(
                                            id = character.id,
                                            name = character.nameCn ?: character.name,
                                            imageUrl = character.imageUrl,
                                            relation = "配音",
                                            actorName = actor.nameCn ?: actor.name
                                        )
                                    }
                                }.ifEmpty {
                                    anime.characters.map { character ->
                                        PersonDisplayInfo(
                                            id = character.id,
                                            name = character.nameCn ?: character.name,
                                            imageUrl = character.imageUrl,
                                            relation = ""
                                        )
                                    }
                                }
                            )
                        }
                    }

                    // 制作人员列表
                    if (anime.persons.isNotEmpty()) {
                        item {
                            PersonSection(
                                title = "制作人员",
                                persons = anime.persons.map { person ->
                                    PersonDisplayInfo(
                                        id = person.id,
                                        name = person.nameCn ?: person.name,
                                        imageUrl = person.imageUrl,
                                        relation = person.position
                                    )
                                }
                            )
                        }
                    }

                    // 底部间距
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

/**
 * 人员显示信息
 */
private data class PersonDisplayInfo(
    val id: String,
    val name: String,
    val imageUrl: String?,
    val relation: String,
    val actorName: String? = null
)

/**
 * 动漫详情头部组件
 * 参考 animeko 的布局：封面在左侧，标题、评分在右侧
 *
 * @param anime 动漫数据
 * @param isFavorite 是否已收藏
 * @param onFavoriteClick 收藏按钮回调
 * @param modifier 修饰符
 */
@Composable
private fun AnimeDetailHeader(
    anime: Anime,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        // 封面和标题行
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            verticalAlignment = Alignment.Top
        ) {
            // 封面图片（左侧）
            val imageWidth = 140.dp
            anime.coverUrl?.let { url ->
                Box(
                    modifier = Modifier
                        .width(imageWidth)
                        .height(imageWidth * 1.4f)
                        .clip(MaterialTheme.shapes.medium)
                ) {
                    AsyncImage(
                        model = url,
                        contentDescription = anime.titleCn ?: anime.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            // 标题和评分（右侧）
            Column(
                modifier = Modifier
                    .weight(1f, fill = true)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 标题：优先中文标题，为空则用原标题，都为空显示占位文本
                val displayTitle = anime.titleCn?.takeIf { it.isNotBlank() }
                    ?: anime.title.takeIf { it.isNotBlank() }
                    ?: "未知标题"
                // 副标题：中文标题有效且与原标题不同时，显示原标题作为副标题
                val showSubtitle = anime.titleCn?.isNotBlank() == true
                    && anime.title.isNotBlank()
                    && anime.title != anime.titleCn
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (showSubtitle) {
                        Text(
                            text = anime.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 放送时间和更新进度
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    anime.airDate?.let { date ->
                        Text(
                            text = formatAirDate(date),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // 更新进度信息
                    val total = anime.totalEpisodes
                    val aired = anime.airedEpisodes
                    val progressText = when {
                        total != null && total > 0 && aired != null && aired > 0 -> "更新至${aired}集 / 共${total}集"
                        total != null && total > 0 -> "共${total}集"
                        aired != null && aired > 0 -> "更新至${aired}集"
                        else -> null
                    }
                    if (progressText != null) {
                        Text(
                            text = progressText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // 收藏按钮和评分
                Column(
                    modifier = Modifier.align(Alignment.Start),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 收藏按钮（放在评分上面）
                    Button(
                        onClick = onFavoriteClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFavorite) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isFavorite) "取消收藏" else "收藏",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = if (isFavorite) "已收藏" else "收藏")
                    }

                    // 评分（五角星 + 评分数字 + 评分人数）
                    anime.rating?.let { rating ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 评分数字
                            Text(
                                text = String.format("%.1f", rating),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // 五角星（5个）
FiveRatingStars(
    score = rating.toInt(), // 评分已经是 0-10 范围
    color = MaterialTheme.colorScheme.primary
)

                            // 评分人数
                            anime.ratingCount?.let { count ->
                                Text(
                                    text = "${count}人评分",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 标签列表
        if (anime.tags.isNotEmpty()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                anime.tags.take(8).forEach { tag ->
                    AssistChip(
                        onClick = { },
                        label = {
                            Text(
                                text = "${tag.name} ${tag.count}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }
        }
    }
}

/**
 * 格式化放送日期
 * @param date 日期字符串，格式如 "2026-04"
 * @return 格式化后的日期，如 "2026年4月"
 */
private fun formatAirDate(date: String): String {
    return try {
        val parts = date.split("-")
        if (parts.size >= 2) {
            val year = parts[0]
            val month = parts[1].toIntOrNull() ?: return date
            "${year}年${month}月"
        } else {
            date
        }
    } catch (e: Exception) {
        date
    }
}

/**
 * 动漫简介组件
 *
 * @param summary 简介内容
 * @param modifier 修饰符
 */
@Composable
private fun AnimeSummary(
    summary: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = "简介",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 人员列表组件
 *
 * @param title 标题
 * @param persons 人员列表
 * @param modifier 修饰符
 */
@Composable
private fun PersonSection(
    title: String,
    persons: List<PersonDisplayInfo>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            maxItemsInEachRow = 2
        ) {
            persons.forEach { person ->
                PersonCard(
                    person = person,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * 人员卡片组件
 *
 * @param person 人员信息
 * @param modifier 修饰符
 */
@Composable
private fun PersonCard(
    person: PersonDisplayInfo,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 头像
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
        ) {
            if (person.imageUrl != null) {
                AsyncImage(
                    model = person.imageUrl,
                    contentDescription = person.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                // 默认头像
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = person.name.take(1),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        // 信息
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = person.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (person.relation.isNotBlank()) {
                Text(
                    text = if (person.actorName != null) {
                        "${person.relation} · ${person.actorName}"
                    } else {
                        person.relation
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 剧集网格组件（横向排列）
 * 只显示有名字的剧集
 *
 * @param episodes 剧集列表
 * @param onEpisodeClick 点击剧集回调
 * @param modifier 修饰符
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EpisodeGrid(
    episodes: List<Episode>,
    onEpisodeClick: (Episode) -> Unit,
    modifier: Modifier = Modifier
) {
    // 只显示有名字的剧集
    val validEpisodes = episodes.filter { episode ->
        val title = episode.titleCn ?: episode.title
        title.isNotBlank()
    }

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 2
    ) {
        validEpisodes.forEach { episode ->
            EpisodeChip(
                episode = episode,
                onClick = { onEpisodeClick(episode) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * 剧集芯片组件（横向排列的单个剧集）
 * 序号和名字显示在一行
 *
 * @param episode 剧集数据
 * @param onClick 点击回调
 * @param modifier 修饰符
 */
@Composable
private fun EpisodeChip(
    episode: Episode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        onClick = onClick,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .width(260.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 剧集序号
            Text(
                text = "${episode.sort}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            // 剧集标题（最多显示15个字，超过显示省略号）
            val title = episode.titleCn ?: episode.title
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * 五星评分组件
 * 参考 animeko 的实现
 *
 * @param score 评分，范围 0-10
 * @param starSize 星星大小
 * @param color 星星颜色
 * @param modifier 修饰符
 */
@Composable
private fun FiveRatingStars(
    score: Int, // 范围 0-10
    starSize: Dp = 20.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    // 空星使用主题色的半透明效果
    val emptyStarColor = color.copy(alpha = 0.3f)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy((-1).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = when {
                score >= 2 -> Icons.Rounded.Star
                score == 1 -> Icons.AutoMirrored.Rounded.StarHalf
                else -> Icons.Rounded.StarOutline
            },
            contentDescription = null,
            tint = if (score >= 1) color else emptyStarColor,
            modifier = Modifier.size(starSize)
        )
        Icon(
            imageVector = when {
                score >= 4 -> Icons.Rounded.Star
                score == 3 -> Icons.AutoMirrored.Rounded.StarHalf
                else -> Icons.Rounded.StarOutline
            },
            contentDescription = null,
            tint = if (score >= 3) color else emptyStarColor,
            modifier = Modifier.size(starSize)
        )
        Icon(
            imageVector = when {
                score >= 6 -> Icons.Rounded.Star
                score == 5 -> Icons.AutoMirrored.Rounded.StarHalf
                else -> Icons.Rounded.StarOutline
            },
            contentDescription = null,
            tint = if (score >= 5) color else emptyStarColor,
            modifier = Modifier.size(starSize)
        )
        Icon(
            imageVector = when {
                score >= 8 -> Icons.Rounded.Star
                score == 7 -> Icons.AutoMirrored.Rounded.StarHalf
                else -> Icons.Rounded.StarOutline
            },
            contentDescription = null,
            tint = if (score >= 7) color else emptyStarColor,
            modifier = Modifier.size(starSize)
        )
        Icon(
            imageVector = when {
                score >= 10 -> Icons.Rounded.Star
                score == 9 -> Icons.AutoMirrored.Rounded.StarHalf
                else -> Icons.Rounded.StarOutline
            },
            contentDescription = null,
            tint = if (score >= 9) color else emptyStarColor,
            modifier = Modifier.size(starSize)
        )
    }
}
