package com.zhuiju.tv.ui

import android.annotation.SuppressLint
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.zhuiju.tv.data.OnlineVideoSite

private val VIDEO_STREAM_REGEX = Regex(
    """\.(m3u8|mp4|flv|mkv)(\?.*)?$""",
    RegexOption.IGNORE_CASE
)

private val AD_HOST_KEYWORDS = listOf(
    "doubleclick", "googlesyndication", "googleadservices",
    "adservice", "cnzz.com", "umeng.com", "51.la", "baidu.com/hm.js"
)

data class SniffedStream(
    val url: String,
    val headers: Map<String, String>
)

@OptIn(ExperimentalTvMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebBrowserScreen(
    site: OnlineVideoSite,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPlayStream: (streamUrl: String, headers: Map<String, String>) -> Unit,
    onExit: () -> Unit
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var containerSize by remember { mutableStateOf(IntSize(1920, 1080)) }
    var cursorX by remember { mutableFloatStateOf(960f) }
    var cursorY by remember { mutableFloatStateOf(540f) }
    var scrollMode by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var pageProgress by remember { mutableIntStateOf(0) }
    var currentTitle by remember { mutableStateOf(site.name) }
    val sniffedStreams = remember { mutableStateListOf<SniffedStream>() }

    val webFocusRequester = remember { FocusRequester() }
    val menuFocusRequester = remember { FocusRequester() }

    LaunchedEffect(showMenu) {
        if (showMenu) {
            menuFocusRequester.requestFocus()
        } else {
            webFocusRequester.requestFocus()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                loadUrl("about:blank")
                clearHistory()
                removeAllViews()
                destroy()
            }
            webViewRef = null
        }
    }

    BackHandler {
        if (showMenu) {
            showMenu = false
            return@BackHandler
        }
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onExit()
        }
    }

    val stepX = (containerSize.width / 48f).coerceAtLeast(24f)
    val stepY = (containerSize.height / 28f).coerceAtLeast(24f)
    val scrollStep = (containerSize.height * 0.22f).toInt().coerceAtLeast(180)
    val pageScrollStep = (containerSize.height * 0.55f).toInt().coerceAtLeast(420)
    val edgeThreshold = (containerSize.height * 0.08f).coerceAtLeast(64f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                containerSize = size
                cursorX = cursorX.coerceIn(0f, size.width.toFloat())
                cursorY = cursorY.coerceIn(0f, size.height.toFloat())
            }
            .focusRequester(webFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val nativeCode = keyEvent.nativeKeyEvent.keyCode
                if (nativeCode == KeyEvent.KEYCODE_MENU) {
                    showMenu = !showMenu
                    return@onPreviewKeyEvent true
                }
                if (showMenu) return@onPreviewKeyEvent false

                val wv = webViewRef
                when (nativeCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (!scrollMode) cursorX = (cursorX - stepX).coerceAtLeast(0f)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (!scrollMode) cursorX = (cursorX + stepX).coerceAtMost(containerSize.width.toFloat())
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (scrollMode || cursorY <= edgeThreshold) {
                            wv?.scrollBy(0, -scrollStep)
                        } else {
                            cursorY = (cursorY - stepY).coerceAtLeast(0f)
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (scrollMode || cursorY >= containerSize.height - edgeThreshold) {
                            wv?.scrollBy(0, scrollStep)
                        } else {
                            cursorY = (cursorY + stepY).coerceAtMost(containerSize.height.toFloat())
                        }
                        true
                    }
                    KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_CHANNEL_UP -> {
                        wv?.scrollBy(0, -pageScrollStep)
                        true
                    }
                    KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                        wv?.scrollBy(0, pageScrollStep)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        if (wv != null && !scrollMode) {
                            simulateTouchClick(wv, cursorX, cursorY)
                        }
                        true
                    }
                    else -> false
                }
            }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        userAgentString =
                            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                                "(KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            if (!title.isNullOrBlank()) currentTitle = title
                        }

                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            pageProgress = newProgress
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val target = request?.url?.toString() ?: return false
                            return !target.startsWith("http://") && !target.startsWith("https://")
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val reqUrl = request?.url?.toString() ?: return null
                            if (AD_HOST_KEYWORDS.any { reqUrl.contains(it, ignoreCase = true) }) {
                                return WebResourceResponse("text/plain", "utf-8", null)
                            }
                            val hasVideoHint = reqUrl.contains(".m3u8", ignoreCase = true) ||
                                reqUrl.contains(".mp4", ignoreCase = true) ||
                                reqUrl.contains(".flv", ignoreCase = true) ||
                                reqUrl.contains(".mkv", ignoreCase = true)
                            if (hasVideoHint && VIDEO_STREAM_REGEX.containsMatchIn(reqUrl)) {
                                val headers = request.requestHeaders ?: emptyMap()
                                view?.post {
                                    if (sniffedStreams.none { it.url == reqUrl }) {
                                        sniffedStreams.add(0, SniffedStream(reqUrl, headers))
                                        if (sniffedStreams.size > 5) {
                                            sniffedStreams.removeAt(sniffedStreams.lastIndex)
                                        }
                                    }
                                }
                            }
                            return super.shouldInterceptRequest(view, request)
                        }
                    }

                    loadUrl(site.url)
                    webViewRef = this
                }
            }
        )

        // Top bar
        Column(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xBB0F1419))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val modeLabel = if (scrollMode) "滚动模式" else "光标模式"
                Text(
                    text = "$currentTitle  ·  [$modeLabel]  ·  按【菜单键】打开工具栏/播放视频",
                    color = Color(0xFFE2E8F0),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                val latest = sniffedStreams.firstOrNull()
                if (latest != null) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "🎬 已嗅探 ${sniffedStreams.size} 个视频流（按菜单键播放）",
                        color = Color(0xFF4ADE80),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (pageProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { pageProgress / 100f },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = Color(0xFF38BDF8),
                    trackColor = Color.Transparent
                )
            }
        }

        // Virtual mouse cursor (reads state inside DrawScope to avoid recomposition)
        if (!scrollMode && !showMenu) {
            VirtualCursorOverlay(
                getCursorX = { cursorX },
                getCursorY = { cursorY }
            )
        }

        // Quick menu overlay
        if (showMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99000000)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(460.dp)
                        .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "网页控制菜单",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )

                    sniffedStreams.forEachIndexed { index, stream ->
                        val ext = if (stream.url.contains(".m3u8", ignoreCase = true)) "HLS" else "MP4"
                        Button(
                            onClick = {
                                showMenu = false
                                onPlayStream(stream.url, stream.headers)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (index == 0) Modifier.focusRequester(menuFocusRequester) else Modifier)
                        ) {
                            Text(
                                text = "🎬 原生播放 #$ext (${index + 1}): ${stream.url.takeLast(32)}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = {
                            scrollMode = !scrollMode
                            showMenu = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (sniffedStreams.isEmpty()) Modifier.focusRequester(menuFocusRequester) else Modifier)
                    ) {
                        Text(if (scrollMode) "🖱️ 切换为光标模式" else "📜 切换为纯滚动模式")
                    }

                    Button(
                        onClick = {
                            webViewRef?.reload()
                            showMenu = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🔄 刷新当前网页")
                    }

                    Button(
                        onClick = {
                            onToggleFavorite()
                            showMenu = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isFavorite) "💔 取消收藏此站点" else "♥ 收藏此站点")
                    }

                    Button(
                        onClick = {
                            showMenu = false
                            onExit()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🏠 返回站点列表")
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualCursorOverlay(
    getCursorX: () -> Float,
    getCursorY: () -> Float
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val pos = Offset(getCursorX(), getCursorY())
        drawCircle(
            color = Color(0xCC38BDF8),
            radius = 12.dp.toPx(),
            center = pos
        )
        drawCircle(
            color = Color.White,
            radius = 12.dp.toPx(),
            center = pos,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

private fun simulateTouchClick(webView: WebView, x: Float, y: Float) {
    val downTime = SystemClock.uptimeMillis()
    val downEvent = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
    val upEvent = MotionEvent.obtain(downTime, downTime + 40, MotionEvent.ACTION_UP, x, y, 0)
    webView.dispatchTouchEvent(downEvent)
    webView.dispatchTouchEvent(upEvent)
    downEvent.recycle()
    upEvent.recycle()
}
