package app.vitune.android.ui.components.themed

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SnowClear(val point: Offset, val time: Long)

@Composable
fun SnowfallOverlay(modifier: Modifier = Modifier) {
    val clears = remember { mutableStateListOf<SnowClear>() }
    val clock = remember { mutableLongStateOf(0L) }
    val particles = remember {
        List(88) { index ->
            val random = Random(index * 7919 + 31)
            floatArrayOf(
                random.nextFloat(),
                random.nextFloat(),
                1.2f + random.nextFloat() * 2.8f,
                18f + random.nextFloat() * 42f,
                random.nextFloat() * (2f * PI.toFloat())
            )
        }
    }

    LaunchedEffect(Unit) {
        while (isActive) {
            clock.longValue = System.nanoTime() / 1_000_000L
            val now = clock.longValue
            clears.removeAll { now - it.time > 3_200L }
            delay(32L)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val safeVerticalRange = down.position.y > 40.dp.toPx() &&
                        down.position.y < size.height - 100.dp.toPx()
                    val edge = safeVerticalRange && (
                        down.position.x < 72.dp.toPx() ||
                            down.position.x > size.width - 72.dp.toPx()
                        )

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (edge) {
                            if (clears.size >= 64) clears.removeAt(0)
                            clears.add(SnowClear(change.position, System.nanoTime() / 1_000_000L))
                            change.consume()
                        }
                        if (!change.pressed) break
                    }
                }
            }
    ) {
        val now = clock.longValue
        val seconds = now / 1_000f
        val edgeWidth = size.width * 0.10f
        val bottomHeight = size.height * 0.075f

        // Fine, continuously falling white snow.
        particles.forEach { particle ->
            val x = ((particle[0] * size.width) +
                sin(seconds * 0.42f + particle[4]) * 16f +
                cos(seconds * 0.19f + particle[4]) * 5f).mod(size.width.coerceAtLeast(1f))
            val y = ((particle[1] * size.height) + seconds * particle[3])
                .mod(size.height + 12f) - 6f
            val radius = particle[2]
            val alpha = 0.38f + (particle[2] / 4f) * 0.42f
            drawCircle(Color.White.copy(alpha = alpha), radius, Offset(x, y))
        }

        // Settled snow along the window edges. A swipe temporarily clears a small path.
        val edgeDots = 170
        for (index in 0 until edgeDots) {
            val seed = index * 37.17f
            val side = index % 3
            val point = when (side) {
                0 -> Offset(
                    (sin(seed) * 0.5f + 0.5f) * size.width,
                    (cos(seed * 0.7f) * 0.5f + 0.5f) * 12f
                )
                1 -> Offset(
                    (sin(seed) * 0.5f + 0.5f) * edgeWidth,
                    (cos(seed * 0.9f) * 0.5f + 0.5f) * size.height
                )
                else -> Offset(
                    size.width - (sin(seed) * 0.5f + 0.5f) * edgeWidth,
                    (cos(seed * 0.9f) * 0.5f + 0.5f) * size.height
                )
            }
            val cleared = clears.any {
                now - it.time < 3_200L && (it.point - point).getDistance() < 74f
            }
            if (!cleared) {
                drawCircle(
                    Color.White.copy(alpha = 0.62f),
                    1.2f + (index % 4) * 0.55f,
                    point
                )
            }
        }

        // Soft snow caps at the bottom corners, kept translucent so content stays legible.
        val snow = Path().apply {
            moveTo(0f, size.height)
            cubicTo(
                size.width * 0.12f, size.height - bottomHeight * 0.9f,
                size.width * 0.22f, size.height - bottomHeight * 0.15f,
                size.width * 0.38f, size.height - bottomHeight * 0.42f
            )
            cubicTo(
                size.width * 0.58f, size.height - bottomHeight * 0.85f,
                size.width * 0.76f, size.height - bottomHeight * 0.12f,
                size.width, size.height - bottomHeight * 0.72f
            )
            lineTo(size.width, size.height)
            close()
        }
        drawPath(snow, Color.White.copy(alpha = 0.10f))
    }
}
