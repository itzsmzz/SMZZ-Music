package app.vitune.android.ui.screens.stats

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
import androidx.compose.ui.unit.dp
import app.vitune.android.Database
import app.vitune.android.models.EventWithSong
import app.vitune.android.utils.semiBold
import app.vitune.core.ui.LocalAppearance
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class AnalyticsPeriod(val label: String) {
    WEEK("7D"),
    MONTH("30D"),
    YEAR("12M"),
    ALL("All")
}

private data class ListeningBucket(val label: String, val playTimeMs: Long)

@Composable
fun ListeningStatsScreen() {
    val (palette, typography) = LocalAppearance.current
    val events by Database.events().collectAsState(initial = emptyList())
    var period by remember { mutableStateOf(AnalyticsPeriod.WEEK) }

    val now = remember { System.currentTimeMillis() }
    val filteredEvents = remember(events, period) {
        val start = Calendar.getInstance().apply {
            timeInMillis = now
            when (period) {
                AnalyticsPeriod.WEEK -> add(Calendar.DAY_OF_YEAR, -6)
                AnalyticsPeriod.MONTH -> add(Calendar.DAY_OF_YEAR, -29)
                AnalyticsPeriod.YEAR -> add(Calendar.MONTH, -11)
                AnalyticsPeriod.ALL -> timeInMillis = 0L
            }
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        events.filter { it.event.timestamp >= start && it.event.playTime > 0L }
    }

    val totalMs = filteredEvents.sumOf { it.event.playTime.coerceAtLeast(0L) }
    val totalPlays = filteredEvents.size
    val uniqueTracks = filteredEvents.map { it.event.songId }.distinct().size
    val activeDays = filteredEvents.map { dayKey(it.event.timestamp) }.distinct().size
    val hours = totalMs / 3_600_000L
    val minutes = (totalMs / 60_000L) % 60L

    val topTracks = remember(filteredEvents) {
        filteredEvents.groupBy { it.event.songId }.values.mapNotNull { group ->
            val song = group.firstOrNull()?.song ?: return@mapNotNull null
            Triple(song, group.sumOf { it.event.playTime.coerceAtLeast(0L) }, group.size)
        }.sortedByDescending { it.second }.take(5)
    }
    val topArtists = remember(filteredEvents) {
        filteredEvents.groupBy {
            it.song.artistsText?.trim()?.takeIf(String::isNotEmpty) ?: "Unknown artist"
        }.map { (artist, plays) ->
            artist to plays.sumOf { it.event.playTime.coerceAtLeast(0L) }
        }.sortedByDescending { it.second }.take(5)
    }
    val peakHour = remember(filteredEvents) {
        filteredEvents.groupBy {
            Calendar.getInstance().apply { timeInMillis = it.event.timestamp }.get(Calendar.HOUR_OF_DAY)
        }.maxByOrNull { it.value.size }?.key
    }
    val buckets = remember(filteredEvents, period) { buildBuckets(filteredEvents, period, now) }
    val maxBucket = buckets.maxOfOrNull { it.playTimeMs }?.coerceAtLeast(1L) ?: 1L
    val streak = remember(events) { currentStreak(events) }

    Column(
        modifier = Modifier.fillMaxSize().background(palette.background0)
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText("Music Analytics", style = typography.xxl.semiBold.copy(color = palette.text))
            BasicText("Your listening patterns, privately stored on this device.", style = typography.xs.copy(color = palette.textSecondary))
        }

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(palette.background1.copy(alpha = 0.82f))
                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(22.dp)).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AnalyticsPeriod.values().forEach { option ->
                val selected = period == option
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .background(if (selected) palette.accent.copy(alpha = 0.20f) else Color.Transparent)
                        .clickable { period = option }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(option.label, style = typography.xs.semiBold.copy(
                        color = if (selected) palette.accent else palette.textSecondary
                    ))
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(palette.background2, palette.background1, palette.accent.copy(alpha = 0.10f))))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BasicText("TOTAL LISTENING TIME", style = typography.xs.semiBold.copy(color = palette.textSecondary))
            BasicText(
                if (hours > 0L) "${hours}h ${minutes}m" else "${totalMs / 60_000L} min",
                style = typography.xxl.semiBold.copy(color = palette.text)
            )
            BasicText(
                "${totalPlays} plays · ${uniqueTracks} unique tracks",
                style = typography.xs.copy(color = palette.textSecondary)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Active days", activeDays.toString(), Modifier.weight(1f))
            MetricCard("Current streak", "${streak} days", Modifier.weight(1f))
            MetricCard("Peak hour", peakHour?.let(::formatHour) ?: "—", Modifier.weight(1f))
        }

        AnalyticsPanel(title = "Listening activity", subtitle = when (period) {
            AnalyticsPeriod.WEEK -> "Daily listening · last 7 days"
            AnalyticsPeriod.MONTH -> "Daily listening · last 30 days"
            AnalyticsPeriod.YEAR -> "Monthly listening · last 12 months"
            AnalyticsPeriod.ALL -> "Recent monthly activity"
        }) {
            Row(
                modifier = Modifier.fillMaxWidth().height(142.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                buckets.forEach { bucket ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth()
                                .height((5f + 84f * bucket.playTimeMs.toFloat() / maxBucket.toFloat()).dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(if (bucket.playTimeMs > 0L) palette.accent.copy(alpha = 0.86f) else palette.background2)
                        )
                        Spacer(Modifier.height(7.dp))
                        BasicText(bucket.label, style = typography.xs.copy(color = palette.textSecondary))
                    }
                }
            }
            BasicText(
                "Based on recorded listening time",
                style = typography.xs.copy(color = palette.textSecondary)
            )
        }

        AnalyticsPanel(title = "Top tracks", subtitle = "Ranked by listening time") {
            if (topTracks.isEmpty()) {
                EmptyAnalyticsMessage()
            } else {
                topTracks.forEachIndexed { index, (song, playTime, plays) ->
                    RankedRow(
                        rank = index + 1,
                        title = song.title,
                        subtitle = "${song.artistsText.orEmpty().ifBlank { "Unknown artist" }} · ${plays} plays",
                        value = formatListeningTime(playTime)
                    )
                }
            }
        }

        AnalyticsPanel(title = "Top artists", subtitle = "Combined listening time") {
            if (topArtists.isEmpty()) {
                EmptyAnalyticsMessage()
            } else {
                topArtists.forEachIndexed { index, (artist, playTime) ->
                    RankedRow(index + 1, artist, "Artist", formatListeningTime(playTime))
                }
            }
        }

        val recapEvents = remember(events) {
            val start = Calendar.getInstance().apply { add(Calendar.MONTH, -11) }.timeInMillis
            events.filter { it.event.timestamp >= start && it.event.playTime > 0L }
        }
        val recapTotalMs = recapEvents.sumOf { it.event.playTime.coerceAtLeast(0L) }
        val recapHours = recapTotalMs / 3_600_000L
        val recapMinutes = (recapTotalMs / 60_000L) % 60L
        val recapPlays = recapEvents.size
        val recapUniqueTracks = recapEvents.map { it.event.songId }.distinct().size
        val recapActiveDays = recapEvents.map { dayKey(it.event.timestamp) }.distinct().size
        val recapTopTrack = recapEvents.groupBy { it.event.songId }.values
            .maxByOrNull { group -> group.sumOf { it.event.playTime.coerceAtLeast(0L) } }
            ?.firstOrNull()?.song?.title ?: "Not enough data yet"
        val recapTopArtist = recapEvents.groupBy {
            it.song.artistsText?.trim()?.takeIf(String::isNotEmpty) ?: "Unknown artist"
        }.maxByOrNull { (_, group) -> group.sumOf { it.event.playTime.coerceAtLeast(0L) } }?.key
            ?: "Not enough data yet"
        val recapPeakHour = recapEvents.groupBy {
            Calendar.getInstance().apply { timeInMillis = it.event.timestamp }.get(Calendar.HOUR_OF_DAY)
        }.maxByOrNull { it.value.size }?.key
        val monthlyHighlights = remember(recapEvents) {
            recapEvents.groupBy { SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(it.event.timestamp)) }
                .map { (month, monthEvents) ->
                    val time = monthEvents.sumOf { it.event.playTime.coerceAtLeast(0L) }
                    month to "${monthEvents.size} plays · ${formatListeningTime(time)}"
                }.sortedByDescending { pair ->
                    try { SimpleDateFormat("MMM yyyy", Locale.getDefault()).parse(pair.first)?.time ?: 0L }
                    catch (_: Exception) { 0L }
                }.take(4).map { "${it.first}: ${it.second}" }
        }
        val personality = when {
            recapPlays == 0 -> "The New Explorer"
            recapActiveDays >= 20 && recapUniqueTracks >= 80 -> "The Sound Explorer"
            recapActiveDays >= 20 -> "The Daily Listener"
            recapUniqueTracks >= recapPlays * 0.8 -> "The Curious Collector"
            else -> "The Repeat Specialist"
        }
        val soundTown = when (recapPeakHour ?: 12) {
            in 0..4 -> "Midnight District"
            in 5..10 -> "Sunrise Boulevard"
            in 11..16 -> "Golden Hour Square"
            else -> "Afterglow Avenue"
        }

        ShareableRecap(
            listeningTime = if (recapHours > 0L) "${recapHours}h ${recapMinutes}m" else "${recapTotalMs / 60_000L} min",
            plays = recapPlays,
            uniqueTracks = recapUniqueTracks,
            activeDays = recapActiveDays,
            topTrack = recapTopTrack,
            topArtist = recapTopArtist,
            peakHour = recapPeakHour?.let(::formatHour) ?: "not available",
            personality = personality,
            soundTown = soundTown,
            monthlyHighlights = monthlyHighlights
        )

        BasicText(
            "Analytics use playback events already saved in your local MUSIZZZ database. No account or cloud sync is required. Paused play-time tracking may affect totals.",
            style = typography.xs.copy(color = palette.textSecondary)
        )
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    val (palette, typography) = LocalAppearance.current
    Column(
        modifier = modifier.clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(palette.background2, palette.background1)))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(22.dp)).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        BasicText(label, style = typography.xs.copy(color = palette.textSecondary))
        BasicText(value, style = typography.s.semiBold.copy(color = palette.text))
    }
}

