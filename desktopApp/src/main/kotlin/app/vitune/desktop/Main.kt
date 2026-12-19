package app.vitune.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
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

private val Background = Color(0xFF08090B)
private val Panel = Color(0xCC17191D)
private val Muted = Color(0xFF969BA5)
private val Accent = Color(0xFFB9D7FF)

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "MUSIZZZ",
        state = rememberWindowState(width = 1280.dp, height = 800.dp)
    ) {
        MaterialTheme(colorScheme = darkColorScheme(
            background = Background,
            surface = Panel,
            primary = Accent,
            onBackground = Color(0xFFF5F6F8),
            onSurface = Color(0xFFF5F6F8),
            onSurfaceVariant = Muted
        )) {
            DesktopHome()
        }
    }
}

@Composable
private fun DesktopHome() {
    Surface(modifier = Modifier.fillMaxSize(), color = Background) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Sidebar()
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TopBar()
                    MainContent(Modifier.weight(1f))
                }
            }
            PlayerDock()
        }
    }
}

@Composable
private fun Sidebar() {
    Surface(
        modifier = Modifier.width(220.dp).fillMaxHeight(),
        shape = RoundedCornerShape(28.dp),
        color = Panel,
        tonalElevation = 0.dp
    ) {
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF34383F), Color(0xFF111316))))
                        .border(1.dp, Color.White.copy(alpha = .18f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("M", fontSize = 23.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
                Column {
                    Text("MUSIZZZ", fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("DESKTOP", fontSize = 9.sp, color = Muted, letterSpacing = 2.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            NavItem(Icons.Rounded.Home, "Home", selected = true)
            NavItem(Icons.Rounded.Search, "Search")
            NavItem(Icons.Rounded.LibraryMusic, "Your Library")
            NavItem(Icons.Rounded.QueryStats, "Listening Stats")
            Spacer(Modifier.weight(1f))
            Text("WINDOWS EDITION", color = Muted, fontSize = 10.sp, letterSpacing = 1.4.sp)
            Text("Desktop foundation", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun NavItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color.White.copy(alpha = .09f) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) Color.White else Muted, modifier = Modifier.size(19.dp))
        Text(label, color = if (selected) Color.White else Muted, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun TopBar() {
    Surface(shape = RoundedCornerShape(22.dp), color = Panel) {
        Row(
            Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Your music. Your space.", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Spacer(Modifier.weight(1f))
            Text("MUSIZZZ Desktop preview", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun MainContent(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("WELCOME TO MUSIZZZ", color = Accent, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Text("Your sound, on Windows.", fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text("The desktop edition is being carefully ported from Android.", color = Muted, fontSize = 13.sp)
        }
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(28.dp),
            color = Panel
        ) {
            Row(
                Modifier.fillMaxSize().padding(28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                Box(
                    Modifier.size(220.dp).clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF343A43), Color(0xFF17191D), Color(0xFF090A0C))))
                        .border(1.dp, Color.White.copy(alpha = .13f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Album, contentDescription = null, tint = Color.White.copy(alpha = .78f), modifier = Modifier.size(72.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("NOW PLAYING", color = Accent, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Text("Nothing playing yet", fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("Your player and library will appear here as the Android features are ported.", color = Muted, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
                        Text("Playback engine not connected yet", color = Muted, fontSize = 11.sp)
                    }
                }
            }
        }
        Text("Android UI and playback parity are the reference for this port.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun PlayerDock() {
    Surface(shape = RoundedCornerShape(24.dp), color = Panel) {
        Row(
            Modifier.fillMaxWidth().height(82.dp).padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = .07f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Muted)
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("No track selected", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("MUSIZZZ Desktop", color = Muted, fontSize = 10.sp)
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {},
                enabled = false,
                colors = ButtonDefaults.buttonColors(disabledContainerColor = Color.White.copy(alpha = .06f)),
                shape = CircleShape,
                modifier = Modifier.size(42.dp)
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous")
            }
            Button(
                onClick = {},
                enabled = false,
                colors = ButtonDefaults.buttonColors(disabledContainerColor = Color.White.copy(alpha = .06f)),
                shape = CircleShape,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play")
            }
            Button(
                onClick = {},
                enabled = false,
                colors = ButtonDefaults.buttonColors(disabledContainerColor = Color.White.copy(alpha = .06f)),
                shape = CircleShape,
                modifier = Modifier.size(42.dp)
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next")
            }
            Spacer(Modifier.weight(1f))
            Text("PLAYER NOT CONNECTED", color = Muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
        }
    }
}
