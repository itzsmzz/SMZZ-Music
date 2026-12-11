package com.smzz.music

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

private data class Track(val title: String, val artist: String, val file: File)

private val background = Color(0xFF090A0C)
private val panel = Color(0xFF111317)
private val panelRaised = Color(0xFF191C21)
private val line = Color(0x24FFFFFF)
private val muted = Color(0xFF9298A2)
private val accent = Color(0xFFE7E9ED)

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "SMZZ Music",
        state = rememberWindowState(width = 1440.dp, height = 900.dp)
    ) {
        MaterialTheme(colorScheme = darkColorScheme(
            background = background,
            surface = panel,
            primary = accent,
            onPrimary = Color(0xFF101114),
            onBackground = Color(0xFFF4F5F7),
            onSurface = Color(0xFFF4F5F7)
        )) {
            DesktopApp()
        }
    }
}

@Composable
private fun DesktopApp() {
    val tracks = remember { mutableStateListOf<Track>() }
    var selected by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var page by remember { mutableStateOf("Home") }

    val current = tracks.getOrNull(selected)

    Surface(Modifier.fillMaxSize(), color = background) {
        Column(Modifier.fillMaxSize().padding(18.dp)) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Sidebar(page = page, onPage = { page = it }, onImport = {
                    val chooser = JFileChooser().apply {
                        isMultiSelectionEnabled = true
                        dialogTitle = "Add music to SMZZ Music"
                        fileFilter = FileNameExtensionFilter("Audio files", "mp3", "wav", "flac", "m4a", "aac", "ogg")
                    }
                    if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                        chooser.selectedFiles.forEach { file ->
                            val title = file.nameWithoutExtension.replace('_', ' ')
                            if (tracks.none { it.file.absolutePath == file.absolutePath }) {
                                tracks.add(Track(title, "Local file", file))
                            }
                        }
                        if (selected < 0 && tracks.isNotEmpty()) selected = 0
                    }
                })
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Header(page)
                    if (page == "Library") {
                        LibraryPanel(tracks, selected, onSelect = { selected = it; playing = false; progress = 0f }, onImport = {
                            val chooser = JFileChooser().apply {
                                isMultiSelectionEnabled = true
                                dialogTitle = "Add music to SMZZ Music"
                                fileFilter = FileNameExtensionFilter("Audio files", "mp3", "wav", "flac", "m4a", "aac", "ogg")
                            }
                            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                                chooser.selectedFiles.forEach { file ->
                                    if (tracks.none { it.file.absolutePath == file.absolutePath }) {
                                        tracks.add(Track(file.nameWithoutExtension.replace('_', ' '), "Local file", file))
                                    }
                                }
                                if (selected < 0 && tracks.isNotEmpty()) selected = 0
                            }
                        })
                    } else {
                        HomePanel(
                            tracks = tracks,
                            selected = selected,
                            onSelect = { selected = it; playing = false; progress = 0f },
                            onImport = {
                                val chooser = JFileChooser().apply {
                                    isMultiSelectionEnabled = true
                                    dialogTitle = "Add music to SMZZ Music"
                                    fileFilter = FileNameExtensionFilter("Audio files", "mp3", "wav", "flac", "m4a", "aac", "ogg")
                                }
                                if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                                    chooser.selectedFiles.forEach { file ->
                                        if (tracks.none { it.file.absolutePath == file.absolutePath }) {
                                            tracks.add(Track(file.nameWithoutExtension.replace('_', ' '), "Local file", file))
                                        }
                                    }
                                    if (selected < 0 && tracks.isNotEmpty()) selected = 0
                                }
                            }
                        )
                    }
                }
                RightPanel(current, tracks.size)
            }
            Spacer(Modifier.height(14.dp))
            PlayerBar(
                track = current,
                playing = playing,
                progress = progress,
                onPlay = { if (current != null) playing = !playing },
                onProgress = { progress = it },
                onPrevious = { if (tracks.isNotEmpty()) { selected = (selected - 1).coerceAtLeast(0); progress = 0f; playing = false } },
                onNext = { if (tracks.isNotEmpty()) { selected = (selected + 1).coerceAtMost(tracks.lastIndex); progress = 0f; playing = false } }
            )
        }
    }
}

