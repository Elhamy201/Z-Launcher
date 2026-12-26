package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.example.media.MediaChannel
import com.example.media.MediaControlBridge
import com.example.media.MediaUiState
import com.example.media.TransportResult
import kotlinx.coroutines.delay

private const val MOBILE_CHROME_UA =
    "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

private class YouTubeJsBridge(
    private val mainHandler: Handler,
    private val onState: (title: String, isPlaying: Boolean, positionMs: Long, durationMs: Long, url: String) -> Unit,
) {
    @JavascriptInterface
    fun reportState(title: String?, isPlaying: Boolean, posSec: Double, durSec: Double, url: String?) {
        val posMs = if (posSec.isFinite() && posSec >= 0.0) (posSec * 1000.0).toLong() else 0L
        val durMs = if (durSec.isFinite() && durSec >= 0.0) (durSec * 1000.0).toLong() else 0L
        val cleanTitle = title.orEmpty().removeSuffix(" - YouTube").trim()
        mainHandler.post {
            onState(cleanTitle, isPlaying, posMs, durMs, url.orEmpty())
        }
    }
}

private const val YT_POLLER_JS = """
(function() {
  if (window.__elYtPollerInstalled) return;
  window.__elYtPollerInstalled = true;
  function send() {
    try {
      var v = document.querySelector('video');
      var playing = v ? (!v.paused && !v.ended && v.readyState >= 2) : false;
      var pos = v ? (v.currentTime || 0) : 0;
      var dur = (v && isFinite(v.duration)) ? v.duration : 0;
      if (window.ELauncherYT) {
        window.ELauncherYT.reportState(document.title || '', playing, pos, dur, location.href || '');
      }
    } catch (e) {}
  }
  setInterval(send, 500);
  send();
})();
"""

private const val YT_TOGGLE_PLAY_JS = """
(function() {
  var v = document.querySelector('video');
  if (v) {
    if (v.paused) { v.play().catch(function(){}); } else { v.pause(); }
    return 'toggled';
  }
  var firstWatch = document.querySelector('a[href^="/watch?v="]');
  if (firstWatch) { firstWatch.click(); return 'opened_first'; }
  return 'no_video';
})();
"""

private const val YT_PREV_JS = """
(function() {
  var prev = document.querySelector('.ytp-prev-button, button[aria-label*="Previous"], a[aria-label*="Previous"]');
  if (prev) { prev.click(); return; }
  var v = document.querySelector('video');
  if (v && v.currentTime > 4) { v.currentTime = 0; return; }
  history.back();
})();
"""

private const val YT_NEXT_JS = """
(function() {
  var next = document.querySelector('.ytp-next-button, button[aria-label*="Next"], a[aria-label*="Next"]');
  if (next) { next.click(); return; }
  var links = Array.from(document.querySelectorAll('a[href^="/watch?v="]'));
  var current = location.pathname + location.search;
  var alt = links.find(function(a) { return a.getAttribute('href') !== current; });
  if (alt) { alt.click(); return; }
  history.forward();
})();
"""

