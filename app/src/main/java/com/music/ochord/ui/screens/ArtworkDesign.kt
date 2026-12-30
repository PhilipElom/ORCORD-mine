package com.music.ochord.ui.screens

import android.content.Context
import com.music.ochord.ui.icons.SfIcons
import com.music.ochord.ui.components.lightweightLiquidGlass
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.music.ochord.data.model.DetailPage
import com.music.ochord.data.stats.ListeningStats
import com.music.ochord.data.stats.ReplayPeriod
import com.music.ochord.ui.components.IosSwitch
import com.music.ochord.ui.theme.ArtworkPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class ArtOption(val title: String, val hint: String) {
    Tablet("Adjustable split player", "Center playback on a landscape tablet and open Lyrics, Up Next or Info beside it."),
    Saver("Now playing screensaver", "Show album art after a minute of inactivity in the full player. Tap to exit."),
    Artist("Artist listening history", "Show your listening time and most played song on artist pages.")
}

private val ArtOption.symbol get() = when(this) {
    ArtOption.Tablet -> SfIcons.Fullscreen
    ArtOption.Saver -> SfIcons.Clock
    ArtOption.Artist -> SfIcons.Artist
}

internal object ArtPreferences {
    private var revision by mutableIntStateOf(0)
    private fun store(c: Context) = c.getSharedPreferences("ochord_art_styles", Context.MODE_PRIVATE)
    @Composable fun enabled(option: ArtOption): Boolean {
        val c = LocalContext.current
        return remember(revision, option) { store(c).getBoolean(option.name, false) }
    }
    fun toggle(c: Context, option: ArtOption, value: Boolean) {
        store(c).edit().putBoolean(option.name, value).apply()
        revision++
    }
}

@Composable internal fun ArtOptionRow(option: ArtOption) {
    val c = LocalContext.current
    val checked = ArtPreferences.enabled(option)
    Column {
    SettingsRow(icon = option.symbol, title = option.title, subtitle = option.hint,
        onClick = { ArtPreferences.toggle(c, option, !checked) },
        trailing = { IosSwitch(checked = checked, onCheckedChange = { ArtPreferences.toggle(c, option, it) }) })
    }
}

@Composable internal fun ArtistHistory(page: DetailPage, palette: ArtworkPalette) {
    val history by produceState<Pair<String,String>?>(null, page.browseId, page.title) {
        val result = withContext(Dispatchers.IO) {
            val report = try { ListeningStats.summary(ReplayPeriod.ALL_TIME) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { return@withContext null }
            val artist = report.artists.firstOrNull { it.browseId == page.browseId }
                ?: report.artists.firstOrNull { it.title.equals(page.title, true) }
            val top = report.songs.filter { it.song.artistId == page.browseId || it.song.artist.equals(page.title, true) }
                .maxByOrNull { it.plays }
            artist?.let {
                val minutes = it.ms / 60000
                Pair("${it.plays} plays  ·  ${minutes / 60}h ${minutes % 60}m",
                    top?.let { track -> "Most played  ·  ${track.song.title}" }.orEmpty())
            }
        }
        value = result
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)
        .lightweightLiquidGlass(RoundedCornerShape(22.dp), palette.elevated)
        .background(palette.elevated.copy(alpha=.62f)).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(SfIcons.History, null, tint = palette.accent, modifier = Modifier.size(18.dp))
            Text("Your history with ${page.title}", color = palette.onBackground, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(8.dp))
        history?.let { (total, top) ->
            Text(total, color = palette.onBackground, style = MaterialTheme.typography.headlineSmall)
            if (top.isNotBlank()) Text(top, color = palette.onBackgroundVariant, maxLines = 2)
        } ?: Text("Listening history will appear here as you play this artist.", color = palette.onBackgroundVariant)
    }
}
