package app.vitune.android.ui.screens.player

import android.content.Context
import android.graphics.Color as AndroidColor
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import app.vitune.providers.innertube.Innertube
import app.vitune.providers.innertube.models.bodies.SearchBody
import app.vitune.providers.innertube.requests.searchPage
import app.vitune.providers.innertube.utils.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Displays a muted official music-video embed for the current track.
 * Only YouTube results marked as official music videos are eligible.
 * The app does not create a separate video-file cache; playback is streamed by YouTube.
 */
@Composable
fun VmpArtwork(
    title: String?,
    artist: String?,
    modifier: Modifier = Modifier
) {
    var videoId by androidx.compose.runtime.remember(title, artist) {
        mutableStateOf<String?>(null)
    }

    val cacheKey = "${normalizeVmpText(title)}|${normalizeVmpText(artist)}"

    LaunchedEffect(title, artist) {
        videoId = null

        val cleanTitle = title?.trim().orEmpty()
        val cleanArtist = artist?.trim().orEmpty()
        if (cleanTitle.isBlank() || cleanArtist.isBlank()) return@LaunchedEffect

        VmpVideoIdCache.get(cacheKey)?.let {
            videoId = it
            return@LaunchedEffect
        }

        val result = withContext(Dispatchers.IO) {
            Innertube.searchPage(
                body = SearchBody(
                    query = "$cleanTitle $cleanArtist official music video",
                    params = Innertube.SearchFilter.Video.value
                ),
                fromMusicShelfRendererContent = Innertube.VideoItem.Companion::from
            )
        }

        val matchedVideoId = result?.getOrNull()
            ?.items
            ?.firstNotNullOfOrNull { candidate ->
                val candidateTitle = normalizeVmpText(candidate.info?.name)
                val candidateAuthors = candidate.authors.orEmpty()
                    .mapNotNull { it.name }
                    .map(::normalizeVmpText)

                val normalizedTitle = normalizeVmpText(cleanTitle)
                val normalizedArtist = normalizeVmpText(cleanArtist)
                val titleMatches = normalizedTitle.length >= 3 &&
                    candidateTitle.contains(normalizedTitle)
                val artistMatches = normalizedArtist.length >= 3 &&
                    (candidateTitle.contains(normalizedArtist) ||
                        candidateAuthors.any { it.contains(normalizedArtist) })

                candidate.key.takeIf {
                    candidate.isOfficialMusicVideo && titleMatches && artistMatches &&
                        it.matches(Regex("[A-Za-z0-9_-]{11}"))
                }
            }

        videoId = matchedVideoId
        matchedVideoId?.let { VmpVideoIdCache.put(cacheKey, it) }
    }

    val selectedVideoId = videoId ?: return
    var embedFailed by remember(selectedVideoId) { mutableStateOf(false) }
    if (embedFailed) return
    var webView by remember { mutableStateOf<VmpWebView?>(null) }
    val latestEmbedErrorHandler = rememberUpdatedState {
        VmpVideoIdCache.remove(cacheKey)
        embedFailed = true
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            VmpWebView(context) {
                latestEmbedErrorHandler.value()
            }.apply {
                setBackgroundColor(AndroidColor.BLACK)
                settings.javaScriptEnabled = true
                settings.cacheMode = WebSettings.LOAD_NO_CACHE
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                tag = selectedVideoId
                loadDataWithBaseURL(
                    "https://www.youtube.com",
                    youtubeEmbedHtml(selectedVideoId),
                    "text/html",
                    "UTF-8",
                    null
                )
                webView = this
            }
        },
        update = { view ->
            if (view.tag != selectedVideoId) {
                view.tag = selectedVideoId
                view.loadDataWithBaseURL(
                    "https://www.youtube.com",
                    youtubeEmbedHtml(selectedVideoId),
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        }
    )

    DisposableEffect(webView) {
        val view = webView
        onDispose {
            view?.stopLoading()
            view?.loadUrl("about:blank")
            view?.destroy()
        }
    }
}

private class VmpWebView(
    context: Context,
    onEmbedError: () -> Unit
) : WebView(context) {
    init {
        addJavascriptInterface(VmpJavascriptBridge(this, onEmbedError), "VmpBridge")
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == View.VISIBLE) onResume() else onPause()
    }
}

private class VmpJavascriptBridge(
    private val webView: WebView,
    private val onEmbedError: () -> Unit
) {
    @JavascriptInterface
    fun onError() {
        webView.post { onEmbedError() }
    }
}

private object VmpVideoIdCache {
    private val entries = LinkedHashMap<String, String>()

    @Synchronized
    fun get(key: String): String? = entries[key]

    @Synchronized
    fun remove(key: String) {
        entries.remove(key)
    }

    @Synchronized
    fun put(key: String, videoId: String) {
        entries[key] = videoId
        if (entries.size > 64) {
            entries.keys.firstOrNull()?.let(entries::remove)
        }
    }
}

private fun normalizeVmpText(value: String?): String =
    value.orEmpty().lowercase().replace(Regex("[^a-z0-9]"), "")

private fun youtubeEmbedHtml(videoId: String): String = """
    <!doctype html>
    <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
      <style>
        html, body, #player { margin: 0; padding: 0; width: 100%; height: 100%; overflow: hidden; background: #000; }
      </style>
    </head>
    <body>
      <div id="player"></div>
      <script>
        var vmpPlaying = false;
        var vmpFailureReported = false;
        var vmpPlaybackTimer = null;

        function reportVmpFailure() {
          if (vmpFailureReported) return;
          vmpFailureReported = true;
          if (vmpPlaybackTimer) clearTimeout(vmpPlaybackTimer);
          if (vmpApiTimer) clearTimeout(vmpApiTimer);
          if (window.VmpBridge) window.VmpBridge.onError();
        }

        function onYouTubeIframeAPIReady() {
          if (vmpApiTimer) clearTimeout(vmpApiTimer);
          try {
            new YT.Player('player', {
              width: '100%',
              height: '100%',
              videoId: '$videoId',
              playerVars: {
                controls: 0,
                loop: 1,
                playlist: '$videoId',
                playsinline: 1,
                rel: 0,
                modestbranding: 1,
                enablejsapi: 1,
                origin: 'https://www.youtube.com'
              },
              events: {
                onReady: function(event) {
                  event.target.mute();
                  event.target.playVideo();
                  vmpPlaybackTimer = setTimeout(reportVmpFailure, 12000);
                },
                onStateChange: function(event) {
                  if (event.data === YT.PlayerState.PLAYING) {
                    vmpPlaying = true;
                    if (vmpPlaybackTimer) clearTimeout(vmpPlaybackTimer);
                  }
                },
                onError: reportVmpFailure
              }
            });
          } catch (error) {
            reportVmpFailure();
          }
        }

        // Also catch a blocked or unavailable IFrame API script.
        var vmpApiTimer = setTimeout(reportVmpFailure, 20000);
        window.addEventListener('error', function(event) {
          if (event.target && event.target.tagName === 'SCRIPT') {
            reportVmpFailure();
          }
        }, true);
      </script>
      <script src="https://www.youtube.com/iframe_api" onerror="reportVmpFailure()"></script>
    </body>
    </html>
""".trimIndent()