@Composable
private fun Sidebar(page: String, onPage: (String) -> Unit, onImport: () -> Unit) {
    Column(
        Modifier.width(218.dp).fillMaxHeight().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF171A1F), Color(0xFF101216))))
            .border(1.dp, line, RoundedCornerShape(24.dp)).padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFF0F1F3)), contentAlignment = Alignment.Center) {
                Text("SM", color = Color(0xFF101114), fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
            Column {
                Text("SMZZ MUSIC", fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text("DESKTOP", fontSize = 9.sp, color = muted, letterSpacing = 2.sp)
            }
        }
        Spacer(Modifier.height(36.dp))
        Text("LIBRARY", color = muted, fontSize = 10.sp, letterSpacing = 1.8.sp, modifier = Modifier.padding(start = 10.dp, bottom = 10.dp))
        listOf("Home", "Library").forEach { item ->
            val active = page == item
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (active) Color(0xFF292D34) else Color.Transparent)
                    .clickable { onPage(item) }.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (item == "Home") "⌂" else "♫", color = if (active) Color.White else muted, fontSize = 18.sp)
                Spacer(Modifier.width(12.dp))
                Text(item, color = if (active) Color.White else muted, fontSize = 13.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("YOUR MUSIC", color = muted, fontSize = 10.sp, letterSpacing = 1.8.sp, modifier = Modifier.padding(start = 10.dp, bottom = 10.dp))
        Text("Local files", color = muted, fontSize = 13.sp, modifier = Modifier.padding(start = 12.dp, top = 8.dp))
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onImport,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE9EAEC), contentColor = Color(0xFF111317))
        ) { Text("+  Add music", fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(12.dp))
        Text("SMZZ Music • 0.1.0 preview", color = muted, fontSize = 10.sp)
    }
}

@Composable
private fun Header(page: String) {
    Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(page, fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
            Text("Your music, in its own atmosphere.", color = muted, fontSize = 12.sp)
        }
        Box(Modifier.clip(CircleShape).background(panelRaised).border(1.dp, line, CircleShape).padding(horizontal = 14.dp, vertical = 9.dp)) {
            Text("LOCAL MODE", color = muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
        }
    }
}

@Composable
private fun HomePanel(tracks: List<Track>, selected: Int, onSelect: (Int) -> Unit, onImport: () -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth().weight(0.95f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(
                Modifier.weight(1.35f).fillMaxHeight().clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF292D33), Color(0xFF111317), Color(0xFF181B20))))
                    .border(1.dp, line, RoundedCornerShape(24.dp)).padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("NOW PLAYING", color = muted, fontSize = 10.sp, letterSpacing = 2.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("A quieter kind of
music experience.", fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold)
                    Text("Material OS meets Liquid Glass.", color = muted, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFF343941)), contentAlignment = Alignment.Center) {
                        Text("♫", fontSize = 23.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Your library", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("${tracks.size} local tracks", color = muted, fontSize = 11.sp)
                    }
                }
            }
            Column(
                Modifier.weight(0.85f).fillMaxHeight().clip(RoundedCornerShape(24.dp))
                    .background(panel).border(1.dp, line, RoundedCornerShape(24.dp)).padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("YOUR SPACE", color = muted, fontSize = 10.sp, letterSpacing = 1.8.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("Made for the
way you listen.", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, lineHeight = 28.sp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeatureLine("01", "Adaptive atmosphere")
                    FeatureLine("02", "Lyrics workspace")
                    FeatureLine("03", "Smart queue")
                }
            }
        }
        Column(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(panel).border(1.dp, line, RoundedCornerShape(24.dp)).padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Recently added", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("${tracks.size} tracks", color = muted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(12.dp))
            if (tracks.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("♫", color = muted, fontSize = 34.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Your library is waiting.", fontWeight = FontWeight.SemiBold)
                        Text("Add local audio files to get started.", color = muted, fontSize = 12.sp)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onImport, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE9EAEC), contentColor = Color(0xFF111317))) {
                            Text("Import music")
                        }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemsIndexed(tracks.takeLast(5).reversed()) { _, track ->
                        val index = tracks.indexOf(track)
                        TrackRow(track, index == selected, onClick = { onSelect(index) })
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryPanel(tracks: List<Track>, selected: Int, onSelect: (Int) -> Unit, onImport: () -> Unit) {
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(panel).border(1.dp, line, RoundedCornerShape(24.dp)).padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("All tracks", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Text("Music stored on this PC", color = muted, fontSize = 12.sp)
            }
            Button(onClick = onImport, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE9EAEC), contentColor = Color(0xFF111317))) { Text("+ Import") }
        }
        Spacer(Modifier.height(18.dp))
        if (tracks.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No music added yet.", color = muted)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                itemsIndexed(tracks) { index, track -> TrackRow(track, index == selected, onClick = { onSelect(index) }) }
            }
        }
    }
}

