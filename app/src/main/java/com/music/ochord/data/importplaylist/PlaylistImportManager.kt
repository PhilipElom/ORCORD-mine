package com.music.ochord.data.importplaylist

import android.content.Context
import android.net.Uri
import com.music.ochord.data.LocalMediaRepository
import com.music.ochord.data.YtMusicRepository
import com.music.ochord.data.model.PlaylistPrivacy
import com.music.ochord.data.model.SearchFilter
import com.music.ochord.data.model.SearchResult
import com.music.ochord.data.model.Song
import com.music.ochord.data.settings.AppSettings
import com.music.ochord.data.sources.SourceRegistry
import com.music.ochord.data.sources.TrackMatcher
import com.music.ochord.data.spotify.LocalPlaylistStore
import com.music.ochord.data.spotify.PlaylistSyncStatus
import com.music.ochord.data.spotify.isSyncableYoutubeId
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
    data class Syncing(val playlistTitle: String, val message: String) : PlaylistImportState
    data class Done(
        val playlistTitle: String,
        val browseId: String,
        val matchedCount: Int,
        val totalCount: Int,
        val failedTracks: List<ImportedTrack>,
        val remotePlaylistId: String? = null,
        val syncStatus: PlaylistSyncStatus = PlaylistSyncStatus.LOCAL_ONLY,
        val syncError: String? = null,
        val syncedCount: Int = 0,
        val localOnlyCount: Int = 0,
        val failedSyncCount: Int = 0,
        val signedIn: Boolean = false,
    ) : PlaylistImportState
    data class Error(val message: String) : PlaylistImportState
}

/** Result of creating or incrementally pushing a [LocalPlaylistStore] playlist to YouTube Music. */
data class PlaylistSyncResult(
    val remotePlaylistId: String?,
    val syncedCount: Int,
    val failedCount: Int,
    val localOnlyCount: Int,
    val status: PlaylistSyncStatus,
    val errorMessage: String?,
)

sealed interface YoutubeResolveResult {
    data class Found(val song: Song) : YoutubeResolveResult
    data object NotFound : YoutubeResolveResult
    data class Failed(
        val reason: String,
        val isAuthError: Boolean = false,
        val isRateLimit: Boolean = false,
    ) : YoutubeResolveResult
}

/**
 * Runs universal playlist imports on an application-scoped [Dispatchers.IO] coroutine
 * so progress survives dialog dismissal. Matches tracks through YouTube Music search,
 * active music sources, and local device audio (when permitted), persists locally first
 * so songs are never lost, and syncs to YouTube Music when signed in.
 */
object PlaylistImportManager {

    private const val MAX_CONCURRENCY = 2
    private const val RATE_LIMIT_DELAY_MS = 220L
    private const val SEARCH_RETRY_DELAY_MS = 950L
    private const val SYNC_BATCH_SIZE = 50
    private const val SYNC_BATCH_DELAY_MS = 350L
    private const val SYNC_RETRY_DELAY_MS = 1200L
    private const val AUTH_ABORT_THRESHOLD = 2

    private val APPLE_NOISE_PARENS = Regex(
        """\s*[\(\[]\s*(?:from\s+["'“”]?[^"'“”\)\]]+["'“”]?|original\s+motion\s+picture\s+soundtrack|ost|male|female|duet|solo|film\s+version|movie\s+version|audio|official\s+(?:audio|video|lyric\s+video|music\s+video)|lyrics?|lyric\s+video|remastered(?:\s+\d{4})?|single|ep|bonus\s+track|feat\.?[^\)\]]*|ft\.?[^\)\]]*)\s*[\)\]]""",
        RegexOption.IGNORE_CASE,
    )
    private val ARTIST_SPLIT = Regex("""\s*(?:,|&|\bfeat\.?\b|\bft\.?\b|\band\b|\bx\b|/)\s*""", RegexOption.IGNORE_CASE)
    private val NON_WORD = Regex("""[^\p{L}\p{N}\s]+""")
    private val MULTI_SPACE = Regex("""\s+""")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    private val _state = MutableStateFlow<PlaylistImportState>(PlaylistImportState.Idle)
    val state: StateFlow<PlaylistImportState> = _state.asStateFlow()

