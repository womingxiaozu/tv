package com.zhuiju.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhuiju.tv.data.BufferProfile
import com.zhuiju.tv.data.TvSettingsStore
import com.zhuiju.tv.data.UserAgentPreset
import com.zhuiju.tv.ui.meow.AppColors
import com.zhuiju.tv.ui.meow.AppShapes
import com.zhuiju.tv.ui.meow.TvButton

@Composable
fun SettingsScreen(
    onLightweightUiChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val store = remember { TvSettingsStore(context) }

    var uaPreset by remember { mutableStateOf(store.getUserAgentPreset()) }
    var bufferProfile by remember { mutableStateOf(store.getBufferProfile()) }
    var lightweightUi by remember { mutableStateOf(store.isLightweightUi()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(horizontal = 40.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "电视端设置",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        // UA setting
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppShapes.Panel)
                .background(AppColors.Surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "网络请求 User-Agent (UA)",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "当前 UA: ${uaPreset.value}",
                color = Color(0xFF94A3B8),
                fontSize = 12.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                UserAgentPreset.entries.forEach { preset ->
                    val prefix = if (preset == uaPreset) "✓ " else ""
                    TvButton(
                        text = "$prefix${preset.label}",
                        onClick = {
                            uaPreset = preset
                            store.setUserAgentPreset(preset)
                        }
                    )
                }
            }
        }

        // Buffer profile setting
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppShapes.Panel)
                .background(AppColors.Surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Media3 播放器缓冲策略",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BufferProfile.entries.forEach { profile ->
                    val prefix = if (profile == bufferProfile) "✓ " else ""
                    TvButton(
                        text = "$prefix${profile.label}",
                        onClick = {
                            bufferProfile = profile
                            store.setBufferProfile(profile)
                        }
                    )
                }
            }
        }

        // Lightweight UI toggle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppShapes.Panel)
                .background(AppColors.Surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "性能与动画",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            TvButton(
                text = if (lightweightUi) "轻量模式: 已开启（关闭过渡动画）" else "轻量模式: 已关闭（TCL 85Q10L 推荐关闭）",
                onClick = {
                    val next = !lightweightUi
                    lightweightUi = next
                    store.setLightweightUi(next)
                    onLightweightUiChanged(next)
                }
            )
        }
    }
}
