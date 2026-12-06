package app.vitune.android.ui.screens.player

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import app.vitune.android.preferences.PlayerPreferences
import app.vitune.android.utils.thumbnail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val defaultAtmosphereColors = listOf(
    Color(0xFF593D70),
    Color(0xFF344E69),
    Color(0xFF75475B),
    Color(0xFF365D62),
    Color(0xFF765B43)
)

@Composable
internal fun DynamicAtmosphere(
    artworkUri: Uri?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preset = if (PlayerPreferences.atmosphereAutomaticMode) PlayerPreferences.AtmospherePreset.Balanced else PlayerPreferences.atmospherePreset
    val intensity = PlayerPreferences.atmosphereIntensity.coerceIn(0.15f, 1f)
    val batterySaver = PlayerPreferences.atmosphereBatterySaver
    val motionSpeed = if (batterySaver) 0.35f else PlayerPreferences.atmosphereMotionSpeed.coerceIn(0.4f, 1.8f)

    var extractedColors by remember {
        mutableStateOf(defaultAtmosphereColors)
    }

    LaunchedEffect(artworkUri) {
        if (artworkUri == null) {
            extractedColors = defaultAtmosphereColors
            return@LaunchedEffect
        }

        val colors = try {
            withContext(Dispatchers.IO) {
                val request = ImageRequest.Builder(
                    context.applicationContext
                )
                    .data(artworkUri.thumbnail(512))
                    .allowHardware(false)
                    .build()

                val result = context.applicationContext
                    .imageLoader.execute(request)

                if (result !is SuccessResult) {
                    return@withContext emptyList()
                }

                val bitmap = result.image.run {
                    toBitmap(width, height)
                }

                val palette = Palette.from(bitmap)
                    .maximumColorCount(12)
                    .generate()

                listOfNotNull(
                    palette.darkVibrantSwatch,
                    palette.vibrantSwatch,
                    palette.darkMutedSwatch,
                    palette.mutedSwatch,
                    palette.lightVibrantSwatch
                )
                    .distinctBy { it.rgb }
                    .take(5)
                    .map { Color(it.rgb) }
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            emptyList()
        }

        extractedColors = colors.ifEmpty {
            defaultAtmosphereColors
        }
    }

    val color1 by animateColorAsState(
        extractedColors.getOrElse(0) {
            defaultAtmosphereColors[0]
        },
        animationSpec = tween(1400),
        label = "AtmosphereColor1"
    )

    val color2 by animateColorAsState(
        extractedColors.getOrElse(1) {
            defaultAtmosphereColors[1]
        },
        animationSpec = tween(1700),
        label = "AtmosphereColor2"
    )

    val color3 by animateColorAsState(
        extractedColors.getOrElse(2) {
            defaultAtmosphereColors[2]
        },
        animationSpec = tween(2000),
        label = "AtmosphereColor3"
    )

    val color4 by animateColorAsState(
        extractedColors.getOrElse(3) {
            defaultAtmosphereColors[3]
        },
        animationSpec = tween(1900),
        label = "AtmosphereColor4"
    )

    val color5 by animateColorAsState(
        extractedColors.getOrElse(4) {
            defaultAtmosphereColors[4]
        },
        animationSpec = tween(2200),
        label = "AtmosphereColor5"
    )

    val transition = rememberInfiniteTransition(
        label = "LiquidGlass"
    )

    val movement1 by transition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(
            tween((9000 / motionSpeed).toInt(), easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "AtmosphereMovement1"
    )

    val movement2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.18f,
        animationSpec = infiniteRepeatable(
            tween((11000 / motionSpeed).toInt(), easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "AtmosphereMovement2"
    )

    val movement3 by transition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(
            animation = tween((13000 / motionSpeed).toInt(), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AtmosphereMovement3"
    )

    val movement4 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.18f,
        animationSpec = infiniteRepeatable(
            animation = tween((15000 / motionSpeed).toInt(), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AtmosphereMovement4"
    )

    val reflection by transition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            tween((if (batterySaver) 18000 else 7000).div(motionSpeed).toInt(), easing = FastOutSlowInEasing),
            RepeatMode.Restart
        ),
        label = "GlassReflection"
    )

    Canvas(modifier = modifier) {
        val presetBoost = when (preset) {
            PlayerPreferences.AtmospherePreset.Cinematic -> 1.12f
            PlayerPreferences.AtmospherePreset.Liquid -> 1.0f
            PlayerPreferences.AtmospherePreset.Reactive -> 1.18f
            PlayerPreferences.AtmospherePreset.Balanced -> 0.78f
        }
        val alphaScale = intensity * presetBoost * if (batterySaver) 0.62f else 1f
        val radius = size.maxDimension * 0.72f

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    color1.copy(alpha = 0.18f * alphaScale),
                    color2.copy(alpha = 0.14f * alphaScale),
                    color3.copy(alpha = 0.18f * alphaScale)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color1.copy(alpha = 0.48f * alphaScale),
                    Color.Transparent
                ),
                center = Offset(
                    size.width * movement1,
                    size.height * 0.25f
                ),
                radius = radius
            ),
            radius = radius,
            center = Offset(
                size.width * movement1,
                size.height * 0.25f
            )
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color2.copy(alpha = 0.42f * alphaScale),
                    Color.Transparent
                ),
                center = Offset(
                    size.width * movement2,
                    size.height * 0.78f
                ),
                radius = radius
            ),
            radius = radius,
            center = Offset(
                size.width * movement2,
                size.height * 0.78f
            )
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color3.copy(alpha = 0.34f * alphaScale),
                    Color.Transparent
                ),
                center = Offset(
                    size.width * 0.5f,
                    size.height * 0.5f
                ),
                radius = radius * 0.8f
            ),
            radius = radius * 0.8f,
            center = Offset(
                size.width * 0.5f,
                size.height * 0.5f
            )
        )

        // Fourth organic ambient light field
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color4.copy(alpha = 0.27f * alphaScale),
                    Color.Transparent
                ),
                center = Offset(
                    size.width * (0.18f + movement3 * 0.5f),
                    size.height * 0.55f
                ),
                radius = radius * 0.68f
            ),
            radius = radius * 0.68f,
            center = Offset(
                size.width * (0.18f + movement3 * 0.5f),
                size.height * 0.55f
            )
        )

        // Fifth organic ambient light field
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color5.copy(alpha = 0.23f * alphaScale),
                    Color.Transparent
                ),
                center = Offset(
                    size.width * (0.82f - movement4 * 0.25f),
                    size.height * 0.45f
                ),
                radius = radius * 0.58f
            ),
            radius = radius * 0.58f,
            center = Offset(
                size.width * (0.82f - movement4 * 0.25f),
                size.height * 0.45f
            )
        )

        // Soft glass reflection sweep
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = (if (preset == PlayerPreferences.AtmospherePreset.Cinematic) 0.10f else 0.055f) * alphaScale),
                    Color.White.copy(alpha = 0.025f * alphaScale),
                    Color.Transparent
                ),
                start = Offset(
                    size.width * reflection,
                    0f
                ),
                end = Offset(
                    size.width * (reflection + 0.45f),
                    size.height
                )
            )
        )

        // Top glass highlight
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.025f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = size.height * 0.35f
            )
        )

        // Subtle central glass glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.055f * alphaScale),
                    Color.Transparent
                ),
                center = Offset(
                    size.width * 0.5f,
                    size.height * 0.35f
                ),
                radius = size.maxDimension * 0.55f
            ),
            radius = size.maxDimension * 0.55f,
            center = Offset(
                size.width * 0.5f,
                size.height * 0.35f
            )
        )
    }
}
