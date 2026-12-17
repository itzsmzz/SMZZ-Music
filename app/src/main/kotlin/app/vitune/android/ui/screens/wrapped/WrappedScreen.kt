package app.vitune.android.ui.screens.wrapped

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.vitune.android.Database
import app.vitune.android.models.EventWithSong
import app.vitune.android.utils.semiBold
import app.vitune.core.ui.LocalAppearance
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class WrappedPeriod { MONTH, YEAR }

@Composable
fun WrappedScreen() {
    val (palette, typography) = LocalAppearance.current
    val context = LocalContext.current
    val events by Database.events().collectAsState(initial = emptyList())
    var period by remember { mutableStateOf(WrappedPeriod.MONTH) }
    val now = remember { Calendar.getInstance() }
    val filtered = remember(events, period) {
        events.filter { item ->
            val date = Calendar.getInstance().apply { timeInMillis = item.event.timestamp }
            date.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                (period == WrappedPeriod.YEAR || date.get(Calendar.MONTH) == now.get(Calendar.MONTH))
        }
    }
    val totalMs = filtered.sumOf { it.event.playTime.coerceAtLeast(0L) }
    val activeDays = filtered.map {
        Calendar.getInstance().apply { timeInMillis = it.event.timestamp }.get(Calendar.DAY_OF_YEAR)
    }.distinct().size
    val topTracks = filtered.groupBy { it.song.id }
        .values.mapNotNull { group ->
            group.firstOrNull()?.song?.let { song ->
                song to group.sumOf { it.event.playTime.coerceAtLeast(0L) }
            }
        }.sortedByDescending { it.second }.take(5)
    val periodLabel = if (period == WrappedPeriod.MONTH) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())
    } else {
        SimpleDateFormat("yyyy", Locale.getDefault()).format(Date())
    }
    val hours = totalMs / 3_600_000L
    val minutes = (totalMs / 60_000L) % 60L

    Column(
        modifier = Modifier.fillMaxSize().background(palette.background0)
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText("Your music. Your moments.", style = typography.m.semiBold.copy(color = palette.text))
            BasicText("A little recap made from your listening history.", style = typography.xs.copy(color = palette.textSecondary))
        }

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(palette.background1.copy(alpha = 0.8f))
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(22.dp)).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PeriodOption("Monthly", period == WrappedPeriod.MONTH, Modifier.weight(1f)) { period = WrappedPeriod.MONTH }
            PeriodOption("Yearly", period == WrappedPeriod.YEAR, Modifier.weight(1f)) { period = WrappedPeriod.YEAR }
        }

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp))
                .background(Brush.linearGradient(listOf(palette.background2.copy(alpha = 0.98f), palette.background1.copy(alpha = 0.90f), palette.accent.copy(alpha = 0.16f))))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(32.dp)).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText("MUSIZZZ", style = typography.s.semiBold.copy(color = palette.accent))
                Spacer(Modifier.weight(1f))
                BasicText("WRAPPED", style = typography.xs.semiBold.copy(color = palette.textSecondary))
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BasicText(periodLabel, style = typography.xs.copy(color = palette.textSecondary))
                BasicText("Your soundtrack.", style = typography.xl.semiBold.copy(color = palette.text))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WrappedMetric("LISTENING TIME", if (hours > 0) "${hours}h ${minutes}m" else "${totalMs / 60_000L}m", Modifier.weight(1f))
                WrappedMetric("ACTIVE DAYS", activeDays.toString(), Modifier.weight(1f))
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText("YOUR TOP TRACKS", style = typography.xs.semiBold.copy(color = palette.textSecondary))
                if (topTracks.isEmpty()) {
                    BasicText("Your next favourite is waiting to be played.", style = typography.s.copy(color = palette.textSecondary))
                } else {
                    topTracks.take(3).forEachIndexed { index, pair ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BasicText((index + 1).toString().padStart(2, '0'), style = typography.s.semiBold.copy(color = palette.accent))
                            Column(Modifier.weight(1f)) {
                                BasicText(pair.first.title, style = typography.s.semiBold.copy(color = palette.text))
                                BasicText(pair.first.artistsText.orEmpty().ifBlank { "Unknown artist" }, style = typography.xs.copy(color = palette.textSecondary))
                            }
                            BasicText(formatDuration(pair.second), style = typography.xs.copy(color = palette.textSecondary))
                        }
                    }
                }
            }
            BasicText("MADE WITH MUSIZZZ", style = typography.xs.semiBold.copy(color = palette.textSecondary))
        }

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(palette.accent.copy(alpha = 0.22f), palette.background2.copy(alpha = 0.72f))))
                .border(1.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(22.dp))
                .clickable {
                    runCatching {
                        val image = createWrappedImage(periodLabel, hours, minutes, activeDays, topTracks)
                        val directory = File(context.cacheDir, "wrapped").apply { mkdirs() }
                        val file = File(directory, "musizzz-wrapped.png")
                        FileOutputStream(file).use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_TEXT, "My ${periodLabel} music recap with MUSIZZZ 🎧")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share your MUSIZZZ Wrapped"))
                    }
                }.padding(vertical = 16.dp, horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            BasicText("Share your Wrapped  ↗", style = typography.s.semiBold.copy(color = palette.text))
        }

        BasicText(
            "Your recap uses playback events saved on this device. It only includes listening history recorded by MUSIZZZ during the selected period.",
            style = typography.xs.copy(color = palette.textSecondary)
        )
    }
}

