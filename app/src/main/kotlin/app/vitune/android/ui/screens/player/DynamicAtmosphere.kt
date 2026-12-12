package app.vitune.android.ui.screens.player

import android.graphics.Color as AndroidColor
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
    modifier: Modifier = Modifier,
    onPrimaryColor: (Color) -> Unit = {}
) {
    val context = LocalContext.current
    val intensity = PlayerPreferences.atmosphereIntensity.coerceIn(0.15f, 1f)
    val glowStrength = PlayerPreferences.atmosphereGlowStrength.coerceIn(0f, 1f)
    val colorBlend = PlayerPreferences.atmosphereColorBlend.coerceIn(0f, 1f)
    val depthLayers = PlayerPreferences.atmosphereDepthLayers.coerceIn(2, 8)
    val reflectionsEnabled = PlayerPreferences.atmosphereReflectionsEnabled
    val depthEnabled = PlayerPreferences.atmosphereDepthEnabled
    val reducedMotion = PlayerPreferences.atmosphereReducedMotion
    val transitionDuration = PlayerPreferences.atmosphereTransitionDuration.coerceIn(400, 4000)
    val performanceProfile = PlayerPreferences.atmospherePerformanceProfile
    val batterySaver = PlayerPreferences.atmosphereBatterySaver ||
        performanceProfile == PlayerPreferences.AtmospherePerformanceProfile.Battery
    val profileMotionScale = when (performanceProfile) {
        PlayerPreferences.AtmospherePerformanceProfile.Quality -> 1.15f
        PlayerPreferences.AtmospherePerformanceProfile.Balanced -> 1f
        PlayerPreferences.AtmospherePerformanceProfile.Battery -> 0.55f
    }
    val motionSpeed = (if (batterySaver || reducedMotion) 0.4f
        else PlayerPreferences.atmosphereMotionSpeed * profileMotionScale)
        .coerceIn(0.4f, 1.8f)

    var extractedColors by remember { mutableStateOf(defaultAtmosphereColors) }

    LaunchedEffect(artworkUri) {
        if (artworkUri == null) {
            extractedColors = defaultAtmosphereColors
            return@LaunchedEffect
        }

        val colors = try {
            withContext(Dispatchers.IO) {
                val request = ImageRequest.Builder(context.applicationContext)
                    .data(artworkUri.thumbnail(512))
                    .allowHardware(false)
                    .build()
                val result = context.applicationContext.imageLoader.execute(request)
                if (result !is SuccessResult) return@withContext emptyList()

                val bitmap = result.image.toBitmap(result.image.width, result.image.height)
                val palette = Palette.from(bitmap).maximumColorCount(12).generate()
                listOfNotNull(
                    palette.darkVibrantSwatch,
                    palette.vibrantSwatch,
                    palette.darkMutedSwatch,
                    palette.mutedSwatch,
                    palette.lightVibrantSwatch
                ).distinctBy { it.rgb }.take(5).map { Color(it.rgb) }
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            emptyList()
        }
        extractedColors = colors.ifEmpty { defaultAtmosphereColors }
    }

    LaunchedEffect(extractedColors) {
        onPrimaryColor(extractedColors.firstOrNull() ?: defaultAtmosphereColors.first())
    }

    val blendedColors = remember(extractedColors, colorBlend) {
        val source = extractedColors.ifEmpty { defaultAtmosphereColors }
        source.mapIndexed { index, color ->
            val next = source[(index + 1) % source.size]
            val mix = colorBlend * 0.35f
            Color(
                red = color.red * (1f - mix) + next.red * mix,
                green = color.green * (1f - mix) + next.green * mix,
                blue = color.blue * (1f - mix) + next.blue * mix,
                alpha = color.alpha
            )
        }
    }
    val color1 by animateColorAsState(blendedColors.getOrElse(0) { defaultAtmosphereColors[0] }, tween((transitionDuration * 0.875f).toInt()), label = "AtmosphereColor1")
    val color2 by animateColorAsState(blendedColors.getOrElse(1) { defaultAtmosphereColors[1] }, tween((transitionDuration * 1.0625f).toInt()), label = "AtmosphereColor2")
    val color3 by animateColorAsState(blendedColors.getOrElse(2) { defaultAtmosphereColors[2] }, tween((transitionDuration * 1.25f).toInt()), label = "AtmosphereColor3")
    val color4 by animateColorAsState(blendedColors.getOrElse(3) { defaultAtmosphereColors[3] }, tween((transitionDuration * 1.1875f).toInt()), label = "AtmosphereColor4")
    val color5 by animateColorAsState(blendedColors.getOrElse(4) { defaultAtmosphereColors[4] }, tween((transitionDuration * 1.375f).toInt()), label = "AtmosphereColor5")

    // Automatic mode selects a visual treatment from the artwork's dominant hue.
    val activePreset = remember(extractedColors, PlayerPreferences.atmosphereAutomaticMode, PlayerPreferences.atmospherePreset) {
        if (!PlayerPreferences.atmosphereAutomaticMode) {
            PlayerPreferences.atmospherePreset
        } else {
            val hsv = FloatArray(3)
            AndroidColor.colorToHSV(extractedColors.firstOrNull()?.toArgb() ?: AndroidColor.GRAY, hsv)
            when (hsv[0]) {
                in 35f..95f -> PlayerPreferences.AtmospherePreset.Liquid
                in 135f..190f -> PlayerPreferences.AtmospherePreset.Aurora
                in 190f..265f -> PlayerPreferences.AtmospherePreset.Reactive
                in 265f..330f -> PlayerPreferences.AtmospherePreset.Cinematic
                else -> PlayerPreferences.AtmospherePreset.Balanced
            }
        }
    }

    val transition = rememberInfiniteTransition(label = "Atmosphere2")
    val driftA by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween((9000 / motionSpeed).toInt(), easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftA"
    )
    val driftB by transition.animateFloat(
        1f, 0f,
        infiniteRepeatable(tween((12000 / motionSpeed).toInt(), easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftB"
    )
    val phase by transition.animateFloat(
        0f, (2f * PI).toFloat(),
        infiniteRepeatable(tween((4200 / motionSpeed).toInt(), easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "pulsePhase"
    )
    val reflection by transition.animateFloat(
        -0.5f, 1.5f,
        infiniteRepeatable(tween((if (batterySaver) 18000 else 7500).div(motionSpeed).toInt()), RepeatMode.Restart),
        label = "reflection"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val max = size.maxDimension
        val alpha = intensity * (0.45f + glowStrength * 0.55f) * if (batterySaver) 0.62f else 1f
        val pulse = (0.5f + 0.5f * sin(phase)).toFloat()

        when (activePreset) {
            PlayerPreferences.AtmospherePreset.Cinematic -> {
                // Deep, directional lighting with a moving cinematic key light.
                drawRect(Brush.verticalGradient(listOf(color2.copy(alpha = 0.32f * alpha), Color.Black.copy(alpha = 0.12f), color1.copy(alpha = 0.2f * alpha))))
                val center = Offset(w * (0.22f + driftA * 0.56f), h * 0.34f)
                drawCircle(Brush.radialGradient(listOf(color1.copy(alpha = 0.72f * alpha), color3.copy(alpha = 0.2f * alpha), Color.Transparent), center, max * 0.78f), max * 0.78f, center)
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.10f * alpha), Color.Transparent), Offset(w * 0.5f, h * 0.18f), max * 0.42f), max * 0.42f, Offset(w * 0.5f, h * 0.18f))
                if (depthEnabled) for (i in 0 until depthLayers) {
                    val y = h * (0.58f + i * 0.075f)
                    drawLine(color2.copy(alpha = (0.075f - i * 0.009f) * alpha), Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
                }
                if (reflectionsEnabled) drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.09f * alpha), Color.Transparent), Offset(w * reflection, 0f), Offset(w * (reflection + 0.34f), h)))
            }

            PlayerPreferences.AtmospherePreset.Liquid -> {
                // Overlapping soft colour fields drift independently like slow liquid.
                drawRect(Brush.linearGradient(listOf(color1.copy(alpha = 0.18f * alpha), color2.copy(alpha = 0.14f * alpha), color3.copy(alpha = 0.2f * alpha)), Offset.Zero, Offset(w, h)))
                val blobs = listOf(
                    Triple(color1, Offset(w * (0.12f + driftA * 0.48f), h * (0.2f + driftB * 0.12f)), 0.78f),
                    Triple(color2, Offset(w * (0.84f - driftB * 0.42f), h * (0.72f - driftA * 0.12f)), 0.72f),
                    Triple(color3, Offset(w * 0.5f, h * (0.42f + driftA * 0.22f)), 0.64f),
                    Triple(color4, Offset(w * (0.18f + driftB * 0.58f), h * 0.52f), 0.55f),
                    Triple(color5, Offset(w * (0.8f - driftA * 0.38f), h * 0.3f), 0.48f)
                )
                blobs.forEach { (color, center, scale) ->
                    val radius = max * scale
                    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.55f * alpha), color.copy(alpha = 0.12f * alpha), Color.Transparent), center, radius), radius, center)
                }
                if (reflectionsEnabled) drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.055f * alpha), Color.Transparent), Offset(w * reflection, 0f), Offset(w * (reflection + 0.28f), h)))
            }

            PlayerPreferences.AtmospherePreset.Reactive -> {
                // Animated pulse field and radial spectrum motif; intentionally independent
                // from the audio pipeline so it cannot interfere with playback or seeking.
                drawRect(Brush.verticalGradient(listOf(color2.copy(alpha = 0.2f * alpha), Color.Black.copy(alpha = 0.08f), color1.copy(alpha = 0.24f * alpha))))
                val center = Offset(w * 0.5f, h * 0.48f)
                val radius = max * (0.22f + pulse * 0.12f)
                drawCircle(Brush.radialGradient(listOf(color1.copy(alpha = (0.4f + pulse * 0.2f) * alpha), color3.copy(alpha = 0.18f * alpha), Color.Transparent), center, radius * 3.2f), radius * 3.2f, center)
                for (i in 0 until 48) {
                    val angle = (i.toFloat() / 48f * 2f * PI).toFloat()
                    val wave = 0.55f + 0.45f * sin(phase * 1.3f + i * 0.47f)
                    val inner = max * (0.22f + wave * 0.035f)
                    val outer = inner + max * (0.035f + pulse * 0.035f)
                    val start = Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner)
                    val end = Offset(center.x + cos(angle) * outer, center.y + sin(angle) * outer)
                    drawLine(color4.copy(alpha = (0.22f + wave * 0.3f) * alpha), start, end, strokeWidth = max * 0.004f)
                }
                for (ring in 1..3) {
                    val r = max * (0.16f + ring * 0.09f + pulse * 0.025f)
                    drawCircle(color3.copy(alpha = (0.12f / ring) * alpha), r, center, style = Stroke(width = max * 0.0025f))
                }
            }

            PlayerPreferences.AtmospherePreset.Aurora -> {
                // Layered aurora ribbons drift independently for a soft northern-light effect.
                drawRect(Brush.verticalGradient(listOf(color2.copy(alpha = 0.22f * alpha), Color.Black.copy(alpha = 0.06f), color1.copy(alpha = 0.2f * alpha))))
                if (depthEnabled) for (layer in 0 until depthLayers) {
                    val progress = layer / depthLayers.toFloat()
                    val baseline = h * (0.18f + progress * 0.11f + driftA * 0.025f)
                    val ribbon = Path().apply {
                        moveTo(-w * 0.08f, baseline)
                        cubicTo(w * 0.22f, baseline - h * (0.12f + driftB * 0.035f), w * 0.48f, baseline + h * 0.1f, w * 0.72f, baseline - h * 0.015f)
                        cubicTo(w * 0.88f, baseline - h * 0.07f, w * 1.02f, baseline + h * 0.035f, w * 1.08f, baseline + h * 0.02f)
                        lineTo(w * 1.08f, baseline + h * (0.16f + progress * 0.025f))
                        cubicTo(w * 0.72f, baseline + h * (0.22f + progress * 0.02f), w * 0.32f, baseline + h * (0.11f + progress * 0.02f), -w * 0.08f, baseline + h * 0.17f)
                        close()
                    }
                    val ribbonColor = if (layer % 2 == 0) color1 else color3
                    drawPath(
                        path = ribbon,
                        brush = Brush.horizontalGradient(listOf(color2.copy(alpha = 0.02f), ribbonColor.copy(alpha = (0.13f - progress * 0.055f) * alpha), color4.copy(alpha = 0.035f * alpha)))
                    )
                }
                val auroraCenter = Offset(w * (0.5f + (driftA - 0.5f) * 0.2f), h * 0.38f)
                drawCircle(Brush.radialGradient(listOf(color3.copy(alpha = 0.28f * alpha), Color.Transparent), auroraCenter, max * 0.72f), max * 0.72f, auroraCenter)
                if (reflectionsEnabled) drawRect(Brush.linearGradient(listOf(Color.Transparent, color5.copy(alpha = 0.07f * alpha), Color.Transparent), Offset(w * reflection, 0f), Offset(w * (reflection + 0.3f), h)))
            }

            PlayerPreferences.AtmospherePreset.Balanced -> {
                // Low-contrast ambient treatment for a restrained default look.
                drawRect(Brush.linearGradient(listOf(color1.copy(alpha = 0.12f * alpha), color2.copy(alpha = 0.1f * alpha), color3.copy(alpha = 0.13f * alpha)), Offset.Zero, Offset(w, h)))
                val c1 = Offset(w * (0.18f + driftA * 0.2f), h * 0.28f)
                val c2 = Offset(w * (0.82f - driftB * 0.2f), h * 0.72f)
                drawCircle(Brush.radialGradient(listOf(color1.copy(alpha = 0.38f * alpha), Color.Transparent), c1, max * 0.66f), max * 0.66f, c1)
                drawCircle(Brush.radialGradient(listOf(color2.copy(alpha = 0.34f * alpha), Color.Transparent), c2, max * 0.62f), max * 0.62f, c2)
                drawCircle(Brush.radialGradient(listOf(color5.copy(alpha = 0.2f * alpha), Color.Transparent), Offset(w * 0.5f, h * 0.5f), max * 0.48f), max * 0.48f, Offset(w * 0.5f, h * 0.5f))
            }
        }
    }
}
