package com.zhuiju.tv.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object NetworkClient {
    val okHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}

object ResourceParser {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseOnlineVideoSites(
        resourcesJson: String,
        availabilityJson: String?
    ): List<OnlineVideoSite> {
        val resourcesParsed = runCatching {
            json.decodeFromString<ResourcesResponse>(resourcesJson)
        }.getOrNull() ?: return emptyList()

        val availabilityMap = if (!availabilityJson.isNullOrBlank()) {
            runCatching {
                json.decodeFromString<AvailabilityResponse>(availabilityJson)
                    .results
                    .associateBy { it.resourceId }
            }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }

        return resourcesParsed.resources
            .asSequence()
            .filter { it.category == "online_video" }
            .map { item ->
                val avail = availabilityMap[item.id]
                val status = avail?.status ?: "unknown"
                val targetUrl = avail?.finalUrl?.takeIf { it.startsWith("http") } ?: item.url
                OnlineVideoSite(
                    id = item.id,
                    name = item.name,
                    url = targetUrl,
                    summary = item.summaryShort?.takeIf { it.isNotBlank() } ?: item.summary,
                    tags = item.tags,
                    stars = item.scores.stars,
                    cleanScore = item.scores.clean,
                    status = status,
                    responseMs = avail?.responseMs,
                    featured = item.featured
                )
            }
            .sortedWith(
                compareBy<OnlineVideoSite>(
                    {
                        when (it.status) {
                            "reachable" -> 0
                            "restricted" -> 1
                            "unknown" -> 2
                            else -> 3
                        }
                    },
                    { if (it.featured) 0 else 1 },
                    { -it.stars },
                    { it.responseMs ?: Long.MAX_VALUE }
                )
            )
            .toList()
    }
}

class ResourceRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("zhuiju_sync_prefs", Context.MODE_PRIVATE)

    private val resourcesCacheFile = File(appContext.filesDir, "resources_cache.json")
    private val availabilityCacheFile = File(appContext.filesDir, "availability_cache.json")
    private val lastSyncFile = File(appContext.filesDir, "last_sync.txt")

    private val resourceMirrors = listOf(
        "https://raw.githubusercontent.com/laoma528/awesome-zhuiju-free/main/resources/resources.json",
        "https://cdn.jsdelivr.net/gh/laoma528/awesome-zhuiju-free@main/resources/resources.json",
        "https://ghfast.top/https://raw.githubusercontent.com/laoma528/awesome-zhuiju-free/main/resources/resources.json"
    )

    private val availabilityMirrors = listOf(
        "https://raw.githubusercontent.com/laoma528/awesome-zhuiju-free/main/reports/availability.json",
        "https://cdn.jsdelivr.net/gh/laoma528/awesome-zhuiju-free@main/reports/availability.json",
        "https://ghfast.top/https://raw.githubusercontent.com/laoma528/awesome-zhuiju-free/main/reports/availability.json"
    )

    data class SyncResult(
        val sites: List<OnlineVideoSite>,
        val lastSyncText: String,
        val fromCache: Boolean,
        val errorMessage: String? = null
    )

    suspend fun loadCached(): SyncResult = withContext(Dispatchers.IO) {
        val sites = parseSitesFromFiles()
        val lastSync = if (lastSyncFile.exists()) lastSyncFile.readText() else "尚未同步"
        SyncResult(sites = sites, lastSyncText = lastSync, fromCache = true)
    }

    suspend fun isCacheFresh(maxAgeHours: Long = 6): Boolean = withContext(Dispatchers.IO) {
        if (!resourcesCacheFile.exists()) return@withContext false
        val lastSyncMs = prefs.getLong(KEY_LAST_SYNC_MS, 0L)
        System.currentTimeMillis() - lastSyncMs < TimeUnit.HOURS.toMillis(maxAgeHours)
    }

    suspend fun refreshFromRemote(): SyncResult = withContext(Dispatchers.IO) {
        val (resourcesRaw, availabilityRaw) = coroutineScope {
            val resDeferred = async { fetchFirstAvailable(resourceMirrors) }
            val availDeferred = async { fetchFirstAvailable(availabilityMirrors) }
            resDeferred.await() to availDeferred.await()
        }

        if (resourcesRaw == null) {
            val cached = parseSitesFromFiles()
            val lastSync = if (lastSyncFile.exists()) lastSyncFile.readText() else "尚未同步"
            return@withContext SyncResult(
                sites = cached,
                lastSyncText = lastSync,
                fromCache = true,
                errorMessage = "拉取远程列表失败，已展示本地缓存"
            )
        }

        resourcesCacheFile.writeText(resourcesRaw)
        if (availabilityRaw != null) {
            availabilityCacheFile.writeText(availabilityRaw)
        }

        val nowMs = System.currentTimeMillis()
        val nowText = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(nowMs))
        lastSyncFile.writeText(nowText)
        prefs.edit().putLong(KEY_LAST_SYNC_MS, nowMs).apply()

        SyncResult(
            sites = parseSitesFromFiles(),
            lastSyncText = nowText,
            fromCache = false
        )
    }

    private fun fetchFirstAvailable(urls: List<String>): String? {
        // Prioritize the last mirror index that succeeded to avoid repeated timeouts
        val preferredIdx = prefs.getInt(KEY_PREFERRED_MIRROR, 0).coerceIn(0, urls.lastIndex)
        val orderedIndices = buildList {
            add(preferredIdx)
            urls.indices.forEach { if (it != preferredIdx) add(it) }
        }

        for (idx in orderedIndices) {
            try {
                val request = Request.Builder()
                    .url(urls[idx])
                    .header("User-Agent", "ZhuijuTV/1.0")
                    .build()
                NetworkClient.okHttp.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string()
                        if (!body.isNullOrBlank()) {
                            if (idx != preferredIdx) {
                                prefs.edit().putInt(KEY_PREFERRED_MIRROR, idx).apply()
                            }
                            return body
                        }
                    }
                }
            } catch (_: Exception) {
                // Try next mirror
            }
        }
        return null
    }

    private fun parseSitesFromFiles(): List<OnlineVideoSite> {
        if (!resourcesCacheFile.exists()) return emptyList()
        val resourcesRaw = resourcesCacheFile.readText()
        val availabilityRaw = if (availabilityCacheFile.exists()) availabilityCacheFile.readText() else null
        return ResourceParser.parseOnlineVideoSites(resourcesRaw, availabilityRaw)
    }

    companion object {
        private const val KEY_PREFERRED_MIRROR = "preferred_mirror_idx"
        private const val KEY_LAST_SYNC_MS = "last_sync_ms"
    }
}
