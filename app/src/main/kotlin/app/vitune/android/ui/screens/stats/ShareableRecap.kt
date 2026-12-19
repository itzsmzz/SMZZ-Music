package app.vitune.android.ui.screens.stats

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import app.vitune.android.utils.semiBold
import app.vitune.core.ui.LocalAppearance

private data class RecapStyle(
    val name: String,
    val background: Color,
    val accent: Color,
    val text: Color,
    val subtitle: Color,
    val gradient: Boolean = false
)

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
// Ten selectable visual treatments for the local listening recap preview.
fun ShareableRecap(
    listeningTime: String,
    plays: Int,
    uniqueTracks: Int,
    activeDays: Int,
    topTrack: String,
    topArtist: String
) {
    val (palette, typography) = LocalAppearance.current
    val context = LocalContext.current
    var selectedStyle by remember { mutableStateOf(recapStyles.first()) }
    var showPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(palette.background1.copy(alpha = 0.82f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(26.dp))
            .padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText("Your listening recap", style = typography.m.semiBold.copy(color = palette.text))
            BasicText("Choose a look, preview your highlights and share them.", style = typography.xs.copy(color = palette.textSecondary))
        }

        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(
                    if (selectedStyle.gradient) Brush.linearGradient(
                        listOf(selectedStyle.background, selectedStyle.accent.copy(alpha = 0.52f), selectedStyle.background)
                    ) else Brush.linearGradient(listOf(selectedStyle.background, selectedStyle.background))
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText("MUSIZZZ  •  LISTENING RECAP", style = typography.xs.semiBold.copy(color = selectedStyle.subtitle))
                BasicText("Your sound.\\nYour year.", style = typography.xxl.semiBold.copy(color = selectedStyle.text))
                Spacer(Modifier.height(4.dp))
                BasicText(listeningTime, style = typography.xxl.semiBold.copy(color = selectedStyle.accent))
                BasicText("LISTENING TIME", style = typography.xs.semiBold.copy(color = selectedStyle.subtitle))
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    RecapStat(plays.toString(), "PLAYS", selectedStyle.text, selectedStyle.subtitle, typography)
                    RecapStat(uniqueTracks.toString(), "TRACKS", selectedStyle.text, selectedStyle.subtitle, typography)
                    RecapStat(activeDays.toString(), "ACTIVE DAYS", selectedStyle.text, selectedStyle.subtitle, typography)
                }
                Spacer(Modifier.height(2.dp))
                BasicText("TOP TRACK", style = typography.xs.semiBold.copy(color = selectedStyle.subtitle))
                BasicText(topTrack, style = typography.m.semiBold.copy(color = selectedStyle.text))
                BasicText("TOP ARTIST  ·  $topArtist", style = typography.xs.copy(color = selectedStyle.subtitle))
                BasicText(selectedStyle.name.uppercase(), style = typography.xs.semiBold.copy(color = selectedStyle.accent))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                    .background(palette.background2).clickable { showPicker = true }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("Choose style · ${selectedStyle.name}", style = typography.xs.semiBold.copy(color = palette.text))
            }
            Box(
                modifier = Modifier.clip(RoundedCornerShape(16.dp))
                    .background(palette.accent.copy(alpha = 0.18f)).clickable {
                        val shareText = buildString {
                            appendLine("🎧 My MUSIZZZ Listening Recap")
                            appendLine("Style: ${selectedStyle.name}")
                            appendLine("Listening time: $listeningTime")
                            appendLine("Plays: $plays  •  Tracks: $uniqueTracks  •  Active days: $activeDays")
                            appendLine("Top track: $topTrack")
                            appendLine("Top artist: $topArtist")
                            append("Made with MUSIZZZ")
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share your MUSIZZZ recap"))
                    }.padding(horizontal = 18.dp, vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("Share", style = typography.xs.semiBold.copy(color = palette.accent))
            }
        }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { BasicText("Choose your recap style", style = typography.m.semiBold.copy(color = palette.text)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    recapStyles.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            pair.forEach { style ->
                                val selected = selectedStyle == style
                                Row(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(13.dp))
                                        .background(style.background)
                                        .border(
                                            if (selected) 2.dp else 1.dp,
                                            if (selected) style.accent else Color.White.copy(alpha = 0.16f),
                                            RoundedCornerShape(13.dp)
                                        )
                                        .clickable { selectedStyle = style }
                                        .padding(horizontal = 9.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
            confirmButton = {
                TextButton(onClick = { showPicker = false }) {
                    BasicText("Done", style = typography.s.semiBold.copy(color = palette.accent))
                }
            },
            containerColor = palette.background1
        )
    }
}

@Composable
private fun RecapStat(value: String, label: String, text: Color, subtitle: Color, typography: app.vitune.core.ui.Typography) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        BasicText(value, style = typography.m.semiBold.copy(color = text))
        BasicText(label, style = typography.xs.copy(color = subtitle))
    }
}
