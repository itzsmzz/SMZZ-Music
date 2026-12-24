package app.vitune.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import app.vitune.android.models.ui.UiMedia
import app.vitune.android.preferences.PlayerPreferences
import app.vitune.android.service.PlayerService
import app.vitune.android.utils.formatAsDuration
import app.vitune.android.utils.semiBold
import app.vitune.core.ui.LocalAppearance
import app.vitune.core.ui.utils.roundedShape
import kotlin.math.PI
import kotlin.math.sin

// TODO: de-couple from binder

@Composable
fun SeekBar(
    binder: PlayerService.Binder,
    position: Long,
    media: UiMedia,
    modifier: Modifier = Modifier,
    color: Color = LocalAppearance.current.colorPalette.text,
    backgroundColor: Color = LocalAppearance.current.colorPalette.background2,
    shape: Shape = 8.dp.roundedShape,
    isActive: Boolean = binder.player.isPlaying,
    alwaysShowDuration: Boolean = false,
    scrubberRadius: Dp = 6.dp,
    style: PlayerPreferences.SeekBarStyle = PlayerPreferences.seekBarStyle,
    range: ClosedRange<Long> = 0L..media.duration
) {
    val validRange = range.endInclusive > range.start
    var scrubbingPosition by remember(media) { mutableStateOf<Long?>(null) }
    val displayedPosition = (scrubbingPosition ?: position).coerceIn(
        range.start,
        if (validRange) range.endInclusive else range.start
    )
    val animatedPosition by animateFloatAsState(
        targetValue = displayedPosition.toFloat(),
        label = ""
    )

    var isDragging by remember { mutableStateOf(false) }

    val onSeekStart: (Long) -> Unit = { target ->
        if (validRange && media.duration != C.TIME_UNSET) scrubbingPosition = target.coerceIn(range)
    }
    val onSeek: (Long) -> Unit = { delta ->
        scrubbingPosition = if (!validRange || media.duration == C.TIME_UNSET) null
        else scrubbingPosition?.let { current ->
            (current.toDouble() + delta.toDouble())
                .coerceIn(range.start.toDouble(), range.endInclusive.toDouble())
                .toLong()
        }
    }
    val onSeekEnd = {
        scrubbingPosition?.let(binder.player::seekTo)
        scrubbingPosition = null
    }

    val innerModifier = modifier
        .pointerInput(range) {
            if (!validRange) return@pointerInput

            detectDrags(
                setIsDragging = { isDragging = it },
                range = range,
                onSeekStart = onSeekStart,
                onSeek = onSeek,
                onSeekEnd = onSeekEnd
            )
        }
        .pointerInput(range) {
            detectTaps(
                range = range,
                onSeekStart = onSeekStart,
                onSeekEnd = onSeekEnd
            )
        }

    when (style) {
        PlayerPreferences.SeekBarStyle.Static -> {
            ClassicSeekBarBody(
                position = scrubbingPosition ?: animatedPosition.toLong(),
                duration = media.duration,
                range = range,
                poiTimestamp = binder.poiTimestamp,
                isDragging = isDragging,
                color = color,
                backgroundColor = backgroundColor,
                showDuration = alwaysShowDuration || scrubbingPosition != null,
                modifier = innerModifier,
                scrubberRadius = scrubberRadius,
                shape = shape
            )
        }

        PlayerPreferences.SeekBarStyle.Wavy -> {
            WavySeekBarBody(
                position = scrubbingPosition ?: animatedPosition.toLong(),
                duration = media.duration,
                range = range,
                poiTimestamp = binder.poiTimestamp,
                isDragging = isDragging,
                color = color,
                backgroundColor = backgroundColor,
                modifier = innerModifier,
                scrubberRadius = scrubberRadius,
                shape = shape,
                showDuration = alwaysShowDuration || scrubbingPosition != null,
                isActive = isActive
            )
        }

        PlayerPreferences.SeekBarStyle.Mixed -> {
            MixedSeekBarBody(
                position = scrubbingPosition ?: animatedPosition.toLong(),
                duration = media.duration,
                range = range,
                poiTimestamp = binder.poiTimestamp,
                isDragging = isDragging,
                color = color,
                backgroundColor = backgroundColor,
                modifier = innerModifier,
                scrubberRadius = scrubberRadius,
                shape = shape,
                showDuration = alwaysShowDuration || scrubbingPosition != null,
                isActive = isActive
            )
        }
    }
}

