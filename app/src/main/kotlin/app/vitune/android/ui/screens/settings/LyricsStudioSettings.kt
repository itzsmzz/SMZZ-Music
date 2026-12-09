package app.vitune.android.ui.screens.settings

import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.vitune.android.R
import app.vitune.android.preferences.PlayerPreferences
import app.vitune.android.ui.components.themed.TextFieldDialog

private fun parseLyricsHexColor(value: String): Int? {
    val hex = value.trim().removePrefix("#")
    if (hex.length != 6 && hex.length != 8) return null
    val parsed = hex.toLongOrNull(16) ?: return null
    return if (hex.length == 6) (0xFF000000L or parsed).toInt() else parsed.toInt()
}

@Composable
internal fun LyricsStudioSettings() {
    var editingActiveColor by remember { mutableStateOf(false) }
    var editingInactiveColor by remember { mutableStateOf(false) }

    if (editingActiveColor) TextFieldDialog(
        hintText = "Active colour (#RRGGBB or #AARRGGBB)",
        initialTextInput = "#%08X".format(PlayerPreferences.lyricsManualActiveColor),
        lineLimits = TextFieldLineLimits.SingleLine,
        isTextInputValid = { parseLyricsHexColor(it) != null },
        onDismiss = { editingActiveColor = false },
        onAccept = {
            parseLyricsHexColor(it)?.let { PlayerPreferences.lyricsManualActiveColor = it }
            editingActiveColor = false
        }
    )

    if (editingInactiveColor) TextFieldDialog(
        hintText = "Inactive colour (#RRGGBB or #AARRGGBB)",
        initialTextInput = "#%08X".format(PlayerPreferences.lyricsManualInactiveColor),
        lineLimits = TextFieldLineLimits.SingleLine,
        isTextInputValid = { parseLyricsHexColor(it) != null },
        onDismiss = { editingInactiveColor = false },
        onAccept = {
            parseLyricsHexColor(it)?.let { PlayerPreferences.lyricsManualInactiveColor = it }
            editingInactiveColor = false
        }
    )

    SettingsCategoryScreen(
        title = "Lyrics",
        description = "Personalize how lyrics look and move"
    ) {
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
                        PlayerPreferences.LyricsAnimationStyle.Mixed -> "Mixed (karaoke + smooth)"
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
                        PlayerPreferences.LyricsColorMode.Manual -> "Manual colours"
                        PlayerPreferences.LyricsColorMode.RGB -> "RGB spectrum"
                        PlayerPreferences.LyricsColorMode.Artwork -> "Artwork adaptive"
                    }
                }
            )

            if (PlayerPreferences.lyricsColorMode == PlayerPreferences.LyricsColorMode.Manual) {
                SettingsEntry(
                    title = "Active lyric colour",
                    text = "#%08X".format(PlayerPreferences.lyricsManualActiveColor),
                    onClick = { editingActiveColor = true }
                )
                SettingsEntry(
                    title = "Inactive lyric colour",
                    text = "#%08X".format(PlayerPreferences.lyricsManualInactiveColor),
                    onClick = { editingInactiveColor = true }
                )
            }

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
            text = "Enhanced LRC drives real word timing. Standard LRC safely falls back to line timing. Syllable highlighting is only possible when a provider supplies genuine syllable timestamps; existing providers do not guarantee that format."
        )
    }
}
