package com.zhuiju.tv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.Border
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.zhuiju.tv.data.OnlineVideoSite

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onRefresh: () -> Unit,
    onOpenAggregatedSearch: () -> Unit,
    onSelectFilter: (SiteFilter) -> Unit,
    onSelectSite: (OnlineVideoSite) -> Unit,
    onToggleFavorite: (OnlineVideoSite) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F1419))
            .padding(horizontal = 36.dp, vertical = 22.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "追剧 TV · 在线影视",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "共 ${uiState.visibleSites.size} 个站点 · 长按卡片可收藏 · 上次同步: ${uiState.lastSyncText}",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onOpenAggregatedSearch,
                    colors = ButtonDefaults.colors(
                        containerColor = Color(0xFF2563EB),
                        focusedContainerColor = Color(0xFF3B82F6)
                    )
                ) {
                    Text("🔍 聚合直连搜片")
                }
                Button(onClick = onRefresh, enabled = !uiState.isLoading) {
                    Text(if (uiState.isLoading) "同步中..." else "手动刷新")
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SiteFilter.entries.forEach { filter ->
                val isSelected = uiState.activeFilter == filter
                Button(
                    onClick = { onSelectFilter(filter) },
                    colors = ButtonDefaults.colors(
                        containerColor = if (isSelected) Color(0xFF2563EB) else Color(0xFF1E293B),
                        contentColor = Color.White,
                        focusedContainerColor = Color(0xFF3B82F6)
                    )
                ) {
                    Text(filter.label, fontSize = 13.sp)
                }
            }
        }

        if (uiState.errorMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = uiState.errorMessage,
                color = Color(0xFFFBBF24),
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (uiState.isLoading && uiState.visibleSites.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF38BDF8))
            }
        } else if (uiState.visibleSites.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val emptyTip = when (uiState.activeFilter) {
                    SiteFilter.FAVORITES -> "暂无收藏站点，在卡片上长按确认键即可收藏"
                    SiteFilter.RECENT -> "暂无最近访问记录"
                    else -> "暂无站点数据，请点击右上角「手动刷新」"
                }
                Text(
                    text = emptyTip,
                    color = Color(0xFF94A3B8),
                    fontSize = 16.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = uiState.visibleSites,
                    key = { it.id },
                    contentType = { "site_card" }
                ) { site ->
                    SiteCard(
                        site = site,
                        isFavorite = site.id in uiState.favoriteIds,
                        onClick = { onSelectSite(site) },
                        onLongClick = { onToggleFavorite(site) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SiteCard(
    site: OnlineVideoSite,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val (statusLabel, statusColor) = when (site.status) {
        "reachable" -> "● 可访问" to Color(0xFF34D399)
        "restricted" -> "● 访问受限" to Color(0xFFFBBF24)
        "unreachable" -> "● 无法访问" to Color(0xFFF87171)
        else -> "● 未检测" to Color(0xFF94A3B8)
    }

    val isNativeSupported = site.url.contains("tv.lxyy.club", ignoreCase = true) ||
        site.url.contains("kanmovie.com", ignoreCase = true)

    Card(
        onClick = onClick,
        onLongClick = onLongClick,
        colors = CardDefaults.colors(
            containerColor = if (isNativeSupported) Color(0xFF172554) else Color(0xFF1E293B),
            focusedContainerColor = Color(0xFF2563EB)
        ),
        border = CardDefaults.border(
            border = if (isNativeSupported) Border(BorderStroke(1.5.dp, Color(0xFF38BDF8))) else Border.None,
            focusedBorder = Border(BorderStroke(2.5.dp, Color(0xFF7DD3FC)))
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(144.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isFavorite) "♥ ${site.name}" else site.name,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "★${site.stars}",
                    color = Color(0xFFFACC15),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Text(
                text = site.summary.ifBlank { site.url },
                color = Color(0xFFCBD5E1),
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (isNativeSupported) {
                        Text(
                            text = "原生直连",
                            color = Color(0xFF7DD3FC),
                            fontSize = 10.sp,
                            modifier = Modifier
                                .background(Color(0x440284C7), RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    if (site.needsProxy) {
                        Text(
                            text = "需梯子",
                            color = Color(0xFFFDA4AF),
                            fontSize = 10.sp,
                            modifier = Modifier
                                .background(Color(0x44BE123C), RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                if (site.responseMs != null) {
                    Text(
                        text = "${site.responseMs}ms",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
