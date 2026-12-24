package com.music.ochord.data.importplaylist

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Parses playlist export files from TuneMyMusic, Soundiiz, Exportify, Apple Music,
 * and standard text/M3U playlists:
 * - `.csv`: quote-aware RFC-4180 parser with header auto-detection.
 * - `.txt`: parses `Artist - Title`, `Title - Artist`, tab-separated, or plain queries.
 * - `.m3u` / `.m3u8`: parses `#EXTINF` tags and `#PLAYLIST` header with filename fallback.
 */
object PlaylistFileParser {

    suspend fun parseUri(context: Context, uri: Uri): ParsedPlaylist = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(context, uri) ?: "Imported Playlist"
        val defaultTitle = displayName.substringBeforeLast('.').trim().ifBlank { "Imported Playlist" }
        val ext = displayName.substringAfterLast('.', "").lowercase()

        val rawText = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Could not read selected file.")

        val content = rawText.removePrefix("\uFEFF")
        when {
            ext == "csv" -> parseCsv(content, defaultTitle)
            ext == "m3u" || ext == "m3u8" || content.lineSequence().firstOrNull()?.trim()?.startsWith("#EXTM3U") == true ->
                parseM3u(content, defaultTitle)
            else -> parseTxt(content, defaultTitle)
        }
    }

    internal fun parseCsv(content: String, defaultTitle: String): ParsedPlaylist {
        val lines = content.lineSequence().map { it.trimEnd('\r') }.filter { it.isNotBlank() }.toList()
        if (lines.isEmpty()) error("CSV file is empty.")

        val header = splitCsvLine(lines.first()).map { it.trim().lowercase() }
        val titleCol = header.indexOfFirst { col ->
            col in setOf("track name", "track", "title", "song", "song name", "name") ||
                col.contains("track name") || col.contains("song title")
        }
        val artistCol = header.indexOfFirst { col ->
            col in setOf("artist name(s)", "artist name", "artist", "artists", "performer") ||
                col.contains("artist")
        }
        val durationCol = header.indexOfFirst { col ->
            col.contains("duration") || col.contains("length")
        }

        val hasHeader = titleCol >= 0 || artistCol >= 0
        val effectiveTitleCol = if (titleCol >= 0) titleCol else 0
        val effectiveArtistCol = when {
            artistCol >= 0 -> artistCol
            header.size >= 2 -> 1
            else -> -1
        }
        val startIndex = if (hasHeader) 1 else 0

        val tracks = mutableListOf<ImportedTrack>()
        for (i in startIndex until lines.size) {
            val cols = splitCsvLine(lines[i])
            val rawTitle = cols.getOrNull(effectiveTitleCol)?.trim().orEmpty()
            if (rawTitle.isBlank()) continue
            val rawArtist = if (effectiveArtistCol >= 0) {
                cols.getOrNull(effectiveArtistCol)?.trim().orEmpty()
                    .replace(";", ", ")
            } else ""
            val durSec = if (durationCol >= 0) {
                parseDurationSeconds(cols.getOrNull(durationCol)?.trim())
            } else null
            tracks += ImportedTrack(title = rawTitle, artist = rawArtist, durationSec = durSec)
        }
        if (tracks.isEmpty()) error("No tracks found in CSV file.")
        return ParsedPlaylist(title = defaultTitle, tracks = tracks, sourceName = "CSV")
    }

    internal fun parseTxt(content: String, defaultTitle: String): ParsedPlaylist {
        val tracks = mutableListOf<ImportedTrack>()
        for (rawLine in content.lineSequence()) {
            val line = rawLine.trim()
            if (line.isBlank() || line.startsWith("#")) continue
            val (artist, title) = splitArtistTitle(line)
            tracks += ImportedTrack(title = title, artist = artist)
        }
        if (tracks.isEmpty()) error("No tracks found in text file.")
        return ParsedPlaylist(title = defaultTitle, tracks = tracks, sourceName = "TXT")
    }

    internal fun parseM3u(content: String, defaultTitle: String): ParsedPlaylist {
        val tracks = mutableListOf<ImportedTrack>()
        var playlistTitle = defaultTitle
        var pendingExtInf: String? = null
        var pendingDuration: Int? = null

        for (rawLine in content.lineSequence()) {
            val line = rawLine.trim()
            if (line.isBlank()) continue
            when {
                line.startsWith("#PLAYLIST:", ignoreCase = true) -> {
                    line.substringAfter(':').trim().takeIf { it.isNotBlank() }?.let {
                        playlistTitle = it
                    }
                }
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val after = line.substringAfter(':')
                    val comma = after.indexOf(',')
                    if (comma >= 0) {
                        pendingDuration = after.substring(0, comma).trim().toIntOrNull()?.takeIf { it > 0 }
                        pendingExtInf = after.substring(comma + 1).trim()
                    }
                }
                line.startsWith("#") -> Unit
                else -> {
                    val label = pendingExtInf?.takeIf { it.isNotBlank() }
                        ?: line.substringAfterLast('/').substringAfterLast('\\')
                            .substringBeforeLast('.')
                            .replace('_', ' ')
                            .trim()
                    if (label.isNotBlank()) {
                        val (artist, title) = splitArtistTitle(label)
                        tracks += ImportedTrack(
                            title = title,
                            artist = artist,
                            durationSec = pendingDuration,
                        )
                    }
                    pendingExtInf = null
                    pendingDuration = null
                }
            }
        }
        if (tracks.isEmpty()) error("No tracks found in M3U playlist.")
        return ParsedPlaylist(title = playlistTitle, tracks = tracks, sourceName = "M3U")
    }

    /** RFC-4180 quote-aware CSV splitter handling commas and escaped `""` quotes. */
    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result += current.toString()
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
            i++
        }
        result += current.toString()
        return result
    }

    /** Splits `Artist - Title` / tab-separated lines cleanly, or keeps full line as query. */
    private fun splitArtistTitle(line: String): Pair<String, String> {
        val separators = listOf("\t", " - ", " – ", " — ")
        for (sep in separators) {
            val idx = line.indexOf(sep)
            if (idx > 0 && idx + sep.length < line.length) {
                val left = line.substring(0, idx).trim()
                val right = line.substring(idx + sep.length).trim()
                if (left.isNotBlank() && right.isNotBlank()) {
                    return left to right
                }
            }
        }
        return "" to line.trim()
    }

    private fun parseDurationSeconds(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        if (raw.contains(':')) {
            val parts = raw.split(':').mapNotNull { it.toIntOrNull() }
            return when (parts.size) {
                2 -> parts[0] * 60 + parts[1]
                3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
                else -> null
            }
        }
        val num = raw.toLongOrNull() ?: return null
        return if (num > 3600L) (num / 1000L).toInt() else num.toInt()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
}
