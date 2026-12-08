package app.vitune.android.ui.screens.player

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.media3.common.Player
import app.vitune.android.R
import app.vitune.android.models.ui.UiMedia
import app.vitune.android.preferences.PlayerPreferences
import app.vitune.android.service.PlayerService
import app.vitune.android.ui.components.SeekBar
import app.vitune.android.ui.components.themed.IconButton
import app.vitune.android.utils.forceSeekToNext
import app.vitune.android.utils.forceSeekToPrevious
import app.vitune.core.ui.LocalAppearance
import coil3.compose.AsyncImage

@Composable
internal fun FullscreenPlayerStyle(
    media: UiMedia,
    artwork: Any?,
    binder: PlayerService.Binder,
    position: Long,
    isPlaying: Boolean,
    likedAt: Long?,
    onToggleLike: () -> Unit,
    onLyrics: () -> Unit,
    onExpandLyrics: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (palette, typography) = LocalAppearance.current
    val accent = Color(0xFFB8E3E2)
    val white = Color.White

    Box(modifier = modifier.fillMaxSize()) {
        AsyncImage(
            model = artwork,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().blur(34.dp)
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x667B8986),
                    0.48f to Color(0x66717B78),
                    0.76f to Color(0xCC252323),
                    1f to Color(0xF51A1718)
                )
            )
        )
        AsyncImage(
            model = artwork,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .align(Alignment.TopCenter)
                .padding(top = 34.dp)
                .height(360.dp)
                .clip(RoundedCornerShape(18.dp))
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText(
                        media.title,
                        style = typography.l.copy(color = white),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    BasicText(
                        media.artist,
                        style = typography.s.copy(color = white.copy(alpha = 0.78f)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    Modifier.size(54.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable(onClick = onToggleLike),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        if (likedAt == null) "♡" else "♥",
                        style = typography.xl.copy(color = white)
                    )
                }
            }

            Spacer(Modifier.height(30.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.size(58.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable { binder.player.forceSeekToPrevious() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("◀|", style = typography.l.copy(color = white))
                }
                Box(
                    Modifier.weight(1f).height(72.dp).clip(RoundedCornerShape(28.dp))
                        .background(accent)
                        .clickable {
                            if (isPlaying) binder.player.pause()
                            else {
                                if (binder.player.playbackState == Player.STATE_IDLE) binder.player.prepare()
                                binder.player.play()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        if (isPlaying) "Ⅱ   Pause" else "▶   Play",
                        style = typography.l.copy(color = Color(0xFF102D2D))
                    )
                }
                Box(
                    Modifier.size(58.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable { binder.player.forceSeekToNext() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("▶|", style = typography.l.copy(color = white))
                }
            }

            Spacer(Modifier.height(24.dp))
            SeekBar(
                binder = binder,
                position = position,
                media = media,
                color = accent,
                backgroundColor = Color.White.copy(alpha = 0.32f),
                style = PlayerPreferences.SeekBarStyle.Wavy,
                alwaysShowDuration = true
            )
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    icon = R.drawable.lyrics,
                    color = white,
                    onClick = onLyrics,
                    modifier = Modifier.size(24.dp)
                )
                IconButton(
                    icon = R.drawable.expand,
                    color = white,
                    onClick = onExpandLyrics,
                    modifier = Modifier.size(24.dp)
                )
                IconButton(
                    icon = R.drawable.ellipsis_horizontal,
                    color = white,
                    onClick = onMore,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
