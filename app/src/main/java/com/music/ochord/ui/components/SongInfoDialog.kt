package com.music.ochord.ui.components

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.music.ochord.R
import com.music.ochord.data.SongInfo
import com.music.ochord.data.SongInfoRepository
import com.music.ochord.data.compactCount
import com.music.ochord.data.model.Song
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown

// Body height adapts to the 5 standard rows (measured), so it fits any phone/font like before.

/**
 * Drawn as the same UIAlertController-style card as [AlertScaffold] — centred
 * title, hairline [AlertRule]s, full-width [AlertAction]s — rather than a
 * Material [AlertDialog], so it reads as one of the app's own alerts.
 *
 * Kept in a window [Dialog] because it opens from the song actions menu, which
 * can sit inside the player's own window; an in-tree overlay would be drawn
 * underneath it. A
 * separate window can't sample the app's haze, so the card takes the plain
 * surface the other alerts fall back to under "reduce dynamic blur".
 */
@Composable
internal fun SongInfoDialog(song: Song, onDismiss: () -> Unit) {
    var retry by remember(song.videoId) { mutableIntStateOf(0) }
    val info by produceState<SongInfo?>(null, song, retry) {
        value = null
        value = SongInfoRepository.load(song)
    }
    val creditsScroll = rememberScrollState()
    var analysing by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val localUri = song.localUri
    var editing by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    if (editing && localUri != null) TagEditorDialog(localUri) { editing = false }
    if (analysing && localUri != null) AudioAnalysisDialog(localUri) { analysing = false }
    val brainz by produceState(emptyList<Pair<String, String>>(), song.videoId) {
        value = emptyList()
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { lookUpMusicBrainz(song) }
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val fileDetails by produceState(emptyList<Pair<String, String>>(), song.localUri) {
        value = emptyList()
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { readFileDetails(context, song) }
    }
    val onSurface = MaterialTheme.colorScheme.onSurface

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .width(ALERT_WIDTH)
                .then(panelGlass(RoundedCornerShape(ALERT_CORNER))),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 19.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.song_info),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.W600),
                    color = onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = song.title,
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
                    color = onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (song.artist.isNotBlank()) {
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
                        color = onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            AlertRule()
            val surface = MaterialTheme.colorScheme.surface
            SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
                val rowsHeight = subcompose("rows") { SongInfoStandardRows(info, song) }
                    .first().measure(constraints).height
                val body = subcompose("content") {
                    val tall = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp * 0.62f
                    val bodyHeight = if (fileDetails.isEmpty()) rowsHeight.toDp() else maxOf(rowsHeight.toDp(), tall)
                    Box(Modifier.fillMaxWidth().height(bodyHeight)) {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(creditsScroll)
                                .drawWithContent {
                                    drawContent()
                                    if (creditsScroll.canScrollForward) {
                                        drawRect(
                                            Brush.verticalGradient(
                                                0f to Color.Transparent,
                                                1f to surface,
                                                startY = size.height - 28.dp.toPx(),
                                                endY = size.height,
                                            )
                                        )
                                    }
                                },
                        ) {
                            SongInfoStandardRows(info, song)
                            info?.credits?.takeIf { it.isNotEmpty() }?.forEach { credit ->
                                AlertRule(Modifier.padding(start = 16.dp))
                                SongInfoCreditRow(role = credit.role, names = credit.text)
                            }
                            if (localUri != null) {
                                androidx.compose.material3.TextButton(onClick = { editing = true }) {
                                    androidx.compose.material3.Text("Edit tags")
                                }
                                androidx.compose.material3.TextButton(onClick = { analysing = true }) {
                                    androidx.compose.material3.Text("Audio analysis")
                                }
                            }
                            (brainz + fileDetails).forEach { (label, value) ->
                                AlertRule(Modifier.padding(start = 16.dp))
                                SongInfoCreditRow(role = label, names = value)
                            }
                            if (info?.failed == true) {
                                Text(
                                    text = stringResource(R.string.song_info_error),
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 15.sp),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        if (creditsScroll.canScrollForward) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = onSurface.copy(alpha = 0.35f),
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).size(16.dp),
                            )
                        }
                    }
                }.first().measure(Constraints.fixed(constraints.maxWidth, rowsHeight))
                layout(constraints.maxWidth, rowsHeight) { body.place(0, 0) }
            }

            AlertRule()
            if (info?.failed == true) {
                AlertAction(label = stringResource(R.string.song_info_retry), emphasised = false, onClick = { retry++ })
                AlertRule()
            }
            AlertAction(label = stringResource(R.string.done), emphasised = true, onClick = onDismiss)
        }
    }
}

