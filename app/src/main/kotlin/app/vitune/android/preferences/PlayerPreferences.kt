package app.vitune.android.preferences

import android.media.audiofx.PresetReverb
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.vitune.android.GlobalPreferencesHolder
import app.vitune.android.R

object PlayerPreferences : GlobalPreferencesHolder() {
    val isInvincibilityEnabledProperty = boolean(false)
    var isInvincibilityEnabled by isInvincibilityEnabledProperty
    val trackLoopEnabledProperty = boolean(false)
    var trackLoopEnabled by trackLoopEnabledProperty
    val queueLoopEnabledProperty = boolean(true)
    var queueLoopEnabled by queueLoopEnabledProperty
    val skipSilenceProperty = boolean(false)
    var skipSilence by skipSilenceProperty
    val volumeNormalizationProperty = boolean(false)
    var volumeNormalization by volumeNormalizationProperty
    val volumeNormalizationBaseGainProperty = float(5.00f)
    var volumeNormalizationBaseGain by volumeNormalizationBaseGainProperty
    val bassBoostProperty = boolean(false)
    var bassBoost by bassBoostProperty
    val bassBoostLevelProperty = int(5)
    var bassBoostLevel by bassBoostLevelProperty
    val reverbProperty = enum(Reverb.None)
    var reverb by reverbProperty
    val resumePlaybackWhenDeviceConnectedProperty = boolean(false)
    var resumePlaybackWhenDeviceConnected by resumePlaybackWhenDeviceConnectedProperty
    val speedProperty = float(1f)
    var speed by speedProperty
    val pitchProperty = float(1f)
    var pitch by pitchProperty
    var minimumSilence by long(2_000_000L)
    var persistentQueue by boolean(true)
    var smartQueueAutoQueue by boolean(false)
    var stopWhenClosed by boolean(false)
    var stopOnMinimumVolume by boolean(true)

    var isShowingLyrics by boolean(false)
    var isShowingSynchronizedLyrics by boolean(false)
    var wordByWordLyricsEnabled by boolean(true)
    var lyricsTextScale by float(1f)
    var lyricsAnimationStyle by enum(LyricsAnimationStyle.Mixed)
    var lyricsColorMode by enum(LyricsColorMode.Classic)
    var lyricsManualActiveColor by int(0xFFFFFFFF.toInt())
    var lyricsManualInactiveColor by int(0xFF9E9E9E.toInt())
    var lyricsAnimationSpeed by float(1f)
    var lyricsAutoScroll by boolean(true)
    var lyricsDimInactiveLines by boolean(true)

    enum class LyricsAnimationStyle { Mixed, Smooth, Karaoke, Fade, Pop }
    enum class LyricsColorMode { Classic, Manual, RGB, Artwork }

    val dynamicIslandEnabledProperty = boolean(false)
    var dynamicIslandEnabled by dynamicIslandEnabledProperty
    var dynamicAtmosphereEnabled by boolean(true)
    var atmosphereAutomaticMode by boolean(true)
    var atmospherePreset by enum(AtmospherePreset.Balanced)
    var atmosphereIntensity by float(0.72f)
    var atmosphereMotionSpeed by float(1f)
    var atmosphereBatterySaver by boolean(false)
    var atmospherePreviewUsesCurrentArtwork by boolean(true)
    var atmosphereGlowStrength by float(0.8f)
    var atmosphereColorBlend by float(0.35f)
    var atmosphereDepthLayers by int(5)
    var atmosphereReflectionsEnabled by boolean(true)
    var atmosphereDepthEnabled by boolean(true)
    var atmosphereReducedMotion by boolean(false)
    var atmosphereTransitionDuration by int(1600)
    var atmospherePerformanceProfile by enum(AtmospherePerformanceProfile.Balanced)

    enum class AtmospherePerformanceProfile {
        Quality, Balanced, Battery
    }

    enum class AtmospherePreset {
        Cinematic, Liquid, Reactive, Aurora, Balanced
    }

    var isShowingPrevButtonCollapsed by boolean(false)
    var horizontalSwipeToClose by boolean(false)
    var horizontalSwipeToRemoveItem by boolean(false)

    var playerLayout by enum(PlayerLayout.New)
    var seekBarStyle by enum(SeekBarStyle.Wavy)
    var wavySeekBarQuality by enum(WavySeekBarQuality.Great)
    var showLike by boolean(false)

    // SMZZ Music notification presentation preferences
    val notificationShowArtworkProperty = boolean(true)
    var notificationShowArtwork by notificationShowArtworkProperty
    val notificationShowLikeProperty = boolean(true)
    var notificationShowLike by notificationShowLikeProperty
    val notificationShowLoopProperty = boolean(true)
    var notificationShowLoop by notificationShowLoopProperty
    var showRemaining by boolean(false)
    var lyricsKeepScreenAwake by boolean(false)
    var lyricsShowSystemBars by boolean(true)

    var skipOnError by boolean(false)
    var handleAudioFocus by boolean(true)

    var pauseCache by boolean(false)

    val sponsorBlockEnabledProperty = boolean(false)
    var sponsorBlockEnabled by sponsorBlockEnabledProperty

    enum class PlayerLayout(val displayName: @Composable () -> String) {
        Classic(displayName = { stringResource(R.string.classic_player_layout_name) }),
        New(displayName = { stringResource(R.string.new_player_layout_name) })
    }

    enum class SeekBarStyle(val displayName: @Composable () -> String) {
        Static(displayName = { stringResource(R.string.static_seek_bar_name) }),
        Wavy(displayName = { stringResource(R.string.wavy_seek_bar_name) }),
        Mixed(displayName = { stringResource(R.string.static_wavy_seek_bar_name) })
    }

    @Suppress("unused")
    enum class WavySeekBarQuality(
        val quality: Float,
        val displayName: @Composable () -> String
    ) {
        Poor(quality = 50f, displayName = { stringResource(R.string.seek_bar_quality_poor) }),
        Low(quality = 25f, displayName = { stringResource(R.string.seek_bar_quality_low) }),
        Medium(quality = 15f, displayName = { stringResource(R.string.seek_bar_quality_medium) }),
        High(quality = 5f, displayName = { stringResource(R.string.seek_bar_quality_high) }),
        Great(quality = 1f, displayName = { stringResource(R.string.seek_bar_quality_great) }),
        Subpixel(
            quality = 0.5f,
            displayName = { stringResource(R.string.seek_bar_quality_subpixel) }
        )
    }

    @Suppress("unused")
    enum class Reverb(
        val preset: Short,
        val displayName: @Composable () -> String
    ) {
        None(
            preset = PresetReverb.PRESET_NONE,
            displayName = { stringResource(R.string.none) }
        ),
        SmallRoom(
            preset = PresetReverb.PRESET_SMALLROOM,
            displayName = { stringResource(R.string.reverb_small_room) }
        ),
        MediumRoom(
            preset = PresetReverb.PRESET_MEDIUMROOM,
            displayName = { stringResource(R.string.reverb_medium_room) }
        ),
        LargeRoom(
            preset = PresetReverb.PRESET_LARGEROOM,
            displayName = { stringResource(R.string.reverb_large_room) }
        ),
        MediumHall(
            preset = PresetReverb.PRESET_MEDIUMHALL,
            displayName = { stringResource(R.string.reverb_medium_hall) }
        ),
        LargeHall(
            preset = PresetReverb.PRESET_LARGEHALL,
            displayName = { stringResource(R.string.reverb_large_hall) }
        ),
        Plate(
            preset = PresetReverb.PRESET_PLATE,
            displayName = { stringResource(R.string.reverb_plate) }
        )
    }
}
