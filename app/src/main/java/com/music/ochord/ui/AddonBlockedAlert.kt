package com.music.ochord.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.music.ochord.R
import com.music.ochord.data.model.Song
import com.music.ochord.data.settings.AppSettings
import com.music.ochord.data.settings.AudioQuality
import com.music.ochord.data.sources.SourceRegistry
import com.music.ochord.ui.components.InfoAlert
import dev.chrisbanes.haze.HazeState

/**
 * Says why an addon row in the search results won't play, in an alert rather
 * than a toast, because the answer names the setting to change and a toast is
 * gone before it can be read.
 */
@Composable
fun AddonBlockedAlert(hazeState: HazeState, song: Song, onDismiss: () -> Unit) {
    val addon = SourceRegistry.parseTrackKey(song.videoId)
        ?.let { (configId, _) -> SourceRegistry.config(configId)?.displayName }
        ?: stringResource(R.string.search_source_addons)
    val metered = AppSettings.meteredConnection.collectAsStateWithLifecycle().value == true
    val chosen = (if (metered) AppSettings.audioQualityCellular else AppSettings.audioQualityWifi)
        .collectAsStateWithLifecycle().value
    val message = stringResource(
            R.string.addon_blocked_quality,
            stringResource(if (metered) R.string.mobile_data else R.string.wifi),
            stringResource(chosen.labelRes),
            addon,
        )
    InfoAlert(
        hazeState = hazeState,
        title = stringResource(R.string.addon_blocked_title),
        description = message,
        onDismiss = onDismiss,
    )
}

private val AudioQuality.labelRes: Int
    get() = when (this) {
        AudioQuality.LOW -> R.string.low
        AudioQuality.MEDIUM -> R.string.medium
        AudioQuality.HIGH -> R.string.high
        AudioQuality.LOSSLESS, AudioQuality.HI_RES_LOSSLESS -> R.string.lossless
    }
