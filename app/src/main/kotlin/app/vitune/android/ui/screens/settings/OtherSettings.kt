package app.vitune.android.ui.screens.settings

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SnapshotMutationPolicy
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import app.vitune.android.Database
import app.vitune.android.DatabaseDependency
import app.vitune.android.Dependencies
import app.vitune.android.LocalPlayerServiceBinder
import app.vitune.android.R
import app.vitune.android.preferences.AppearancePreferences
import app.vitune.android.preferences.DataPreferences
import app.vitune.android.preferences.PlayerPreferences
import app.vitune.android.query
import app.vitune.android.service.PlayerMediaBrowserService
import app.vitune.android.service.PrecacheService
import app.vitune.android.ui.components.themed.SecondaryTextButton
import app.vitune.android.ui.components.themed.SliderDialog
import app.vitune.android.ui.components.themed.SliderDialogBody
import app.vitune.android.ui.screens.player.DynamicAtmosphere
import app.vitune.android.ui.screens.Route
import app.vitune.android.ui.screens.logsRoute
import app.vitune.android.utils.findActivity
import app.vitune.android.utils.intent
import app.vitune.android.utils.isIgnoringBatteryOptimizations
import app.vitune.android.utils.smoothScrollToBottom
import app.vitune.android.utils.toast
import app.vitune.core.ui.utils.isAtLeastAndroid12
import app.vitune.core.ui.utils.isAtLeastAndroid6
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.system.exitProcess
import kotlin.time.Duration.Companion.milliseconds