private fun seekFraction(position: Long, range: ClosedRange<Long>): Float {
    val span = range.endInclusive - range.start
    if (span <= 0L) return 0f
    return ((position.toDouble() - range.start.toDouble()) / span.toDouble()).toFloat().coerceIn(0f, 1f)
}

@Composable
private fun ClassicSeekBarBody(
    position: Long,
    duration: Long,
    poiTimestamp: Long?,
    isDragging: Boolean,
    color: Color,
    backgroundColor: Color,
    scrubberRadius: Dp,
    shape: Shape,
    showDuration: Boolean,
    modifier: Modifier = Modifier,
    range: ClosedRange<Long> = 0L..duration,
    barHeight: Dp = 3.dp,
    scrubberColor: Color = color,
    drawSteps: Boolean = false
) = Column {
    val transition = updateTransition(
        targetState = isDragging,
        label = null
    )

    val currentBarHeight by transition.animateDp(label = "") { if (it) scrubberRadius else barHeight }
    val currentScrubberRadius by transition.animateDp(label = "") { if (it) 0.dp else scrubberRadius }

    Box(
        modifier = modifier
            .padding(horizontal = scrubberRadius)
            .drawWithContent {
                drawContent()

                val fraction = seekFraction(position, range)
                val scrubberPosition = fraction * size.width

                drawCircle(
                    color = scrubberColor,
                    radius = currentScrubberRadius.toPx(),
                    center = center.copy(x = scrubberPosition)
                )

                if (poiTimestamp != null && position < poiTimestamp) drawPoi(
                    range = range,
                    position = poiTimestamp,
                    color = color
                )

                if (drawSteps) for (i in position + 1..range.endInclusive) {
                    val stepPosition = seekFraction(i.toLong(), range) * size.width

                    drawCircle(
                        color = scrubberColor,
                        radius = scrubberRadius.toPx() / 2,
                        center = center.copy(x = stepPosition)
                    )
                }
            }
            .height(scrubberRadius)
    ) {
        Spacer(
            modifier = Modifier
                .height(currentBarHeight)
                .fillMaxWidth()
                .background(color = backgroundColor, shape = shape)
                .align(Alignment.Center)
        )

        Spacer(
            modifier = Modifier
                .height(currentBarHeight)
                .fillMaxWidth(seekFraction(position, range))
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(color.copy(alpha = 0.72f), color, color.copy(alpha = 0.92f))
                    ),
                    shape = shape
                )
                .align(Alignment.CenterStart)
        )
    }

    Duration(
        position = position,
        duration = duration,
        show = showDuration
    )
}

