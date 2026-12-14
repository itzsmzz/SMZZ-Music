package app.vitune.android.ui.screens.player

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import app.vitune.providers.lrclib.LrcParser
import kotlin.math.PI
import kotlin.math.sin

/**
 * Echo-inspired karaoke presentation adapted to MUSIZZZ's existing timed-word model.
 * Playback position and word timing remain owned by SynchronizedWordLyrics.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AnimatedKaraokeLine(
    words: List<LrcParser.TimedWord>,
    activeWordIndex: Int,
    completedWordIndex: Int,
    wordProgress: Float,
    activeColor: Color,
    inactiveColor: Color,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        words.forEachIndexed { index, word ->
            val progress = when {
                index <= completedWordIndex -> 1f
                index == activeWordIndex -> wordProgress.coerceIn(0f, 1f)
                else -> 0f
            }
            AnimatedKaraokeWord(
                text = word.text + if (index < words.lastIndex) " " else "",
                progress = progress,
                isCurrentWord = index == activeWordIndex,
                activeColor = activeColor,
                inactiveColor = inactiveColor,
                style = style
            )
        }
    }
}

@Composable
private fun AnimatedKaraokeWord(
    text: String,
    progress: Float,
    isCurrentWord: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    style: TextStyle
) {
    val safeProgress = progress.coerceIn(0f, 1f)
    val pulse = sin(safeProgress * PI).toFloat()
    val targetLift = if (isCurrentWord) -3.2f * pulse else 0f
    val targetScale = if (isCurrentWord) 1f + 0.018f * pulse else 1f

    val lift by animateFloatAsState(
        targetValue = targetLift,
        animationSpec = tween(
            durationMillis = if (isCurrentWord) 70 else 240,
            easing = FastOutSlowInEasing
        ),
        label = "karaokeWordLift"
    )
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(
            durationMillis = if (isCurrentWord) 70 else 240,
            easing = FastOutSlowInEasing
        ),
        label = "karaokeWordScale"
    )
    val density = LocalDensity.current
    val glowRadius = with(density) { 7.dp.toPx() }

    Box(
        modifier = Modifier.graphicsLayer {
            translationY = lift * density.density
            scaleX = scale
            scaleY = scale
        }
    ) {
        BasicText(
            text = text,
            style = style.copy(color = inactiveColor)
        )

        when {
            safeProgress >= 1f -> BasicText(
                text = text,
                style = style.copy(
                    color = activeColor,
                    shadow = Shadow(
                        color = activeColor.copy(alpha = 0.22f),
                        offset = Offset.Zero,
                        blurRadius = glowRadius
                    )
                )
            )

            safeProgress > 0f -> BasicText(
                text = text,
                style = style.copy(
                    color = activeColor,
                    shadow = Shadow(
                        color = activeColor.copy(alpha = 0.32f),
                        offset = Offset.Zero,
                        blurRadius = glowRadius
                    )
                ),
                modifier = Modifier
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        val width = size.width.coerceAtLeast(1f)
                        val feather = (with(density) { 7.dp.toPx() } / width)
                            .coerceAtLeast(0.002f)
                        val opaqueStop = safeProgress.coerceIn(0.001f, 0.998f)
                        val fadeStop = (opaqueStop + feather).coerceAtMost(1f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Black,
                                    opaqueStop to Color.Black,
                                    fadeStop to Color.Transparent,
                                    1f to Color.Transparent
                                ),
                                startX = 0f,
                                endX = width
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            )
        }
    }
}
