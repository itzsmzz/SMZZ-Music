package app.vitune.android.ui.screens.welcome

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val NoteBackground = Color(0xFF050609)
private val NotePrimary = Color(0xFFB9DFFF)
private val NoteRipple = Color(0xFF75BFFF)

/**
 * Short Material You-inspired startup motion.
 * Draws the note directly so it stays crisp without loading an icon font or image.
 */
@Composable
fun StartupMusicNoteAnimation(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = remember { Animatable(0.72f) }
    val rotation = remember { Animatable(-12f) }
    val alpha = remember { Animatable(1f) }
    val ripple = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.48f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        ripple.animateTo(1f, tween(520))
        repeat(3) {
            rotation.animateTo(7f, tween(85))
            rotation.animateTo(-6f, tween(100))
        }
        rotation.animateTo(0f, spring(dampingRatio = 0.42f))
        scale.animateTo(1.06f, spring(dampingRatio = 0.55f))
        delay(220)
        alpha.animateTo(0f, tween(320))
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NoteBackground),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(164.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    rotationZ = rotation.value
                    this.alpha = alpha.value
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(NoteRipple.copy(alpha = 0.18f), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.52f
                ),
                radius = size.minDimension * 0.52f,
                center = center
            )
            val radius = size.minDimension * 0.39f
            if (ripple.value > 0f) {
                drawCircle(
                    color = NoteRipple.copy(alpha = (1f - ripple.value) * 0.22f),
                    radius = radius * (0.72f + ripple.value * 0.65f),
                    center = center,
                    style = Stroke(width = 2.2.dp.toPx())
                )
                drawCircle(
                    color = NoteRipple.copy(alpha = (1f - ripple.value) * 0.10f),
                    radius = radius * (0.55f + ripple.value * 0.42f),
                    center = center,
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            val stemX = size.width * 0.59f
            val topY = size.height * 0.20f
            val barY = size.height * 0.27f
            val headY = size.height * 0.66f
            val headWidth = size.width * 0.23f
            val headHeight = size.height * 0.15f

            // Rounded, custom-drawn double-note silhouette.
            drawLine(
                color = NotePrimary,
                start = Offset(stemX, topY),
                end = Offset(stemX, headY),
                strokeWidth = size.width * 0.075f,
                cap = StrokeCap.Round
            )
            val flag = Path().apply {
                moveTo(stemX, topY + size.height * 0.015f)
                cubicTo(
                    size.width * 0.78f, size.height * 0.18f,
                    size.width * 0.80f, size.height * 0.27f,
                    size.width * 0.61f, barY
                )
            }
            drawPath(
                path = flag,
                color = NotePrimary,
                style = Stroke(
                    width = size.width * 0.075f,
                    cap = StrokeCap.Round
                )
            )

            rotate(-18f, pivot = Offset(stemX - size.width * 0.13f, headY)) {
                drawOval(
                    color = NotePrimary,
                    topLeft = Offset(stemX - size.width * 0.31f, headY - headHeight / 2f),
                    size = Size(headWidth, headHeight)
                )
            }
        }
    }
}
