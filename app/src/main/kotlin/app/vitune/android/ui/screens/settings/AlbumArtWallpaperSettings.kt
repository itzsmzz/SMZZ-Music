package app.vitune.android.ui.screens.settings

import android.app.WallpaperManager
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import androidx.compose.runtime.key
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun AlbumArtWallpaperSettings() {
    val context = LocalContext.current
    val previewFile = remember {
        File(context.cacheDir, app.vitune.android.service.WallpaperArtworkStore.fileName)
    }
    var previewVersion by remember { mutableLongStateOf(previewFile.lastModified()) }

    LaunchedEffect(previewFile) {
        while (true) {
            delay(750)
            val latestVersion = previewFile.lastModified()
            if (latestVersion != previewVersion) previewVersion = latestVersion
        }
    }

    SettingsCategoryScreen(
        title = "Album Art Wallpapers",
        description = "A fresh wallpaper preview is prepared automatically whenever the playing track changes."
    ) {
        SettingsGroup(title = "Latest artwork") {
            if (previewFile.exists() && previewFile.length() > 0L) {
                key(previewVersion) {
                    AsyncImage(
                    model = previewFile,
                    contentDescription = "Latest album artwork wallpaper preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
            } else {
                SettingsDescription(
                    text = "Play a song with available album artwork. SMZZ Music will prepare its wallpaper preview automatically."
                )
            }
            SettingsDescription(
                text = "Artwork generation runs in the background and does not change your phone wallpaper or interrupt playback."
            )
        }

        SettingsGroup(
            title = "Apply wallpaper",
            description = "Choose where to use the latest generated artwork. Android may show its own confirmation or cropping screen."
        ) {
            WallpaperApplyEntry(
                title = "Home Screen",
                text = "Set the latest artwork as your Home Screen wallpaper",
                file = previewFile,
                flag = WallpaperManager.FLAG_SYSTEM,
                onApplied = { Toast.makeText(context, "Home Screen wallpaper updated", Toast.LENGTH_SHORT).show() }
            )
            WallpaperApplyEntry(
                title = "Lock Screen",
                text = "Set the latest artwork as your Lock Screen wallpaper",
                file = previewFile,
                flag = WallpaperManager.FLAG_LOCK,
                onApplied = { Toast.makeText(context, "Lock Screen wallpaper updated", Toast.LENGTH_SHORT).show() }
            )
            WallpaperApplyEntry(
                title = "Both screens",
                text = "Use the latest artwork on both screens",
                file = previewFile,
                flag = WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK,
                onApplied = { Toast.makeText(context, "Both wallpapers updated", Toast.LENGTH_SHORT).show() }
            )
        }
    }
}

@Composable
private fun WallpaperApplyEntry(
    title: String,
    text: String,
    file: File,
    flag: Int,
    onApplied: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    SettingsEntry(
        title = title,
        text = text,
        onClick = {
            if (!file.exists() || file.length() == 0L) {
                Toast.makeText(context, "Play a song with album artwork first", Toast.LENGTH_SHORT).show()
            } else {
                scope.launch {
                    val bitmap = withContext(Dispatchers.IO) {
                        BitmapFactory.decodeFile(file.absolutePath)
                    }
                    if (bitmap == null) {
                        Toast.makeText(context, "Could not load the artwork preview", Toast.LENGTH_SHORT).show()
                    } else {
                        runCatching {
                            WallpaperManager.getInstance(context).setBitmap(bitmap, null, true, flag)
                        }.onSuccess {
                            onApplied()
                        }.onFailure {
                            Toast.makeText(context, "Could not set wallpaper", Toast.LENGTH_SHORT).show()
                        }
                        if (!bitmap.isRecycled) bitmap.recycle()
                    }
                }
            }
        }
    )
}