@Composable
private fun WavySeekBarBody(
    position: Long,
    duration: Long,
    poiTimestamp: Long?,
    isDragging: Boolean,
    color: Color,
    backgroundColor: Color,
    shape: Shape,
    showDuration: Boolean,
    modifier: Modifier = Modifier,
    range: ClosedRange<Long> = 0L..duration,
    isActive: Boolean = true,
    scrubberRadius: Dp = 6.dp
) = Column {
    val transition = updateTransition(targetState = isDragging, label = "wavySeekBar")
    val currentScrubberHeight by transition.animateDp(label = "wavyScrubberHeight") {
        if (it) 20.dp else 15.dp
    }
    val fraction = seekFraction(position, range)
    val wavePhase = remember { Animatable(0f) }

    LaunchedEffect(isActive) {
        if (isActive) {
            while (true) {
                wavePhase.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(2200, easing = LinearEasing)
                )
                wavePhase.snapTo(0f)
            }
        } else {
            wavePhase.stop()
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = scrubberRadius)
            .height(28.dp)
    ) {
        val track = wavePath(size = size, progress = wavePhase.value)
        val trackWidth = 3.2.dp.toPx()

        // Both progress states share one Canvas and one path, preventing
        // the waveform and scrubber from being laid out at different heights.
        drawPath(
            path = track,
            color = backgroundColor.copy(alpha = 0.58f),
            style = Stroke(width = trackWidth, cap = StrokeCap.Round)
        )

        if (fraction > 0f) {
            clipRect(right = size.width * fraction) {
                drawPath(
                    path = track,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            color.copy(alpha = 0.82f),
                            color,
                            color.copy(alpha = 0.94f)
                        ),
                        endX = size.width
                    ),
                    style = Stroke(width = trackWidth, cap = StrokeCap.Round)
                )
                drawPath(
                    path = track,
                    color = color.copy(alpha = 0.16f),
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        if (poiTimestamp != null && position <= poiTimestamp) {
            val poiX = seekFraction(poiTimestamp, range) * size.width
            drawRoundRect(
                color = color.copy(alpha = 0.55f),
                topLeft = Offset(poiX - 1.5.dp.toPx(), 0f),
                size = Size(3.dp.toPx(), size.height),
                cornerRadius = CornerRadius(1.5.dp.toPx())
            )
        }

        val scrubberWidth = 5.dp.toPx()
        val scrubberHeight = currentScrubberHeight.toPx()
        val scrubberX = fraction * size.width
        drawRoundRect(
            color = color,
            topLeft = Offset(
                x = (scrubberX - scrubberWidth / 2f).coerceIn(0f, (size.width - scrubberWidth).coerceAtLeast(0f)),
                y = (size.height - scrubberHeight) / 2f
            ),
            size = Size(scrubberWidth, scrubberHeight),
            cornerRadius = CornerRadius(scrubberWidth / 2f)
        )
    }

    Duration(
        position = position,
        duration = duration,
        show = showDuration
    )
}

@Composable
private fun MixedSeekBarBody(
    position: Long,
    duration: Long,
    poiTimestamp: Long?,
    isDragging: Boolean,
    color: Color,
    backgroundColor: Color,
    shape: Shape,
    showDuration: Boolean,
    modifier: Modifier = Modifier,
    range: ClosedRange<Long> = 0L..duration,
    isActive: Boolean = true,
    scrubberRadius: Dp = 6.dp
) = Column {
    val transition = updateTransition(targetState = isDragging, label = "mixedSeekBar")
    val barHeight by transition.animateDp(label = "mixedBarHeight") { if (it) 5.dp else 4.dp }
    val scrubberHeight by transition.animateDp(label = "mixedScrubberHeight") { if (it) 20.dp else 15.dp }
    val fraction = seekFraction(position, range)
    val wavePhase = remember { Animatable(0f) }
    LaunchedEffect(isActive) {
        if (isActive) {
            while (true) {
                wavePhase.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(2200, easing = LinearEasing)
                )
                wavePhase.snapTo(0f)
            }
        } else {
            wavePhase.stop()
        }
    }
    val waveProgress = wavePhase.value

    Box(
        modifier = modifier
            .padding(horizontal = scrubberRadius)
            .height(20.dp)
            .drawWithContent {
                drawContent()
                if (poiTimestamp != null && position <= poiTimestamp) {
                    drawPoi(range = range, position = poiTimestamp, color = color)
                }
                drawScrubber(range = range, position = position, color = color, height = scrubberHeight)
            }
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .background(backgroundColor, shape)
                .align(Alignment.Center)
        )
        Spacer(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(barHeight)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(color.copy(alpha = 0.72f), color, color.copy(alpha = 0.92f))
                    ),
                    shape = shape
                )
                .align(Alignment.CenterStart)
        )
        if (isActive && !isDragging && fraction > 0f) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(12.dp)
                    .align(Alignment.CenterStart)
            ) {
                drawPath(
                    path = wavePath(size = size, progress = waveProgress),
                    color = color.copy(alpha = 0.92f),
                    style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }

    Duration(position = position, duration = duration, show = showDuration)
}

