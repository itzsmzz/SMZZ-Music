package app.vitune.android.ui.components.themed

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable

/** Lightweight glass treatment over a backdrop already rendered beneath this surface. */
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
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.135f),
                            Color.White.copy(alpha = 0.035f),
                            Color.White.copy(alpha = 0.065f)
                        )
                    ),
                    cornerRadius = radius
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.24f),
                    cornerRadius = radius,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    ),
                    start = androidx.compose.ui.geometry.Offset(size.width * 0.08f, 1.dp.toPx()),
                    end = androidx.compose.ui.geometry.Offset(size.width * 0.92f, 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
    )
}
