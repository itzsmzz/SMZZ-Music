package app.vitune.android.ui.screens.settings

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.vitune.android.BuildConfig
import app.vitune.android.R
import app.vitune.android.service.PlaybackDiagnostics
import app.vitune.core.ui.LocalAppearance
import app.vitune.android.utils.semiBold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.Locale

@Composable
internal fun SecurityCenterSettings() {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val (_, typography) = LocalAppearance.current

    var selectedApkHash by remember { mutableStateOf<String?>(null) }
    var expectedHash by remember { mutableStateOf("") }
    var hashError by remember { mutableStateOf<String?>(null) }
    var playbackErrors by remember { mutableStateOf(PlaybackDiagnostics.getEntries(context)) }

    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                selectedApkHash = null
                hashError = null
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val digest = MessageDigest.getInstance("SHA-256")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val buffer = ByteArray(8192)
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                digest.update(buffer, 0, count)
                            }
                        } ?: error("Unable to open the selected APK")
                        digest.digest().joinToString("") { "%02x".format(it) }
                    }
                }
                result.onSuccess { selectedApkHash = it }
                    .onFailure { hashError = it.message ?: "Could not read this APK" }
            }
        }
    }

    val appSignature = remember {
        runCatching {
            @Suppress("DEPRECATION")
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
            } else {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
            }
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                info.signatures
            }
            signatures?.firstOrNull()?.toByteArray()?.let { bytes ->
                MessageDigest.getInstance("SHA-256").digest(bytes)
                    .joinToString("") { "%02X".format(it) }
            } ?: "Unavailable"
        }.getOrDefault("Unavailable")
    }

    val installer = remember {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstallerPackageName(context.packageName)
            } ?: "Unknown"
        }.getOrDefault("Unknown")
    }

    SettingsCategoryScreen(
        title = stringResource(R.string.security_center),
        description = stringResource(R.string.security_center_description)
    ) {
        SettingsGroup(title = stringResource(R.string.security_app_integrity)) {
            SettingsEntry(
                title = stringResource(R.string.security_app_version),
                text = BuildConfig.VERSION_NAME,
                onClick = {}
            )
            SettingsEntry(
                title = stringResource(R.string.security_package_name),
                text = context.packageName,
                onClick = {}
            )
            SettingsEntry(
                title = stringResource(R.string.security_installed_from),
                text = installer,
                onClick = {}
            )
            SettingsEntry(
                title = stringResource(R.string.security_signing_fingerprint),
                text = appSignature,
                onClick = {}
            )
            SettingsDescription(text = stringResource(R.string.security_fingerprint_note))
        }

        SettingsGroup(title = stringResource(R.string.security_apk_check)) {
            SettingsEntry(
                title = stringResource(R.string.security_choose_apk),
                text = stringResource(R.string.security_choose_apk_description),
                onClick = { apkPicker.launch("application/vnd.android.package-archive") }
            )

            selectedApkHash?.let { hash ->
                BasicText(
                    text = stringResource(R.string.security_calculated_hash, hash),
                    style = typography.xs.semiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                androidx.compose.material3.OutlinedTextField(
                    value = expectedHash,
                    onValueChange = { expectedHash = it.trim() },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    label = { androidx.compose.material3.Text(stringResource(R.string.security_expected_hash)) },
                    singleLine = true
                )
                val matches = expectedHash.isNotBlank() &&
                    expectedHash.equals(hash, ignoreCase = true)
                if (expectedHash.isNotBlank()) {
                    SettingsDescription(
                        text = if (matches) {
                            stringResource(R.string.security_hash_match)
                        } else {
                            stringResource(R.string.security_hash_mismatch)
                        },
                        important = !matches
                    )
                }
            }

            hashError?.let {
                SettingsDescription(text = it, important = true)
            }
            SettingsDescription(text = stringResource(R.string.security_hash_note))
        }

        SettingsGroup(title = stringResource(R.string.security_play_protect)) {
            SettingsDescription(text = stringResource(R.string.security_play_protect_description))
            SettingsEntry(
                title = stringResource(R.string.security_open_device_security),
                text = stringResource(R.string.security_open_device_security_description),
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                    }
                }
            )
        }

        SettingsGroup(title = "Playback Diagnostics") {
            SettingsDescription(
                text = "Recent track transitions and player errors are stored on this device. " +
                    "No stream URLs or account details are recorded."
            )
            SettingsEntry(
                title = "Refresh diagnostics",
                text = "Load the latest playback history",
                onClick = { playbackErrors = PlaybackDiagnostics.getEntries(context) }
            )
            SettingsEntry(
                title = "Clear diagnostics",
                text = "Delete the locally stored history",
                onClick = {
                    PlaybackDiagnostics.clear(context)
                    playbackErrors = emptyList()
                }
            )
            if (playbackErrors.isEmpty()) {
                SettingsDescription(text = "No playback diagnostics recorded yet.")
            } else {
                playbackErrors.forEach { entry ->
                    BasicText(
                        text = entry,
                        style = typography.xxs.secondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }
        }

        SettingsGroup(title = stringResource(R.string.security_official_updates)) {
            SettingsEntry(
                title = stringResource(R.string.security_github_releases),
                text = stringResource(R.string.security_github_releases_description),
                onClick = {
                    uriHandler.openUri("https://github.com/itzsmzz/SMZZ-Music/releases")
                }
            )
        }
    }
}
