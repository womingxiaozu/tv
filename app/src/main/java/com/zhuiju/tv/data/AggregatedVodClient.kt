package com.zhuiju.tv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

class AggregatedVodClient {

    private val lxyyClient = LxyyClubClient()
    private val kanmovieClient = KanmovieClient()

    suspend fun fetchTrending(): List<LxyyRankingItem> = lxyyClient.fetchTrending()

    /**
     * Searches both tv.lxyy.club and kanmovie.com.cn in parallel,
     * emitting results as soon as each provider/source responds.
     */
    fun searchStream(keyword: String): Flow<List<UnifiedVodItem>> = channelFlow {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return@channelFlow

        launch(Dispatchers.IO) {
            lxyyClient.searchStream(trimmed).collect { items ->
                if (items.isNotEmpty()) send(items)
            }
        }

        launch(Dispatchers.IO) {
            val kanmovieItems = kanmovieClient.search(trimmed)
            if (kanmovieItems.isNotEmpty()) send(kanmovieItems)
        }
    }

    suspend fun fetchDetail(item: UnifiedVodItem): UnifiedVodDetail? {
        return when (item.provider) {
            VodProvider.LXYY -> lxyyClient.fetchDetail(item.source, item.id)
            VodProvider.KANMOVIE -> kanmovieClient.fetchDetail(item.id)
        }
    }
}
