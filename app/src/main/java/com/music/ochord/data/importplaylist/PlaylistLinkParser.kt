package com.music.ochord.data.importplaylist

import com.music.ochord.data.Http
import com.music.ochord.data.YtMusicRepository
import com.music.ochord.data.spotify.SpotifyImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import java.net.URI

/** A single track extracted from a playlist URL or file before catalog matching. */
data class ImportedTrack(
    val title: String,
    val artist: String,
    val videoId: String? = null,
    val durationSec: Int? = null,
    val thumbnailUrl: String? = null,
)

/** Metadata and raw track entries parsed from a public playlist URL or file. */
data class ParsedPlaylist(
    val title: String,
    val artworkUrl: String? = null,
    val tracks: List<ImportedTrack>,
    val sourceName: String,
)

/**
 * Parses public playlist URLs without paid API keys:
 * - Apple Music (`music.apple.com`): parses `serialized-server-data` and `ld+json`.
 * - Spotify (`open.spotify.com/playlist/...`): reuses [SpotifyImporter].
 * - YouTube / YouTube Music (`playlist?list=...`): reuses [YtMusicRepository] with
 *   continuation paging, falling back to `ytInitialData` HTML parsing.
 */
object PlaylistLinkParser {

    private const val DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

    private const val MAX_YT_PAGES = 15

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun parseUrl(rawUrl: String): ParsedPlaylist = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        require(url.isNotBlank()) { "Please paste a playlist URL." }

        // 1. Spotify
        SpotifyImporter.extractPlaylistId(url)?.let { spotifyId ->
            val (title, tracks) = SpotifyImporter.fetchPlaylistTracks(spotifyId)
            return@withContext ParsedPlaylist(
                title = title,
                artworkUrl = null,
                tracks = tracks.map { ImportedTrack(title = it.title, artist = it.artist) },
                sourceName = "Spotify",
            )
        }

        val uri = runCatching { URI(url) }.getOrNull()
            ?: error("Invalid URL. Paste an Apple Music, Spotify, or YouTube playlist link.")
        val host = uri.host?.lowercase().orEmpty()

        // 2. Apple Music
        if (host == "music.apple.com" || host.endsWith(".music.apple.com")) {
            return@withContext parseAppleMusic(url)
        }

        // 3. YouTube / YouTube Music
        if (
            host == "youtube.com" || host.endsWith(".youtube.com") ||
            host == "youtu.be"
        ) {
            val listId = extractQueryParam(uri.rawQuery, "list")
                ?: error("No playlist ID found in this YouTube URL.")
            return@withContext parseYouTubePlaylist(listId)
        }

