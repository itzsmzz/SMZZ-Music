package app.vitune.android.ui.screens.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.vitune.android.Database
import app.vitune.core.ui.LocalAppearance
import java.util.concurrent.TimeUnit

@Composable
fun ListeningInsightsScreen() {
    val (palette, typography) = LocalAppearance.current
    val events by Database.events().collectAsState(initial = emptyList())
    val now = System.currentTimeMillis()
    val weekStart = now - TimeUnit.DAYS.toMillis(7)
    val monthStart = now - TimeUnit.DAYS.toMillis(30)
    val weekEvents = events.filter { it.event.timestamp >= weekStart }
    val monthEvents = events.filter { it.event.timestamp >= monthStart }
    val totalWeek = weekEvents.sumOf { it.event.playTime.coerceAtLeast(0L) }
    val totalMonth = monthEvents.sumOf { it.event.playTime.coerceAtLeast(0L) }
    val topSongs = monthEvents.groupBy { it.event.songId }.mapNotNull { (_, plays) ->
        plays.firstOrNull()?.song?.let { song ->
            song to plays.sumOf { it.event.playTime.coerceAtLeast(0L) }
        }
    }.sortedByDescending { it.second }.take(10)

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(palette.background0),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                Text("Listening Insights", style = typography.title, color = palette.text)
                Text("Your listening, measured from MUSIZZZ history", color = palette.textSecondary)
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InsightMetric("Last 7 days", formatDuration(totalWeek), Modifier.weight(1f))
                    InsightMetric("Last 30 days", formatDuration(totalMonth), Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                InsightMetric("Recorded listening sessions", events.size.toString(), Modifier.fillMaxWidth())
                Spacer(Modifier.height(18.dp))
                Text("Top tracks this month", style = typography.title, color = palette.text)
            }
        }
        if (topSongs.isEmpty()) {
            item {
                Text(
                    "Your listening insights will appear here as MUSIZZZ records playback history.",
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        } else {
            items(topSongs, key = { it.first.id }) { (song, playTime) ->
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp)).background(palette.background1).padding(16.dp)
                ) {
                    Text(song.title, color = palette.text, style = typography.body)
                    Text(song.artistsText.orEmpty(), color = palette.textSecondary)
                    Text(formatDuration(playTime), color = palette.textSecondary, style = typography.label)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun InsightMetric(title: String, value: String, modifier: Modifier = Modifier) {
    val (palette, typography) = LocalAppearance.current
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(palette.background1).padding(16.dp)) {
        Text(value, style = typography.title, color = palette.text)
        Spacer(Modifier.height(4.dp))
        Text(title, style = typography.label, color = palette.textSecondary)
    }
}

private fun formatDuration(milliseconds: Long): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(milliseconds.coerceAtLeast(0L))
    val hours = minutes / 60
    return if (hours > 0) "${hours}h ${minutes % 60}m" else "${minutes}m"
}