private suspend fun PointerInputScope.detectDrags(
    setIsDragging: (Boolean) -> Unit,
    range: ClosedRange<Long>,
    onSeekStart: (updated: Long) -> Unit,
    onSeek: (delta: Long) -> Unit,
    onSeekEnd: () -> Unit
) {
    var acc = 0f

    detectHorizontalDragGestures(
        onDragStart = { offset ->
            setIsDragging(true)
            if (size.width <= 0 || range.endInclusive <= range.start) {
                setIsDragging(false)
                return@detectHorizontalDragGestures
            }
            val fraction = (offset.x / size.width).coerceIn(0f, 1f)
            onSeekStart((range.start.toDouble() + fraction * (range.endInclusive - range.start).toDouble()).toLong())
        },
        onHorizontalDrag = { _, delta ->
            if (size.width <= 0 || range.endInclusive <= range.start) return@detectHorizontalDragGestures
            acc += delta / size.width * (range.endInclusive - range.start).toFloat()

            if (acc !in -1f..1f) {
                onSeek(acc.toLong())
                acc -= acc.toLong()
            }
        },
        onDragEnd = {
            setIsDragging(false)
            acc = 0f
            onSeekEnd()
        },
        onDragCancel = {
            setIsDragging(false)
            acc = 0f

            onSeekEnd()
        }
    )
}

private suspend fun PointerInputScope.detectTaps(
    range: ClosedRange<Long>,
    onSeekStart: (updated: Long) -> Unit,
    onSeekEnd: () -> Unit
) {
    if (range.endInclusive <= range.start) return

    detectTapGestures(
        onTap = { offset ->
            if (size.width <= 0) return@detectTapGestures
            val fraction = (offset.x / size.width).coerceIn(0f, 1f)
            onSeekStart(
                (range.start.toDouble() + fraction * (range.endInclusive - range.start).toDouble()).toLong()
            )
            onSeekEnd()
        }
    )
}

private fun ContentDrawScope.drawScrubber(
    range: ClosedRange<Long>,
    position: Long,
    color: Color,
    height: Dp
) {
    val scrubberPosition = seekFraction(position, range) * size.width

    val widthPx = 5.dp.toPx()
    val heightPx = height.toPx()

    drawRoundRect(
        color = color,
        topLeft = Offset(
            x = scrubberPosition - widthPx / 2,
            y = (size.height - heightPx) / 2f
        ),
        size = Size(
            width = widthPx,
            height = heightPx
        ),
        cornerRadius = CornerRadius(widthPx / 2)
    )
}

private fun ContentDrawScope.drawPoi(
    range: ClosedRange<Long>,
    position: Long,
    color: Color,
    width: Dp = 4.dp
) {
    val poiPosition = seekFraction(position, range) * size.width

    val widthPx = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(x = poiPosition - widthPx / 2, y = 0f),
        size = Size(width = widthPx, height = size.height),
        cornerRadius = CornerRadius((width / 2).toPx())
    )
}

@Composable
private fun Duration(
    position: Long,
    duration: Long,
    show: Boolean
) = AnimatedVisibility(
    visible = show,
    enter = fadeIn() + expandVertically { -it },
    exit = fadeOut() + shrinkVertically { -it }
) {
    val typography = LocalAppearance.current.typography

    Column {
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            BasicText(
                text = if (PlayerPreferences.showRemaining && duration != C.TIME_UNSET)
                    "-${formatAsDuration((duration - position).coerceAtLeast(0L))}"
                else formatAsDuration(position.coerceAtLeast(0L)),
                style = typography.xxs.semiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable {
                    PlayerPreferences.showRemaining = !PlayerPreferences.showRemaining
                }
            )

            if (duration != C.TIME_UNSET) BasicText(
                text = formatAsDuration(duration),
                style = typography.xxs.semiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun Density.wavePath(
    size: Size,
    progress: Float,
    quality: Float = PlayerPreferences.wavySeekBarQuality.quality
) = Path().apply {
    val width = size.width
    val height = size.height
    val progressTau = progress * 2 * PI.toFloat()
    val scale = 7.dp.toPx()

    val safeScale = scale.coerceAtLeast(1f)
    val safeQuality = quality.coerceAtLeast(0.5f)
    fun f(x: Float): Float {
        val phase = x / safeScale + progressTau
        val layered = sin(phase) * 0.62f + sin(phase * 0.52f + 1.1f) * 0.24f + sin(phase * 1.8f - 0.7f) * 0.14f
        return (0.5f + layered * 0.42f) * height
    }

    moveTo(0f, f(0f))

    var x = 0f
    while (x < width) {
        lineTo(x, f(x))
        x += safeQuality
    }
    lineTo(width, f(width))
}