        error("Unsupported playlist link. Use Apple Music, Spotify, or YouTube Music.")
    }

    private fun parseAppleMusic(url: String): ParsedPlaylist {
        val html = fetchHtml(url)
        val ogTitle = extractMeta(html, "og:title")
            ?.let(::cleanImportedPlaylistTitle)
            ?.takeIf { it.isNotBlank() }
        val ogImage = extractMeta(html, "og:image")?.takeIf { it.isNotBlank() }

        // Primary: <script id="serialized-server-data"> holds complete playlists (100+ tracks).
        val serializedTracks = mutableListOf<ImportedTrack>()
        var serializedTitle: String? = null
        var serializedArt: String? = null
        val serializedRegex = Regex(
            """<script[^>]*id=["']serialized-server-data["'][^>]*>(.*?)</script>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
        )
        serializedRegex.find(html)?.groupValues?.getOrNull(1)?.let { payload ->
            runCatching {
                val root = json.parseToJsonElement(payload)
                val meta = extractAppleServerData(root, serializedTracks)
                serializedTitle = meta.first
                serializedArt = meta.second
            }
        }

        // Secondary: <script type="application/ld+json"> schema.org MusicPlaylist.
        val ldTracks = mutableListOf<ImportedTrack>()
        var ldTitle: String? = null
        var ldArt: String? = null
        val ldRegex = Regex(
            """<script[^>]*type=["']application/ld\+json["'][^>]*>(.*?)</script>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
        )
        for (match in ldRegex.findAll(html)) {
            runCatching {
                val root = json.parseToJsonElement(match.groupValues[1])
                extractAppleLdJson(root, ldTracks) { t, a ->
                    if (ldTitle == null && !t.isNullOrBlank()) ldTitle = t
                    if (ldArt == null && !a.isNullOrBlank()) ldArt = a
                }
            }
        }

        val tracks = (if (serializedTracks.size >= ldTracks.size) serializedTracks else ldTracks)
            .distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}" }
        if (tracks.isEmpty()) {
            error("No tracks found on this Apple Music page. Make sure the playlist is public.")
        }

        val rawTitle = (serializedTitle ?: ldTitle ?: ogTitle ?: "Apple Music Playlist").decodeHtml()
        val title = cleanImportedPlaylistTitle(rawTitle).ifBlank { "Apple Music Playlist" }
        val art = serializedArt ?: ldArt ?: ogImage
        return ParsedPlaylist(
            title = title,
            artworkUrl = art,
            tracks = tracks,
            sourceName = "Apple Music",
        )
    }

    /**
     * Strips trailing source/owner suffixes from imported playlist titles so
     * `"Soul Healing by Mohammad Aajib on Apple Music"` becomes `"Soul Healing"`
     * and `"Ankit by Mohammad Aajib on Apple Music"` becomes `"Ankit"`.
     */
    internal fun cleanImportedPlaylistTitle(raw: String): String =
        raw.trim()
            .replace(Regex("""^Listen to\s+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+by\s+.+?\s+on\s+Apple\s+Music.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+on\s+Apple\s+Music.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*[—–\-|]\s*Apple\s+Music.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*-\s*playlist\s+by\s+.+?\s*\|\s*Spotify.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\|\s*Spotify.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*[—–\-|]\s*YouTube(?:\s+Music)?.*$""", RegexOption.IGNORE_CASE), "")
            .trim()

    private fun extractAppleServerData(
        root: JsonElement,
        out: MutableList<ImportedTrack>,
    ): Pair<String?, String?> {
        var foundTitle: String? = null
        var foundArt: String? = null

        fun walk(el: JsonElement, inTrackSection: Boolean) {
            when (el) {
                is JsonArray -> el.forEach { walk(it, inTrackSection) }
                is JsonObject -> {
                    val kind = el.str("kind") ?: el.str("type")
                    val sectionKind = el.str("itemKind")
                    val looksLikeTrack = sectionKind == "trackLockup" || kind == "songs" ||
                        (el.containsKey("artistName") && (el.containsKey("title") || el.containsKey("name"))) ||
                        (el.containsKey("subtitleLinks") && el.containsKey("tertiaryLinks") && el.containsKey("title"))

                    if (foundTitle == null && el.str("itemKind") == "containerDetailHeaderLockup") {
                        foundTitle = el.str("title")
                        foundArt = el["artwork"]?.let(::extractAppleArtworkTemplate)
                    }

                    if (looksLikeTrack && (inTrackSection || el.containsKey("artistName") || el.containsKey("subtitleLinks"))) {
                        val title = el.str("title") ?: el.str("name")
                        val artist = el.str("artistName")
                            ?: el["subtitleLinks"]?.let { it as? JsonArray }
                                ?.mapNotNull { (it as? JsonObject)?.str("title") }
                                ?.joinToString(", ")
                            ?: el.str("subtitle")
                            ?: ""
                        val durMs = el.str("duration")?.toLongOrNull()
                            ?: (el["duration"] as? JsonPrimitive)?.content?.toLongOrNull()
                        val durSec = durMs?.let { if (it > 1000L) (it / 1000L).toInt() else it.toInt() }
                        if (!title.isNullOrBlank() && artist.isNotBlank() &&
                            !title.equals(foundTitle, ignoreCase = true)
                        ) {
                            out += ImportedTrack(
                                title = title.trim(),
                                artist = artist.trim(),
                                durationSec = durSec?.takeIf { it > 0 },
                            )
                            return
                        }
                    }

                    val nextInTrack = inTrackSection ||
                        el.str("itemKind") == "trackLockup" ||
                        el.containsKey("tracks")
                    el.entries.forEach { (k, v) ->
                        val childInTrack = nextInTrack || k == "trackLockup" || k == "tracks" || k == "items"
                        walk(v, childInTrack)
                    }
                }
                else -> Unit
            }
        }

        walk(root, false)
        return foundTitle to foundArt
    }

    private fun extractAppleArtworkTemplate(el: JsonElement): String? {
        val obj = el as? JsonObject ?: return null
        val dict = obj["dictionary"] as? JsonObject ?: obj
        val template = dict.str("url") ?: return null
        return template
            .replace("{w}", "600")
            .replace("{h}", "600")
            .replace("{f}", "jpg")
    }

    private fun extractAppleLdJson(
        root: JsonElement,
        out: MutableList<ImportedTrack>,
        onHeader: (String?, String?) -> Unit,
    ) {
        when (root) {
            is JsonArray -> root.forEach { extractAppleLdJson(it, out, onHeader) }
            is JsonObject -> {
                val type = root.str("@type")
                if (type == "MusicPlaylist" || type == "MusicAlbum") {
                    onHeader(root.str("name"), root.str("image"))
                }
                if (type == "MusicRecording") {
                    val name = root.str("name")
                    val byArtist = root["byArtist"]
                    val artist = when (byArtist) {
                        is JsonObject -> byArtist.str("name")
                        is JsonArray -> byArtist.mapNotNull { (it as? JsonObject)?.str("name") }.joinToString(", ")
                        is JsonPrimitive -> byArtist.content
                        else -> ""
                    }.orEmpty()
                    if (!name.isNullOrBlank()) {
                        out += ImportedTrack(title = name.trim(), artist = artist.trim())
                    }
                }
                root["track"]?.let { extractAppleLdJson(it, out, onHeader) }
                root["itemListElement"]?.let { extractAppleLdJson(it, out, onHeader) }
                root["item"]?.let { extractAppleLdJson(it, out, onHeader) }
            }
            else -> Unit
        }
    }

    private suspend fun parseYouTubePlaylist(listId: String): ParsedPlaylist {
        val cleanId = listId.trim()
        val browseId = if (cleanId.startsWith("VL")) cleanId else "VL$cleanId"

        // Primary: reuse InnerTube / YtMusicRepository with continuation paging.
        val first = YtMusicRepository.browseSongs(browseId).getOrNull()
        if (first != null && first.songs.isNotEmpty()) {
            val allSongs = first.songs.toMutableList()
            var token = first.continuation
            var pages = 1
            while (token != null && pages < MAX_YT_PAGES) {
                val next = YtMusicRepository.moreSongs(token).getOrNull() ?: break
                if (next.songs.isEmpty()) break
                allSongs += next.songs
                token = next.continuation
                pages++
            }
            val title = first.header?.title?.takeIf { it.isNotBlank() } ?: "YouTube Playlist"
            val art = first.header?.thumbnailUrl ?: allSongs.firstOrNull()?.thumbnailUrl
            return ParsedPlaylist(
                title = title,
                artworkUrl = art,
                tracks = allSongs.distinctBy { it.videoId }.map { s ->
                    ImportedTrack(
                        title = s.title,
                        artist = s.artist,
                        videoId = s.videoId,
                        thumbnailUrl = s.thumbnailUrl,
                    )
                },
                sourceName = "YouTube Music",
            )
        }

        // Fallback: parse ytInitialData directly from the public playlist HTML.
        val html = fetchHtml("https://www.youtube.com/playlist?list=$cleanId")
        val dataRegex = Regex("""var\s+ytInitialData\s*=\s*(\{.*?\});\s*</script>""", RegexOption.DOT_MATCHES_ALL)
        val rawJson = dataRegex.find(html)?.groupValues?.getOrNull(1)
            ?: error("Could not read YouTube playlist. Make sure it is public or unlisted.")
        val root = json.parseToJsonElement(rawJson)
        val tracks = mutableListOf<ImportedTrack>()
        var playlistTitle: String? = extractMeta(html, "og:title")?.takeIf { it.isNotBlank() }

        fun walk(el: JsonElement) {
            when (el) {
                is JsonArray -> el.forEach(::walk)
                is JsonObject -> {
                    val renderer = el["playlistVideoRenderer"] as? JsonObject
                    if (renderer != null) {
                        val videoId = renderer.str("videoId")
                        val title = renderer["title"]?.let(::ytText)
                        val artist = renderer["shortBylineText"]?.let(::ytText).orEmpty()
                        if (!title.isNullOrBlank()) {
                            tracks += ImportedTrack(
                                title = title.trim(),
                                artist = artist.trim(),
                                videoId = videoId,
                            )
                        }
                    }
                    if (playlistTitle == null) {
                        (el["playlistMetadataRenderer"] as? JsonObject)?.str("title")?.let {
                            playlistTitle = it
                        }
                    }
                    el.values.forEach(::walk)
                }
                else -> Unit
            }
        }
        walk(root)

        if (tracks.isEmpty()) error("No tracks found in this YouTube playlist.")
        return ParsedPlaylist(
            title = playlistTitle?.decodeHtml() ?: "YouTube Playlist",
            artworkUrl = extractMeta(html, "og:image"),
            tracks = tracks.distinctBy { it.videoId ?: "${it.title}|${it.artist}" },
            sourceName = "YouTube",
        )
    }

    private fun ytText(el: JsonElement): String? {
        val obj = el as? JsonObject ?: return null
        obj.str("simpleText")?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return null
        return runs.mapNotNull { (it as? JsonObject)?.str("text") }.joinToString("").takeIf { it.isNotBlank() }
    }

    private fun fetchHtml(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", DESKTOP_UA)
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()
        return Http.client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful || body.isBlank()) {
                error("Failed to fetch playlist page (HTTP ${response.code}).")
            }
            body
        }
    }

    private fun extractMeta(html: String, property: String): String? {
        val pattern = Regex(
            """<meta[^>]+(?:property|name)=["']${Regex.escape(property)}["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE,
        )
        return pattern.find(html)?.groupValues?.getOrNull(1)?.decodeHtml()
    }

    private fun extractQueryParam(rawQuery: String?, key: String): String? {
        if (rawQuery.isNullOrBlank()) return null
        return rawQuery.split('&')
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else pair.substring(0, idx) to pair.substring(idx + 1)
            }
            .firstOrNull { it.first == key }
            ?.second
            ?.let { java.net.URLDecoder.decode(it, "UTF-8") }
            ?.takeIf { it.isNotBlank() }
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun String.decodeHtml(): String = replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .trim()
}