@Composable
private fun TrackRow(track: Track, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0xFF292D34) else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF30353D)), contentAlignment = Alignment.Center) {
            Text("♫", color = Color(0xFFE5E7EA), fontSize = 17.sp)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(track.artist, fontSize = 10.sp, color = muted)
        }
        Text(track.file.extension.uppercase(), color = muted, fontSize = 9.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun RightPanel(track: Track?, count: Int) {
    Column(
        Modifier.width(260.dp).fillMaxHeight().clip(RoundedCornerShape(24.dp))
            .background(panel).border(1.dp, line, RoundedCornerShape(24.dp)).padding(18.dp)
    ) {
        Text("UP NEXT", color = muted, fontSize = 10.sp, letterSpacing = 1.8.sp)
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(Color(0xFF343A43), Color(0xFF171A1F)))), contentAlignment = Alignment.Center) {
            Text("♫", fontSize = 54.sp, color = Color(0xFFE3E5E8))
        }
        Spacer(Modifier.height(14.dp))
        Text(track?.title ?: "Nothing playing", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(track?.artist ?: "Choose a track from your library", color = muted, fontSize = 11.sp, maxLines = 2)
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("QUEUE", color = muted, fontSize = 10.sp, letterSpacing = 1.8.sp, modifier = Modifier.weight(1f))
            Text("$count", color = muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text(if (count == 0) "Your queue is empty." else "Your local tracks are ready to queue.", color = muted, fontSize = 12.sp, lineHeight = 18.sp)
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(panelRaised).padding(13.dp)) {
            Column {
                Text("LYRICS", color = muted, fontSize = 9.sp, letterSpacing = 1.6.sp)
                Spacer(Modifier.height(6.dp))
                Text("Lyrics workspace", fontWeight = FontWeight.Medium, fontSize = 12.sp)
                Text("Coming in the next desktop build", color = muted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun PlayerBar(
    track: Track?,
    playing: Boolean,
    progress: Float,
    onPlay: () -> Unit,
    onProgress: (Float) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().height(86.dp).clip(RoundedCornerShape(22.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF1B1F25), Color(0xFF111317), Color(0xFF1A1D22))))
            .border(1.dp, line, RoundedCornerShape(22.dp)).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF343A43)), contentAlignment = Alignment.Center) {
                Text("♫", fontSize = 22.sp)
            }
            Spacer(Modifier.width(11.dp))
            Column {
                Text(track?.title ?: "Select a track", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(track?.artist ?: "SMZZ Music Desktop", fontSize = 10.sp, color = muted)
            }
        }
        Column(Modifier.weight(1.45f), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                Text("⏮", color = if (track == null) muted else Color.White, modifier = Modifier.clickable { onPrevious() }, fontSize = 17.sp)
                Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFFE9EAEC)).clickable { onPlay() }, contentAlignment = Alignment.Center) {
                    Text(if (playing) "Ⅱ" else "▶", color = Color(0xFF111317), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Text("⏭", color = if (track == null) muted else Color.White, modifier = Modifier.clickable { onNext() }, fontSize = 17.sp)
            }
            Slider(value = progress, onValueChange = onProgress, modifier = Modifier.fillMaxWidth().height(25.dp), enabled = track != null)
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Text("LOCAL LIBRARY", color = muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
        }
    }
}

@Composable
private fun FeatureLine(number: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(number, color = muted, fontSize = 9.sp, letterSpacing = 1.sp)
        Spacer(Modifier.width(10.dp))
        Text(label, fontSize = 11.sp, color = Color(0xFFD8DBE0))
    }
}