@SuppressLint("BatteryLife")
@Route
@Composable
fun OtherSettings() {
    val context = LocalContext.current
    val binder = LocalPlayerServiceBinder.current
    val uriHandler = LocalUriHandler.current

    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    var showAdvancedAtmosphere by rememberSaveable { mutableStateOf(false) }
    var showLyricsStudio by rememberSaveable { mutableStateOf(false) }

    var isAndroidAutoEnabled by remember {
        val component = ComponentName(context, PlayerMediaBrowserService::class.java)
        val disabledFlag = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        val enabledFlag = PackageManager.COMPONENT_ENABLED_STATE_ENABLED

        mutableStateOf(
            value = context.packageManager.getComponentEnabledSetting(component) == enabledFlag,
            policy = object : SnapshotMutationPolicy<Boolean> {
                override fun equivalent(a: Boolean, b: Boolean): Boolean {
                    context.packageManager.setComponentEnabledSetting(
                        component,
                        if (b) enabledFlag else disabledFlag,
                        PackageManager.DONT_KILL_APP
                    )
                    return a == b
                }
            }
        )
    }

    var isIgnoringBatteryOptimizations by remember {
        mutableStateOf(context.isIgnoringBatteryOptimizations)
    }

    val activityResultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { isIgnoringBatteryOptimizations = context.isIgnoringBatteryOptimizations }
    )

    val queriesCount by remember {
        Database.queriesCount().distinctUntilChanged()
    }.collectAsState(initial = 0)

    if (showAdvancedAtmosphere) {
        AtmosphereAdvancedSettings(onBack = { showAdvancedAtmosphere = false })
    } else if (showLyricsStudio) {
        LyricsStudioSettings(onBack = { showLyricsStudio = false })
    } else SettingsCategoryScreen(
        title = stringResource(R.string.other),
        scrollState = scrollState
    ) {
        SettingsGroup(title = stringResource(R.string.dynamic_atmosphere_2)) {
            SwitchSettingsEntry(
                title = stringResource(R.string.dynamic_atmosphere_enabled),
                text = stringResource(R.string.dynamic_atmosphere_enabled_description),
                isChecked = PlayerPreferences.dynamicAtmosphereEnabled,
                onCheckedChange = { PlayerPreferences.dynamicAtmosphereEnabled = it }
            )

            AnimatedVisibility(visible = PlayerPreferences.dynamicAtmosphereEnabled) {
                androidx.compose.foundation.layout.Column {
                    SwitchSettingsEntry(
                        title = stringResource(R.string.atmosphere_automatic),
                        text = stringResource(R.string.atmosphere_automatic_description),
                        isChecked = PlayerPreferences.atmosphereAutomaticMode,
                        onCheckedChange = { PlayerPreferences.atmosphereAutomaticMode = it }
                    )

                    if (!PlayerPreferences.atmosphereAutomaticMode) {
                        EnumValueSelectorSettingsEntry(
                            title = stringResource(R.string.atmosphere_preset),
                            selectedValue = PlayerPreferences.atmospherePreset,
                            onValueSelect = { PlayerPreferences.atmospherePreset = it },
                            valueText = {
                                stringResource(
                                    when (it) {
                                        PlayerPreferences.AtmospherePreset.Cinematic -> R.string.atmosphere_cinematic
                                        PlayerPreferences.AtmospherePreset.Liquid -> R.string.atmosphere_liquid
                                        PlayerPreferences.AtmospherePreset.Reactive -> R.string.atmosphere_reactive
                                        PlayerPreferences.AtmospherePreset.Aurora -> R.string.atmosphere_aurora
                                        PlayerPreferences.AtmospherePreset.Balanced -> R.string.atmosphere_balanced
                                    }
                                )
                            }
                        )
                    }

                    var selectingIntensity by remember { mutableStateOf(false) }
                    SettingsEntry(
                        title = stringResource(R.string.atmosphere_intensity),
                        text = "${(PlayerPreferences.atmosphereIntensity * 100).roundToInt()}%",
                        onClick = { selectingIntensity = true }
                    )
                    if (selectingIntensity) SliderDialog(
                        onDismiss = { selectingIntensity = false },
                        title = stringResource(R.string.atmosphere_intensity)
                    ) {
                        SliderDialogBody(
                            provideState = {
                                remember(PlayerPreferences.atmosphereIntensity) {
                                    mutableFloatStateOf(PlayerPreferences.atmosphereIntensity)
                                }
                            },
                            onSlideComplete = { PlayerPreferences.atmosphereIntensity = it },
                            min = 0.15f,
                            max = 1f
                        )
                    }

                    var selectingSpeed by remember { mutableStateOf(false) }
                    SettingsEntry(
                        title = stringResource(R.string.atmosphere_motion_speed),
                        text = "${(PlayerPreferences.atmosphereMotionSpeed * 100).roundToInt()}%",
                        onClick = { selectingSpeed = true }
                    )
                    if (selectingSpeed) SliderDialog(
                        onDismiss = { selectingSpeed = false },
                        title = stringResource(R.string.atmosphere_motion_speed)
                    ) {
                        SliderDialogBody(
                            provideState = {
                                remember(PlayerPreferences.atmosphereMotionSpeed) {
                                    mutableFloatStateOf(PlayerPreferences.atmosphereMotionSpeed)
                                }
                            },
                            onSlideComplete = { PlayerPreferences.atmosphereMotionSpeed = it },
                            min = 0.4f,
                            max = 1.8f
                        )
                    }

                    SwitchSettingsEntry(
                        title = stringResource(R.string.atmosphere_battery_saver),
                        text = stringResource(R.string.atmosphere_battery_saver_description),
                        isChecked = PlayerPreferences.atmosphereBatterySaver,
                        onCheckedChange = { PlayerPreferences.atmosphereBatterySaver = it }
                    )

                    SettingsEntry(
                        title = stringResource(R.string.atmosphere_preview_source),
                        text = stringResource(
                            if (PlayerPreferences.atmospherePreviewUsesCurrentArtwork) R.string.atmosphere_preview_current
                            else R.string.atmosphere_preview_demo
                        ),
                        onClick = {
                            PlayerPreferences.atmospherePreviewUsesCurrentArtwork =
                                !PlayerPreferences.atmospherePreviewUsesCurrentArtwork
                        }
                    )
                    SettingsDescription(text = stringResource(R.string.atmosphere_live_preview))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        DynamicAtmosphere(
                            artworkUri = if (PlayerPreferences.atmospherePreviewUsesCurrentArtwork) {
                                binder?.player?.mediaMetadata?.artworkUri
                            } else null,
                            modifier = Modifier.fillMaxWidth().height(120.dp)
                        )
                    }
                }
            }

            SettingsEntry(
                title = stringResource(R.string.atmosphere_advanced_settings),
                text = stringResource(R.string.atmosphere_advanced_description),
                onClick = { showAdvancedAtmosphere = true }
            )
        }
        SettingsGroup(title = stringResource(R.string.lyrics_settings)) {
            SwitchSettingsEntry(
                title = stringResource(R.string.word_by_word_lyrics),
                text = stringResource(R.string.word_by_word_lyrics_description),
                isChecked = PlayerPreferences.wordByWordLyricsEnabled,
                onCheckedChange = { PlayerPreferences.wordByWordLyricsEnabled = it }
            )
            SettingsEntry(
                title = stringResource(R.string.lyrics_studio),
                text = stringResource(R.string.lyrics_studio_description),
                onClick = { showLyricsStudio = true }
            )
        }
        SettingsGroup(title = stringResource(R.string.android_auto)) {
            SwitchSettingsEntry(
                title = stringResource(R.string.android_auto),
                text = stringResource(R.string.android_auto_description),
                isChecked = isAndroidAutoEnabled,
                onCheckedChange = { isAndroidAutoEnabled = it }
            )

            AnimatedVisibility(visible = isAndroidAutoEnabled) {
                SettingsDescription(text = stringResource(R.string.android_auto_warning))
            }
        }
        SettingsGroup(title = stringResource(R.string.search_history)) {
            SwitchSettingsEntry(
                title = stringResource(R.string.pause_search_history),
                text = stringResource(R.string.pause_search_history_description),
                isChecked = DataPreferences.pauseSearchHistory,
                onCheckedChange = { DataPreferences.pauseSearchHistory = it }
            )

            AnimatedVisibility(visible = !(DataPreferences.pauseSearchHistory && queriesCount == 0)) {
                SettingsEntry(
                    title = stringResource(R.string.clear_search_history),
                    text = if (queriesCount > 0) stringResource(
                        R.string.format_clear_search_history_amount,
                        queriesCount
                    )
                    else stringResource(R.string.empty_history),
                    onClick = { query(Database::clearQueries) },
                    isEnabled = queriesCount > 0
                )
            }
        }
        SettingsGroup(title = stringResource(R.string.playlists)) {
            SwitchSettingsEntry(
                title = stringResource(R.string.auto_sync_playlists),
                text = stringResource(R.string.auto_sync_playlists_description),
                isChecked = DataPreferences.autoSyncPlaylists,
                onCheckedChange = { DataPreferences.autoSyncPlaylists = it }
            )
        }
        SettingsGroup(title = stringResource(R.string.built_in_playlists)) {
            IntSettingsEntry(
                title = stringResource(R.string.top_list_length),
                text = stringResource(R.string.top_list_length_description),
                currentValue = DataPreferences.topListLength,
                setValue = { DataPreferences.topListLength = it },
                defaultValue = 10,
                range = 1..500
            )
        }
        SettingsGroup(title = stringResource(R.string.quick_picks)) {
            EnumValueSelectorSettingsEntry(
                title = stringResource(R.string.quick_picks_source),
                selectedValue = DataPreferences.quickPicksSource,
                onValueSelect = { DataPreferences.quickPicksSource = it },
                valueText = { it.displayName() }
            )

            SwitchSettingsEntry(
                title = stringResource(R.string.quick_picks_cache),
                text = stringResource(R.string.quick_picks_cache_description),
                isChecked = DataPreferences.shouldCacheQuickPicks,
                onCheckedChange = { DataPreferences.shouldCacheQuickPicks = it }
            )
        }
        SettingsGroup(title = stringResource(R.string.dynamic_thumbnails)) {
            var selectingThumbnailSize by remember { mutableStateOf(false) }
            SettingsEntry(
                title = stringResource(R.string.max_dynamic_thumbnail_size),
                text = stringResource(R.string.max_dynamic_thumbnail_size_description),
                onClick = { selectingThumbnailSize = true }
            )
            if (selectingThumbnailSize) SliderDialog(
                onDismiss = { selectingThumbnailSize = false },
                title = stringResource(R.string.max_dynamic_thumbnail_size)
            ) {
                SliderDialogBody(
                    provideState = {
                        remember(AppearancePreferences.maxThumbnailSize) {
                            mutableFloatStateOf(AppearancePreferences.maxThumbnailSize.toFloat())
                        }
                    },
                    onSlideComplete = { AppearancePreferences.maxThumbnailSize = it.roundToInt() },
                    min = 32f,
                    max = 1920f,
                    toDisplay = { stringResource(R.string.format_px, it.roundToInt()) },
                    steps = 58
                )
            }
        }
        SettingsGroup(title = stringResource(R.string.service_lifetime)) {
            AnimatedVisibility(visible = !isIgnoringBatteryOptimizations) {
                SettingsDescription(
                    text = stringResource(R.string.service_lifetime_warning),
                    important = true
                )
            }

            if (isAtLeastAndroid12) SettingsDescription(
                text = stringResource(R.string.service_lifetime_warning_android_12)
            )

            val errorMsg = stringResource(R.string.no_battery_optimization_settings_found)
            SettingsEntry(
                title = stringResource(R.string.ignore_battery_optimizations),
                text = if (isIgnoringBatteryOptimizations) stringResource(R.string.ignoring_battery_optimizations)
                else stringResource(R.string.ignore_battery_optimizations_action),
                onClick = {
                    if (!isAtLeastAndroid6) return@SettingsEntry

                    try {
                        activityResultLauncher.launch(
                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = "package:${context.packageName}".toUri()
                            }
                        )
                    } catch (_: ActivityNotFoundException) {
                        try {
                            activityResultLauncher.launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        } catch (_: ActivityNotFoundException) {
                            context.toast(errorMsg)
                        }
                    }
                },
                isEnabled = !isIgnoringBatteryOptimizations
            )

            AnimatedVisibility(!isAtLeastAndroid12 || isIgnoringBatteryOptimizations) {
                SwitchSettingsEntry(
                    title = stringResource(R.string.invincible_service),
                    text = stringResource(R.string.invincible_service_description),
                    isChecked = PlayerPreferences.isInvincibilityEnabled,
                    onCheckedChange = { PlayerPreferences.isInvincibilityEnabled = it }
                )
            }

            SettingsEntry(
                title = stringResource(R.string.need_help),
                text = stringResource(R.string.need_help_description),
                onClick = {
                    uriHandler.openUri("https://dontkillmyapp.com/")
                }
            )

            SettingsDescription(text = stringResource(R.string.service_lifetime_report_issue))
        }

        var showTroubleshoot by rememberSaveable { mutableStateOf(false) }

        AnimatedContent(showTroubleshoot, label = "") { show ->
            if (show) SettingsGroup(
                title = stringResource(R.string.troubleshooting),
                description = stringResource(R.string.troubleshooting_warning),
                important = true
            ) {
                val troubleshootScope = rememberCoroutineScope()
                var reloading by rememberSaveable { mutableStateOf(false) }
                var upgrading by rememberSaveable { mutableStateOf(false) }

                SecondaryTextButton(
                    text = stringResource(R.string.upgrade_yt_dlp),
                    onClick = {
                        upgrading = true
                        context.toast(R.string.please_wait)
                        val job = troubleshootScope.launch {
                            val success = runCatching {
                                withContext(Dispatchers.IO) {
                                    Dependencies.upgradeYoutubeDl()
                                }
                            }.also { it.exceptionOrNull()?.printStackTrace() }.getOrNull()

                            withContext(Dispatchers.Main) {
                                context.toast(
                                    if (success == true) R.string.yt_dlp_success
                                    else R.string.yt_dlp_fail
                                )
                            }
                        }
                        job.invokeOnCompletion { upgrading = false }
                    },
                    enabled = !reloading && !upgrading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp)
                        .padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                SecondaryTextButton(
                    text = stringResource(R.string.reload_app_internals),
                    onClick = {
                        if (!reloading) troubleshootScope.launch {
                            reloading = true
                            with(context) {
                                stopService(intent<PrecacheService>())
                            }
                            binder?.restartForegroundOrStop()
                            DatabaseDependency.reload()
                            reloading = false
                        }
                    },
                    enabled = !reloading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp)
                        .padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                SecondaryTextButton(
                    text = stringResource(R.string.kill_app),
                    onClick = {
                        binder?.stopRadio()
                        binder?.invincible = false
                        context.findActivity().finishAndRemoveTask()
                        binder?.restartForegroundOrStop()
                        troubleshootScope.launch {
                            delay(500L.milliseconds)
                            Handler(Looper.getMainLooper()).postAtFrontOfQueue { exitProcess(0) }
                        }
                    },
                    enabled = !reloading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp)
                        .padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                SecondaryTextButton(
                    text = stringResource(R.string.show_logs),
                    onClick = {
                        logsRoute.global()
                    },
                    enabled = !reloading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp)
                        .padding(horizontal = 16.dp)
                )
            } else SecondaryTextButton(
                text = stringResource(R.string.show_troubleshoot_section),
                onClick = {
                    coroutineScope.launch {
                        delay(500.milliseconds)
                        scrollState.smoothScrollToBottom()
                    }
                    showTroubleshoot = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, bottom = 16.dp)
                    .padding(horizontal = 16.dp)
            )
        }
    }
}
