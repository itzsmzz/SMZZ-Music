package app.vitune.android.ui.screens.stats

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.FileProvider
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.vitune.android.utils.semiBold
import app.vitune.core.ui.LocalAppearance
import java.io.File
import java.io.FileOutputStream

private data class RecapStyle(val name: String, val background: Color, val accent: Color, val text: Color, val subtitle: Color, val gradient: Boolean = false)
private data class RecapSlide(val eyebrow: String, val headline: String, val detail: String)

private val recapStyles = listOf(
    RecapStyle("Liquid Glass", Color(0xFF17191D), Color(0xFFB8D7FF), Color.White, Color(0xFFB8C0CC), true),
    RecapStyle("Midnight", Color(0xFF08090D), Color(0xFF8DA8FF), Color.White, Color(0xFF9BA3B5)),
    RecapStyle("Material You", Color(0xFF25232D), Color(0xFFD0BCFF), Color(0xFFFFF8FF), Color(0xFFD0C6D8), true),
    RecapStyle("Wrapped", Color(0xFF5424C7), Color(0xFFB9FF66), Color.White, Color(0xFFE4D8FF), true),
    RecapStyle("Minimal", Color(0xFFF1F0EC), Color(0xFF242424), Color(0xFF171717), Color(0xFF666666)),
    RecapStyle("Neon Pulse", Color(0xFF090B18), Color(0xFFFF4FCB), Color.White, Color(0xFFC5B8D9), true),
    RecapStyle("Album Canvas", Color(0xFF302A25), Color(0xFFFFC78B), Color.White, Color(0xFFE5D8CC), true),
    RecapStyle("Aurora", Color(0xFF102A35), Color(0xFF80F0D2), Color.White, Color(0xFFB5D9D5), true),
    RecapStyle("Retro", Color(0xFF33251D), Color(0xFFFFB45C), Color(0xFFFFF0D8), Color(0xFFD8BFA3)),
    RecapStyle("Monochrome", Color(0xFF111111), Color(0xFFFFFFFF), Color.White, Color(0xFFBDBDBD))
)

@Composable
fun ShareableRecap(
    listeningTime: String, plays: Int, uniqueTracks: Int, activeDays: Int,
    topTrack: String, topArtist: String, peakHour: String, personality: String,
    soundTown: String, monthlyHighlights: List<String>
) {
    val (palette, typography) = LocalAppearance.current
    val context = LocalContext.current
    var selectedStyle by remember { mutableStateOf(recapStyles.first()) }
    var showPicker by remember { mutableStateOf(false) }
    var slideIndex by remember { mutableIntStateOf(0) }
    val slides = remember(listeningTime, plays, uniqueTracks, activeDays, topTrack, topArtist, peakHour, personality, soundTown, monthlyHighlights) {
        listOf(
            RecapSlide("MUSIZZZ • YOUR RECAP", "Your sound.\nYour year.", "$listeningTime of listening across $plays recorded plays."),
            RecapSlide("ON REPEAT", topTrack, "Your top artist was $topArtist."),
            RecapSlide("YOUR LISTENING RHYTHM", "$activeDays active days", "$uniqueTracks different tracks. Your peak listening hour: $peakHour."),
            RecapSlide("YOUR MUSIC PERSONALITY", personality, "A playful identity calculated from your locally recorded listening patterns."),
            RecapSlide("YOUR SOUND TOWN", soundTown, "A fictional listening-habit identity — not your real-world location."),
            RecapSlide("MONTH BY MONTH", "Your highlights", monthlyHighlights.take(4).joinToString("\n").ifBlank { "Keep listening to build your monthly story." })
        )
    }
    val slide = slides[slideIndex.coerceIn(slides.indices)]
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(palette.background1.copy(alpha = 0.82f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(26.dp)).padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText("Your listening recap", style = typography.m.semiBold.copy(color = palette.text))
            BasicText("Your year in music, as a story you can share.", style = typography.xs.copy(color = palette.textSecondary))
        }
        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(if (selectedStyle.gradient) Brush.linearGradient(listOf(selectedStyle.background, selectedStyle.accent.copy(alpha = 0.48f), selectedStyle.background)) else Brush.linearGradient(listOf(selectedStyle.background, selectedStyle.background)))
                .animateContentSize().clickable { slideIndex = (slideIndex + 1) % slides.size }.padding(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BasicText(slide.eyebrow, style = typography.xs.semiBold.copy(color = selectedStyle.subtitle))
                BasicText(slide.headline, style = typography.xxl.semiBold.copy(color = selectedStyle.text))
                BasicText(slide.detail, style = typography.s.copy(color = selectedStyle.subtitle))
                if (slideIndex == 0) Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    RecapStat(plays.toString(), "PLAYS", selectedStyle.text, selectedStyle.subtitle, typography)
                    RecapStat(uniqueTracks.toString(), "TRACKS", selectedStyle.text, selectedStyle.subtitle, typography)
                    RecapStat(activeDays.toString(), "ACTIVE DAYS", selectedStyle.text, selectedStyle.subtitle, typography)
                }
                BasicText("\${slideIndex + 1} / \${slides.size}  ·  TAP TO ADVANCE", style = typography.xs.semiBold.copy(color = selectedStyle.accent))
                BasicText(selectedStyle.name.uppercase(), style = typography.xs.semiBold.copy(color = selectedStyle.accent))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RecapAction("Previous", Modifier.weight(1f), palette.background2, palette.text, typography) { slideIndex = (slideIndex - 1 + slides.size) % slides.size }
            RecapAction("Next", Modifier.weight(1f), palette.background2, palette.text, typography) { slideIndex = (slideIndex + 1) % slides.size }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RecapAction("Style · \${selectedStyle.name}", Modifier.weight(1f), palette.background2, palette.text, typography) { showPicker = true }
            RecapAction("Share PNG", Modifier, palette.accent.copy(alpha = 0.18f), palette.accent, typography) {
                runCatching {
                    val file = renderRecapSlide(context.cacheDir, slide, selectedStyle)
                    val uri = FileProvider.getUriForFile(context, "\${context.packageName}.fileprovider", file)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, "My MUSIZZZ listening recap")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "Share your MUSIZZZ recap"))
                }.onFailure { android.util.Log.e("MUSIZZZRecap", "Unable to share recap image", it) }
            }
        }
    }
    if (showPicker) AlertDialog(
        onDismissRequest = { showPicker = false },
        title = { BasicText("Choose your recap style", style = typography.m.semiBold.copy(color = palette.text)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                recapStyles.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        pair.forEach { style ->
                            val selected = selectedStyle == style
                            Row(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).background(style.background)
                                    .border(if (selected) 2.dp else 1.dp, if (selected) style.accent else Color.White.copy(alpha = 0.16f), RoundedCornerShape(13.dp))
                                    .clickable { selectedStyle = style }.padding(horizontal = 9.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.clip(RoundedCornerShape(50)).background(style.accent).height(12.dp).weight(0.12f))
                                BasicText(style.name, style = typography.xs.semiBold.copy(color = style.text))
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showPicker = false }) { BasicText("Done", style = typography.s.semiBold.copy(color = palette.accent)) } },
        containerColor = palette.background1
    )
}