@Composable
private fun AnalyticsPanel(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    val (palette, typography) = LocalAppearance.current
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(palette.background1.copy(alpha = 0.78f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(26.dp)).padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText(title, style = typography.m.semiBold.copy(color = palette.text))
            BasicText(subtitle, style = typography.xs.copy(color = palette.textSecondary))
        }
        content()
    }
}

@Composable
private fun RankedRow(rank: Int, title: String, subtitle: String, value: String) {
    val (palette, typography) = LocalAppearance.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        BasicText(rank.toString().padStart(2, '0'), style = typography.s.semiBold.copy(color = palette.accent))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(title, style = typography.s.semiBold.copy(color = palette.text))
            BasicText(subtitle, style = typography.xs.copy(color = palette.textSecondary))
        }
        BasicText(value, style = typography.xs.semiBold.copy(color = palette.textSecondary))
    }
}

@Composable
private fun EmptyAnalyticsMessage() {
    val (palette, typography) = LocalAppearance.current
    BasicText("Keep listening — your rankings will appear here.", style = typography.xs.copy(color = palette.textSecondary))
}

private fun buildBuckets(
    events: List<EventWithSong>,
    period: AnalyticsPeriod,
    now: Long
): List<ListeningBucket> {
    val calendar = Calendar.getInstance().apply { timeInMillis = now }
    val buckets = when (period) {
        AnalyticsPeriod.WEEK -> (6 downTo 0).map { offset ->
            (calendar.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -offset)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
        }
        AnalyticsPeriod.MONTH -> (4 downTo 0).map { offset ->
            (calendar.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -offset * 7)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
        }
        AnalyticsPeriod.YEAR, AnalyticsPeriod.ALL -> (11 downTo 0).map { offset ->
            (calendar.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
        }
    }
    return buckets.mapIndexed { index, start ->
        val end = (start.clone() as Calendar).apply {
            when (period) {
                AnalyticsPeriod.WEEK -> add(Calendar.DAY_OF_YEAR, 1)
                AnalyticsPeriod.MONTH -> add(Calendar.DAY_OF_YEAR, 7)
                AnalyticsPeriod.YEAR, AnalyticsPeriod.ALL -> add(Calendar.MONTH, 1)
            }
        }
        val value = events.filter { it.event.timestamp >= start.timeInMillis && it.event.timestamp < end.timeInMillis }
            .sumOf { it.event.playTime.coerceAtLeast(0L) }
        val label = when (period) {
            AnalyticsPeriod.WEEK -> SimpleDateFormat("EE", Locale.getDefault()).format(Date(start.timeInMillis))
            AnalyticsPeriod.MONTH -> SimpleDateFormat("d", Locale.getDefault()).format(Date(start.timeInMillis))
            AnalyticsPeriod.YEAR, AnalyticsPeriod.ALL -> SimpleDateFormat("MMM", Locale.getDefault()).format(Date(start.timeInMillis))
        }
        ListeningBucket(label, value)
    }
}

private fun currentStreak(events: List<EventWithSong>): Int {
    val active = events.map { dayKey(it.event.timestamp) }.toSet()
    val calendar = Calendar.getInstance()
    val today = dayKey(calendar.timeInMillis)
    calendar.add(Calendar.DAY_OF_YEAR, -1)
    val yesterday = dayKey(calendar.timeInMillis)
    if (today !in active && yesterday !in active) return 0
    if (today !in active) calendar.add(Calendar.DAY_OF_YEAR, 1)
    var streak = 0
    while (dayKey(calendar.timeInMillis) in active) {
        streak++
        calendar.add(Calendar.DAY_OF_YEAR, -1)
    }
    return streak
}

private fun dayKey(timestamp: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(timestamp))

private fun formatHour(hour: Int): String {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, 0)
    }
    return SimpleDateFormat("ha", Locale.getDefault()).format(calendar.time).lowercase(Locale.getDefault())
}

private fun formatListeningTime(milliseconds: Long): String {
    val hours = milliseconds / 3_600_000L
    val minutes = (milliseconds / 60_000L) % 60L
    return if (hours > 0L) "${hours}h ${minutes}m" else "${milliseconds / 60_000L}m"
}
