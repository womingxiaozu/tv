package com.zhuiju.tv.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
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
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.zhuiju.tv.data.LxyyClubClient
import com.zhuiju.tv.data.LxyyRankingItem
import com.zhuiju.tv.data.LxyyVodDetail
import com.zhuiju.tv.data.LxyyVodItem
import kotlinx.coroutines.launch

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LxyyNativeScreen(
    onPlayStream: (title: String, streamUrl: String) -> Unit,
    onFallbackToWeb: () -> Unit,
    onExit: () -> Unit
) {
    val client = remember { LxyyClubClient() }
    val scope = rememberCoroutineScope()

    var keyword by remember { mutableStateOf("") }
    var trending by remember { mutableStateOf<List<LxyyRankingItem>>(emptyList()) }
    var searchResults by remember { mutableStateOf<List<LxyyVodItem>>(emptyList()) }
    var selectedDetail by remember { mutableStateOf<LxyyVodDetail?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    fun runSearch(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        keyword = q
        selectedDetail = null
        scope.launch {
            isLoading = true
            statusMessage = null
            val res = client.search(q)
            searchResults = res
            isLoading = false
            if (res.isEmpty()) {
                statusMessage = "未找到 \"$q\" 的直连资源，可尝试其他关键词或切换网页版"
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(onClick = {
                    if (selectedDetail != null) selectedDetail = null else onExit()
                }) {
                    Text(if (selectedDetail != null) "← 返回结果" else "← 返回首页")
                }
                Column {
                    Text(
                        text = "洛雪TV · 方案B纯原生直连",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "直连解析 mj(4K60帧) / 360zy / jl / ikun / dytt，免网页直接硬解播放",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
            }

            Button(onClick = onFallbackToWeb) {
                Text("切换网页版 (方案A)")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Search bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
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

            Button(onClick = { runSearch(keyword) }, enabled = !isLoading) {
                Text(if (isLoading) "搜索中..." else "搜索")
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
                    Button(
                        onClick = { runSearch(item.title) },
                        colors = ButtonDefaults.colors(
                            containerColor = Color(0xFF1E293B),
                            focusedContainerColor = Color(0xFF2563EB)
                        )
                    ) {
                        Text(item.title, fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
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
        } else if (statusMessage != null) {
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
                    items = searchResults,
                    key = { "${it.source}-${it.id}" },
                    contentType = { "lxyy_vod" }
                ) { vod ->
                    Card(
                        onClick = {
                            scope.launch {
                                isLoading = true
                                statusMessage = null
                                val detail = client.fetchDetail(vod.source, vod.id)
                                isLoading = false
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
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
                                    text = vod.sourceName,
                                    color = Color(0xFF38BDF8),
                                    fontSize = 11.sp,
                                    modifier = Modifier
                                        .background(Color(0x330284C7), RoundedCornerShape(4.dp))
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
    detail: LxyyVodDetail,
    onPlayEpisode: (epName: String, url: String) -> Unit
) {
    val firstGroup = detail.groups.firstOrNull() ?: return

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

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "选集直连播放（线路: ${firstGroup.group} · 共 ${firstGroup.episodes.size} 集）",
            color = Color(0xFF4ADE80),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(6),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(firstGroup.episodes) { ep ->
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
