package app.vitune.android.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.vitune.android.preferences.AppearancePreferences
import app.vitune.android.preferences.PlayerPreferences
import app.vitune.core.ui.LocalAppearance

private data class StudioCategory(
    val title: String,
    val description: String,
    val icon: String
)

private val studioCategories = listOf(
    StudioCategory("Global Theme", "Colours, darkness and visual style", "◈"),
    StudioCategory("Home Screen", "Home layout and visible sections", "⌂"),
    StudioCategory("Music Player", "Player layout and playback appearance", "♫"),
    StudioCategory("Lyrics Studio", "Lyrics typography and animations", "≋"),
    StudioCategory("Navigation", "Tabs, icons and navigation layout", "☷"),
    StudioCategory("Typography", "Fonts and text presentation", "Aa"),
    StudioCategory("Backgrounds", "Artwork, blur and background effects", "▧"),
    StudioCategory("Animations", "Motion and transition preferences", "✧"),
    StudioCategory("Library", "Songs, albums, artists and playlists", "▤"),
    StudioCategory("Queue", "Queue presentation", "≡"),
    StudioCategory("Notifications", "Playback notification appearance", "◉"),
    StudioCategory("Lock Screen", "Supported lock-screen options", "▣"),
    StudioCategory("Advanced", "Fine spacing and component options", "⚙")
)

@Composable
fun CustomisationStudio() {
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val (palette, typography) = LocalAppearance.current

    if (selectedCategory == null) {
        SettingsCategoryScreen(
            title = "Customisation Studio",
            description = "Build and preview your own SMZZ Music experience"
        ) {
            SettingsGroup(
                title = "Your Studio",
                description = "Changes are managed from one place. Existing playback and seek behaviour stays independent."
            ) {
                BasicText(
                    text = "13 customisation categories",
                    style = typography.xs.copy(color = palette.textSecondary),
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp)
                )
                BasicText(
                    text = "Profile slots: up to 5 custom profiles · Profile switching requires confirmation",
                    style = typography.xxs.copy(color = palette.textSecondary),
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 4.dp)
                )
            }

            SettingsGroup(title = "Explore categories") {
                studioCategories.forEach { category ->
                    SettingsEntry(
                        title = "${category.icon}  ${category.title}",
                        text = category.description,
                        onClick = { selectedCategory = category.title }
                    )
                }
            }

            SettingsGroup(title = "Profile management") {
                SettingsDescription(
                    text = "Profile saving, import/export and confirmed profile switching are being connected to the shared settings engine. Your existing settings remain unchanged in this first Studio screen."
                )
            }
        }
    } else {
        when (selectedCategory) {
            "Global Theme" -> AppearanceSettings()
            "Music Player" -> PlayerSettings()
            "Lyrics Studio" -> LyricsStudioSettings()
            "Animations" -> AtmosphereAdvancedSettings(onBack = { selectedCategory = null })
            else -> SettingsCategoryScreen(
                title = selectedCategory ?: "Customisation",
                description = "Customisation controls for this category"
            ) {
                SettingsGroup(title = "Coming next") {
                    SettingsDescription(
                        text = "This category is included in the Studio dashboard. Its dedicated controls will be added in a follow-up pass without changing playback or seek logic."
                    )
                }
            }
        }
    }
}
