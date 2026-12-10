package app.vitune.android.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import app.vitune.android.preferences.PlayerPreferences

@Composable
fun DynamicIslandSettings() {
    val context = LocalContext.current
    val enabled = PlayerPreferences.dynamicIslandEnabled
    val permissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
        Settings.canDrawOverlays(context)

    Column {
        SwitchSettingsEntry(
            title = "SMZZ Dynamic Island",
            text = "Show a floating music pill while a song is playing. It hides when playback is paused or stopped.",
            isChecked = enabled,
            onCheckedChange = { PlayerPreferences.dynamicIslandEnabled = it }
        )
        SettingsEntry(
            title = "Overlay permission",
            text = if (permissionGranted) {
                "Permission granted — the floating pill can appear over other apps."
            } else {
                "Required to show the floating pill over other apps."
            },
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !permissionGranted) {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            }
        )
        SettingsEntry(
            title = "How it works",
            text = "Tap the pill to expand playback controls. Use previous, play/pause and next without opening SMZZ Music.",
            onClick = { }
        )
    }
}
