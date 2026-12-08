package app.vitune.android.ui.screens.settings

import androidx.compose.runtime.Composable
import app.vitune.android.preferences.PlayerPreferences

@Composable
fun NotificationStudioSettings() = SettingsCategoryScreen(
    title = "Notification Studio",
    description = "Customise the SMZZ Music playback notification"
) {
    SettingsGroup(
        title = "Artwork",
        description = "Control how album artwork appears in the playback notification"
    ) {
        SwitchSettingsEntry(
            title = "Show album artwork",
            text = "Display the current song's cover in the notification",
            isChecked = PlayerPreferences.notificationShowArtwork,
            onCheckedChange = { PlayerPreferences.notificationShowArtwork = it }
        )
    }

    SettingsGroup(
        title = "Notification actions",
        description = "Choose which extra actions appear beside the standard playback controls"
    ) {
        SwitchSettingsEntry(
            title = "Show Like action",
            text = "Add the favourite action to the notification",
            isChecked = PlayerPreferences.notificationShowLike,
            onCheckedChange = { PlayerPreferences.notificationShowLike = it }
        )
        SwitchSettingsEntry(
            title = "Show Repeat action",
            text = "Add the repeat/loop action to the notification",
            isChecked = PlayerPreferences.notificationShowLoop,
            onCheckedChange = { PlayerPreferences.notificationShowLoop = it }
        )
    }

    SettingsGroup(title = "System behaviour") {
        SettingsDescription(
            text = "Previous, play/pause and next remain available. Android controls notification colours, layout and compact-action placement, so those parts cannot be freely themed by the app on every device."
        )
        SettingsDescription(
            text = "Artwork is taken directly from the song's supplied album cover. A logo already embedded in that image cannot be removed safely without editing the original artwork."
        )
    }

    SettingsGroup(title = "Reset") {
        SettingsEntry(
            title = "Restore notification defaults",
            text = "Show artwork, Like and Repeat actions",
            onClick = {
                PlayerPreferences.notificationShowArtwork = true
                PlayerPreferences.notificationShowLike = true
                PlayerPreferences.notificationShowLoop = true
            }
        )
    }
}