@Composable
private fun PeriodOption(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val (palette, typography) = LocalAppearance.current
    Box(
        modifier = modifier.clip(RoundedCornerShape(17.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onClick).padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicText(label, style = typography.s.semiBold.copy(color = if (selected) palette.text else palette.textSecondary))
    }
}

@Composable
private fun WrappedMetric(label: String, value: String, modifier: Modifier) {
    val (palette, typography) = LocalAppearance.current
    Column(
        modifier = modifier.clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.055f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(22.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        BasicText(label, style = typography.xs.copy(color = palette.textSecondary))
        BasicText(value, style = typography.l.semiBold.copy(color = palette.text))
    }
}

private fun createWrappedImage(
    period: String,
    hours: Long,
    minutes: Long,
    activeDays: Int,
    tracks: List<Pair<app.vitune.android.models.Song, Long>>
): Bitmap {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), intArrayOf(0xFF111318.toInt(), 0xFF242A35.toInt(), 0xFF101216.toInt()), null, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    paint.shader = null
    paint.color = 0x223DA9FF
    canvas.drawCircle(930f, 180f, 300f, paint)
    paint.color = 0x18FFFFFF
    canvas.drawRoundRect(RectF(54f, 54f, 1026f, 1296f), 54f, 54f, paint)
    paint.color = 0x44FFFFFF
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 3f
    canvas.drawRoundRect(RectF(54f, 54f, 1026f, 1296f), 54f, 54f, paint)
    paint.style = Paint.Style.FILL
    paint.color = 0xFF9CCBFF.toInt()
    paint.textSize = 42f
    paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
    canvas.drawText("MUSIZZZ", 110f, 155f, paint)
    paint.color = 0xFFB7BEC9.toInt()
    paint.textSize = 30f
    canvas.drawText("YOUR LISTENING RECAP", 110f, 215f, paint)
    paint.color = android.graphics.Color.WHITE
    paint.textSize = 76f
    canvas.drawText(period, 110f, 345f, paint)
    paint.textSize = 54f
    canvas.drawText("Your soundtrack.", 110f, 425f, paint)
    paint.color = 0xFF9CCBFF.toInt()
    paint.textSize = 94f
    canvas.drawText(if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m", 110f, 610f, paint)
    paint.color = 0xFFB7BEC9.toInt()
    paint.textSize = 30f
    canvas.drawText("LISTENING TIME", 110f, 665f, paint)
    paint.color = android.graphics.Color.WHITE
    paint.textSize = 62f
    canvas.drawText(activeDays.toString(), 110f, 805f, paint)
    paint.color = 0xFFB7BEC9.toInt()
    paint.textSize = 30f
    canvas.drawText("ACTIVE DAYS", 110f, 855f, paint)
    paint.color = android.graphics.Color.WHITE
    paint.textSize = 36f
    canvas.drawText("YOUR TOP TRACKS", 110f, 970f, paint)
    paint.textSize = 30f
    tracks.take(3).forEachIndexed { index, pair ->
        val title = pair.first.title.take(30)
        val artist = (pair.first.artistsText ?: "Unknown artist").take(34)
        canvas.drawText("${index + 1}. $title", 110f, 1035f + index * 78f, paint)
        paint.color = 0xFFB7BEC9.toInt()
        paint.textSize = 24f
        canvas.drawText(artist, 155f, 1065f + index * 78f, paint)
        paint.color = android.graphics.Color.WHITE
        paint.textSize = 30f
    }
    paint.color = 0xFF9CCBFF.toInt()
    paint.textSize = 27f
    canvas.drawText("MADE WITH MUSIZZZ", 110f, 1235f, paint)
    return bitmap
}

private fun formatDuration(milliseconds: Long): String {
    val h = milliseconds / 3_600_000L
    val m = (milliseconds / 60_000L) % 60L
    return if (h > 0) "${h}h ${m}m" else "${milliseconds / 60_000L}m"
}
