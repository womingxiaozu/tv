package com.zhuiju.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import com.zhuiju.tv.data.OnlineVideoSite
import com.zhuiju.tv.ui.HomeScreen
import com.zhuiju.tv.ui.MainViewModel
import com.zhuiju.tv.ui.PlayerScreen
import com.zhuiju.tv.ui.WebBrowserScreen

sealed interface ScreenRoute {
    data object Home : ScreenRoute
    data class Browser(val site: OnlineVideoSite) : ScreenRoute
    data class Player(
        val site: OnlineVideoSite,
        val streamUrl: String,
        val headers: Map<String, String>
    ) : ScreenRoute
}

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalTvMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val mainViewModel: MainViewModel = viewModel()
                val uiState by mainViewModel.uiState.collectAsState()
                var route by remember { mutableStateOf<ScreenRoute>(ScreenRoute.Home) }

                when (val current = route) {
                    ScreenRoute.Home -> {
                        HomeScreen(
                            uiState = uiState,
                            onRefresh = { mainViewModel.refresh() },
                            onSelectFilter = { filter -> mainViewModel.selectFilter(filter) },
                            onSelectSite = { site ->
                                mainViewModel.recordVisit(site.id)
                                route = ScreenRoute.Browser(site)
                            },
                            onToggleFavorite = { site -> mainViewModel.toggleFavorite(site.id) }
                        )
                    }

                    is ScreenRoute.Browser -> {
                        WebBrowserScreen(
                            site = current.site,
                            isFavorite = current.site.id in uiState.favoriteIds,
                            onToggleFavorite = { mainViewModel.toggleFavorite(current.site.id) },
                            onPlayStream = { streamUrl, headers ->
                                route = ScreenRoute.Player(current.site, streamUrl, headers)
                            },
                            onExit = { route = ScreenRoute.Home }
                        )
                    }

                    is ScreenRoute.Player -> {
                        PlayerScreen(
                            siteName = current.site.name,
                            streamUrl = current.streamUrl,
                            headers = current.headers,
                            onExit = { route = ScreenRoute.Browser(current.site) }
                        )
                    }
                }
            }
        }
    }
}
