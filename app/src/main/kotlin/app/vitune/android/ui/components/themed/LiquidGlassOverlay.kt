package app.vitune.android.ui.components.themed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lightweight liquid-glass finish for a surface whose artwork atmosphere is already
 * drawn underneath. This intentionally avoids runtime blur and animated drawing.
 */
@Composable
fun LiquidGlassOverlay(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp
) {
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                val radius = CornerRadius(cornerRadius.toPx())
                val borderWidth = 1.dp.toPx()

                // A restrained translucent wash keeps the artwork colours visible.
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = 0.105f),
                            0.22f to Color.White.copy(alpha = 0.025f),
                            0.68f to Color.Black.copy(alpha = 0.018f),
                            1.0f to Color.Black.copy(alpha = 0.075f)
                        )
                    ),
                    cornerRadius = radius
                )

                // Soft upper reflection, fading before it can compete with content.
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = 0.105f),
                            0.16f to Color.White.copy(alpha = 0.035f),
                            0.42f to Color.Transparent
                        )
                    ),
                    cornerRadius = radius
                )

                // Fine outer edge and a quieter inner edge create glass depth.
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.19f),
                    cornerRadius = radius,
                    style = Stroke(width = borderWidth)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.045f),
                    topLeft = Offset(borderWidth, borderWidth),
                    size = androidx.compose.ui.geometry.Size(
                        (size.width - borderWidth * 2f).coerceAtLeast(0f),
                        (size.height - borderWidth * 2f).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius((cornerRadius.toPx() - borderWidth).coerceAtLeast(0f)),
                    style = Stroke(width = 0.6.dp.toPx())
                )

                // A restrained horizontal highlight follows the top edge.
                drawLine(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.18f to Color.White.copy(alpha = 0.11f),
                            0.5f to Color.White.copy(alpha = 0.19f),
                            0.82f to Color.White.copy(alpha = 0.09f),
                            1.0f to Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.07f, borderWidth),
                    end = Offset(size.width * 0.93f, borderWidth),
                    strokeWidth = borderWidth
                )
            }
    )
}
