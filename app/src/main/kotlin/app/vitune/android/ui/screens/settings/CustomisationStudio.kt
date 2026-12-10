package app.vitune.android.ui.screens.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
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
    val originalColorSource = remember { AppearancePreferences.colorSource }
    val originalColorMode = remember { AppearancePreferences.colorMode }
    val originalDarkness = remember { AppearancePreferences.darkness }

    fun previewPreset(preset: String) {
        when (preset) {
            "Material OS Light" -> {
                AppearancePreferences.colorSource = ColorSource.MaterialYou
                AppearancePreferences.colorMode = ColorMode.Light
                AppearancePreferences.darkness = Darkness.Normal
            }
            "Material OS Dark" -> {
                AppearancePreferences.colorSource = ColorSource.MaterialYou
                AppearancePreferences.colorMode = ColorMode.Dark
                AppearancePreferences.darkness = Darkness.Normal
            }
            "Liquid Glass" -> {
                AppearancePreferences.colorSource = ColorSource.Dynamic
                AppearancePreferences.colorMode = ColorMode.Dark
                AppearancePreferences.darkness = Darkness.Normal
            }
            "Midnight" -> {
                AppearancePreferences.colorSource = ColorSource.Default
                AppearancePreferences.colorMode = ColorMode.Dark
                AppearancePreferences.darkness = Darkness.AMOLED
            }
            "Graphite" -> {
                AppearancePreferences.colorSource = ColorSource.Default
                AppearancePreferences.colorMode = ColorMode.Dark
                AppearancePreferences.darkness = Darkness.Normal
            }
            "Adaptive" -> {
                AppearancePreferences.colorSource = ColorSource.Dynamic
                AppearancePreferences.colorMode = ColorMode.System
                AppearancePreferences.darkness = Darkness.Normal
            }
        }
        hasThemePreview = true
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
                    "Material OS Light",
                    "Material OS Dark",
                    "Liquid Glass",
                    "Midnight",
                    "Graphite",
                    "Adaptive"
                ).forEach { preset ->
                    SettingsEntry(
                        title = preset,
                        text = when (preset) {
                            "Liquid Glass" -> "Dark adaptive artwork palette"
                            "Midnight" -> "Deep AMOLED black palette"
                            "Graphite" -> "Neutral dark palette"
                            "Adaptive" -> "Follow system mode with dynamic colours"
                            else -> "Material You colour scheme"
                        },
                        onClick = { previewPreset(preset) }
                    )
                }
                if (hasThemePreview) {
                    SettingsEntry(
                        title = "Apply preview",
                        text = "Keep the currently previewed appearance",
                        onClick = { hasThemePreview = false }
                    )
                    SettingsEntry(
                        title = "Discard preview",
                        text = "Restore the appearance from before previewing",
                        onClick = {
                            AppearancePreferences.colorSource = originalColorSource
                            AppearancePreferences.colorMode = originalColorMode
                            AppearancePreferences.darkness = originalDarkness
                            hasThemePreview = false
                        }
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
