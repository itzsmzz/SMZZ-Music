package app.vitune.android.ui.components.themed

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import app.vitune.android.preferences.AppearancePreferences
import kotlin.math.PI
import kotlin.math.sin

/**
 * Decorative snow resting on a control's upper edge.
 * Canvas is draw-only, so it never consumes taps or gestures.
 */
@Composable
fun SnowCap(modifier: Modifier = Modifier) {
    if (!AppearancePreferences.snowfallEnabled && !isChristmasSnowfallPeriod()) return

    val transition = rememberInfiniteTransition(label = "snow-cap")
    val slide by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200),
            repeatMode = RepeatMode.Restart
        ),
        label = "snow-slide"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        val cap = Path().apply {
            moveTo(0f, size.height * 0.16f)
            cubicTo(
                size.width * 0.18f, size.height * 0.02f,
                size.width * 0.34f, size.height * 0.19f,
                size.width * 0.53f, size.height * 0.11f
            )
            cubicTo(
                size.width * 0.72f, size.height * 0.025f,
                size.width * 0.83f, size.height * 0.18f,
                size.width, size.height * 0.10f
            )
            lineTo(size.width, size.height * 0.23f)
            cubicTo(
                size.width * 0.79f, size.height * 0.30f,
                size.width * 0.66f, size.height * 0.19f,
                size.width * 0.49f, size.height * 0.24f
            )
            cubicTo(
                size.width * 0.29f, size.height * 0.31f,
                size.width * 0.15f, size.height * 0.18f,
                0f, size.height * 0.27f
            )
            close()
        }

        drawPath(cap, Color.White.copy(alpha = 0.76f))
        drawLine(
            color = Color.White.copy(alpha = 0.58f),
            start = Offset(size.width * 0.04f, size.height * 0.16f),
            end = Offset(size.width * 0.96f, size.height * 0.11f),
            strokeWidth = 1.dp.toPx()
        )

        val driftX = size.width * (0.73f + slide * 0.20f)
        val driftY = size.height * (0.25f + 0.06f * sin(slide * 2f * PI.toFloat()))
        drawCircle(
            color = Color.White.copy(alpha = 0.88f),
            radius = 1.35f.dp.toPx(),
            center = Offset(driftX, driftY)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.48f),
            radius = 0.8f.dp.toPx(),
            center = Offset(size.width * 0.18f, size.height * 0.31f)
        )
    }
}
