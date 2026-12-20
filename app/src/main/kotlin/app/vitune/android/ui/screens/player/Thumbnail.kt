package app.vitune.android.ui.screens.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Companion.Left
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Companion.Right
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.media3.common.Player
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.media3.common.C
import app.vitune.android.Database
import app.vitune.android.preferences.PlayerPreferences
import app.vitune.android.LocalPlayerServiceBinder
import app.vitune.android.R
import app.vitune.android.service.LoginRequiredException
import app.vitune.android.service.PlayableFormatNotFoundException
import app.vitune.android.service.RestrictedVideoException
import app.vitune.android.service.UnplayableException
import app.vitune.android.service.VideoIdMismatchException
import app.vitune.android.service.isLocal
import app.vitune.android.ui.modifiers.onSwipe
import app.vitune.android.utils.forceSeekToNext
import app.vitune.android.utils.forceSeekToPrevious
import app.vitune.android.utils.isInPip
import app.vitune.android.utils.thumbnail
import app.vitune.android.utils.windowState
import app.vitune.core.ui.Dimensions
import app.vitune.core.ui.LocalAppearance
import app.vitune.core.ui.utils.px
import coil3.compose.SubcomposeAsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.UnknownHostException
import java.nio.channels.UnresolvedAddressException

@Composable
fun Thumbnail(
    isShowingLyrics: Boolean,
    isPlaying: Boolean = false,
    onShowLyrics: (Boolean) -> Unit,
    isShowingStatsForNerds: Boolean,
    onShowStatsForNerds: (Boolean) -> Unit,
    onOpenDialog: () -> Unit,
    likedAt: Long?,
    setLikedAt: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.FillWidth,
    shouldShowSynchronizedLyrics: Boolean = PlayerPreferences.isShowingSynchronizedLyrics,
    setShouldShowSynchronizedLyrics: (Boolean) -> Unit = {
        PlayerPreferences.isShowingSynchronizedLyrics = it
    },
    showLyricsControls: Boolean = true
) {
    val binder = LocalPlayerServiceBinder.current
    val player = binder?.player
    val [colorPalette, _, _, thumbnailShape] = LocalAppearance.current

    val [window, error] = windowState()

    val coroutineScope = rememberCoroutineScope()
    val artworkScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.025f else 0.985f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "artworkPlaybackScale"
    )

    // Living Album Art: slow, restrained tilt and a soft moving reflection.
    // This is a visual-only layer; it does not observe or modify the player.
    val livingArtTransition = rememberInfiniteTransition(label = "livingAlbumArt")
    val livingArtTilt by livingArtTransition.animateFloat(
        initialValue = -0.28f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "livingAlbumArtTilt"
    )
    val livingArtReflection by livingArtTransition.animateFloat(
        initialValue = -0.55f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "livingAlbumArtReflection"
    )
    val density = LocalDensity.current
    val floatingOffset = if (isPlaying) {
        val floatingTransition = rememberInfiniteTransition(label = "artworkFloating")
        val offset by floatingTransition.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "artworkFloatOffset"
        )
        offset
    } else {
        0f
    }
    val transitionState = remember { SeekableTransitionState(false) }
    val transition = rememberTransition(transitionState)
    val opacity by transition.animateFloat(label = "") {
        if (it) 1f else 0f
    }
    val scale by transition.animateFloat(
        label = "",
        transitionSpec = {
            spring(dampingRatio = Spring.DampingRatioLowBouncy)
        }
    ) {
        if (it) 1f else 0f
    }
    val isInPip = isInPip()

    AnimatedContent(
        targetState = window,
        transitionSpec = {
            val duration = 500
            val initial = initialState
            val target = targetState

            if (initial == null || target == null) return@AnimatedContent ContentTransform(
                targetContentEnter = fadeIn(tween(duration)),
                initialContentExit = fadeOut(tween(duration)),
                sizeTransform = null
            )

            val sizeTransform = SizeTransform(clip = false) { _, _ ->
                tween(durationMillis = duration, delayMillis = duration)
            }

            val direction =
                if (target.firstPeriodIndex < initial.firstPeriodIndex) Right else Left

            ContentTransform(
                targetContentEnter = slideIntoContainer(direction, tween(duration)) +
                    fadeIn(tween(duration)) +
                    scaleIn(tween(duration), 0.85f),
                initialContentExit = slideOutOfContainer(direction, tween(duration)) +
                    fadeOut(tween(duration)) +
                    scaleOut(tween(duration), 0.85f),
                sizeTransform = sizeTransform
            )
        },
        modifier = modifier.onSwipe(
            onSwipeLeft = {
                binder?.player?.forceSeekToNext()
            },
            onSwipeRight = {
                binder?.player?.forceSeekToPrevious(seekToStart = false)
            }
        ),
        contentAlignment = Alignment.Center,
        label = ""
    ) { currentWindow ->
        val shadowElevation by animateDpAsState(
            targetValue = if (window == currentWindow) 8.dp else 0.dp,
            animationSpec = tween(
                durationMillis = 500,
                easing = LinearEasing
            ),
            label = ""
        )

        val blurRadius by animateDpAsState(
            targetValue = if (
                isShowingLyrics || error != null || isShowingStatsForNerds
            ) 8.dp else 0.dp,
            animationSpec = tween(500),
            label = ""
        )

        if (currentWindow != null) Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(if (isInPip) RectangleShape else thumbnailShape)
                .shadow(
                    elevation = shadowElevation,
                    shape = thumbnailShape,
                    clip = false
                )
        ) {
            var height by remember { mutableIntStateOf(0) }

            val artworkUri = currentWindow.mediaItem.mediaMetadata.artworkUri
                ?.thumbnail((Dimensions.thumbnails.player.song - 64.dp).px)



            var showSongLogo by remember(currentWindow.mediaItem.mediaId) {
                mutableStateOf(true)
            }
            LaunchedEffect(currentWindow.mediaItem.mediaId) {
                delay(850)
                showSongLogo = false
            }

            // Album artwork with the animated MUSIZZZ note loader.
            SubcomposeAsyncImage(
                model = artworkUri,
                contentDescription = null,
                contentScale = contentScale,
                loading = { MusizzzNoteLoader() },
                error = { MusizzzNoteLoader() },
                modifier = Modifier
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { onShowLyrics(true) },
                            onLongPress = { onShowStatsForNerds(true) },
                            onDoubleTap = {
                                if (likedAt == null) {
                                    setLikedAt(System.currentTimeMillis())
                                }

                                coroutineScope.launch {
                                    val spec = tween<Float>(durationMillis = 500)
                                    transitionState.animateTo(true, spec)
                                    transitionState.animateTo(false, spec)
                                }
                            }
                        )
                    }
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = artworkScale
                        scaleY = artworkScale
                        translationY = with(density) { floatingOffset.dp.toPx() }
                        rotationZ = if (isPlaying) livingArtTilt else 0f
                    }
                    .background(colorPalette.background0)
                    .let {
                        if (blurRadius == 0.dp) it else it.blur(radius = blurRadius)
                    }
                    .animateContentSize()
                    .onGloballyPositioned { coords ->
                        coords.size.height.let {
                            if (it > 0) height = it
                        }
                    }
            )

            // A gentle diagonal sheen makes the cover feel like a living physical surface.
            // It is drawn above the image only, leaving the artwork, gestures and playback untouched.
            if (isPlaying) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.075f),
                                Color.White.copy(alpha = 0.025f),
                                Color.Transparent
                            ),
                            start = Offset(w * livingArtReflection, 0f),
                            end = Offset(w * (livingArtReflection + 0.34f), h)
                        )
                    )
                }
            }

            // Signature transition: chrome M on black, then reveal the new artwork.
            AnimatedVisibility(
                visible = showSongLogo,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(650)),
                modifier = Modifier.matchParentSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.musizzz_logo_liquid_chrome),
                        contentDescription = "MUSIZZZ",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Lyrics(
                mediaId = currentWindow.mediaItem.mediaId,
                isDisplayed = isShowingLyrics && error == null,
                onDismiss = { onShowLyrics(false) },
                ensureSongInserted = {
                    Database.insert(currentWindow.mediaItem)
                },
                mediaMetadataProvider = currentWindow.mediaItem::mediaMetadata,
                durationProvider = {
                    binder?.player?.duration ?: C.TIME_UNSET
                },
                onOpenDialog = onOpenDialog,
                modifier = Modifier.height(height.px.dp),
                shouldShowSynchronizedLyrics = shouldShowSynchronizedLyrics,
                setShouldShowSynchronizedLyrics = setShouldShowSynchronizedLyrics,
                showControls = showLyricsControls
            )

            // Stats overlay
            StatsForNerds(
                mediaId = currentWindow.mediaItem.mediaId,
                isDisplayed = isShowingStatsForNerds && error == null,
                onDismiss = { onShowStatsForNerds(false) },
                modifier = Modifier.height(height.px.dp)
            )

            // Like animation
            Image(
                painter = painterResource(R.drawable.heart),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorPalette.accent),
                modifier = Modifier
                    .fillMaxSize(0.5f)
                    .aspectRatio(1f)
                    .align(Alignment.Center)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        alpha = opacity,
                        shadowElevation = 8.dp.px.toFloat()
                    )
            )

            // Playback error overlay
            PlaybackError(
                isDisplayed = error != null,
                messageProvider = {
                    if (currentWindow.mediaItem.isLocal) {
                        stringResource(R.string.error_local_music_deleted)
                    } else when (error?.cause?.cause) {
                        is UnresolvedAddressException, is UnknownHostException ->
                            stringResource(R.string.error_network)

                        is PlayableFormatNotFoundException ->
                            stringResource(R.string.error_unplayable)

                        is UnplayableException ->
                            stringResource(R.string.error_source_deleted)

                        is LoginRequiredException, is RestrictedVideoException ->
                            stringResource(R.string.error_server_restrictions)

                        is VideoIdMismatchException ->
                            stringResource(R.string.error_id_mismatch)

                        else -> stringResource(R.string.error_unknown_playback)
                    }
                },
                onDismiss = {
                    binder?.player?.prepare()
                },
                modifier = Modifier.height(height.px.dp)
            )
        }
    }
}


@Composable
private fun MusizzzNoteLoader() {
    val pulse = rememberInfiniteTransition(label = "musizzzNoteLoader")
    val alpha by pulse.animateFloat(
        initialValue = 0.58f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "noteAlpha"
    )
    val scale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "noteScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.music_note),
            contentDescription = null,
            modifier = Modifier
                .size(68.dp)
                .graphicsLayer {
                    this.alpha = alpha
                    scaleX = scale
                    scaleY = scale
                }
        )
    }
}
