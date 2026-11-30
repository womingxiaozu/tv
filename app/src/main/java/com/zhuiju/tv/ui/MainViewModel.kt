package com.zhuiju.tv.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zhuiju.tv.data.OnlineVideoSite
import com.zhuiju.tv.data.ResourceRepository
import com.zhuiju.tv.data.UserPreferencesStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SiteFilter(val label: String) {
    ALL_VALID("全部可用"),
    REACHABLE("仅可访问"),
    NO_PROXY("免梯直连"),
    FAVORITES("我的收藏"),
    RECENT("最近访问")
}

data class HomeUiState(
    val allSites: List<OnlineVideoSite> = emptyList(),
    val visibleSites: List<OnlineVideoSite> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val recentIds: List<String> = emptyList(),
    val activeFilter: SiteFilter = SiteFilter.ALL_VALID,
    val isLoading: Boolean = false,
    val lastSyncText: String = "尚未同步",
    val errorMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ResourceRepository(application)
    private val prefsStore = UserPreferencesStore(application)
    private val _uiState = MutableStateFlow(
        HomeUiState(
            favoriteIds = prefsStore.getFavoriteIds(),
            recentIds = prefsStore.getRecentIds(),
            isLoading = true
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val cached = repository.loadCached()
            _uiState.update { state ->
                state.copy(
                    allSites = cached.sites,
                    visibleSites = filterSites(cached.sites, state.activeFilter, state.favoriteIds, state.recentIds),
                    lastSyncText = cached.lastSyncText,
                    isLoading = cached.sites.isEmpty()
                )
            }
            // Only auto-refresh on launch if cache is missing or older than 6 hours
            if (!repository.isCacheFresh(maxAgeHours = 6)) {
                refresh()
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.refreshFromRemote()
            _uiState.update { state ->
                state.copy(
                    allSites = result.sites,
                    visibleSites = filterSites(result.sites, state.activeFilter, state.favoriteIds, state.recentIds),
                    lastSyncText = result.lastSyncText,
                    isLoading = false,
                    errorMessage = result.errorMessage
                )
            }
        }
    }

    fun selectFilter(filter: SiteFilter) {
        _uiState.update { state ->
            state.copy(
                activeFilter = filter,
                visibleSites = filterSites(state.allSites, filter, state.favoriteIds, state.recentIds)
            )
        }
    }

    fun toggleFavorite(siteId: String) {
        val updated = prefsStore.toggleFavorite(siteId)
        _uiState.update { state ->
            state.copy(
                favoriteIds = updated,
                visibleSites = filterSites(state.allSites, state.activeFilter, updated, state.recentIds)
            )
        }
    }

    fun recordVisit(siteId: String) {
        val updated = prefsStore.recordVisit(siteId)
        _uiState.update { state ->
            state.copy(
                recentIds = updated,
                visibleSites = filterSites(state.allSites, state.activeFilter, state.favoriteIds, updated)
            )
        }
    }

    fun showUnsupportedNotice(siteName: String) {
        _uiState.update {
            it.copy(errorMessage = "「$siteName」暂未适配纯原生规则，当前支持「洛雪TV」与「西瓜影视」聚合直连")
        }
    }

    private fun filterSites(
        allSites: List<OnlineVideoSite>,
        filter: SiteFilter,
        favoriteIds: Set<String>,
        recentIds: List<String>
    ): List<OnlineVideoSite> = when (filter) {
        SiteFilter.ALL_VALID -> allSites.filterNot { it.isUnreachable }
        SiteFilter.REACHABLE -> allSites.filter { it.isReachable }
        SiteFilter.NO_PROXY -> allSites.filter { !it.isUnreachable && !it.needsProxy }
        SiteFilter.FAVORITES -> allSites.filter { it.id in favoriteIds }
        SiteFilter.RECENT -> {
            val byId = allSites.associateBy { it.id }
            recentIds.mapNotNull { byId[it] }
        }
    }
}
