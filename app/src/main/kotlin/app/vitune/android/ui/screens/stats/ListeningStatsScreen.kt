package app.vitune.android.ui.screens.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.vitune.android.Database
import app.vitune.core.ui.LocalAppearance
import app.vitune.android.utils.semiBold
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ListeningStatsScreen() {
    val (palette, typography) = LocalAppearance.current
    val events by Database.events().collectAsState(initial = emptyList())
    val trackedSongsFlow = remember {
        combine(
            Database.songsByPlayTimeDesc(),
            Database.localSongsByPlayTimeDesc()
        ) { online, local ->
            (online + local).sortedByDescending { it.totalPlayTimeMs }
        }
    }
    val trackedSongs by trackedSongsFlow.collectAsState(initial = emptyList())

    val totalListeningMs = trackedSongs.sumOf { it.totalPlayTimeMs }
    val totalHours = totalListeningMs / 3_600_000L
    val totalMinutes = (totalListeningMs / 60_000L) % 60L
    val topSongs = trackedSongs.filter { it.totalPlayTimeMs > 0L }.take(5)
    val week = remember(events) {
        val start = (Calendar.getInstance()).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }
        val formatter = SimpleDateFormat("EE", Locale.getDefault())
        (0..6).map { offset ->
            val day = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val nextDay = (day.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
            val count = events.count {
                it.event.timestamp >= day.timeInMillis && it.event.timestamp < nextDay.timeInMillis
            }
            formatter.format(Date(day.timeInMillis)) to count
        }
    }
    val maxDay = (week.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background0)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText(
                "Your listening, in numbers",
                style = typography.m.semiBold.copy(color = palette.text)
            )
            BasicText(
                "Private insights stored on this device",
                style = typography.xs.copy(color = palette.textSecondary)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                modifier = Modifier.weight(1f),
                label = "Listening time",
                value = if (totalHours > 0) "${totalHours}h ${totalMinutes}m" else "${totalListeningMs / 60_000L}m"
            )
            StatCard(
                modifier = Modifier.weight(1f),
                label = "Plays recorded",
                value = events.size.toString()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(palette.background2.copy(alpha = 0.96f), palette.background1.copy(alpha = 0.88f))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(26.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                BasicText("Last 7 days", style = typography.m.semiBold.copy(color = palette.text))
                BasicText("Completed listening sessions", style = typography.xs.copy(color = palette.textSecondary))
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(112.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                week.forEach { (day, count) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        BasicText(
                            count.takeIf { it > 0 }?.toString().orEmpty(),
                            style = typography.xs.copy(color = palette.textSecondary)
                        )
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((8f + 62f * count / maxDay).dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(
                                    if (count > 0) palette.accent.copy(alpha = 0.82f)
                                    else palette.background3
                                )
                        )
                        Spacer(Modifier.height(7.dp))
                        BasicText(day, style = typography.xs.copy(color = palette.textSecondary))
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BasicText("Your top tracks", style = typography.m.semiBold.copy(color = palette.text))
            if (topSongs.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.background1)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    BasicText("Your stats are just getting started", style = typography.s.semiBold.copy(color = palette.text))
                    BasicText(
                        "Play a few songs for at least five seconds and your listening insights will appear here.",
                        style = typography.xs.copy(color = palette.textSecondary)
                    )
                }
            } else {
                topSongs.forEachIndexed { index, song ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.background1.copy(alpha = 0.78f))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BasicText(
                            (index + 1).toString().padStart(2, '0'),
                            style = typography.s.semiBold.copy(color = palette.accent)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(song.title, style = typography.s.semiBold.copy(color = palette.text))
                            BasicText(
                                song.artistsText.orEmpty().ifBlank { "Unknown artist" },
                                style = typography.xs.copy(color = palette.textSecondary)
                            )
                        }
                        BasicText(
                            formatListeningTime(song.totalPlayTimeMs),
                            style = typography.xs.copy(color = palette.textSecondary)
                        )
                    }
                }
            }
        }

        BasicText(
            "Statistics are calculated from playback data saved on this device. Results depend on your history and play-time tracking settings.",
            style = typography.xs.copy(color = palette.textSecondary)
        )
    }
}

@Composable
private fun StatCard(
    modifier: Modifier,
    label: String,
    value: String
) {
    val (palette, typography) = LocalAppearance.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(palette.background2, palette.background1)))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BasicText(label, style = typography.xs.copy(color = palette.textSecondary))
        BasicText(value, style = typography.m.semiBold.copy(color = palette.text))
    }
}

private fun formatListeningTime(milliseconds: Long): String {
    val hours = milliseconds / 3_600_000L
    val minutes = (milliseconds / 60_000L) % 60L
    return if (hours > 0L) "${hours}h ${minutes}m" else "${milliseconds / 60_000L}m"
}
