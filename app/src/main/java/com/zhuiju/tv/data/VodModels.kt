package com.zhuiju.tv.data

import kotlinx.serialization.Serializable

enum class VodProvider(val displayName: String) {
    LXYY("洛雪TV"),
    KANMOVIE("西瓜影视")
}

@Serializable
data class LxyyEpisodeGroup(
    val group: String = "",
    val episodes: List<LxyyEpisode> = emptyList()
)

@Serializable
data class LxyyEpisode(
    val name: String = "",
    val url: String = ""
)

data class UnifiedVodItem(
    val id: String,
    val name: String,
    val provider: VodProvider,
    val source: String,
    val sourceName: String,
    val remarks: String,
    val type: String
) {
    val uniqueKey: String get() = "${provider.name}-$source-$id"
}

data class UnifiedVodDetail(
    val name: String,
    val actor: String,
    val area: String,
    val content: String,
    val groups: List<LxyyEpisodeGroup>
)
