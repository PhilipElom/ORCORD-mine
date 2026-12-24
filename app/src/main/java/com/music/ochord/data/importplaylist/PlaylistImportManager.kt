package com.music.ochord.data.importplaylist

import android.content.Context
import android.net.Uri
import com.music.ochord.data.LocalMediaRepository
import com.music.ochord.data.YtMusicRepository
import com.music.ochord.data.model.SearchFilter
import com.music.ochord.data.model.SearchResult
import com.music.ochord.data.model.Song
import com.music.ochord.data.sources.SourceRegistry
import com.music.ochord.data.sources.TrackMatcher
import com.music.ochord.data.spotify.LocalPlaylistStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger

sealed interface PlaylistImportState {
    data object Idle : PlaylistImportState
    data class Fetching(val message: String) : PlaylistImportState
    data class Matching(
        val playlistTitle: String,
        val completed: Int,
        val total: Int,
        val matchedCount: Int,
        val currentTrack: String,
    ) : PlaylistImportState
    data class Done(
        val playlistTitle: String,
        val browseId: String,
        val matchedCount: Int,
        val totalCount: Int,
        val failedTracks: List<ImportedTrack>,
    ) : PlaylistImportState
    data class Error(val message: String) : PlaylistImportState
}

/**
 * Runs universal playlist imports on an application-scoped [Dispatchers.IO] coroutine
 * so progress survives dialog dismissal. Matches tracks through active music sources,
 * YouTube Music search, and local device audio (when permitted), with bounded
 * concurrency and gentle spacing to avoid rate limiting.
 */
object PlaylistImportManager {

    private const val MAX_CONCURRENCY = 3
    private const val RATE_LIMIT_DELAY_MS = 120L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    private val _state = MutableStateFlow<PlaylistImportState>(PlaylistImportState.Idle)
    val state: StateFlow<PlaylistImportState> = _state.asStateFlow()

    val isRunning: Boolean
        get() = _state.value is PlaylistImportState.Fetching || _state.value is PlaylistImportState.Matching

    fun importFromUrl(context: Context, url: String, customName: String?) {
        val appContext = context.applicationContext
        startJob {
            _state.value = PlaylistImportState.Fetching("Fetching playlist details…")
            val parsed = PlaylistLinkParser.parseUrl(url)
            resolveAndSave(appContext, parsed, customName)
        }
    }

    fun importFromFile(context: Context, uri: Uri, customName: String?) {
        val appContext = context.applicationContext
        startJob {
            _state.value = PlaylistImportState.Fetching("Reading playlist file…")
            val parsed = PlaylistFileParser.parseUri(appContext, uri)
            resolveAndSave(appContext, parsed, customName)
        }
    }

    fun cancel() {
        activeJob?.cancel()
        activeJob = null
        _state.value = PlaylistImportState.Idle
    }

    fun resetIfFinished() {
        if (!isRunning) {
            _state.value = PlaylistImportState.Idle
        }
    }

    private fun startJob(block: suspend () -> Unit) {
        activeJob?.cancel()
        activeJob = scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = PlaylistImportState.Error(
                    e.message?.takeIf { it.isNotBlank() } ?: "Import failed.",
                )
            }
        }
    }

    private suspend fun resolveAndSave(
        context: Context,
        parsed: ParsedPlaylist,
        customName: String?,
    ) {
        val title = customName?.trim()?.takeIf { it.isNotBlank() } ?: parsed.title
        val tracks = parsed.tracks
        val total = tracks.size
        if (total == 0) error("No tracks found to import.")

        // Snapshot local device audio once if storage permission is granted.
        val localSongs = runCatching {
            if (LocalMediaRepository.hasStoragePermission(context)) {
                LocalMediaRepository.getLocalMusic(context)
            } else emptyList()
        }.getOrDefault(emptyList())

        val activeSources = runCatching { SourceRegistry.activeForPlayback() }.getOrDefault(emptyList())
        val completed = AtomicInteger(0)
        val matched = AtomicInteger(0)
        val semaphore = Semaphore(MAX_CONCURRENCY)

        _state.value = PlaylistImportState.Matching(
            playlistTitle = title,
            completed = 0,
            total = total,
            matchedCount = 0,
            currentTrack = tracks.first().title,
        )

        val results = coroutineScope {
            tracks.map { track ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val song = resolveSingleTrack(track, localSongs, activeSources)
                        val done = completed.incrementAndGet()
                        val ok = if (song != null) matched.incrementAndGet() else matched.get()
                        _state.value = PlaylistImportState.Matching(
                            playlistTitle = title,
                            completed = done,
                            total = total,
                            matchedCount = ok,
                            currentTrack = track.title,
                        )
                        if (track.videoId == null) delay(RATE_LIMIT_DELAY_MS)
                        song to track
                    }
                }
            }.awaitAll()
        }

        val resolvedSongs = results.mapNotNull { it.first }.distinctBy { it.videoId }
        val failedTracks = results.filter { it.first == null }.map { it.second }
        if (resolvedSongs.isEmpty()) {
            error("Could not match any tracks from \"$title\".")
        }

        val saved = LocalPlaylistStore.savePlaylist(title, resolvedSongs)
        _state.value = PlaylistImportState.Done(
            playlistTitle = saved.title,
            browseId = saved.browseId,
            matchedCount = resolvedSongs.size,
            totalCount = total,
            failedTracks = failedTracks,
        )
    }

    private suspend fun resolveSingleTrack(
        track: ImportedTrack,
        localSongs: List<Song>,
        activeSources: List<com.music.ochord.data.sources.MusicSource>,
    ): Song? {
        // Direct match when parsed from YouTube / YouTube Music.
        if (!track.videoId.isNullOrBlank()) {
            return Song(
                videoId = track.videoId,
                title = track.title,
                artist = track.artist,
                thumbnailUrl = track.thumbnailUrl,
            )
        }

        val query = listOf(track.title, track.artist).filter { it.isNotBlank() }.joinToString(" ").trim()
        if (query.isBlank()) return null

        val target = TrackMatcher.Target(
            title = track.title,
            artist = track.artist,
            durationSec = track.durationSec,
        )

        // 1. Prefer exact match in local library if already on device.
        if (localSongs.isNotEmpty()) {
            val localCandidates = localSongs.filter {
                it.title.contains(track.title, ignoreCase = true) ||
                    track.title.contains(it.title, ignoreCase = true)
            }
            if (localCandidates.isNotEmpty()) {
                TrackMatcher.best(localCandidates, target)?.let { return it }
            }
        }

        // 2. Search YouTube Music catalog (returns stable playable videoIds).
        val ytCandidates = YtMusicRepository.search(query, SearchFilter.SONGS).getOrNull()
            ?.filterIsInstance<SearchResult.Track>()
            ?.map { it.song }
            .orEmpty()
        if (ytCandidates.isNotEmpty()) {
            return TrackMatcher.best(ytCandidates, target) ?: ytCandidates.first()
        }

        // 3. Fall back to active music addon/sources when YouTube search returns nothing.
        for (source in activeSources) {
            val hits = runCatching {
                source.search(query = query, limit = 5, target = target)
            }.getOrNull().orEmpty()
            if (hits.isNotEmpty()) {
                return TrackMatcher.best(hits, target) ?: hits.first()
            }
        }
        return null
    }
}