    val isRunning: Boolean
        get() = _state.value is PlaylistImportState.Fetching ||
            _state.value is PlaylistImportState.Matching ||
            _state.value is PlaylistImportState.Syncing

    fun importFromUrl(
        context: Context,
        url: String,
        customName: String?,
        signedIn: Boolean = false,
        onRemoteSynced: ((remoteId: String, title: String, count: Int, thumb: String?) -> Unit)? = null,
    ) {
        val appContext = context.applicationContext
        startJob {
            _state.value = PlaylistImportState.Fetching("Fetching playlist details…")
            val parsed = PlaylistLinkParser.parseUrl(url)
            resolveAndSave(appContext, parsed, customName, signedIn, sourceUrl = url, onRemoteSynced = onRemoteSynced)
        }
    }

    fun importFromFile(
        context: Context,
        uri: Uri,
        customName: String?,
        signedIn: Boolean = false,
        onRemoteSynced: ((remoteId: String, title: String, count: Int, thumb: String?) -> Unit)? = null,
    ) {
        val appContext = context.applicationContext
        startJob {
            _state.value = PlaylistImportState.Fetching("Reading playlist file…")
            val parsed = PlaylistFileParser.parseUri(appContext, uri)
            resolveAndSave(appContext, parsed, customName, signedIn, sourceUrl = null, onRemoteSynced = onRemoteSynced)
        }
    }

    fun retrySyncCurrent(
        browseId: String,
        onRemoteSynced: ((remoteId: String, title: String, count: Int, thumb: String?) -> Unit)? = null,
    ) {
        val prevDone = _state.value as? PlaylistImportState.Done ?: return
        startJob {
            _state.value = PlaylistImportState.Syncing(prevDone.playlistTitle, "Resolving YouTube Music matches…")
            val result = syncLocalPlaylistToYouTube(
                idOrBrowseId = browseId,
                allowAuthFallback = true,
                onProgress = { msg ->
                    _state.value = PlaylistImportState.Syncing(prevDone.playlistTitle, msg)
                },
                onRemoteSynced = onRemoteSynced,
            )
            _state.value = prevDone.copy(
                remotePlaylistId = result.remotePlaylistId,
                syncStatus = result.status,
                syncError = result.errorMessage,
                syncedCount = result.syncedCount,
                localOnlyCount = result.localOnlyCount,
                failedSyncCount = result.failedCount,
                signedIn = true,
            )
        }
    }

    /**
     * Resolves a single [Song] whose [Song.videoId] is non-YouTube (`src:...`,
     * `local:...`, `content://...`, etc.) into a matching YouTube Music [Song]
     * for playlist writes, Favourite Songs likes, or Retry Sync.
     */
    suspend fun resolveYoutubeSongForAction(
        song: Song,
        allowAuthFallback: Boolean = true,
    ): YoutubeResolveResult {
        if (isSyncableYoutubeId(song.videoId)) {
            return YoutubeResolveResult.Found(song)
        }
        val track = ImportedTrack(
            title = song.title,
            artist = song.artist,
            durationSec = TrackMatcher.secondsOf(song.durationText),
            thumbnailUrl = song.thumbnailUrl,
        )
        return resolveYoutubeTrack(track, allowAuthFallback = allowAuthFallback)
    }

