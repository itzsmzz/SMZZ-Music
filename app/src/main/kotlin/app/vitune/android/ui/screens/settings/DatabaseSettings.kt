package app.vitune.android.ui.screens.settings

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.vitune.android.Database
import app.vitune.android.R
import app.vitune.android.internal
import app.vitune.android.preferences.DataPreferences
import app.vitune.android.query
import app.vitune.android.service.PlayerService
import app.vitune.android.transaction
import app.vitune.android.ui.screens.Route
import app.vitune.android.utils.toast
import kotlinx.coroutines.flow.distinctUntilChanged
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Date
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.system.exitProcess

private const val BACKUP_DATABASE_ENTRY = "data.db"
private const val BACKUP_PREFERENCES_ENTRY = "preferences.json"
private const val BACKUP_MANIFEST_ENTRY = "manifest.json"
private const val BACKUP_VERSION = 1

private fun preferencesToJson(context: Context): ByteArray {
    val json = JSONObject()
    context.getSharedPreferences("preferences", Context.MODE_PRIVATE).all.forEach { (key, value) ->
        json.put(
            key,
            when (value) {
                is Set<*> -> JSONArray(value.toList())
                else -> value
            }
        )
    }
    return json.toString().toByteArray(Charsets.UTF_8)
}

private fun restorePreferences(context: Context, jsonText: String) {
    val values = JSONObject(jsonText)
    val editor = context.getSharedPreferences("preferences", Context.MODE_PRIVATE)
        .edit()
        .clear()

    val keys = values.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        when (val value = values.get(key)) {
            is String -> editor.putString(key, value)
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Number -> {
                val longValue = value.toLong()
                if (value.toDouble() == longValue.toDouble()) editor.putLong(key, longValue)
                else editor.putFloat(key, value.toFloat())
            }
            is JSONArray -> editor.putStringSet(
                key,
                buildSet {
                    for (index in 0 until value.length()) {
                        add(value.getString(index))
                    }
                }
            )
            else -> Unit
        }
    }

    check(editor.commit()) { "Could not save restored preferences" }
}

private fun isValidDatabase(file: File): Boolean = runCatching {
    SQLiteDatabase.openDatabase(
        file.absolutePath,
        null,
        SQLiteDatabase.OPEN_READONLY
    ).use { database ->
        database.rawQuery("PRAGMA integrity_check", null).use { cursor ->
            cursor.moveToFirst() && cursor.getString(0) == "ok"
        }
    }
}.getOrDefault(false)

