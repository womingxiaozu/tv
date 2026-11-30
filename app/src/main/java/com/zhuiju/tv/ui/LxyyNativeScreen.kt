package com.zhuiju.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.zhuiju.tv.data.AggregatedVodClient
import com.zhuiju.tv.data.LxyyRankingItem
import com.zhuiju.tv.data.UnifiedVodDetail
import com.zhuiju.tv.data.UnifiedVodItem
import com.zhuiju.tv.data.VodProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LxyyNativeScreen(
    onPlayStream: (title: String, streamUrl: String) -> Unit,
    onExit: () -> Unit
) {
    val client = remember { AggregatedVodClient() }
    val scope = rememberCoroutineScope()

    var keyword by remember { mutableStateOf("") }
    var trending by remember { mutableStateOf<List<LxyyRankingItem>>(emptyList()) }
    val searchResults = remember { mutableStateListOf<UnifiedVodItem>() }
    var providerFilter by remember { mutableStateOf<VodProvider?>(null) }
    var selectedDetail by remember { mutableStateOf<UnifiedVodDetail?>(null) }
    var isSearching by remember { mutableStateOf(false) }
    var isDetailLoading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var activeSearchJob by remember { mutableStateOf<Job?>(null) }

    val filteredResults = remember(searchResults.size, providerFilter) {
        if (providerFilter == null) searchResults.toList()
        else searchResults.filter { it.provider == providerFilter }
    }

    fun runSearch(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        keyword = q
        selectedDetail = null
        activeSearchJob?.cancel()
        searchResults.clear()
        statusMessage = null

        activeSearchJob = scope.launch {
            isSearching = true
            try {
                val seenKeys = HashSet<String>()
                client.searchStream(q).collect { batch ->
                    for (item in batch) {
                        if (seenKeys.add(item.uniqueKey)) {
                            searchResults.add(item)
                        }
                    }
                }
                if (searchResults.isEmpty()) {
                    statusMessage = "未找到 \"$q\" 的直连资源，可尝试更换关键词"
                }
            } finally {
                isSearching = false
            }
        }
    }

    LaunchedEffect(Unit) {
        trending = client.fetchTrending()
        if (trending.isNotEmpty() && searchResults.isEmpty()) {
            runSearch(trending.first().title)
        }
    }

    BackHandler {
        if (selectedDetail != null) {
            selectedDetail = null
        } else {
            activeSearchJob?.cancel()
            onExit()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F1419))
            .padding(horizontal = 36.dp, vertical = 22.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Button(onClick = {
                    if (selectedDetail != null) {
                        selectedDetail = null
                    } else {
                        activeSearchJob?.cancel()
                        onExit()
                    }
                }) {
                    Text(if (selectedDetail != null) "← 返回结果" else "← 返回首页")
                }
                Column {
                    Text(
                        text = "跨站聚合直连 · 洛雪TV + 西瓜影视",
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "同时并发搜索 洛雪(mj/360zy/jl/ik/dytt) 与 西瓜影视，先到先显",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
            }

            if (isSearching || isDetailLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFF38BDF8),
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isDetailLoading) "解析剧集中..." else "搜索中 (${searchResults.size})",
                        color = Color(0xFF38BDF8),
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Search bar + provider filter
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = keyword,
                onValueChange = { keyword = it },
                placeholder = { androidx.compose.material3.Text("输入片名搜索（或点击下方热榜直接搜）") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { runSearch(keyword) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color(0xFF38BDF8),
                    unfocusedBorderColor = Color(0xFF334155),
                    focusedContainerColor = Color(0xFF1E293B),
                    unfocusedContainerColor = Color(0xFF1E293B)
                ),
                modifier = Modifier.weight(1f)
            )

            Button(onClick = { runSearch(keyword) }) {
                Text("搜索")
            }

            listOf<Pair<String, VodProvider?>>(
                "全部" to null,
                "洛雪TV" to VodProvider.LXYY,
                "西瓜影视" to VodProvider.KANMOVIE
            ).forEach { (label, target) ->
                val selected = providerFilter == target
                Button(
                    onClick = { providerFilter = target },
                    colors = ButtonDefaults.colors(
                        containerColor = if (selected) Color(0xFF2563EB) else Color(0xFF1E293B),
                        focusedContainerColor = Color(0xFF3B82F6)
                    )
                ) {
                    Text(label, fontSize = 12.sp)
                }
            }
        }

        // Trending quick picks
        if (trending.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("今日热榜:", color = Color(0xFF94A3B8), fontSize = 13.sp)
                trending.forEach { item ->
                    val isCurrent = item.title == keyword
                    Button(
                        onClick = { runSearch(item.title) },
                        colors = ButtonDefaults.colors(
                            containerColor = if (isCurrent) Color(0xFF2563EB) else Color(0xFF1E293B),
                            focusedContainerColor = Color(0xFF3B82F6)
                        )
                    ) {
                        Text(item.title, fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isDetailLoading || (isSearching && searchResults.isEmpty())) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF38BDF8))
            }
        } else if (selectedDetail != null) {
            val detail = selectedDetail!!
            DetailEpisodesPanel(
                detail = detail,
                onPlayEpisode = { epName, url ->
                    onPlayStream("${detail.name} · $epName", url)
                }
            )
        } else if (statusMessage != null && filteredResults.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = statusMessage!!, color = Color(0xFFFBBF24), fontSize = 15.sp)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = filteredResults,
                    key = { it.uniqueKey },
                    contentType = { "aggregated_vod" }
                ) { vod ->
                    val isLxyy = vod.provider == VodProvider.LXYY
                    val tagText = "${vod.provider.displayName} · ${vod.sourceName}"
                    val tagColor = if (isLxyy) Color(0xFF38BDF8) else Color(0xFFF472B6)
                    val tagBg = if (isLxyy) Color(0x330284C7) else Color(0x33DB2777)

                    Card(
                        onClick = {
                            scope.launch {
                                isDetailLoading = true
                                statusMessage = null
                                val detail = client.fetchDetail(vod)
                                isDetailLoading = false
                                if (detail != null && detail.groups.isNotEmpty()) {
                                    selectedDetail = detail
                                } else {
                                    statusMessage = "该片源暂无可直连播放的剧集，请换一个片源"
                                }
                            }
                        },
                        colors = CardDefaults.colors(
                            containerColor = Color(0xFF1E293B),
                            focusedContainerColor = Color(0xFF2563EB)
                        ),
                        border = CardDefaults.border(
                            focusedBorder = Border(BorderStroke(2.dp, Color(0xFF7DD3FC)))
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(128.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = vod.name,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tagText,
                                    color = tagColor,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .background(tagBg, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                Text(
                                    text = vod.remarks.ifBlank { vod.type },
                                    color = Color(0xFF34D399),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun DetailEpisodesPanel(
    detail: UnifiedVodDetail,
    onPlayEpisode: (epName: String, url: String) -> Unit
) {
    var selectedGroupIndex by remember(detail) { mutableIntStateOf(0) }
    val activeGroup = detail.groups.getOrNull(selectedGroupIndex) ?: return

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = detail.name,
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (detail.actor.isNotBlank()) {
            Text(
                text = "主演: ${detail.actor}",
                color = Color(0xFF94A3B8),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        if (detail.content.isNotBlank()) {
            Text(
                text = detail.content,
                color = Color(0xFFCBD5E1),
                fontSize = 13.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "线路 (${activeGroup.episodes.size} 集):",
                color = Color(0xFF4ADE80),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            detail.groups.forEachIndexed { idx, group ->
                val selected = idx == selectedGroupIndex
                Button(
                    onClick = { selectedGroupIndex = idx },
                    colors = ButtonDefaults.colors(
                        containerColor = if (selected) Color(0xFF2563EB) else Color(0xFF1E293B),
                        focusedContainerColor = Color(0xFF3B82F6)
                    )
                ) {
                    Text(group.group.ifBlank { "线路 ${idx + 1}" }, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(6),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = activeGroup.episodes,
                key = { "${selectedGroupIndex}-${it.name}-${it.url}" }
            ) { ep ->
                Button(
                    onClick = { onPlayEpisode(ep.name, ep.url) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ep.name.ifBlank { "播放" },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
