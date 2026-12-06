package app.vitune.android.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import app.vitune.android.R
import app.vitune.android.preferences.PlayerPreferences

@Composable
internal fun LyricsStudioSettings(onBack: () -> Unit) {
    SettingsCategoryScreen(
        title = "Lyrics Studio",
        description = "Personalize how lyrics look and move"
    ) {
        SettingsEntry(
            title = "Back to Other settings",
            onClick = onBack
        )

        SettingsGroup(title = "Appearance") {
            var size = remember(PlayerPreferences.lyricsTextScale) {
                mutableFloatStateOf(PlayerPreferences.lyricsTextScale)
            }
            SliderSettingsEntry(
                title = "Lyric text size",
                text = "",
                state = size.floatValue,
                range = 0.75f..1.5f,
                onSlide = { size.floatValue = it },
                onSlideComplete = { PlayerPreferences.lyricsTextScale = size.floatValue },
                toDisplay = { "${(it * 100).toInt()}%" },
                steps = 14
            )

            EnumValueSelectorSettingsEntry(
                title = "Animation style",
                selectedValue = PlayerPreferences.lyricsAnimationStyle,
                onValueSelect = { PlayerPreferences.lyricsAnimationStyle = it },
                valueText = {
                    when (it) {
                        PlayerPreferences.LyricsAnimationStyle.Smooth -> "Smooth"
                        PlayerPreferences.LyricsAnimationStyle.Karaoke -> "Karaoke"
                        PlayerPreferences.LyricsAnimationStyle.Fade -> "Fade"
                        PlayerPreferences.LyricsAnimationStyle.Pop -> "Pop"
                    }
                }
            )

            EnumValueSelectorSettingsEntry(
                title = "Highlight colours",
                selectedValue = PlayerPreferences.lyricsColorMode,
                onValueSelect = { PlayerPreferences.lyricsColorMode = it },
                valueText = {
                    when (it) {
                        PlayerPreferences.LyricsColorMode.Classic -> "Classic white"
                        PlayerPreferences.LyricsColorMode.RGB -> "RGB spectrum"
                        PlayerPreferences.LyricsColorMode.Artwork -> "Artwork adaptive"
                    }
                }
            )

            var speed = remember(PlayerPreferences.lyricsAnimationSpeed) {
                mutableFloatStateOf(PlayerPreferences.lyricsAnimationSpeed)
            }
            SliderSettingsEntry(
                title = "Animation speed",
                text = "",
                state = speed.floatValue,
                range = 0.5f..2f,
                onSlide = { speed.floatValue = it },
                onSlideComplete = { PlayerPreferences.lyricsAnimationSpeed = speed.floatValue },
                toDisplay = { "${it}x" },
                steps = 14
            )
        }

        SettingsGroup(title = "Lyrics behaviour") {
            SwitchSettingsEntry(
                title = "Automatic lyric scrolling",
                text = "Keep the active lyric in view",
                isChecked = PlayerPreferences.lyricsAutoScroll,
                onCheckedChange = { PlayerPreferences.lyricsAutoScroll = it }
            )
            SwitchSettingsEntry(
                title = "Dim inactive lines",
                text = "Reduce emphasis on previous and upcoming lines",
                isChecked = PlayerPreferences.lyricsDimInactiveLines,
                onCheckedChange = { PlayerPreferences.lyricsDimInactiveLines = it }
            )
        }

        SettingsDescription(
            text = "Word-level animation requires enhanced word-timestamp lyrics. Standard LRC remains supported."
        )
    }
}