    /**
     * Safely creates (or incrementally updates) the YouTube Music counterpart
     * of a [LocalPlaylistStore] playlist in chunks of 50 with delay + retry.
     *
     * Before pushing, any track currently carrying a non-YouTube ID (`src:...`,
     * `local:...`, `content://...`, etc.) is actively resolved against YouTube
     * Music so Retry Sync can recover tracks previously flagged "device-only".
     * Never deletes local tracks if the network or API refuses a batch.
     */
    suspend fun syncLocalPlaylistToYouTube(
        idOrBrowseId: String,
        privacy: PlaylistPrivacy = PlaylistPrivacy.PRIVATE,
        allowAuthFallback: Boolean = true,
        onProgress: ((String) -> Unit)? = null,
        onRemoteSynced: ((remoteId: String, title: String, count: Int, thumb: String?) -> Unit)? = null,
    ): PlaylistSyncResult {
        var playlist = LocalPlaylistStore.getPlaylist(idOrBrowseId)
            ?: return PlaylistSyncResult(null, 0, 0, 0, PlaylistSyncStatus.FAILED, "Playlist not found")

        // Step 1: Actively resolve any non-YouTube tracks into valid YouTube Music videoIds.
        val nonYoutubeIndices = playlist.songs.indices.filter { !isSyncableYoutubeId(playlist.songs[it].videoId) }
        var notFoundCount = 0
        var resolveFailedCount = 0
        var lastResolveError: String? = null
        var authAbort = false

        if (nonYoutubeIndices.isNotEmpty()) {
            val updatedSongs = playlist.songs.toMutableList()
            var consecutiveAuthErrors = 0
            var resolvedAny = false
            val totalToResolve = nonYoutubeIndices.size

            for ((step, idx) in nonYoutubeIndices.withIndex()) {
                val old = updatedSongs[idx]
                onProgress?.invoke("Matching ${step + 1} of $totalToResolve on YouTube Music…")
                if (authAbort) {
                    resolveFailedCount++
                    continue
                }
                val res = resolveYoutubeSongForAction(old, allowAuthFallback = allowAuthFallback)
                when (res) {
                    is YoutubeResolveResult.Found -> {
                        consecutiveAuthErrors = 0
                        val yt = res.song
                        updatedSongs[idx] = old.copy(
                            videoId = yt.videoId,
                            thumbnailUrl = yt.thumbnailUrl ?: old.thumbnailUrl,
                            durationText = old.durationText ?: yt.durationText,
                            artistId = yt.artistId ?: old.artistId,
                            albumId = yt.albumId ?: old.albumId,
                            albumName = yt.albumName ?: old.albumName,
                            isVideo = false,
                        )
                        resolvedAny = true
                    }
                    YoutubeResolveResult.NotFound -> {
                        consecutiveAuthErrors = 0
                        notFoundCount++
                    }
                    is YoutubeResolveResult.Failed -> {
                        resolveFailedCount++
                        lastResolveError = res.reason
                        if (res.isAuthError) {
                            consecutiveAuthErrors++
                            if (consecutiveAuthErrors >= AUTH_ABORT_THRESHOLD) {
                                authAbort = true
                            }
                        } else {
                            consecutiveAuthErrors = 0
                        }
                    }
                }
                if (step + 1 < totalToResolve && !authAbort) {
                    delay(RATE_LIMIT_DELAY_MS)
                }
            }

            if (resolvedAny) {
                LocalPlaylistStore.replaceSongs(playlist.id, updatedSongs)?.let { playlist = it }
            }
        }

        // Recompute from the updated playlist (dropping any stale IDs no longer in the playlist).
        val validIdsInPlaylist = playlist.songs
            .map { it.videoId }
            .filter { isSyncableYoutubeId(it) }
            .toSet()
        val accepted = playlist.syncedVideoIds.filter { it in validIdsInPlaylist }.toMutableSet()
        val toPush = playlist.songs
            .map { it.videoId }
            .filter { isSyncableYoutubeId(it) && it !in accepted }
            .distinct()
        val remainingNonYoutube = playlist.songs.count { !isSyncableYoutubeId(it.videoId) }
        val existingRemote = playlist.remotePlaylistId?.removePrefix("VL")?.takeIf { it.isNotBlank() }

        // Nothing left to push to YouTube Music.
        if (existingRemote != null && toPush.isEmpty()) {
            val status = when {
                resolveFailedCount == 0 && remainingNonYoutube == 0 -> PlaylistSyncStatus.SYNCED
                accepted.isNotEmpty() -> PlaylistSyncStatus.PARTIAL
                else -> PlaylistSyncStatus.FAILED
            }
            val errMsg = buildSyncMessage(
                notFoundCount = notFoundCount,
                failedCount = resolveFailedCount,
                lastError = lastResolveError,
                remainingNonYoutube = remainingNonYoutube,
            )
            LocalPlaylistStore.updateSyncState(
                playlist.id,
                existingRemote,
                accepted,
                status,
                errMsg,
            )
            return PlaylistSyncResult(
                remotePlaylistId = existingRemote,
                syncedCount = accepted.size,
                failedCount = resolveFailedCount,
                localOnlyCount = notFoundCount,
                status = status,
                errorMessage = errMsg,
            )
        }

        // No remote playlist yet and zero valid YouTube Music tracks resolved.
        if (existingRemote == null && toPush.isEmpty()) {
            val errMsg = buildSyncMessage(
                notFoundCount = notFoundCount,
                failedCount = resolveFailedCount,
                lastError = lastResolveError,
                remainingNonYoutube = remainingNonYoutube,
            ) ?: "No tracks could be matched on YouTube Music"
            LocalPlaylistStore.updateSyncState(
                playlist.id,
                null,
                accepted,
                PlaylistSyncStatus.FAILED,
                errMsg,
            )
            return PlaylistSyncResult(
                remotePlaylistId = null,
                syncedCount = 0,
                failedCount = resolveFailedCount,
                localOnlyCount = notFoundCount,
                status = PlaylistSyncStatus.FAILED,
                errorMessage = errMsg,
            )
        }

        onProgress?.invoke("Saving playlist to YouTube Music…")
        val batches = toPush.chunked(SYNC_BATCH_SIZE)
        var remoteId = existingRemote
        var lastError: String? = lastResolveError
        var remainingBatches = batches

        if (remoteId == null) {
            val initial = batches.firstOrNull().orEmpty()
            val createResult = withSingleRetry {
                YtMusicRepository.createPlaylist(playlist.title, privacy, initial)
            }
            val createdId = createResult.getOrNull()?.removePrefix("VL")?.takeIf { it.isNotBlank() }
            if (createdId == null) {
                val err = classifyError(createResult.exceptionOrNull())
                    ?: "Could not reach YouTube Music"
                LocalPlaylistStore.updateSyncState(
                    playlist.id,
                    null,
                    accepted,
                    PlaylistSyncStatus.FAILED,
                    err,
                )
                return PlaylistSyncResult(
                    remotePlaylistId = null,
                    syncedCount = 0,
                    failedCount = toPush.size + resolveFailedCount,
                    localOnlyCount = notFoundCount,
                    status = PlaylistSyncStatus.FAILED,
                    errorMessage = err,
                )
            }
            remoteId = createdId
            accepted.addAll(initial)
            remainingBatches = if (batches.isNotEmpty()) batches.drop(1) else emptyList()
            LocalPlaylistStore.updateSyncState(
                playlist.id,
                remoteId,
                accepted,
                PlaylistSyncStatus.PARTIAL,
                null,
            )
            AppSettings.replacePinnedPlaylist(playlist.browseId, "VL$remoteId")
        }

        val activeRemoteId = remoteId
        var batchFailedCount = 0
        for (chunk in remainingBatches) {
            delay(SYNC_BATCH_DELAY_MS)
            val addResult = withSingleRetry {
                YtMusicRepository.addToPlaylist(activeRemoteId, chunk)
            }
            if (addResult.isSuccess) {
                accepted.addAll(chunk)
            } else {
                batchFailedCount += chunk.size
                lastError = classifyError(addResult.exceptionOrNull())
                    ?: "Some tracks were rejected or rate-limited by YouTube Music"
            }
        }

        val totalFailed = resolveFailedCount + batchFailedCount
        val status = when {
            totalFailed == 0 && remainingNonYoutube == 0 -> PlaylistSyncStatus.SYNCED
            accepted.isNotEmpty() -> PlaylistSyncStatus.PARTIAL
            else -> PlaylistSyncStatus.FAILED
        }
        val errMsg = buildSyncMessage(
            notFoundCount = notFoundCount,
            failedCount = totalFailed,
            lastError = lastError,
            remainingNonYoutube = remainingNonYoutube,
        )

        LocalPlaylistStore.updateSyncState(
            playlist.id,
            remoteId,
            accepted,
            status,
            errMsg,
        )
        onRemoteSynced?.invoke(
            remoteId,
            playlist.title,
            accepted.size,
            playlist.songs.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }?.thumbnailUrl,
        )
        return PlaylistSyncResult(
            remotePlaylistId = remoteId,
            syncedCount = accepted.size,
            failedCount = totalFailed,
            localOnlyCount = notFoundCount,
            status = status,
            errorMessage = errMsg,
        )
    }

    private fun buildSyncMessage(
        notFoundCount: Int,
        failedCount: Int,
        lastError: String?,
        remainingNonYoutube: Int,
    ): String? {
        if (failedCount == 0 && notFoundCount == 0 && remainingNonYoutube == 0) return null
        val parts = mutableListOf<String>()
        if (failedCount > 0) {
            val detail = lastError?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
            parts += "$failedCount failed$detail"
        }
        if (notFoundCount > 0) {
            parts += "$notFoundCount not found on YouTube Music"
        } else if (remainingNonYoutube > 0 && failedCount == 0) {
            parts += "$remainingNonYoutube unmatched on YouTube Music"
        }
        return parts.joinToString(" · ").takeIf { it.isNotBlank() }
    }

    private fun classifyError(error: Throwable?): String? {
        val raw = error?.message?.trim().orEmpty()
        if (raw.isBlank()) return null
        return when {
            isAuthFailure(raw) -> "YouTube Music session expired — sign in again"
            isRateLimitFailure(raw) -> "YouTube Music rate-limited requests — retry shortly"
            raw.contains("UnknownHost", true) ||
                raw.contains("Unable to resolve host", true) ||
                raw.contains("SocketTimeout", true) ||
                raw.contains("ConnectException", true) ||
                raw.contains("Network", true) -> "Network error reaching YouTube Music"
            else -> raw
        }
    }

    private fun isAuthFailure(message: String): Boolean =
        message.contains("401") ||
            message.contains("403") ||
            message.contains("unauthenticated", true) ||
            message.contains("sign in", true) ||
            message.contains("session", true)

    private fun isRateLimitFailure(message: String): Boolean =
        message.contains("429") ||
            message.contains("too many", true) ||
            message.contains("quota", true) ||
            message.contains("rate", true)

    private suspend fun <T> withSingleRetry(block: suspend () -> Result<T>): Result<T> {
        val first = block()
        if (first.isSuccess) return first
        delay(SYNC_RETRY_DELAY_MS)
        return block()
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
        signedIn: Boolean,
        sourceUrl: String? = null,
        onRemoteSynced: ((remoteId: String, title: String, count: Int, thumb: String?) -> Unit)?,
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
                        val song = resolveSingleTrack(track, localSongs, activeSources, signedIn)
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

        // Persist locally FIRST as one single record (upserting by sourceUrl so
        // re-importing never spawns a duplicate unsynced shadow copy).
        val saved = LocalPlaylistStore.upsertImportedPlaylist(title, resolvedSongs, sourceUrl)
        AppSettings.clearDismissedSyncBanner(saved.browseId)
        saved.remotePlaylistId?.let { AppSettings.clearDismissedSyncBanner(it) }
        val syncResult = if (signedIn) {
            _state.value = PlaylistImportState.Syncing(saved.title, "Saving playlist to YouTube Music…")
            syncLocalPlaylistToYouTube(
                idOrBrowseId = saved.browseId,
                allowAuthFallback = true,
                onProgress = { msg ->
                    _state.value = PlaylistImportState.Syncing(saved.title, msg)
                },
                onRemoteSynced = onRemoteSynced,
            )
        } else {
            PlaylistSyncResult(
                remotePlaylistId = null,
                syncedCount = 0,
                failedCount = 0,
                localOnlyCount = resolvedSongs.count { !isSyncableYoutubeId(it.videoId) },
                status = PlaylistSyncStatus.LOCAL_ONLY,
                errorMessage = null,
            )
        }

        _state.value = PlaylistImportState.Done(
            playlistTitle = saved.title,
            browseId = saved.browseId,
            matchedCount = resolvedSongs.size,
            totalCount = total,
            failedTracks = failedTracks,
            remotePlaylistId = syncResult.remotePlaylistId,
            syncStatus = syncResult.status,
            syncError = syncResult.errorMessage,
            syncedCount = syncResult.syncedCount,
            localOnlyCount = syncResult.localOnlyCount,
            failedSyncCount = syncResult.failedCount,
            signedIn = signedIn,
        )
    }

    private suspend fun resolveSingleTrack(
        track: ImportedTrack,
        localSongs: List<Song>,
        activeSources: List<com.music.ochord.data.sources.MusicSource>,
        signedIn: Boolean,
    ): Song? {
        // Direct match when parsed from YouTube / YouTube Music.
        if (!track.videoId.isNullOrBlank() && isSyncableYoutubeId(track.videoId)) {
            return Song(
                videoId = track.videoId,
                title = track.title,
                artist = track.artist,
                thumbnailUrl = track.thumbnailUrl,
            )
        }

        val target = TrackMatcher.Target(
            title = track.title,
            artist = track.artist,
            durationSec = track.durationSec,
        )

        // Always prefer YouTube Music matches first so imported playlists carry
        // valid 11-character videoIds that sync across devices and add cleanly
        // to Favourite Songs or any user playlist.
        val ytRes = resolveYoutubeTrack(track, allowAuthFallback = signedIn)
        if (ytRes is YoutubeResolveResult.Found) {
            return ytRes.song
        }

        // Fall back to local audio only when YouTube Music returned no match or failed.
        if (localSongs.isNotEmpty()) {
            val cleaned = cleanTitle(track.title)
            val localCandidates = localSongs.filter {
                it.title.contains(track.title, ignoreCase = true) ||
                    track.title.contains(it.title, ignoreCase = true) ||
                    (cleaned.length >= 4 && it.title.contains(cleaned, ignoreCase = true))
            }
            if (localCandidates.isNotEmpty()) {
                TrackMatcher.best(localCandidates, target)?.let { return it }
            }
        }

        // Fall back to active music addons/sources as a last resort.
        val query = listOf(cleanTitle(track.title), primaryArtist(track.artist))
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { "${track.title} ${track.artist}".trim() }
        if (query.isBlank()) return null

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

    /**
     * Resolves an [ImportedTrack] to a real 11-character YouTube Music [Song].
     *
     * Handles both [SearchResult.TopTrack] and [SearchResult.Track], strips
     * Apple Music noise like `From "..."` or `(Male)` on fallback queries,
     * relaxes duration vetoes only when title + artist still agree, retries once
     * on transient errors / 429, and separates genuine [YoutubeResolveResult.NotFound]
     * from [YoutubeResolveResult.Failed] (auth / rate-limit / network).
     */
    private suspend fun resolveYoutubeTrack(
        track: ImportedTrack,
        allowAuthFallback: Boolean,
    ): YoutubeResolveResult {
        val cleanedTitle = cleanTitle(track.title)
        val primary = primaryArtist(track.artist)
        val strictTarget = TrackMatcher.Target(
            title = track.title,
            artist = track.artist,
            durationSec = track.durationSec,
        )
        val cleanedTarget = TrackMatcher.Target(
            title = cleanedTitle.ifBlank { track.title },
            artist = track.artist,
            durationSec = track.durationSec,
        )
        val relaxedTarget = cleanedTarget.copy(durationSec = null)

        val queries = buildYoutubeQueries(track.title, track.artist, cleanedTitle, primary)
        if (queries.isEmpty()) return YoutubeResolveResult.NotFound

        var anySuccess = false
        var lastError: String? = null
        var lastIsAuth = false
        var lastIsRateLimit = false

        suspend fun runSearch(query: String, filter: SearchFilter): List<Song>? {
            var res = YtMusicRepository.search(query, filter, anonymous = true)
            if (res.isFailure) {
                val msg = res.exceptionOrNull()?.message.orEmpty()
                if (isRateLimitFailure(msg)) {
                    delay(SEARCH_RETRY_DELAY_MS)
                    res = YtMusicRepository.search(query, filter, anonymous = true)
                }
            }
            if (res.isFailure && allowAuthFallback) {
                val msg = res.exceptionOrNull()?.message.orEmpty()
                if (isAuthFailure(msg) || isRateLimitFailure(msg)) {
                    res = YtMusicRepository.search(query, filter, anonymous = false)
                }
            }
            return res.fold(
                onSuccess = { rows ->
                    anySuccess = true
                    rows.mapNotNull { row ->
                        when (row) {
                            is SearchResult.TopTrack -> row.song
                            is SearchResult.Track -> row.song
                            is SearchResult.Browse -> null
                        }
                    }.filter { !it.isVideo && isSyncableYoutubeId(it.videoId) }
                },
                onFailure = { ex ->
                    val rawMsg = ex.message.orEmpty()
                    lastIsAuth = isAuthFailure(rawMsg)
                    lastIsRateLimit = isRateLimitFailure(rawMsg)
                    lastError = classifyError(ex) ?: rawMsg.ifBlank { "Search failed" }
                    null
                },
            )
        }

        fun pickBestCandidate(candidates: List<Song>, allowLooseTitle: Boolean): Song? {
            if (candidates.isEmpty()) return null
            TrackMatcher.best(candidates, strictTarget)?.let { return it }
            TrackMatcher.best(candidates, cleanedTarget)?.let { return it }
            TrackMatcher.best(candidates, relaxedTarget)?.let { return it }
            if (allowLooseTitle) {
                val wantNorm = normalizeForLooseMatch(cleanedTitle.ifBlank { track.title })
                if (wantNorm.length >= 4) {
                    // Prefer candidates whose normalized title contains the target title AND shares an artist.
                    val withArtist = candidates.firstOrNull { candidate ->
                        val gotNorm = normalizeForLooseMatch(cleanTitle(candidate.title))
                        (gotNorm == wantNorm || gotNorm.contains(wantNorm) || wantNorm.contains(gotNorm)) &&
                            (track.artist.isBlank() || TrackMatcher.sharesArtist(track.artist, candidate.artist))
                    }
                    if (withArtist != null) return withArtist
                }
            }
            return null
        }

        for ((index, query) in queries.withIndex()) {
            val candidates = runSearch(query, SearchFilter.SONGS)
            if (candidates != null) {
                pickBestCandidate(candidates, allowLooseTitle = index > 0 || queries.size == 1)
                    ?.let { return YoutubeResolveResult.Found(it) }
                // Single-pass safety: if a specific "title artist" SONGS search returned
                // relevant rows, accept the first hit whose title loosely overlaps.
                if (index == 0 && candidates.isNotEmpty()) {
                    pickBestCandidate(candidates, allowLooseTitle = true)
                        ?.let { return YoutubeResolveResult.Found(it) }
                }
            } else if (lastIsAuth) {
                break
            }
            if (index + 1 < queries.size) delay(100L)
        }

        // Last-resort check against the mixed ALL tab (still strictly audio-only + matched).
        if (!lastIsAuth) {
            val fallbackQuery = listOf(cleanedTitle.ifBlank { track.title }, primary)
                .filter { it.isNotBlank() }
                .joinToString(" ")
            if (fallbackQuery.isNotBlank()) {
                val candidates = runSearch(fallbackQuery, SearchFilter.ALL)
                if (candidates != null) {
                    pickBestCandidate(candidates, allowLooseTitle = true)
                        ?.let { return YoutubeResolveResult.Found(it) }
                }
            }
        }

        return if (anySuccess) {
            YoutubeResolveResult.NotFound
        } else {
            YoutubeResolveResult.Failed(
                reason = lastError ?: "Could not reach YouTube Music",
                isAuthError = lastIsAuth,
                isRateLimit = lastIsRateLimit,
            )
        }
    }

    internal fun buildYoutubeQueries(
        rawTitle: String,
        rawArtist: String,
        cleanedTitle: String = cleanTitle(rawTitle),
        primary: String = primaryArtist(rawArtist),
    ): List<String> {
        val target = TrackMatcher.Target(title = rawTitle, artist = rawArtist)
        val out = LinkedHashSet<String>()
        TrackMatcher.queries(target).forEach { q -> if (q.isNotBlank()) out.add(q.trim()) }
        if (cleanedTitle.isNotBlank() && primary.isNotBlank()) {
            out.add("$cleanedTitle $primary")
        }
        val rawCombined = listOf(rawTitle.trim(), primary).filter { it.isNotBlank() }.joinToString(" ")
        if (rawCombined.isNotBlank()) out.add(rawCombined)
        if (cleanedTitle.isNotBlank()) out.add(cleanedTitle)
        return out.take(4)
    }

    internal fun cleanTitle(raw: String): String {
        var text = raw.trim()
        // Strip Apple Music packaging/gender/film noise while keeping core title.
        repeat(2) {
            text = APPLE_NOISE_PARENS.replace(text, " ")
        }
        text = text.replace(Regex("""\s+-\s*(?:From|Single|EP|OST|Original).*$""", RegexOption.IGNORE_CASE), "")
        return MULTI_SPACE.replace(text, " ").trim()
    }

    internal fun primaryArtist(raw: String): String =
        raw.split(ARTIST_SPLIT).firstOrNull()?.trim().orEmpty()

    private fun normalizeForLooseMatch(raw: String): String =
        MULTI_SPACE.replace(NON_WORD.replace(raw.lowercase(), " "), " ").trim()
}
