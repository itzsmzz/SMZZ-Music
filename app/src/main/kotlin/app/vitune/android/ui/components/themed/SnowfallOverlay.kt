package app.vitune.android.ui.components.themed

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class SnowClear(val point: Offset, val time: Long)

@Composable
fun SnowfallOverlay(
    clears: List<SnowClear>,
    modifier: Modifier = Modifier
) {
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
            delay(32L)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val now = clock.longValue
        val seconds = now / 1_000f
        val edgeWidth = size.width * 0.10f

        particles.forEach { particle ->
            val x = ((particle[0] * size.width) +
                sin(seconds * 0.42f + particle[4]) * 16f +
                cos(seconds * 0.19f + particle[4]) * 5f).mod(size.width.coerceAtLeast(1f))
            val y = ((particle[1] * size.height) + seconds * particle[3])
                .mod(size.height + 12f) - 6f
            val alpha = 0.38f + (particle[2] / 4f) * 0.42f
            drawCircle(Color.White.copy(alpha = alpha), particle[2], Offset(x, y))
        }

        for (index in 0 until 170) {
            val seed = index * 37.17f
            val side = index % 4
            val horizontal = (sin(seed) * 0.5f + 0.5f) * size.width
            val vertical = (cos(seed * 0.9f) * 0.5f + 0.5f) * size.height
            val point = when (side) {
                0 -> Offset(horizontal, (cos(seed * 0.7f) * 0.5f + 0.5f) * 18f)
                1 -> Offset(horizontal, size.height - (cos(seed * 0.7f) * 0.5f + 0.5f) * 18f)
                2 -> Offset((sin(seed) * 0.5f + 0.5f) * edgeWidth, vertical)
                else -> Offset(size.width - (sin(seed) * 0.5f + 0.5f) * edgeWidth, vertical)
            }
            val cleared = clears.any {
                now - it.time < 3_200L && (it.point - point).getDistance() < 74f
            }
            if (!cleared) {
                drawCircle(Color.White.copy(alpha = 0.62f), 1.2f + (index % 4) * 0.55f, point)
            }
        }
    }
}
