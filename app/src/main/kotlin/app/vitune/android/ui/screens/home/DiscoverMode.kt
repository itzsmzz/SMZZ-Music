package app.vitune.android.ui.screens.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.vitune.android.Database
import app.vitune.android.LocalPlayerServiceBinder
import app.vitune.android.transaction
import app.vitune.android.ui.components.LocalMenuState
import app.vitune.android.ui.components.themed.NonQueuedMediaItemMenu
import app.vitune.android.utils.asMediaItem
import app.vitune.android.utils.forcePlay
import app.vitune.core.ui.LocalAppearance
import app.vitune.providers.innertube.Innertube
import app.vitune.providers.innertube.models.NavigationEndpoint
import app.vitune.android.utils.semiBold
import coil3.compose.AsyncImage
import kotlin.math.absoluteValue

@Composable
fun DiscoverMode(
    songs: List<Innertube.SongItem>,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit
) {
    val (palette, typography) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current
    var index by rememberSaveable { mutableIntStateOf(0) }
    var dragOffset by remember(index) { mutableFloatStateOf(0f) }
    val cardRotation by animateFloatAsState(
        targetValue = (dragOffset / 35f).coerceIn(-12f, 12f),
        animationSpec = tween(90, easing = FastOutSlowInEasing),
        label = "discover-card-rotation"
    )
    val cardScale by animateFloatAsState(
        targetValue = 1f - (dragOffset.absoluteValue / 4200f).coerceIn(0f, 0.08f),
        animationSpec = tween(90, easing = FastOutSlowInEasing),
        label = "discover-card-scale"
    )
    val availableSongs = remember(songs) { songs.distinctBy { it.key } }

    fun skip() {
        dragOffset = 0f
        index = (index + 1).coerceAtMost(availableSongs.size)
    }

    fun like(song: Innertube.SongItem) {
        transaction {
            Database.insert(song.asMediaItem)
            Database.like(songId = song.key, likedAt = System.currentTimeMillis())
        }
        skip()
    }

    fun play(song: Innertube.SongItem) {
        val mediaItem = song.asMediaItem
        binder?.stopRadio()
        binder?.player?.forcePlay(mediaItem)
        binder?.setupRadio(NavigationEndpoint.Endpoint.Watch(videoId = mediaItem.mediaId))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(palette.background0, palette.background1, palette.background0)
                    )
                )
                .padding(horizontal = 22.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        BasicText("DISCOVER MODE", style = typography.xs.copy(color = palette.accent))
                        BasicText(
                            "Find your next favourite",
                            style = typography.l.semiBold.copy(color = palette.text)
                        )
                    }
                    BasicText(
                        "✕",
                        style = typography.l.copy(color = palette.text),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .padding(10.dp)
                    )
                }

                Spacer(Modifier.height(20.dp))

                if (index < availableSongs.size) {
                    val song = availableSongs[index]
                    val title = song.info?.name ?: "Unknown track"
                    val artists = song.authors.orEmpty()
                        .mapNotNull { it.name }
                        .joinToString(", ")
                        .ifBlank { "Unknown artist" }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationX = dragOffset
                                rotationZ = cardRotation
                                scaleX = cardScale
                                scaleY = cardScale
                            }
                            .pointerInput(index, availableSongs.size) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { change, amount ->
                                        change.consume()
                                        dragOffset = (dragOffset + amount).coerceIn(-420f, 420f)
                                    },
                                    onDragEnd = {
                                        when {
                                            dragOffset > 110f -> like(song)
                                            dragOffset < -110f -> skip()
                                            else -> dragOffset = 0f
                                        }
                                    },
                                    onDragCancel = { dragOffset = 0f }
                                )
                            }
                            .clip(RoundedCornerShape(30.dp))
                            .background(palette.background2)
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.12f),
                                RoundedCornerShape(30.dp)
                            )
                    ) {
                        AsyncImage(
                            model = song.thumbnail?.url?.toString(),
                            contentDescription = "Album artwork for $title",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.42f to Color.Black.copy(alpha = 0.12f),
                                        1f to Color.Black.copy(alpha = 0.90f)
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(22.dp)
                        ) {
                            BasicText(
                                text = title,
                                style = typography.xxl.semiBold.copy(color = Color.White),
                                maxLines = 2
                            )
                            BasicText(
                                text = artists,
                                style = typography.m.copy(color = Color.White.copy(alpha = 0.82f)),
                                modifier = Modifier.padding(top = 6.dp),
                                maxLines = 2
                            )
                            BasicText(
                                text = "TAP TO PLAY",
                                style = typography.xs.semiBold.copy(color = Color.White.copy(alpha = 0.72f)),
                                modifier = Modifier.padding(top = 18.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { play(song) }
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DiscoverAction(
                            symbol = "↶",
                            label = "Skip",
                            tint = palette.textSecondary,
                            onClick = ::skip
                        )
                        DiscoverAction(
                            symbol = "▶",
                            label = "Play",
                            tint = palette.accent,
                            onClick = { play(song) },
                            prominent = true
                        )
                        DiscoverAction(
                            symbol = "♥",
                            label = "Like",
                            tint = Color(0xFFFF6B83),
                            onClick = { like(song) }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(palette.background2)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((index + 1f) / availableSongs.size.coerceAtLeast(1))
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = "${index + 1} / ${availableSongs.size}",
                            style = typography.xs.copy(color = palette.textSecondary)
                        )
                        BasicText(
                            text = "More options",
                            style = typography.xs.copy(color = palette.accent),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    menuState.display {
                                        NonQueuedMediaItemMenu(
                                            onDismiss = menuState::hide,
                                            mediaItem = song.asMediaItem
                                        )
                                    }
                                }
                                .padding(10.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                    BasicText(
                        "You've reached the end",
                        style = typography.xxl.semiBold.copy(
                            color = palette.text,
                            textAlign = TextAlign.Center
                        )
                    )
                    BasicText(
                        "Refresh to get another batch of discoveries.",
                        style = typography.s.copy(
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Spacer(Modifier.height(18.dp))
                    DiscoverAction(
                        symbol = "↻",
                        label = "Refresh",
                        tint = palette.accent,
                        onClick = {
                            index = 0
                            onRefresh()
                        },
                        prominent = true
                    )
                    Spacer(Modifier.weight(1f))
                }

                BasicText(
                    text = "Swipe right to like  •  swipe left to skip",
                    style = typography.xs.copy(color = palette.textSecondary),
                    modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun DiscoverAction(
    symbol: String,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    prominent: Boolean = false
) {
    val (palette, typography) = LocalAppearance.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .background(
                if (prominent) palette.accent.copy(alpha = 0.16f)
                else palette.background2.copy(alpha = 0.65f)
            )
            .border(
                1.dp,
                tint.copy(alpha = 0.22f),
                RoundedCornerShape(22.dp)
            )
            .padding(horizontal = if (prominent) 25.dp else 20.dp, vertical = 12.dp)
    ) {
        BasicText(
            text = symbol,
            style = typography.xxl.semiBold.copy(color = tint)
        )
        BasicText(
            text = label,
            style = typography.xs.copy(color = palette.text),
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
