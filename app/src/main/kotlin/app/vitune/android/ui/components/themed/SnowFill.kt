package app.vitune.android.ui.components.themed

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * A shallow bed of loose snow contained by the selected navigation capsule.
 * The accelerometer drives its slope and drift when the device is tilted;
 * tab changes add a short inertial slosh as the capsule moves.
 */
@Composable
fun SnowFill(
    selectedIndex: Int,
    modifier: Modifier = Modifier
) {
    var previousIndex by remember { mutableIntStateOf(selectedIndex) }
    var movement by remember { mutableFloatStateOf(0f) }
    var deviceTilt by remember { mutableFloatStateOf(0f) }
    val context = LocalContext.current

    // Read the physical device tilt. No permission is required for the
    // standard accelerometer; gracefully keep the snow still if unavailable.
    DisposableEffect(context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var filteredTilt = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.values.size < 2) return
                // X gravity changes as the phone rolls left/right in portrait.
                val rawTilt = (event.values[0] / 6.0f).coerceIn(-1f, 1f)
                filteredTilt = filteredTilt * 0.82f + rawTilt * 0.18f
                deviceTilt = filteredTilt
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (sensor != null) {
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }

        onDispose {
            manager?.unregisterListener(listener)
        }
    }

    LaunchedEffect(selectedIndex) {
        movement = ((selectedIndex - previousIndex) * 0.85f).coerceIn(-1f, 1f)
        previousIndex = selectedIndex
        delay(420)
        movement = 0f
    }

    val targetSlosh = (deviceTilt + movement).coerceIn(-1f, 1f)
    val slosh by animateFloatAsState(
        targetValue = targetSlosh,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessLow
        ),
        label = "navigationSnowSlosh"
    )
    val transition = rememberInfiniteTransition(label = "navigationSnowDrift")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(5200)),
        label = "navigationSnowPhase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas

        val baseY = height * 0.66f
        val slope = slosh * height * 0.20f
        val wave = height * 0.018f
        val drift = slosh * width * 0.065f + sin(phase) * width * 0.004f

        fun surfaceY(x: Float): Float {
            val normalized = x / width
            return baseY + (normalized - 0.5f) * slope +
                sin(normalized * 2.4f * PI.toFloat() + phase * 0.42f) * wave
        }

        val shadow = Path().apply {
            moveTo(0f, surfaceY(0f) - height * 0.025f)
            cubicTo(
                width * 0.28f, surfaceY(width * 0.28f) - height * 0.005f,
                width * 0.68f, surfaceY(width * 0.68f) - height * 0.045f,
                width, surfaceY(width) - height * 0.018f
            )
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        drawPath(shadow, Color(0xFFBFEAFF).copy(alpha = 0.16f))

        val snow = Path().apply {
            moveTo(0f, surfaceY(0f))
            cubicTo(
                width * 0.22f, surfaceY(width * 0.22f) - height * 0.025f,
                width * 0.38f, surfaceY(width * 0.38f) + height * 0.035f,
                width * 0.54f, surfaceY(width * 0.54f)
            )
            cubicTo(
                width * 0.72f, surfaceY(width * 0.72f) - height * 0.035f,
                width * 0.87f, surfaceY(width * 0.87f) + height * 0.018f,
                width, surfaceY(width)
            )
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        drawPath(
            snow,
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFF8FDFF).copy(alpha = 0.94f),
                    Color(0xFFE7F5FC).copy(alpha = 0.88f),
                    Color(0xFFBFD9E8).copy(alpha = 0.78f)
                ),
                startY = height * 0.62f,
                endY = height
            )
        )

        val crystalPositions = listOf(
            0.08f to 0.02f, 0.17f to 0.07f, 0.29f to 0.01f,
            0.41f to 0.06f, 0.55f to 0.015f, 0.67f to 0.065f,
            0.79f to 0.015f, 0.91f to 0.055f
        )
        crystalPositions.forEachIndexed { index, (fraction, lift) ->
            val x = (width * fraction + drift * (0.35f + index * 0.035f))
                .coerceIn(2.dp.toPx(), width - 2.dp.toPx())
            val y = surfaceY(x) - height * lift
            drawCircle(
                color = Color.White.copy(alpha = 0.78f),
                radius = (if (index % 3 == 0) 1.15f else 0.65f).dp.toPx(),
                center = Offset(x, y)
            )
        }

        repeat(5) { index ->
            val fraction = (0.13f + index * 0.17f + sin(phase + index) * 0.012f)
                .coerceIn(0.04f, 0.96f)
            val x = (width * fraction + drift)
                .coerceIn(1.dp.toPx(), width - 1.dp.toPx())
            val y = surfaceY(x) + height * (0.12f + (index % 2) * 0.10f)
            drawCircle(
                color = Color.White.copy(alpha = 0.50f - index * 0.045f),
                radius = (0.55f + (index % 2) * 0.25f).dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}