@Composable
private fun SongInfoStandardRows(info: SongInfo?, song: Song) {
    val unavailable = stringResource(R.string.song_info_unavailable)
    val rows = listOf(
        R.string.song_info_album to (info?.album ?: song.albumName),
        R.string.song_info_release_date to (info?.releaseDate ?: info?.releaseYear),
        R.string.song_info_views to info?.views?.let(::compactCount),
        R.string.song_info_likes to info?.likes,
        R.string.song_info_comments to info?.comments,
    )
    Column {
        rows.forEachIndexed { index, (label, value) ->
            if (index > 0) AlertRule(Modifier.padding(start = 16.dp))
            SongInfoRow(
                label = stringResource(label),
                value = value ?: unavailable.takeIf { info != null },
            )
        }
    }
}

/** Label on the left, value on the right; a small spinner stands in for the value while it loads. */
@Composable
private fun SongInfoRow(label: String, value: String?) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = ACTION_HEIGHT)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = onSurface.copy(alpha = 0.6f),
        )
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (value == null) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = onSurface.copy(alpha = 0.5f),
                    strokeWidth = 1.75.dp,
                )
            } else {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                    color = onSurface,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun SongInfoCreditRow(role: String, names: String) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text = role,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
            color = onSurface.copy(alpha = 0.6f),
        )
        Text(
            text = names,
            modifier = Modifier.padding(top = 2.dp),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = onSurface,
        )
    }
}

/** Tags and stream format of a file on the device; empty for streamed songs. */
private fun readFileDetails(context: android.content.Context, song: Song): List<Pair<String, String>> {
    val uri = android.net.Uri.parse(song.localUri ?: return emptyList())
    val rows = mutableListOf<Pair<String, String>>()
    fun add(label: String, value: String?) {
        if (!value.isNullOrBlank()) rows += label to value
    }
    runCatching {
        val tags = android.media.MediaMetadataRetriever()
        try {
            tags.setDataSource(context, uri)
            fun tag(key: Int) = tags.extractMetadata(key)
            add("Album artist", tag(android.media.MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST))
            add("Composer", tag(android.media.MediaMetadataRetriever.METADATA_KEY_COMPOSER))
            add("Genre", tag(android.media.MediaMetadataRetriever.METADATA_KEY_GENRE))
            add("Year", tag(android.media.MediaMetadataRetriever.METADATA_KEY_YEAR))
            add("Track", tag(android.media.MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER))
            add("Disc", tag(android.media.MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER))
            add("Bitrate", tag(android.media.MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()?.let { "${it / 1000} kbps" })
        } finally {
            tags.release()
        }
    }
    runCatching {
        val extractor = android.media.MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            val format = extractor.getTrackFormat(0)
            add("Format", format.getString(android.media.MediaFormat.KEY_MIME))
            add("Sample rate", "${format.getInteger(android.media.MediaFormat.KEY_SAMPLE_RATE) / 1000.0} kHz")
            add("Channels", format.getInteger(android.media.MediaFormat.KEY_CHANNEL_COUNT).toString())
        } finally {
            extractor.release()
        }
    }
    runCatching {
        context.contentResolver.openFileDescriptor(uri, "r")?.use {
            add("Size", "%.2f MB".format(it.statSize / 1_000_000.0))
        }
    }
    add("File path", song.devicePath())
    return rows
}

private fun Song.devicePath(): String? = localUri?.let { android.net.Uri.parse(it).path }

/** Best MusicBrainz match by title and artist; empty when offline or unsure. */
private fun lookUpMusicBrainz(song: Song): List<Pair<String, String>> = runCatching {
    fun quoted(text: String) = "\"" + text.replace("\\", " ").replace("\"", " ") + "\""
    val query = "recording:${quoted(song.title)} AND artist:${quoted(song.artist)}"
    val url = java.net.URL(
        "https://musicbrainz.org/ws/2/recording?fmt=json&limit=1&query=" + java.net.URLEncoder.encode(query, "UTF-8"),
    )
    val connection = url.openConnection() as java.net.HttpURLConnection
    connection.connectTimeout = 8000
    connection.readTimeout = 8000
    connection.setRequestProperty("User-Agent", "OCHORD/1.1 (https://github.com/moaajib/OCHORD)")
    val body = connection.inputStream.bufferedReader().use { it.readText() }
    val hit = org.json.JSONObject(body).getJSONArray("recordings").getJSONObject(0)
    if (hit.optInt("score") < 90) return@runCatching emptyList<Pair<String, String>>()
    listOf(
        "MusicBrainz release" to (hit.optJSONArray("releases")?.optJSONObject(0)?.optString("title") ?: ""),
        "First released" to hit.optString("first-release-date"),
        "MusicBrainz track ID" to hit.optString("id"),
    ).filter { it.second.isNotBlank() }
}.getOrDefault(emptyList())
