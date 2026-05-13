package com.animeplayer.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animeplayer.bangumi.BangumiHttpClient
import com.animeplayer.ui.foundation.AsyncImage
import com.animeplayer.utils.logging.Logger
import io.ktor.client.request.*
import io.ktor.client.statement.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup

/**
 * 排行数据模型
 * @param rank 排名
 * @param subjectId 动漫ID
 * @param title 标题
 * @param titleCn 中文标题
 * @param coverUrl 封面URL
 * @param info 信息（集数、日期等）
 * @param rating 评分
 * @param ratingCount 评分人数
 */
data class RankItem(
    val rank: Int,
    val subjectId: String,
    val title: String,
    val titleCn: String? = null,
    val coverUrl: String? = null,
    val info: String? = null,
    val rating: Double? = null,
    val ratingCount: Int? = null
)

/**
 * 从 HTML 解析排行数据
 * @param html HTML内容
 * @return 排行数据列表
 */
fun parseRankHtml(html: String): List<RankItem> {
    val doc = Jsoup.parse(html)
    val items = doc.select("li.item")
    
    return items.mapNotNull { item ->
        try {
            // 获取排名
            val rankElement = item.selectFirst("span.rank")
            val rank = rankElement?.text()?.replace("Rank ", "")?.trim()?.toIntOrNull() ?: return@mapNotNull null
            
            // 获取动漫ID
            val linkElement = item.selectFirst("a[href^=/subject/]")
            val href = linkElement?.attr("href") ?: return@mapNotNull null
            val subjectId = href.removePrefix("/subject/")
            
            // 获取标题
            val titleElement = item.selectFirst("h3 a")
            val title = titleElement?.text() ?: return@mapNotNull null
            val titleCnElement = item.selectFirst("h3 small.grey")
            val titleCn = titleCnElement?.text()
            
            // 获取封面
            val imgElement = item.selectFirst("img.cover")
            var coverUrl = imgElement?.attr("src")
            // 确保使用 HTTPS
            if (coverUrl != null && coverUrl.startsWith("//")) {
                coverUrl = "https:$coverUrl"
            }
            
            // 获取信息
            val infoElement = item.selectFirst("p.info")
            val info = infoElement?.text()?.trim()
            
            // 获取评分
            val ratingElement = item.selectFirst("small.fade")
            val rating = ratingElement?.text()?.toDoubleOrNull()
            
            // 获取评分人数
            val ratingCountElement = item.selectFirst("span.tip_j")
            val ratingCountText = ratingCountElement?.text()
            val ratingCount = ratingCountText?.replace(Regex("[^0-9]"), "")?.toIntOrNull()
            
            RankItem(
                rank = rank,
                subjectId = subjectId,
                title = title,
                titleCn = titleCn,
                coverUrl = coverUrl,
                info = info,
                rating = rating,
                ratingCount = ratingCount
            )
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * 获取排行数据
 * @param page 页码
 * @return 排行数据列表
 */
suspend fun fetchRankData(page: Int = 1): List<RankItem> = withContext(Dispatchers.IO) {
    try {
        val url = if (page == 1) {
            "https://bgm.tv/anime/browser?sort=rank"
        } else {
            "https://bgm.tv/anime/browser?sort=rank&page=$page"
        }
        
        val client = BangumiHttpClient.create()
        val response: HttpResponse = client.get(url)
        val html = response.bodyAsText()
        client.close()
        
        parseRankHtml(html)
    } catch (e: Exception) {
        Logger.error("RankList", "获取排行数据失败: ${e.message}", e)
        emptyList()
    }
}

/**
 * 排行列表页面
 * @param onAnimeClick 点击动漫回调，传递动漫ID和封面URL
 * @param modifier 修饰符
 */
@Composable
fun RankListScreen(
    onAnimeClick: (animeId: String, coverUrl: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var rankItems by remember { mutableStateOf<List<RankItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var currentPage by remember { mutableIntStateOf(1) }
    
    // 加载数据
    LaunchedEffect(currentPage) {
        isLoading = true
        errorMessage = null
        try {
            val items = fetchRankData(currentPage)
            rankItems = items
        } catch (e: Exception) {
            errorMessage = "加载失败: ${e.message}"
        } finally {
            isLoading = false
        }
    }
    
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator()
        } else if (errorMessage != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = errorMessage ?: "未知错误",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = {
                    currentPage = currentPage // 触发重新加载
                }) {
                    Text("重试")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(rankItems) { item ->
                    RankItemCard(
                        item = item,
                        onClick = { onAnimeClick(item.subjectId, item.coverUrl) }
                    )
                }
                
                // 分页控制
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentPage > 1) {
                            OutlinedButton(onClick = { currentPage-- }) {
                                Text("上一页")
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "第 $currentPage 页",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        OutlinedButton(onClick = { currentPage++ }) {
                            Text("下一页")
                        }
                    }
                }
            }
        }
    }
}

/**
 * 排行项卡片组件
 * @param item 排行数据
 * @param onClick 点击回调
 * @param modifier 修饰符
 */
@Composable
private fun RankItemCard(
    item: RankItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth(),
        onClick = onClick,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // 封面图（左侧，放大）
                item.coverUrl?.let { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = item.titleCn ?: item.title,
                        modifier = Modifier
                            .size(100.dp, 133.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                
                // 右侧信息
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    // 标题
                    Text(
                        text = item.titleCn ?: item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    // 日文标题（如果有中文标题）
                    if (item.titleCn != null && item.title != item.titleCn) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    // 信息
                    item.info?.let { info ->
                        Text(
                            text = info,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    // 评分
                    if (item.rating != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "★ ${item.rating}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            item.ratingCount?.let { count ->
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "($count 人评分)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            
            // 排名数字（右上角）
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        when (item.rank) {
                            1 -> Color(0xFFFFD700) // 金色
                            2 -> Color(0xFFC0C0C0) // 银色
                            3 -> Color(0xFFCD7F32) // 铜色
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${item.rank}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = when (item.rank) {
                        1, 2, 3 -> Color.Black
                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }
        }
    }
}
