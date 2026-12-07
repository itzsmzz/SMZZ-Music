package app.vitune.android.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.vitune.android.R
import app.vitune.android.preferences.PlayerPreferences

@Composable
internal fun AtmosphereAdvancedSettings(
    onBack: () -> Unit
) {
    SettingsCategoryScreen(
        title = stringResource(R.string.atmosphere_advanced_title),
        description = stringResource(R.string.atmosphere_advanced_description)
    ) {
        SettingsEntry(
            title = stringResource(R.string.atmosphere_back),
            onClick = onBack
        )

        SettingsGroup(title = stringResource(R.string.atmosphere_rendering)) {
            var glow by remember(PlayerPreferences.atmosphereGlowStrength) {
                mutableFloatStateOf(PlayerPreferences.atmosphereGlowStrength)
            }
            SliderSettingsEntry(
                title = stringResource(R.string.atmosphere_glow_strength),
                text = "",
                state = glow,
                range = 0f..1f,
                onSlide = { glow = it },
                onSlideComplete = { PlayerPreferences.atmosphereGlowStrength = glow },
                toDisplay = { "${(it * 100).toInt()}%" }
            )

            SwitchSettingsEntry(
                title = stringResource(R.string.atmosphere_reflections),
                text = stringResource(R.string.atmosphere_reflections_description),
                isChecked = PlayerPreferences.atmosphereReflectionsEnabled,
                onCheckedChange = { PlayerPreferences.atmosphereReflectionsEnabled = it }
            )

            SwitchSettingsEntry(
                title = stringResource(R.string.atmosphere_depth),
                text = stringResource(R.string.atmosphere_depth_description),
                isChecked = PlayerPreferences.atmosphereDepthEnabled,
                onCheckedChange = { PlayerPreferences.atmosphereDepthEnabled = it }
            )
        }

        SettingsGroup(title = stringResource(R.string.atmosphere_color_engine)) {
            var colorBlend by remember(PlayerPreferences.atmosphereColorBlend) {
                mutableFloatStateOf(PlayerPreferences.atmosphereColorBlend)
            }
            SliderSettingsEntry(
                title = stringResource(R.string.atmosphere_color_blending),
                text = stringResource(R.string.atmosphere_color_blending_description),
                state = colorBlend,
                range = 0f..1f,
                onSlide = { colorBlend = it },
                onSlideComplete = { PlayerPreferences.atmosphereColorBlend = colorBlend },
                toDisplay = { "${(it * 100).toInt()}%" }
            )

            var depthLayers by remember(PlayerPreferences.atmosphereDepthLayers) {
                mutableFloatStateOf(PlayerPreferences.atmosphereDepthLayers.toFloat())
            }
            SliderSettingsEntry(
                title = stringResource(R.string.atmosphere_depth_layers_count),
                text = "",
                state = depthLayers,
                range = 2f..8f,
                onSlide = { depthLayers = it },
                onSlideComplete = { PlayerPreferences.atmosphereDepthLayers = depthLayers.toInt() },
                toDisplay = { it.toInt().toString() },
                steps = 5
            )
        }

        SettingsGroup(title = stringResource(R.string.atmosphere_motion)) {
            SwitchSettingsEntry(
                title = stringResource(R.string.atmosphere_reduced_motion),
                text = stringResource(R.string.atmosphere_reduced_motion_description),
                isChecked = PlayerPreferences.atmosphereReducedMotion,
                onCheckedChange = { PlayerPreferences.atmosphereReducedMotion = it }
            )

            var duration by remember(PlayerPreferences.atmosphereTransitionDuration) {
                mutableFloatStateOf(PlayerPreferences.atmosphereTransitionDuration.toFloat())
            }
            SliderSettingsEntry(
                title = stringResource(R.string.atmosphere_transition_duration),
                text = "",
                state = duration,
                range = 400f..4000f,
                onSlide = { duration = it },
                onSlideComplete = { PlayerPreferences.atmosphereTransitionDuration = duration.toInt() },
                toDisplay = { "${it.toInt()} ms" },
                steps = 17
            )
        }

        SettingsGroup(title = stringResource(R.string.atmosphere_performance)) {
            EnumValueSelectorSettingsEntry(
                title = stringResource(R.string.atmosphere_performance_profile),
                selectedValue = PlayerPreferences.atmospherePerformanceProfile,
                onValueSelect = { PlayerPreferences.atmospherePerformanceProfile = it },
                valueText = {
                    stringResource(
                        when (it) {
                            PlayerPreferences.AtmospherePerformanceProfile.Quality -> R.string.atmosphere_quality
                            PlayerPreferences.AtmospherePerformanceProfile.Balanced -> R.string.atmosphere_balanced_profile
                            PlayerPreferences.AtmospherePerformanceProfile.Battery -> R.string.atmosphere_battery_profile
                        }
                    )
                }
            )

            AnimatedVisibility(
                visible = PlayerPreferences.atmospherePerformanceProfile == PlayerPreferences.AtmospherePerformanceProfile.Battery
            ) {
                SettingsDescription(
                    text = stringResource(R.string.atmosphere_battery_saver_description)
                )
            }
        }
    }
}
