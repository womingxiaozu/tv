package com.zhuiju.tv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Serializable
data class KanmovieSuggestResponse(
    val list: List<KanmovieSuggestItem> = emptyList()
)

@Serializable
data class KanmovieSuggestItem(
    val apiId: String = "",
    val sourceKey: String = "",
    val sourceName: String = "",
    val name: String = "",
    val remarks: String = "",
    val typeName: String = ""
)

@Serializable
data class KanmovieDetailResponse(
    val video: KanmovieVideoDetail? = null
)

@Serializable
data class KanmovieVideoDetail(
    val name: String = "",
    val actor: String = "",
    val area: String = "",
    val content: String = "",
    val playFrom: String = "",
    val playUrl: String = ""
)

object KanmovieParser {

    fun parseSuggest(raw: String): List<UnifiedVodItem> {
        val resp = runCatching {
            ResourceParser.json.decodeFromString<KanmovieSuggestResponse>(raw)
        }.getOrNull() ?: return emptyList()

        return resp.list.mapNotNull { item ->
            if (item.apiId.isBlank() || item.name.isBlank()) return@mapNotNull null
            val tag = item.sourceName.ifBlank { item.sourceKey.ifBlank { "西瓜" } }
            UnifiedVodItem(
                id = item.apiId,
                name = item.name,
                provider = VodProvider.KANMOVIE,
                source = item.sourceKey,
                sourceName = tag,
                remarks = item.remarks,
                type = item.typeName
            )
        }
    }

    fun parseDetail(raw: String): UnifiedVodDetail? {
        val video = runCatching {
            ResourceParser.json.decodeFromString<KanmovieDetailResponse>(raw).video
        }.getOrNull() ?: return null

        val fromParts = video.playFrom.split("$$$")
        val urlGroups = video.playUrl.split("$$$")

        val groups = urlGroups.mapIndexedNotNull { idx, groupRaw ->
            val groupName = fromParts.getOrNull(idx)?.trim().orEmpty().ifBlank { "线路 ${idx + 1}" }
            val episodes = groupRaw.split("#").mapNotNull { epRaw ->
                val parts = epRaw.split("$", limit = 2)
                val (epName, epUrl) = if (parts.size == 2) {
                    parts[0].trim() to parts[1].trim()
                } else {
                    "正片" to parts[0].trim()
                }
                if (epUrl.startsWith("http://") || epUrl.startsWith("https://")) {
                    LxyyEpisode(name = epName.ifBlank { "播放" }, url = epUrl)
                } else {
                    null
                }
            }
            if (episodes.isEmpty()) null else LxyyEpisodeGroup(group = groupName, episodes = episodes)
        }

        val cleanContent = video.content
            .replace(Regex("<[^>]+>"), "")
            .trim()

        return UnifiedVodDetail(
            name = video.name,
            actor = video.actor,
            area = video.area,
            content = cleanContent,
            groups = groups
        )
    }
}

class KanmovieClient {

    private val baseUrl = "https://www.kanmovie.com.cn"

    private val fastClient = NetworkClient.okHttp.newBuilder()
        .callTimeout(7, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    suspend fun search(keyword: String): List<UnifiedVodItem> = withContext(Dispatchers.IO) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val raw = getText("$baseUrl/api/suggest?q=$encoded&limit=20") ?: return@withContext emptyList()
        KanmovieParser.parseSuggest(raw)
    }

    suspend fun fetchDetail(apiId: String): UnifiedVodDetail? = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(apiId, "UTF-8")
        val raw = getText("$baseUrl/api/detail-snapshot?id=$encoded") ?: return@withContext null
        KanmovieParser.parseDetail(raw)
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