@SuppressLint("RestrictedApi")
@Route
@Composable
fun DatabaseSettings() = with(DataPreferences) {
    val context = LocalContext.current

    val eventsCount by remember { Database.eventsCount().distinctUntilChanged() }
        .collectAsState(initial = 0)

    val blacklistLength by remember { Database.blacklistLength().distinctUntilChanged() }
        .collectAsState(initial = 0)

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(mimeType = "application/zip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult

        query {
            runCatching {
                Database.checkpoint()
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    ZipOutputStream(output).use { zip ->
                        zip.putNextEntry(ZipEntry(BACKUP_DATABASE_ENTRY))
                        FileInputStream(Database.internal.path).use { input -> input.copyTo(zip) }
                        zip.closeEntry()

                        zip.putNextEntry(ZipEntry(BACKUP_PREFERENCES_ENTRY))
                        zip.write(preferencesToJson(context))
                        zip.closeEntry()

                        zip.putNextEntry(ZipEntry(BACKUP_MANIFEST_ENTRY))
                        zip.write(
                            JSONObject()
                                .put("app", "MUSIZZZ")
                                .put("formatVersion", BACKUP_VERSION)
                                .put("createdAt", System.currentTimeMillis())
                                .toString()
                                .toByteArray(Charsets.UTF_8)
                        )
                        zip.closeEntry()
                    }
                } ?: error("Unable to create the selected backup file")
            }.onSuccess {
                context.toast("MUSIZZZ backup created successfully")
            }.onFailure {
                context.toast("Backup failed: ${it.message ?: "unknown error"}")
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult

        query {
            val temporaryDatabase = File.createTempFile("musizzz-restore-", ".db", context.cacheDir)
            var restoredPreferences: String? = null

            try {
                val source = context.contentResolver.openInputStream(uri)
                    ?: error("Unable to open the selected backup")

                source.use { rawInput ->
                    val input = BufferedInputStream(rawInput)
                    input.mark(4)
                    val first = input.read()
                    val second = input.read()
                    input.reset()

                    if (first == 0x50 && second == 0x4b) {
                        ZipInputStream(input).use { zip ->
                            while (true) {
                                val entry = zip.nextEntry ?: break
                                when (entry.name) {
                                    BACKUP_DATABASE_ENTRY -> {
                                        FileOutputStream(temporaryDatabase).use { output ->
                                            zip.copyTo(output)
                                        }
                                    }
                                    BACKUP_PREFERENCES_ENTRY -> {
                                        restoredPreferences = zip.readBytes().toString(Charsets.UTF_8)
                                    }
                                    BACKUP_MANIFEST_ENTRY -> {
                                        val manifest = JSONObject(zip.readBytes().toString(Charsets.UTF_8))
                                        require(manifest.optString("app") == "MUSIZZZ") {
                                            "This backup does not belong to MUSIZZZ"
                                        }
                                        require(manifest.optInt("formatVersion") in 1..BACKUP_VERSION) {
                                            "This backup format is not supported"
                                        }
                                    }
                                }
                                zip.closeEntry()
                            }
                        }
                    } else {
                        // Continue accepting legacy raw SQLite backups created by older MUSIZZZ versions.
                        FileOutputStream(temporaryDatabase).use { output -> input.copyTo(output) }
                    }
                }

                require(temporaryDatabase.length() > 0L && isValidDatabase(temporaryDatabase)) {
                    "The backup database is invalid or incomplete"
                }

                Database.checkpoint()
                Database.internal.close()

                val databaseFile = File(Database.internal.path)
                temporaryDatabase.copyTo(databaseFile, overwrite = true)
                File(databaseFile.parentFile, "${databaseFile.name}-wal").delete()
                File(databaseFile.parentFile, "${databaseFile.name}-shm").delete()

                restoredPreferences?.let { restorePreferences(context, it) }

                context.stopService(Intent(context, PlayerService::class.java))
                context.toast("Backup restored. MUSIZZZ will restart.")
                exitProcess(0)
            } catch (error: Throwable) {
                context.toast("Restore failed: ${error.message ?: "unknown error"}")
            } finally {
                temporaryDatabase.delete()
            }
        }
    }

    SettingsCategoryScreen(title = stringResource(R.string.database)) {
        SettingsGroup(title = stringResource(R.string.cleanup)) {
            SwitchSettingsEntry(
                title = stringResource(R.string.pause_playback_history),
                text = stringResource(R.string.pause_playback_history_description),
                isChecked = pauseHistory,
                onCheckedChange = { pauseHistory = !pauseHistory }
            )

            AnimatedVisibility(visible = pauseHistory) {
                SettingsDescription(
                    text = stringResource(R.string.pause_playback_history_warning),
                    important = true
                )
            }

            AnimatedVisibility(visible = !(pauseHistory && eventsCount == 0)) {
                SettingsEntry(
                    title = stringResource(R.string.reset_quick_picks),
                    text = if (eventsCount > 0) pluralStringResource(
                        R.plurals.format_reset_quick_picks_amount,
                        eventsCount,
                        eventsCount
                    )
                    else stringResource(R.string.quick_picks_empty),
                    onClick = { query(Database::clearEvents) },
                    isEnabled = eventsCount > 0
                )
            }

            SwitchSettingsEntry(
                title = stringResource(R.string.pause_playback_time),
                text = stringResource(
                    R.string.format_pause_playback_time_description,
                    topListLength
                ),
                isChecked = pausePlaytime,
                onCheckedChange = { pausePlaytime = !pausePlaytime }
            )

            SettingsEntry(
                title = stringResource(R.string.reset_blacklist),
                text = if (blacklistLength > 0) pluralStringResource(
                    R.plurals.format_reset_blacklist_description,
                    blacklistLength,
                    blacklistLength
                ) else stringResource(R.string.blacklist_empty),
                isEnabled = blacklistLength > 0,
                onClick = {
                    transaction {
                        Database.resetBlacklist()
                    }
                }
            )
        }

        SettingsGroup(
            title = "MUSIZZZ Backup & Data",
            description = "Back up playlists, favourites, listening history, lyrics, statistics and app preferences into one portable file."
        ) {
            val errorMsg = stringResource(R.string.no_file_chooser_installed)

            SettingsEntry(
                title = "Create full backup",
                text = "Export database and app settings as a .mzb backup file.",
                onClick = {
                    val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                    try {
                        backupLauncher.launch("MUSIZZZ_backup_${dateFormat.format(Date())}.mzb")
                    } catch (_: ActivityNotFoundException) {
                        context.toast(errorMsg)
                    }
                }
            )

            SettingsEntry(
                title = "Restore backup",
                text = "Restore a MUSIZZZ backup or an older SQLite database backup. The app will restart.",
                onClick = {
                    try {
                        restoreLauncher.launch(
                            arrayOf(
                                "application/zip",
                                "application/octet-stream",
                                "application/vnd.sqlite3",
                                "application/x-sqlite3"
                            )
                        )
                    } catch (_: ActivityNotFoundException) {
                        context.toast(errorMsg)
                    }
                }
            )
        }

        SettingsGroup(
            title = stringResource(R.string.restore),
            description = "Restoring replaces the current database and preferences. Create a backup first.",
            important = true
        ) {
            SettingsDescription(
                text = "Downloaded audio files and temporary cache are not included in this backup.",
                important = true
            )
        }
    }
}