@Composable
private fun RecapAction(label: String, modifier: Modifier, background: Color, foreground: Color, typography: app.vitune.core.ui.Typography, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(15.dp)).background(background).clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 13.dp), contentAlignment = Alignment.Center) {
        BasicText(label, style = typography.xs.semiBold.copy(color = foreground))
    }
}

private fun renderRecapSlide(cacheDir: File, slide: RecapSlide, style: RecapStyle): File {
    val folder = File(cacheDir, "wrapped").apply { mkdirs() }
    val file = File(folder, "musizzz-recap-\${System.currentTimeMillis()}.png")
    val bitmap = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(style.background.toArgbInt())
    val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.accent.toArgbInt(); alpha = 42 }
    canvas.drawCircle(940f, 170f, 310f, accent)
    val eyebrow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.accent.toArgbInt(); textSize = 30f; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
    val title = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.text.toArgbInt(); textSize = 82f; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
    val detail = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.subtitle.toArgbInt(); textSize = 38f }
    canvas.drawText("MUSIZZZ • LISTENING RECAP", 78f, 120f, eyebrow)
    canvas.drawText(slide.eyebrow.take(32), 78f, 235f, eyebrow)
    drawWrappedText(canvas, slide.headline, 78f, 390f, title, 900f, 100f)
    drawWrappedText(canvas, slide.detail, 78f, 770f, detail, 900f, 58f)
    val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.subtitle.toArgbInt(); textSize = 28f }
    canvas.drawText("MADE WITH MUSIZZZ · \${style.name.uppercase()}", 78f, 1260f, footer)
    FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bitmap.recycle()
    return file
}

private fun drawWrappedText(canvas: Canvas, text: String, x: Float, startY: Float, paint: Paint, maxWidth: Float, lineHeight: Float) {
    var y = startY
    text.split('\n').forEach { paragraph ->
        var line = ""
        paragraph.split(' ').forEach { word ->
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line, x, y, paint); y += lineHeight; line = word
            } else line = candidate
        }
        if (line.isNotEmpty()) { canvas.drawText(line, x, y, paint); y += lineHeight }
    }
}

private fun Color.toArgbInt(): Int = android.graphics.Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())

@Composable
private fun RecapStat(value: String, label: String, text: Color, subtitle: Color, typography: app.vitune.core.ui.Typography) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        BasicText(value, style = typography.m.semiBold.copy(color = text))
        BasicText(label, style = typography.xs.copy(color = subtitle))
    }
}