/**
 * Right lower 70% YouTube card with FULL WORKING in-card playback and live transport controls!
 *  - When an external native YouTube MediaSession is active (and embedded player isn't open),
 *    displays native metadata/thumbnail and sends real transport controls via MediaControlBridge.
 *  - When Watch / Prev / Next / Queue search is tapped, runs real YouTube mobile web inside a
 *    properly configured WebView (3P cookies, modern UA, hardware video layer, fullscreen view)
 *    with a JS bridge syncing Play/Pause, Progress, Prev, and Next directly to the card controls!
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeCard(
    state: MediaUiState,
    hasNotificationAccess: Boolean,
    accentColor: Color,
    isEmbeddedPlayerOpen: Boolean,
    embeddedTargetUrl: String,
    onEmbeddedPlayerOpenChange: (Boolean) -> Unit,
    onEmbeddedUrlChange: (String) -> Unit,
    onRequestAccess: () -> Unit,
    onOpenYouTubeApp: () -> Unit,
    onOpenQueueSheet: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val isPreview = LocalInspectionMode.current

    var ytWebView by remember { mutableStateOf<WebView?>(null) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    var webTitle by remember { mutableStateOf("") }
    var webIsPlaying by remember { mutableStateOf(false) }
    var webPosMs by remember { mutableLongStateOf(0L) }
    var webDurMs by remember { mutableLongStateOf(0L) }
    var webCurrentUrl by remember { mutableStateOf("https://m.youtube.com") }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val jsBridge = remember {
        YouTubeJsBridge(mainHandler) { title, playing, pos, dur, url ->
            webTitle = title
            webIsPlaying = playing
            webPosMs = pos
            webDurMs = dur
            if (url.isNotBlank()) webCurrentUrl = url
        }
    }

    // Load a new requested URL (e.g., from Queue search / driving category hubs)
    LaunchedEffect(ytWebView, isEmbeddedPlayerOpen, embeddedTargetUrl) {
        val wv = ytWebView ?: return@LaunchedEffect
        if (!isEmbeddedPlayerOpen) return@LaunchedEffect
        if (embeddedTargetUrl.isNotBlank() && wv.url != embeddedTargetUrl) {
            wv.loadUrl(embeddedTargetUrl)
        }
    }

    // External native MediaSession position interpolation
    var displayPositionMs by remember(state.positionMs, state.lastPositionUpdateTimeMs, state.isPlaying) {
        mutableLongStateOf(state.positionMs.coerceIn(0L, state.durationMs.coerceAtLeast(0L)))
    }
    LaunchedEffect(
        state.isPlaying,
        state.positionMs,
        state.lastPositionUpdateTimeMs,
        state.playbackSpeed,
        state.durationMs,
        isEmbeddedPlayerOpen,
    ) {
        if (isEmbeddedPlayerOpen || !state.hasActiveSession) return@LaunchedEffect
        fun nowPos(): Long {
            val raw = if (state.isPlaying && state.lastPositionUpdateTimeMs > 0L) {
                val delta = (SystemClock.elapsedRealtime() - state.lastPositionUpdateTimeMs).coerceAtLeast(0L)
                state.positionMs + (delta * state.playbackSpeed.coerceAtLeast(0f)).toLong()
            } else {
                state.positionMs
            }
            return if (state.durationMs > 0L) raw.coerceIn(0L, state.durationMs) else raw.coerceAtLeast(0L)
        }
        displayPositionMs = nowPos()
        while (state.isPlaying) {
            delay(500L)
            displayPositionMs = nowPos()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { customViewCallback?.onCustomViewHidden() }
            ytWebView?.destroy()
            ytWebView = null
        }
    }

    val effectiveIsPlaying = if (isEmbeddedPlayerOpen) webIsPlaying else state.isPlaying
    val effectivePosMs = if (isEmbeddedPlayerOpen) webPosMs else displayPositionMs
    val effectiveDurMs = if (isEmbeddedPlayerOpen) webDurMs else state.durationMs

    val handlePlayPause: () -> Unit = {
        when {
            isEmbeddedPlayerOpen -> {
                val wv = ytWebView
                if (wv == null) {
                    onEmbeddedPlayerOpenChange(true)
                } else {
                    wv.evaluateJavascript(YT_TOGGLE_PLAY_JS) { result ->
                        val cleaned = result.orEmpty().trim('"')
                        if (cleaned == "no_video") {
                            onFeedback("Tap any video on the page to start playback.")
                        }
                    }
                }
            }
            state.hasActiveSession -> {
                val res = MediaControlBridge.togglePlayPause(MediaChannel.YOUTUBE)
                if (res is TransportResult.Unavailable) onEmbeddedPlayerOpenChange(true)
            }
            else -> onEmbeddedPlayerOpenChange(true)
        }
    }

    val handlePrev: () -> Unit = {
        when {
            isEmbeddedPlayerOpen -> ytWebView?.evaluateJavascript(YT_PREV_JS, null)
            state.hasActiveSession -> {
                val res = MediaControlBridge.skipPrevious(MediaChannel.YOUTUBE)
                if (res is TransportResult.Unavailable) onFeedback(res.message)
            }
            else -> onEmbeddedPlayerOpenChange(true)
        }
    }

    val handleNext: () -> Unit = {
        when {
            isEmbeddedPlayerOpen -> ytWebView?.evaluateJavascript(YT_NEXT_JS, null)
            state.hasActiveSession -> {
                val res = MediaControlBridge.skipNext(MediaChannel.YOUTUBE)
                if (res is TransportResult.Unavailable) onFeedback(res.message)
            }
            else -> onEmbeddedPlayerOpenChange(true)
        }
    }

    val placeholderPainter = if (isPreview) {
        painterResource(R.drawable.img_dashboard_backdrop_1798231030674)
    } else {
        null
    }

    Surface(
        modifier = modifier
            .testTag("youtube_card_container")
            .clip(RoundedCornerShape(24.dp)),
        color = colors.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            color = accentColor.copy(alpha = if (effectiveIsPlaying || isEmbeddedPlayerOpen) 0.50f else 0.24f),
        ),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Upper video stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.Black),
            ) {
                if (isEmbeddedPlayerOpen && !isPreview) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                setBackgroundColor(android.graphics.Color.BLACK)
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    @Suppress("DEPRECATION")
                                    databaseEnabled = true
                                    mediaPlaybackRequiresUserGesture = false
                                    loadsImagesAutomatically = true
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    userAgentString = MOBILE_CHROME_UA
                                    allowFileAccess = false
                                    allowContentAccess = false
                                }
                                addJavascriptInterface(jsBridge, "ELauncherYT")
                                webChromeClient = object : WebChromeClient() {
                                    override fun getDefaultVideoPoster(): Bitmap =
                                        Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)

                                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                        customFullscreenView = view
                                        customViewCallback = callback
                                    }

                                    override fun onHideCustomView() {
                                        customFullscreenView = null
                                        customViewCallback = null
                                    }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val uri = request?.url ?: return false
                                        val scheme = uri.scheme.orEmpty().lowercase()
                                        if (scheme == "http" || scheme == "https") {
                                            return false
                                        }
                                        // Handle intent:// or vnd.youtube: cleanly without ERR_UNKNOWN_URL_SCHEME
                                        if (scheme == "intent" || scheme == "vnd.youtube") {
                                            runCatching {
                                                val parsed = if (scheme == "intent") {
                                                    Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
                                                } else {
                                                    Intent(Intent.ACTION_VIEW, uri)
                                                }
                                                parsed.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                ctx.startActivity(parsed)
                                            }
                                        }
                                        return true
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        view?.evaluateJavascript(YT_POLLER_JS, null)
                                    }
                                }
                                val target = embeddedTargetUrl.ifBlank { "https://m.youtube.com" }
                                loadUrl(target)
                                ytWebView = this
                            }
                        },
                        onRelease = { wv ->
                            runCatching { customViewCallback?.onCustomViewHidden() }
                            wv.stopLoading()
                            wv.destroy()
                            if (ytWebView === wv) ytWebView = null
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("youtube_embedded_webview"),
                    )

                    // Render HTML5 fullscreen video overlay inside card when YouTube triggers it
                    val fsView = customFullscreenView
                    if (fsView != null) {
                        AndroidView(
                            factory = { ctx ->
                                FrameLayout(ctx).apply {
                                    setBackgroundColor(android.graphics.Color.BLACK)
                                    addView(
                                        fsView,
                                        FrameLayout.LayoutParams(
                                            FrameLayout.LayoutParams.MATCH_PARENT,
                                            FrameLayout.LayoutParams.MATCH_PARENT,
                                        ),
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Compact Back-to-Card button top-left
                    Surface(
                        onClick = { onEmbeddedPlayerOpenChange(false) },
                        color = Color.Black.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .height(48.dp)
                            .testTag("youtube_close_player_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to card preview",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Text("Card", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }

                    if (effectiveDurMs > 0L) {
                        LinearProgressIndicator(
                            progress = { (effectivePosMs.toFloat() / effectiveDurMs.toFloat()).coerceIn(0f, 1f) },
                            color = accentColor,
                            trackColor = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .align(Alignment.BottomCenter),
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(onClick = handlePlayPause),
                    ) {
                        val thumb = state.albumArt
                        if (thumb != null) {
                            Image(
                                bitmap = thumb.asImageBitmap(),
                                contentDescription = "YouTube video thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            AsyncImage(
                                model = R.drawable.img_dashboard_backdrop_1798231030674,
                                contentDescription = "YouTube backdrop",
                                placeholder = placeholderPainter,
                                error = placeholderPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.20f),
                                            Color.Black.copy(alpha = 0.25f),
                                            Color.Black.copy(alpha = 0.88f),
                                        ),
                                    ),
                                ),
                        )

                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (state.isPlaying) {
                                        CompactEqBars(color = accentColor)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    Text(
                                        text = if (state.isPlaying) "LIVE" else "Park-Safe",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    if (state.hasActiveSession) {
                                        if (!MediaControlBridge.openActiveApp(context, MediaChannel.YOUTUBE)) {
                                            onOpenYouTubeApp()
                                        }
                                    } else {
                                        val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(webCurrentUrl)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        val ok = runCatching { context.startActivity(openIntent); true }.getOrDefault(false)
                                        if (!ok) onOpenYouTubeApp()
                                    }
                                },
                                color = Color.Black.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("youtube_expand_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInFull,
                                        contentDescription = stringResource(R.string.youtube_open_app),
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = handlePlayPause,
                            shape = CircleShape,
                            color = accentColor,
                            modifier = Modifier
                                .size(72.dp)
                                .align(Alignment.Center)
                                .testTag("youtube_hero_play_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play or pause YouTube",
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val metaLine = when {
                                state.hasActiveSession -> buildList {
                                    add(state.appLabel.ifBlank { "YouTube" })
                                    if (state.artist.isNotBlank()) add(state.artist)
                                    if (state.durationMs > 0L) {
                                        add("${formatMediaTime(displayPositionMs)} / ${formatMediaTime(state.durationMs)}")
                                    } else {
                                        add(state.playbackStateLabel())
                                    }
                                }.joinToString(" • ")
                                !hasNotificationAccess -> "YouTube • Tap Play to watch here or grant access"
                                else -> "YouTube • Tap Play to browse & play videos"
                            }
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when {
                                    state.hasActiveSession -> state.title.ifBlank { "YouTube Video" }
                                    webTitle.isNotBlank() -> webTitle
                                    else -> stringResource(R.string.youtube_no_video)
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                                modifier = Modifier
                                    .basicMarquee(iterations = Int.MAX_VALUE)
                                    .testTag("youtube_video_title"),
                            )
                        }

                        if (state.hasActiveSession && state.durationMs > 0L) {
                            LinearProgressIndicator(
                                progress = { (displayPositionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f) },
                                color = accentColor,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }

            // Bottom transport strip — ALL buttons ALWAYS functional!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = handlePrev,
                        color = colors.surfaceContainerHigh,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("youtube_previous_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous video",
                                tint = colors.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Button(
                        onClick = handlePlayPause,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("youtube_watch_button"),
                    ) {
                        Icon(
                            imageVector = if (effectiveIsPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                effectiveIsPlaying -> "Pause"
                                isEmbeddedPlayerOpen -> "Play"
                                else -> "Watch"
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    Surface(
                        onClick = handleNext,
                        color = colors.surfaceContainerHigh,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("youtube_next_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next video",
                                tint = colors.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenQueueSheet,
                    color = colors.surfaceContainerHigh,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("youtube_queue_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "YouTube Queue and Search",
                            tint = colors.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (state.queueItems.isNotEmpty()) "Queue (${state.queueItems.size})" else "Queue",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface,
                        )
                    }
                }
            }
        }
    }
}
