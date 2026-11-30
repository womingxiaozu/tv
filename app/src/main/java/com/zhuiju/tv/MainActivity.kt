package com.zhuiju.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zhuiju.tv.data.OnlineVideoSite
import com.zhuiju.tv.data.TvRuntimeConfig
import com.zhuiju.tv.ui.HomeScreen
import com.zhuiju.tv.ui.LxyyNativeScreen
import com.zhuiju.tv.ui.MainViewModel
import com.zhuiju.tv.ui.PlayerScreen
import com.zhuiju.tv.ui.SettingsScreen
import com.zhuiju.tv.ui.meow.AppColors
import com.zhuiju.tv.ui.meow.LocalLightweightUi
import com.zhuiju.tv.ui.meow.NavRail
import com.zhuiju.tv.ui.meow.RailCollapsedWidth
import com.zhuiju.tv.ui.meow.RailDestination
import com.zhuiju.tv.ui.meow.ShieldStreamTheme
import com.zhuiju.tv.ui.meow.requestFocusWithRetry
import kotlinx.coroutines.launch

sealed interface ScreenRoute {
    data object Home : ScreenRoute
    data class LxyyNative(val site: OnlineVideoSite) : ScreenRoute
    data object Settings : ScreenRoute
    data class Player(
        val returnRoute: ScreenRoute,
        val title: String,
        val streamUrl: String,
        val headers: Map<String, String>
    ) : ScreenRoute
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var lightweightUi by remember { mutableStateOf(TvRuntimeConfig.lightweightUi) }

            CompositionLocalProvider(LocalLightweightUi provides lightweightUi) {
                ShieldStreamTheme {
                    val mainViewModel: MainViewModel = viewModel()
                    val uiState by mainViewModel.uiState.collectAsState()
                    var route by remember { mutableStateOf<ScreenRoute>(ScreenRoute.Home) }
                    var railExpanded by remember { mutableStateOf(false) }

                    val scope = rememberCoroutineScope()
                    val railFocusRequester = remember { FocusRequester() }
                    val contentFocusRequester = remember { FocusRequester() }

                    val defaultAggregatedSite = remember(uiState.allSites) {
                        uiState.allSites.firstOrNull {
                            it.url.contains("tv.lxyy.club", ignoreCase = true)
                        } ?: OnlineVideoSite(
                            id = "aggregated",
                            name = "聚合直连",
                            url = "https://tv.lxyy.club/",
                            summary = "",
                            tags = emptyList(),
                            stars = 5,
                            cleanScore = 5.0,
                            status = "reachable",
                            responseMs = null,
                            featured = true
                        )
                    }

                    val showRail = route !is ScreenRoute.Player
                    val selectedRail = when (route) {
                        is ScreenRoute.LxyyNative -> RailDestination.SEARCH
                        ScreenRoute.Settings -> RailDestination.SETTINGS
                        else -> RailDestination.HOME
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AppColors.Background)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = if (showRail) RailCollapsedWidth else androidx.compose.ui.unit.Dp(0f))
                                .focusRequester(contentFocusRequester)
                                .onPreviewKeyEvent { event ->
                                    if (showRail && !railExpanded &&
                                        event.type == KeyEventType.KeyDown &&
                                        event.key == Key.DirectionLeft
                                    ) {
                                        railExpanded = true
                                        scope.launch { railFocusRequester.requestFocusWithRetry() }
                                        false
                                    } else {
                                        false
                                    }
                                }
                        ) {
                            when (val current = route) {
                                ScreenRoute.Home -> {
                                    HomeScreen(
                                        uiState = uiState,
                                        onRefresh = { mainViewModel.refresh() },
                                        onOpenAggregatedSearch = { route = ScreenRoute.LxyyNative(defaultAggregatedSite) },
                                        onSelectFilter = { filter -> mainViewModel.selectFilter(filter) },
                                        onSelectSite = { site ->
                                            val supported = site.url.contains("tv.lxyy.club", ignoreCase = true) ||
                                                site.url.contains("kanmovie.com", ignoreCase = true)
                                            if (supported) {
                                                mainViewModel.recordVisit(site.id)
                                                route = ScreenRoute.LxyyNative(site)
                                            } else {
                                                mainViewModel.showUnsupportedNotice(site.name)
                                            }
                                        },
                                        onToggleFavorite = { site -> mainViewModel.toggleFavorite(site.id) }
                                    )
                                }

                                is ScreenRoute.LxyyNative -> {
                                    LxyyNativeScreen(
                                        onPlayStream = { title, streamUrl ->
                                            route = ScreenRoute.Player(
                                                returnRoute = current,
                                                title = title,
                                                streamUrl = streamUrl,
                                                headers = emptyMap()
                                            )
                                        },
                                        onExit = { route = ScreenRoute.Home }
                                    )
                                }

                                ScreenRoute.Settings -> {
                                    SettingsScreen(
                                        onLightweightUiChanged = { lightweightUi = it }
                                    )
                                }

                                is ScreenRoute.Player -> {
                                    PlayerScreen(
                                        siteName = current.title,
                                        streamUrl = current.streamUrl,
                                        headers = current.headers,
                                        onExit = { route = current.returnRoute }
                                    )
                                }
                            }
                        }

                        if (showRail) {
                            NavRail(
                                selected = selectedRail,
                                expanded = railExpanded,
                                selectedRequester = railFocusRequester,
                                onLogoClick = { railExpanded = !railExpanded },
                                onFocusChange = { focused ->
                                    if (!focused) railExpanded = false
                                },
                                onRightExit = {
                                    railExpanded = false
                                    scope.launch { contentFocusRequester.requestFocusWithRetry() }
                                },
                                onSelect = { dest ->
                                    railExpanded = false
                                    route = when (dest) {
                                        RailDestination.HOME -> ScreenRoute.Home
                                        RailDestination.SEARCH -> ScreenRoute.LxyyNative(defaultAggregatedSite)
                                        RailDestination.SETTINGS -> ScreenRoute.Settings
                                    }
                                    scope.launch { contentFocusRequester.requestFocusWithRetry() }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
