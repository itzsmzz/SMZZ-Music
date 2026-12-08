package app.vitune.android.ui.screens.settings

import androidx.compose.runtime.Composable
import app.vitune.android.preferences.PlayerPreferences

@Composable
fun VmpSettings() = SettingsCategoryScreen(
    title = "Video Music Picture",
    description = "Show official music-video visuals in the existing player artwork area"
) {
    SettingsGroup(
        title = "VMP",
        description = "VMP searches for a matching official music video and displays it muted while music is playing."
    ) {
        SwitchSettingsEntry(
            title = "Enable Video Music Picture",
            text = "Replace the album cover with a matching official video when one is available",
            isChecked = PlayerPreferences.vmpEnabled,
            onCheckedChange = { PlayerPreferences.vmpEnabled = it }
        )
        SettingsDescription(
            text = "Only results identified by YouTube as official music videos are considered. Matching requires both the song title and artist. If no reliable match or playable embed is available, the original album artwork remains visible."
        )
    }

    SettingsGroup(
        title = "Playback and privacy",
        description = "VMP does not change the song's audio stream, queue, playback controls or seek position."
    ) {
        SettingsDescription(
            text = "Video playback is muted and runs only while music is playing and the player is visible. YouTube branding may appear. Video files are not downloaded or cached; availability depends on YouTube's embedding rules and network connection."
        )
        SettingsDescription(
            text = "YouTube does not provide a reliable short-clip preview for every video, so this version embeds the official video and repeats it when supported."
        )
    }

    SettingsGroup(title = "Reset") {
        SettingsEntry(
            title = "Disable VMP",
            text = "Return to the original album artwork",
            onClick = { PlayerPreferences.vmpEnabled = false }
        )
    }
}
