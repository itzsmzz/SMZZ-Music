package app.vitune.android.ui.screens.player
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import app.vitune.android.utils.SynchronizedWordLyrics
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
import app.vitune.android.Database
import app.vitune.android.LocalPlayerServiceBinder
import app.vitune.android.R
import app.vitune.android.models.Lyrics
import app.vitune.android.preferences.PlayerPreferences
import app.vitune.android.query
import app.vitune.android.service.LOCAL_KEY_PREFIX
import app.vitune.android.transaction
import app.vitune.android.ui.components.LocalMenuState
import app.vitune.android.ui.components.themed.CircularProgressIndicator
import app.vitune.android.ui.components.themed.DefaultDialog
import app.vitune.android.ui.components.themed.Menu
import app.vitune.android.ui.components.themed.MenuEntry
import app.vitune.android.ui.components.themed.TextField
import app.vitune.android.ui.components.themed.TextFieldDialog
import app.vitune.android.ui.components.themed.TextPlaceholder
import app.vitune.android.ui.components.themed.ValueSelectorDialogBody
import app.vitune.android.ui.modifiers.verticalFadingEdge
import app.vitune.android.utils.SynchronizedLyrics
import app.vitune.android.utils.SynchronizedLyricsState
import app.vitune.android.utils.center
import app.vitune.android.utils.color
import app.vitune.android.utils.isInPip
import app.vitune.android.utils.medium
import app.vitune.android.utils.semiBold
import app.vitune.android.utils.toast
import app.vitune.core.ui.LocalAppearance
import app.vitune.core.ui.onOverlay
import app.vitune.core.ui.onOverlayShimmer
import app.vitune.core.ui.overlay
import app.vitune.core.ui.utils.dp
import app.vitune.providers.innertube.Innertube
import app.vitune.providers.innertube.models.bodies.NextBody
import app.vitune.providers.innertube.requests.lyrics
import app.vitune.providers.kugou.KuGou
import app.vitune.providers.lrclib.LrcLib
import app.vitune.providers.lrclib.LrcParser
import app.vitune.providers.lrclib.models.Track
import app.vitune.providers.lrclib.toLrcFile
import com.valentinilk.shimmer.shimmer
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@Composable
fun Lyrics(
    mediaId: String,
    isDisplayed: Boolean,
    onDismiss: () -> Unit,
    mediaMetadataProvider: () -> MediaMetadata,
    durationProvider: () -> Long,
    ensureSongInserted: () -> Unit,
    modifier: Modifier = Modifier,
    onMenuLaunch: () -> Unit = { },
    onOpenDialog: (() -> Unit)? = null,
    shouldShowSynchronizedLyrics: Boolean = PlayerPreferences.isShowingSynchronizedLyrics,
    setShouldShowSynchronizedLyrics: (Boolean) -> Unit = {
        PlayerPreferences.isShowingSynchronizedLyrics = it
    },
    shouldKeepScreenAwake: Boolean = PlayerPreferences.lyricsKeepScreenAwake,
    shouldUpdateLyrics: Boolean = true,
    showControls: Boolean = true
) = AnimatedVisibility(
    visible = isDisplayed,
    enter = fadeIn(),
    exit = fadeOut()
) {
    val currentEnsureSongInserted by rememberUpdatedState(ensureSongInserted)
    val currentMediaMetadataProvider by rememberUpdatedState(mediaMetadataProvider)
    val currentDurationProvider by rememberUpdatedState(durationProvider)

    val (colorPalette, typography) = LocalAppearance.current
    val lyricsTextScale = PlayerPreferences.lyricsTextScale.coerceIn(0.75f, 1.5f)
    val lyricsAnimationSpeed = PlayerPreferences.lyricsAnimationSpeed.coerceIn(0.5f, 2f)
    val lyricsAnimationDuration = (260f / lyricsAnimationSpeed).toInt().coerceIn(80, 1000)
    val rgbTransition = rememberInfiniteTransition(label = "lyricsRgb")
    val rgbPrimary by rgbTransition.animateColor(
        initialValue = Color(0xFFFF3B6B),
        targetValue = Color(0xFF8B5CFF),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyricsRgbPrimary"
    )
    val rgbSecondary by rgbTransition.animateColor(
        initialValue = Color(0xFF35D9FF),
        targetValue = Color(0xFFFFC247),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyricsRgbSecondary"
    )
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val binder = LocalPlayerServiceBinder.current
    val density = LocalDensity.current
    val view = LocalView.current

    val pip = isInPip()

    var lyrics by remember { mutableStateOf<Lyrics?>(null) }

    val showSynchronizedLyrics = remember(shouldShowSynchronizedLyrics, lyrics?.synced) {
        val hasRenderableSyncedLines = (
            lyrics?.synced
                ?.takeIf { it.isNotBlank() }
                ?.let { lrc -> LrcParser.parse(lrc)?.toLrcFile()?.lines?.values?.any { line -> line.isNotBlank() } }
            ) == true

        shouldShowSynchronizedLyrics && hasRenderableSyncedLines
    }

    var editing by remember(mediaId, shouldShowSynchronizedLyrics) { mutableStateOf(false) }
    var picking by remember(mediaId, shouldShowSynchronizedLyrics) { mutableStateOf(false) }
    var error by remember(mediaId, shouldShowSynchronizedLyrics) { mutableStateOf(false) }

    val text = remember(lyrics, showSynchronizedLyrics) {
        if (showSynchronizedLyrics) lyrics?.synced else lyrics?.fixed
    }
    var invalidLrc by remember(text) { mutableStateOf(false) }

    DisposableEffect(shouldKeepScreenAwake) {
        view.keepScreenOn = shouldKeepScreenAwake

        onDispose {
            view.keepScreenOn = false
        }
    }

    LaunchedEffect(mediaId, shouldShowSynchronizedLyrics) {
        runCatching {
            withContext(Dispatchers.IO) {
                Database
                    .lyrics(mediaId)
                    .distinctUntilChanged()
                    .cancellable()
                    .collect { currentLyrics ->
                        if (
                            !shouldUpdateLyrics ||
                            (currentLyrics?.fixed != null && currentLyrics.synced != null)
                        ) lyrics = currentLyrics
                        else {
                            val mediaMetadata = currentMediaMetadataProvider()
                            val album = mediaMetadata.albumTitle?.toString()
                            val artist = mediaMetadata.artist?.toString().orEmpty()
                            val title = mediaMetadata.title?.toString().orEmpty().let {
                                if (mediaId.startsWith(LOCAL_KEY_PREFIX)) it
                                    .substringBeforeLast('.')
                                    .trim()
                                else it
                            }

                            // Keep any cached half of the lyrics visible while the missing
                            // version is fetched. This avoids replacing usable lyrics with a
                            // loading placeholder when only one format is cached.
                            lyrics = currentLyrics
                            error = false

                            // Start duration resolution and the independent providers together.
                            // Innertube does not need duration, so it can start immediately.
                            val durationDeferred = async {
                                var duration = withContext(Dispatchers.Main) {
                                    currentDurationProvider()
                                }

                                while (duration == C.TIME_UNSET) {
                                    delay(100.milliseconds)
                                    duration = withContext(Dispatchers.Main) {
                                        currentDurationProvider()
                                    }
                                }
                                duration
                            }

                            val innertubeFixedDeferred = async {
                                currentLyrics?.fixed ?: Innertube
                                    .lyrics(NextBody(videoId = mediaId))
                                    ?.getOrNull()
                            }

                            val plainLrcDeferred = async {
                                currentLyrics?.fixed ?: run {
                                    val duration = durationDeferred.await()
                                    LrcLib.bestLyrics(
                                        artist = artist,
                                        title = title,
                                        duration = duration.milliseconds,
                                        album = album,
                                        synced = false
                                    )?.map { it?.text }?.getOrNull()
                                }
                            }

                            val syncedDeferred = async {
                                currentLyrics?.synced ?: run {
                                    val duration = durationDeferred.await()
                                    LrcLib.bestLyrics(
                                        artist = artist,
                                        title = title,
                                        duration = duration.milliseconds,
                                        album = album
                                    )?.map { it?.text }?.getOrNull() ?: LrcLib.bestLyrics(
                                        artist = artist,
                                        title = title.split("(")[0].trim(),
                                        duration = duration.milliseconds,
                                        album = album
                                    )?.map { it?.text }?.getOrNull() ?: KuGou.lyrics(
                                        artist = artist,
                                        title = title,
                                        duration = duration / 1000
                                    )?.map { it?.value }?.getOrNull()
                                }
                            }

                            // LRCLIB plain and synced lookups now run concurrently. Keep the
                            // original provider priority for plain lyrics: Innertube first.
                            val fixed = currentLyrics?.fixed
                                ?: innertubeFixedDeferred.await()
                                ?: plainLrcDeferred.await()
                            val synced = syncedDeferred.await()

                            Lyrics(
                                songId = mediaId,
                                fixed = fixed.orEmpty(),
                                synced = synced.orEmpty()
                            ).also {
                                this@withContext.ensureActive()
                                lyrics = it

                                transaction {
                                    runCatching {
                                        currentEnsureSongInserted()
                                        Database.upsert(it)
                                    }
                                }
                            }
                        }

                        error =
                            (shouldShowSynchronizedLyrics && lyrics?.synced?.isBlank() == true) ||
                            (!shouldShowSynchronizedLyrics && lyrics?.fixed?.isBlank() == true)
                    }
            }
        }.exceptionOrNull()?.let {
            if (it is CancellationException) throw it
            else it.printStackTrace()
        }
    }

    if (editing) TextFieldDialog(
        hintText = stringResource(R.string.enter_lyrics),
        initialTextInput = (if (shouldShowSynchronizedLyrics) lyrics?.synced else lyrics?.fixed)
            .orEmpty(),
        lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 10),
        isTextInputValid = { true },
        onDismiss = { editing = false },
        onAccept = {
            transaction {
                runCatching {
                    currentEnsureSongInserted()

                    Database.upsert(
                        if (shouldShowSynchronizedLyrics) Lyrics(
                            songId = mediaId,
                            fixed = lyrics?.fixed,
                            synced = it
                        ) else Lyrics(
                            songId = mediaId,
                            fixed = it,
                            synced = lyrics?.synced
                        )
                    )
                }
            }
        }
    )

    if (picking && shouldShowSynchronizedLyrics) {
        var query by rememberSaveable {
            mutableStateOf(
                currentMediaMetadataProvider().title?.toString().orEmpty().let {
                    if (mediaId.startsWith(LOCAL_KEY_PREFIX)) it
                        .substringBeforeLast('.')
                        .trim()
                    else it
                }
            )
        }

        LrcLibSearchDialog(
            query = query,
            setQuery = { query = it },
            onDismiss = { picking = false },
            onPick = {
                runCatching {
                    transaction {
                        Database.upsert(
                            Lyrics(
                                songId = mediaId,
                                fixed = lyrics?.fixed,
                                synced = it.syncedLyrics
                            )
                        )
                    }
                }
            }
        )
    }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onDismiss() })
            }
            .fillMaxSize()
            .background(colorPalette.overlay)
    ) {
        val animatedHeight by animateDpAsState(
            targetValue = this.maxHeight, // `this` needed, thanks Android Lint!
            label = ""
        )

        AnimatedVisibility(
            visible = error,
            enter = slideInVertically { -it },
            exit = slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            BasicText(
                text = stringResource(
                    if (shouldShowSynchronizedLyrics) R.string.synchronized_lyrics_not_available
                    else R.string.lyrics_not_available
                ),
                style = typography.xs.center.medium.color(colorPalette.onOverlay),
                modifier = Modifier
                    .background(Color.Black.copy(0.4f))
                    .padding(all = 8.dp)
                    .fillMaxWidth(),
                maxLines = if (pip) 1 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis
            )
        }

        AnimatedVisibility(
            visible = !text.isNullOrBlank() && !error && invalidLrc && shouldShowSynchronizedLyrics,
            enter = slideInVertically { -it },
            exit = slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            BasicText(
                text = stringResource(R.string.invalid_synchronized_lyrics),
                style = typography.xs.center.medium.color(colorPalette.onOverlay),
                modifier = Modifier
                    .background(Color.Black.copy(0.4f))
                    .padding(all = 8.dp)
                    .fillMaxWidth(),
                maxLines = if (pip) 1 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis
            )
        }

        val lyricsState = rememberSaveable(text) {
            val file = lyrics?.synced?.takeIf { it.isNotBlank() }?.let {
                LrcParser.parse(it)?.toLrcFile()
            }

            SynchronizedLyricsState(
                sentences = file?.lines,
                offset = file?.offset?.inWholeMilliseconds ?: 0L
            )
        }

        val synchronizedLyrics = remember(lyricsState) {
            invalidLrc = showSynchronizedLyrics && lyricsState.sentences == null
            lyricsState.sentences?.let {
                SynchronizedLyrics(it.toImmutableMap()) {
                    binder?.player?.let { player ->
                        player.currentPosition + lyricsState.offset -
                            (lyrics?.startTime ?: 0L)
                    } ?: 0L
                }
            }
        }
val trackDuration = currentDurationProvider().takeIf {
    it != C.TIME_UNSET && it > 0L
}

val wordLines = remember(text, trackDuration) {
    LrcParser.parseWordTimingsWithFallback(text.orEmpty(), trackDuration)
}

val wordLineIndexes = remember(wordLines) {
    wordLines.mapIndexed { index, line ->
        line.timestamp to index
    }.toMap()
}

val synchronizedWordLyrics = remember(wordLines, lyricsState) {
    if (wordLines.isEmpty()) null
    else SynchronizedWordLyrics(wordLines) {
        binder?.player?.let { player ->
            player.currentPosition +
                lyricsState.offset - (lyrics?.startTime ?: 0L)
        } ?: 0L
    }
}

        AnimatedContent(
            targetState = showSynchronizedLyrics,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = ""
        ) { synchronized ->
            val lazyListState = rememberLazyListState()
            if (synchronized) {
                LaunchedEffect(synchronizedLyrics, density, animatedHeight) {
                    val currentSynchronizedLyrics = synchronizedLyrics ?: return@LaunchedEffect
                    val centerOffset = with(density) { (-animatedHeight / 3).roundToPx() }

                    if (PlayerPreferences.lyricsAutoScroll) lazyListState.animateScrollToItem(
                        index = currentSynchronizedLyrics.index + 1,
                        scrollOffset = centerOffset
                    )

                    while (true) {
                        // Sample the playback clock once per display frame so word fills
                        // don't advance in coarse 50 ms jumps or use a future offset.
                        withFrameNanos { }
                        val lineChanged = currentSynchronizedLyrics.update()
                        synchronizedWordLyrics?.update()

                        if (lineChanged && PlayerPreferences.lyricsAutoScroll) {
                            lazyListState.animateScrollToItem(
                                index = currentSynchronizedLyrics.index + 1,
                                scrollOffset = centerOffset
                            )
                        }
                    }
                }

                if (synchronizedLyrics != null) LazyColumn(
                    state = lazyListState,
                    userScrollEnabled = false,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .verticalFadingEdge()
                        .fillMaxWidth()
                ) {
                    item(key = "header", contentType = 0) {
                        Spacer(modifier = Modifier.height(maxHeight))
                    }
                       itemsIndexed(
    items = synchronizedLyrics.sentences.entries.toList()
) { index, entry ->

    val sentence = entry.value
    val wordLineIndex = wordLineIndexes[entry.key] ?: -1

    val isCurrentWordLine =
        wordLineIndex >= 0 &&
            synchronizedWordLyrics?.lineIndex == wordLineIndex

    val activeWordIndex =
        if (isCurrentWordLine) synchronizedWordLyrics?.wordIndex ?: -1
        else -1

    val completedWordIndex =
        if (isCurrentWordLine) synchronizedWordLyrics?.completedWordIndex ?: -1
        else -1
    val rawWordProgress = if (isCurrentWordLine) synchronizedWordLyrics?.wordProgress ?: 0f else 0f
    // Follow the playback clock directly; a second animation layer adds audible-sync lag.
    val playbackWordProgress = rawWordProgress.coerceIn(0f, 1f)

    val isActiveLine = index == synchronizedLyrics.index
    val activeLineColor = when (PlayerPreferences.lyricsColorMode) {
        PlayerPreferences.LyricsColorMode.RGB -> rgbPrimary
        PlayerPreferences.LyricsColorMode.Artwork -> colorPalette.accent
        PlayerPreferences.LyricsColorMode.Manual -> Color(PlayerPreferences.lyricsManualActiveColor)
        PlayerPreferences.LyricsColorMode.Classic -> Color.White
    }
    val inactiveLineColor = if (PlayerPreferences.lyricsColorMode == PlayerPreferences.LyricsColorMode.Manual) {
        Color(PlayerPreferences.lyricsManualInactiveColor)
    } else colorPalette.textDisabled
    val color by animateColorAsState(
        if (isActiveLine) activeLineColor else inactiveLineColor,
        animationSpec = tween(durationMillis = lyricsAnimationDuration),
        label = "lyricsLineColor"
    )
    val lineEmphasis by animateFloatAsState(
        targetValue = if (isActiveLine) when (PlayerPreferences.lyricsAnimationStyle) {
            PlayerPreferences.LyricsAnimationStyle.Pop -> 1.08f
            PlayerPreferences.LyricsAnimationStyle.Karaoke -> 1.02f
            PlayerPreferences.LyricsAnimationStyle.Mixed -> 1.04f
            else -> 1f
        } else 0.86f,
        animationSpec = tween(durationMillis = (320f / lyricsAnimationSpeed).toInt().coerceIn(80, 1200)),
        label = "lyricsLineEmphasis"
    )

                        if (sentence.isBlank()) Image(
                            painter = painterResource(R.drawable.musical_notes),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(color),
                            modifier = Modifier
                                .padding(vertical = 4.dp, horizontal = 32.dp)
                                .size(typography.xs.fontSize.dp)
                        ) else if (PlayerPreferences.wordByWordLyricsEnabled && wordLineIndex >= 0) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = lineEmphasis
                                        scaleY = lineEmphasis
                                        alpha = when {
                                            PlayerPreferences.lyricsAnimationStyle == PlayerPreferences.LyricsAnimationStyle.Fade && !isActiveLine -> 0.35f
                                            PlayerPreferences.lyricsDimInactiveLines -> 0.68f + (lineEmphasis * 0.32f)
                                            else -> 1f
                                        }
                                    }
                                    .padding(vertical = 4.dp, horizontal = 32.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                wordLines[wordLineIndex].words.forEachIndexed { wordIndex, word ->
                                    val fillProgress = when {
                                        wordIndex <= completedWordIndex -> 1f
                                        wordIndex == activeWordIndex -> playbackWordProgress
                                        else -> 0f
                                    }.coerceIn(0f, 1f)
                                    val fillColor = if (PlayerPreferences.lyricsColorMode == PlayerPreferences.LyricsColorMode.RGB) {
                                        rgbPrimary
                                    } else activeLineColor
                                    val wordText = buildAnnotatedString {
                                        val wordStyle = when {
                                            fillProgress >= 1f -> SpanStyle(
                                                fontWeight = FontWeight.Bold,
                                                color = activeLineColor
                                            )
                                            fillProgress <= 0f -> SpanStyle(
                                                fontWeight = FontWeight.Medium,
                                                color = inactiveLineColor
                                            )
                                            else -> SpanStyle(
                                                fontWeight = FontWeight.Bold,
                                                brush = Brush.horizontalGradient(
                                                    colorStops = arrayOf(
                                                        0f to fillColor,
                                                        fillProgress to fillColor,
                                                        (fillProgress + 0.002f).coerceAtMost(1f) to inactiveLineColor,
                                                        1f to inactiveLineColor
                                                    )
                                                )
                                            )
                                        }
                                        withStyle(wordStyle) { append(word.text) }
                                    }
                                    BasicText(
                                        text = wordText,
                                        style = typography.xs.center.medium.color(color).copy(
                                            fontSize = typography.xs.fontSize * lyricsTextScale
                                        )
                                    )
                                }
                            }
                        } else BasicText(
                            text = buildAnnotatedString { append(sentence.toString()) },
                            style = typography.xs.center.medium.color(color).copy(
                                fontSize = typography.xs.fontSize * lyricsTextScale
                            ),
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = lineEmphasis
                                    scaleY = lineEmphasis
                                    alpha = when {
                                        PlayerPreferences.lyricsAnimationStyle == PlayerPreferences.LyricsAnimationStyle.Fade && !isActiveLine -> 0.35f
                                        PlayerPreferences.lyricsDimInactiveLines -> 0.68f + (lineEmphasis * 0.32f)
                                        else -> 1f
                                    }
                                }
                                .padding(vertical = 4.dp, horizontal = 32.dp)
                        )
                    }
                    item(key = "footer", contentType = 0) {
                        Spacer(modifier = Modifier.height(maxHeight))
                    }
                }
            } else BasicText(
                text = lyrics?.fixed.orEmpty(),
                style = typography.xs.center.medium.color(colorPalette.onOverlay).copy(fontSize = typography.xs.fontSize * lyricsTextScale),
                modifier = Modifier
                    .verticalFadingEdge()
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth()
                    .padding(vertical = maxHeight / 4, horizontal = 32.dp)
            )
        }

        if (text == null && !error) Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.shimmer()
        ) {
            repeat(4) {
                TextPlaceholder(
                    color = colorPalette.onOverlayShimmer,
                    modifier = Modifier.alpha(1f - it * 0.2f)
                )
            }
        }

        if (showControls) {
            if (onOpenDialog != null) Image(
                painter = painterResource(R.drawable.expand),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorPalette.onOverlay),
                modifier = Modifier
                    .padding(all = 4.dp)
                    .clickable(
                        indication = ripple(bounded = false),
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {
                            onOpenDialog()
                        }
                    )
                    .padding(all = 8.dp)
                    .size(20.dp)
                    .align(Alignment.BottomStart)
            )

            Image(
                painter = painterResource(R.drawable.ellipsis_horizontal),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorPalette.onOverlay),
                modifier = Modifier
                    .padding(all = 4.dp)
                    .clickable(
                        indication = ripple(bounded = false),
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {
                            onMenuLaunch()
                            menuState.display {
                                Menu {
                                    MenuEntry(
                                        icon = R.drawable.time,
                                        text = stringResource(
                                            if (shouldShowSynchronizedLyrics) R.string.show_unsynchronized_lyrics
                                            else R.string.show_synchronized_lyrics
                                        ),
                                        secondaryText = if (shouldShowSynchronizedLyrics) null
                                        else stringResource(R.string.provided_lyrics_by),
                                        onClick = {
                                            menuState.hide()
                                            setShouldShowSynchronizedLyrics(!shouldShowSynchronizedLyrics)
                                        }
                                    )

                                    MenuEntry(
                                        icon = R.drawable.pencil,
                                        text = stringResource(R.string.edit_lyrics),
                                        onClick = {
                                            menuState.hide()
                                            editing = true
                                        }
                                    )

                                    val errorMsg = stringResource(R.string.no_browser_installed)
                                    MenuEntry(
                                        icon = R.drawable.search,
                                        text = stringResource(R.string.search_lyrics_online),
                                        onClick = {
                                            menuState.hide()
                                            val mediaMetadata = currentMediaMetadataProvider()

                                            try {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_WEB_SEARCH).apply {
                                                        putExtra(
                                                            SearchManager.QUERY,
                                                            "${mediaMetadata.title} ${mediaMetadata.artist} lyrics"
                                                        )
                                                    }
                                                )
                                            } catch (_: ActivityNotFoundException) {
                                                context.toast(errorMsg)
                                            }
                                        }
                                    )

                                    MenuEntry(
                                        icon = R.drawable.sync,
                                        text = stringResource(R.string.refetch_lyrics),
                                        enabled = lyrics != null,
                                        onClick = {
                                            menuState.hide()

                                            transaction {
                                                runCatching {
                                                    currentEnsureSongInserted()

                                                    Database.upsert(
                                                        if (shouldShowSynchronizedLyrics) Lyrics(
                                                            songId = mediaId,
                                                            fixed = lyrics?.fixed,
                                                            synced = null
                                                        ) else Lyrics(
                                                            songId = mediaId,
                                                            fixed = null,
                                                            synced = lyrics?.synced
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    )

                                    if (shouldShowSynchronizedLyrics) {
                                        MenuEntry(
                                            icon = R.drawable.download,
                                            text = stringResource(R.string.pick_from_lrclib),
                                            onClick = {
                                                menuState.hide()
                                                picking = true
                                            }
                                        )
                                        MenuEntry(
                                            icon = R.drawable.play_skip_forward,
                                            text = stringResource(R.string.set_lyrics_start_offset),
                                            secondaryText = stringResource(
                                                R.string.set_lyrics_start_offset_description
                                            ),
                                            onClick = {
                                                menuState.hide()
                                                lyrics?.let {
                                                    val startTime = binder?.player?.currentPosition
                                                    query {
                                                        Database.upsert(it.copy(startTime = startTime))
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    )
                    .padding(all = 8.dp)
                    .size(20.dp)
                    .align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
fun LrcLibSearchDialog(
    query: String,
    setQuery: (String) -> Unit,
    onDismiss: () -> Unit,
    onPick: (Track) -> Unit,
    modifier: Modifier = Modifier
) = DefaultDialog(
    onDismiss = onDismiss,
    horizontalPadding = 0.dp,
    modifier = modifier
) {
    val [_, typography] = LocalAppearance.current

    val tracks = remember { mutableStateListOf<Track>() }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        loading = true
        error = false

        delay(1000.milliseconds)

        LrcLib.lyrics(
            query = query,
            synced = true
        )?.onSuccess { newTracks ->
            tracks.clear()
            tracks.addAll(newTracks.filter { !it.syncedLyrics.isNullOrBlank() })
            loading = false
            error = false
        }?.onFailure {
            loading = false
            error = true
            it.printStackTrace()
        } ?: run { loading = false }
    }

    TextField(
        initialText = query,
        onValueChange = setQuery,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        lineLimits = TextFieldLineLimits.SingleLine,
    )
    Spacer(modifier = Modifier.height(8.dp))

    when {
        loading -> CircularProgressIndicator(
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        error || tracks.isEmpty() -> BasicText(
            text = stringResource(R.string.no_lyrics_found),
            style = typography.s.semiBold.center,
            modifier = Modifier
                .padding(all = 24.dp)
                .align(Alignment.CenterHorizontally)
        )

        else -> ValueSelectorDialogBody(
            onDismiss = onDismiss,
            title = stringResource(R.string.choose_lyric_track),
            selectedValue = null,
            values = tracks.toImmutableList(),
            onValueSelect = {
                transaction {
                    onPick(it)
                    onDismiss()
                }
            },
            valueText = {
                "${it.artistName} - ${it.trackName} (${
                    it.duration.seconds.toComponents { minutes, seconds, _ ->
                        "$minutes:${seconds.toString().padStart(2, '0')}"
                    }
                })"
            }
        )
    }
}
