package com.zhuiju.tv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Serializable
data class LxyyRankingResponse(
    val available: Boolean = false,
    val items: List<LxyyRankingItem> = emptyList()
)

@Serializable
data class LxyyRankingItem(
    val title: String = "",
    val mediaType: String = "",
    val people: Int = 0
)

@Serializable
data class LxyySearchResponse(
    val keyword: String = "",
    val page: Int = 1,
    val results: List<LxyySearchRawItem> = emptyList()
)

@Serializable
data class LxyySearchRawItem(
    val id: JsonElement? = null,
    val name: String = "",
    val pic: String = "",
    val remarks: String = "",
    val source: String = "",
    @SerialName("source_name") val sourceName: String = "",
    val type: String = "",
    val year: String = ""
)

@Serializable
data class LxyyDetailResponse(
    val details: List<LxyyDetailRaw> = emptyList()
)

@Serializable
data class LxyyDetailRaw(
    val id: JsonElement? = null,
    val name: String = "",
    val actor: String = "",
    val director: String = "",
    val area: String = "",
    val year: String = "",
    val content: String = "",
    val pic: String = "",
    val episodes: List<LxyyEpisodeGroup> = emptyList()
)

object LxyyParser {

    private fun JsonElement?.asIdString(): String {
        val primitive = this as? JsonPrimitive ?: return ""
        return primitive.contentOrNull ?: primitive.toString()
    }

    fun parseRanking(raw: String): List<LxyyRankingItem> {
        return runCatching {
            ResourceParser.json.decodeFromString<LxyyRankingResponse>(raw).items
        }.getOrDefault(emptyList())
    }

    fun parseSearch(raw: String): List<UnifiedVodItem> {
        val resp = runCatching {
            ResourceParser.json.decodeFromString<LxyySearchResponse>(raw)
        }.getOrNull() ?: return emptyList()

        return resp.results.mapNotNull { item ->
            val idStr = item.id.asIdString()
            if (idStr.isBlank() || item.name.isBlank()) return@mapNotNull null
            UnifiedVodItem(
                id = idStr,
                name = item.name,
                provider = VodProvider.LXYY,
                source = item.source,
                sourceName = item.sourceName.ifBlank { item.source },
                remarks = item.remarks,
                type = item.type
            )
        }
    }

    fun parseDetail(raw: String): UnifiedVodDetail? {
        val resp = runCatching {
            ResourceParser.json.decodeFromString<LxyyDetailResponse>(raw)
        }.getOrNull() ?: return null

        val first = resp.details.firstOrNull() ?: return null
        val cleanedGroups = first.episodes.mapNotNull { group ->
            val playable = group.episodes.filter {
                it.url.startsWith("http://") || it.url.startsWith("https://")
            }
            if (playable.isEmpty()) null else group.copy(episodes = playable)
        }
        val cleanContent = first.content
            .replace(Regex("<[^>]+>"), "")
            .trim()

        return UnifiedVodDetail(
            name = first.name,
            actor = first.actor,
            area = first.area,
            content = cleanContent,
            groups = cleanedGroups
        )
    }
}

class LxyyClubClient {

    private val baseUrl = "https://tv.lxyy.club"
    private val directSources = listOf("mj", "360zy", "jl", "ik", "dytt")

    private val fastClient = NetworkClient.okHttp.newBuilder()
        .callTimeout(6, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    suspend fun fetchTrending(): List<LxyyRankingItem> = withContext(Dispatchers.IO) {
        val raw = getText("$baseUrl/api/ranking.php") ?: return@withContext emptyList()
        LxyyParser.parseRanking(raw).take(12)
    }

    fun searchStream(keyword: String): Flow<List<UnifiedVodItem>> = channelFlow {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return@channelFlow
        val encoded = URLEncoder.encode(trimmed, "UTF-8")

        for (source in directSources) {
            launch(Dispatchers.IO) {
                val url = "$baseUrl/api/proxy.php?action=search&source=$source&wd=$encoded"
                val raw = getText(url)
                if (raw != null) {
                    val items = LxyyParser.parseSearch(raw)
                    if (items.isNotEmpty()) {
                        send(items)
                    }
                }
            }
        }
    }

    suspend fun fetchDetail(source: String, id: String): UnifiedVodDetail? = withContext(Dispatchers.IO) {
        val url = "$baseUrl/api/proxy.php?action=detail&source=$source&id=$id"
        val raw = getText(url) ?: return@withContext null
        LxyyParser.parseDetail(raw)
    }

    private fun getText(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .header("Referer", "$baseUrl/")
                .build()
            fastClient.newCall(request).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
