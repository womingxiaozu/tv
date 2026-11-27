package com.zhuiju.tv.data

import android.content.Context

class UserPreferencesStore(context: Context) {

    private val prefs = context.getSharedPreferences("zhuiju_tv_prefs", Context.MODE_PRIVATE)

    fun getFavoriteIds(): Set<String> {
        return prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
    }

    fun toggleFavorite(siteId: String): Set<String> {
        val updated = getFavoriteIds().toMutableSet()
        if (!updated.add(siteId)) {
            updated.remove(siteId)
        }
        prefs.edit().putStringSet(KEY_FAVORITES, updated).apply()
        return updated
    }

    fun getRecentIds(): List<String> {
        val raw = prefs.getString(KEY_RECENT, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(",").filter { it.isNotBlank() }
    }

    fun recordVisit(siteId: String): List<String> {
        val updated = buildList {
            add(siteId)
            addAll(getRecentIds().filter { it != siteId })
        }.take(12)
        prefs.edit().putString(KEY_RECENT, updated.joinToString(",")).apply()
        return updated
    }

    companion object {
        private const val KEY_FAVORITES = "favorite_site_ids"
        private const val KEY_RECENT = "recent_site_ids"
    }
}
