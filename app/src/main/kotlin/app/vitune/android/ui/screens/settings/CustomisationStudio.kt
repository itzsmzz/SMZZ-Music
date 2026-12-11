package app.vitune.android.ui.screens.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.vitune.android.preferences.AppearancePreferences
import app.vitune.android.preferences.PlayerPreferences
import app.vitune.core.ui.LocalAppearance
import app.vitune.core.ui.ColorMode
import app.vitune.core.ui.ColorSource
import app.vitune.core.ui.Darkness


enum class MaterialOsThemePreset(
    val colorSource: ColorSource,
    val colorMode: ColorMode,
    val darkness: Darkness,
    val glass: Boolean = false
) {
    MaterialLight(ColorSource.MaterialYou, ColorMode.Light, Darkness.Normal),
    MaterialDark(ColorSource.MaterialYou, ColorMode.Dark, Darkness.Normal),
    LiquidGlass(ColorSource.Dynamic, ColorMode.Dark, Darkness.Normal, glass = true),
    Midnight(ColorSource.Default, ColorMode.Dark, Darkness.AMOLED),
    Graphite(ColorSource.Default, ColorMode.Dark, Darkness.Normal),
    Adaptive(ColorSource.Dynamic, ColorMode.System, Darkness.Normal)
}

object MaterialOsThemePreview {
    var preset by mutableStateOf<MaterialOsThemePreset?>(null)
    val isLiquidGlass: Boolean
        get() = preset?.glass ?: AppearancePreferences.liquidGlassEnabled
}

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
fun CustomisationStudio(onBack: () -> Unit = {}) {
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val (palette, typography) = LocalAppearance.current
    var hasThemePreview by remember { mutableStateOf(false) }
    var previewApplied by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (!previewApplied) MaterialOsThemePreview.preset = null
        }
    }

    fun previewPreset(preset: MaterialOsThemePreset) {
        previewApplied = false
        MaterialOsThemePreview.preset = preset
        hasThemePreview = true
    }

    fun applyPreview() {
        val preset = MaterialOsThemePreview.preset ?: return
        AppearancePreferences.colorSource = preset.colorSource
        AppearancePreferences.colorMode = preset.colorMode
        AppearancePreferences.darkness = preset.darkness
        AppearancePreferences.liquidGlassEnabled = preset.glass
        MaterialOsThemePreview.preset = null
        hasThemePreview = false
        previewApplied = true
    }

    fun discardPreview() {
        MaterialOsThemePreview.preset = null
        hasThemePreview = false
    }

    if (selectedCategory == null) {
        SettingsCategoryScreen(
            title = "Customisation Studio",
            description = "Build and preview your own SMZZ Music experience"
        ) {
            SettingsEntry(
                title = "← Back",
                text = "Return to the previous screen",
                onClick = onBack
            )

            SettingsGroup(
                title = "Your Studio",
                description = "Customise the look and feel of SMZZ Music. Playback and seek behaviour remain independent."
            ) {
                androidx.compose.foundation.text.BasicText(
                    text = "13 customisation categories",
                    style = typography.xs.copy(color = palette.textSecondary),
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp)
                )
                androidx.compose.foundation.text.BasicText(
                    text = "Up to 5 custom profiles · Switching profiles requires confirmation",
                    style = typography.xxs.copy(color = palette.textSecondary),
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 4.dp)
                )
            }

            SettingsGroup(
                title = "Material OS presets",
                description = "Preview an app-wide colour preset. Apply keeps it; discard restores your previous appearance."
            ) {
                listOf(
                    MaterialOsThemePreset.MaterialLight to ("Material OS Light" to "Material You light palette"),
                    MaterialOsThemePreset.MaterialDark to ("Material OS Dark" to "Material You dark palette"),
                    MaterialOsThemePreset.LiquidGlass to ("Liquid Glass" to "Adaptive artwork tint, blurred ambient backdrop and translucent glass surfaces"),
                    MaterialOsThemePreset.Midnight to ("Midnight" to "Deep AMOLED black palette"),
                    MaterialOsThemePreset.Graphite to ("Graphite" to "Neutral dark palette"),
                    MaterialOsThemePreset.Adaptive to ("Adaptive" to "Follow system mode with dynamic colours")
                ).forEach { (preset, labels) ->
                    SettingsEntry(
                        title = labels.first,
                        text = labels.second,
                        onClick = { previewPreset(preset) }
                    )
                }
                if (hasThemePreview) {
                    SettingsEntry(
                        title = "Apply preview",
                        text = "Keep the currently previewed appearance",
                        onClick = { applyPreview() }
                    )
                    SettingsEntry(
                        title = "Discard preview",
                        text = "Restore the appearance from before previewing",
                        onClick = { discardPreview() }
                    )
                }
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

            SettingsGroup(title = "Studio features") {
                SettingsDescription(
                    text = "Theme, player, lyrics, atmosphere, library, queue and lock-screen options use the app's existing saved preferences. Profile management and the remaining category controls are being added in stages."
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsEntry(
                title = "← Back to Customisation",
                text = "Return to the Studio dashboard",
                onClick = { selectedCategory = null }
            )
            Box(modifier = Modifier.weight(1f)) {
                when (selectedCategory) {
                    "Global Theme", "Typography" -> AppearanceSettings()
                    "Music Player" -> PlayerSettings()
                    "Lyrics Studio" -> LyricsStudioSettings()
                    "Animations", "Backgrounds" -> AtmosphereAdvancedSettings(
                        onBack = { selectedCategory = null }
                    )
                    "Library" -> LibraryStudioSettings()
                    "Queue" -> QueueStudioSettings()
                    "Lock Screen" -> LockScreenStudioSettings()
                    "Advanced" -> AdvancedStudioSettings()
                    "Notifications" -> NotificationStudioSettings()
                    else -> SettingsCategoryScreen(
                        title = selectedCategory ?: "Customisation",
                        description = "This section is part of the Studio layout"
                    ) {
                        SettingsGroup(title = "Controls in progress") {
                            SettingsDescription(
                                text = "Dedicated Home Screen and Navigation controls are not connected yet. Notification controls open Notification Studio."
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryStudioSettings() = with(AppearancePreferences) {
    SettingsCategoryScreen(
        title = "Library Customisation",
        description = "Control how songs are shown in your library"
    ) {
        SettingsGroup(title = "Library visibility") {
            SwitchSettingsEntry(
                title = "Hide explicit songs",
                text = "Hide tracks marked as explicit where supported",
                isChecked = hideExplicit,
                onCheckedChange = { hideExplicit = it }
            )
            SwitchSettingsEntry(
                title = "Swipe to hide songs",
                text = "Allow songs to be hidden with a swipe gesture",
                isChecked = swipeToHideSong,
                onCheckedChange = { swipeToHideSong = it }
            )
            if (swipeToHideSong) SwitchSettingsEntry(
                title = "Confirm before hiding",
                text = "Ask before hiding a song",
                isChecked = swipeToHideSongConfirm,
                onCheckedChange = { swipeToHideSongConfirm = it }
            )
        }
    }
}

@Composable
private fun QueueStudioSettings() = with(PlayerPreferences) {
    SettingsCategoryScreen(
        title = "Queue Customisation",
        description = "Manage queue behaviour and persistence"
    ) {
        SettingsGroup(title = "Queue behaviour") {
            SwitchSettingsEntry(
                title = "Remember queue",
                text = "Keep the current queue available after reopening the app",
                isChecked = persistentQueue,
                onCheckedChange = { persistentQueue = it }
            )
            SwitchSettingsEntry(
                title = "Repeat current track",
                text = "Keep repeating the current song",
                isChecked = trackLoopEnabled,
                onCheckedChange = {
                    trackLoopEnabled = it
                    if (it) queueLoopEnabled = false
                }
            )
            SwitchSettingsEntry(
                title = "Repeat queue",
                text = "Continue from the beginning when the queue ends",
                isChecked = queueLoopEnabled,
                onCheckedChange = {
                    queueLoopEnabled = it
                    if (it) trackLoopEnabled = false
                }
            )
        }
    }
}

@Composable
private fun LockScreenStudioSettings() = with(AppearancePreferences) {
    SettingsCategoryScreen(
        title = "Lock Screen Customisation",
        description = "Choose which supported artwork options appear on the lock screen"
    ) {
        SettingsGroup(title = "Artwork") {
            SwitchSettingsEntry(
                title = "Show album artwork",
                text = "Display the current song's artwork on supported lock screens",
                isChecked = isShowingThumbnailInLockscreen,
                onCheckedChange = { isShowingThumbnailInLockscreen = it }
            )
        }
    }
}

@Composable
private fun AdvancedStudioSettings() = with(PlayerPreferences) {
    SettingsCategoryScreen(
        title = "Advanced Customisation",
        description = "Fine-tune visual effects while keeping performance in mind"
    ) {
        SettingsGroup(title = "Motion and performance") {
            SwitchSettingsEntry(
                title = "Reduced atmosphere motion",
                text = "Reduce movement in Dynamic Atmosphere",
                isChecked = atmosphereReducedMotion,
                onCheckedChange = { atmosphereReducedMotion = it }
            )
            SwitchSettingsEntry(
                title = "Atmosphere battery saver",
                text = "Use the battery-saving atmosphere behaviour",
                isChecked = atmosphereBatterySaver,
                onCheckedChange = { atmosphereBatterySaver = it }
            )
            SwitchSettingsEntry(
                title = "Dynamic Atmosphere",
                text = "Enable or disable the adaptive player background",
                isChecked = dynamicAtmosphereEnabled,
                onCheckedChange = { dynamicAtmosphereEnabled = it }
            )
        }
    }
}
