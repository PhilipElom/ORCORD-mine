package com.music.ochord.data.spotify

import android.content.Context
import android.content.SharedPreferences
import com.music.ochord.data.model.PlaylistPrivacy
import com.music.ochord.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class PlaylistSyncStatus {
    LOCAL_ONLY,
    SYNCED,
    PARTIAL,
    FAILED,
}

/** True when [videoId] is a real YouTube Music video ID that can be stored remotely. */
fun isSyncableYoutubeId(videoId: String): Boolean =
    videoId.length == 11 &&
        !videoId.startsWith("src:") &&
        !videoId.startsWith("local:") &&
        videoId.all { it.isLetterOrDigit() || it == '-' || it == '_' }

data class LocalPlaylist(
    val id: String,
    val title: String,
    val songs: List<Song>,
    val remotePlaylistId: String? = null,
    val syncedVideoIds: Set<String> = emptySet(),
    val syncStatus: PlaylistSyncStatus = PlaylistSyncStatus.LOCAL_ONLY,
    val lastSyncError: String? = null,
    val description: String = "",
    val privacy: PlaylistPrivacy = PlaylistPrivacy.PRIVATE,
    val sourceUrl: String? = null,
) {
    val browseId: String get() = "local:playlist:$id"
    val remoteBrowseId: String?
        get() = remotePlaylistId?.removePrefix("VL")?.takeIf { it.isNotBlank() }?.let { "VL$it" }
    val hasRemoteLink: Boolean get() = !remotePlaylistId.isNullOrBlank()
    val unsyncedPlayableVideoIds: List<String>
        get() = songs
            .map { it.videoId }
            .filter { isSyncableYoutubeId(it) && it !in syncedVideoIds }
            .distinct()
    val nonYoutubeCount: Int
        get() = songs.count { !isSyncableYoutubeId(it.videoId) }
}

object LocalPlaylistStore {
    private const val PREF_NAME = "bitchord_local_playlists"
    private const val KEY_PLAYLISTS = "playlists_json"

    private lateinit var prefs: SharedPreferences

    private val _playlists = MutableStateFlow<List<LocalPlaylist>>(emptyList())
    val playlists = _playlists.asStateFlow()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        load()
    }

    private fun load() {
        if (!this::prefs.isInitialized) return
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return
        runCatching {
            val list = mutableListOf<LocalPlaylist>()
            val jsonArray = JSONArray(raw)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val id = obj.getString("id")
                val title = obj.getString("title")
                val songsArray = obj.getJSONArray("songs")
                val songs = mutableListOf<Song>()
                for (j in 0 until songsArray.length()) {
                    val sObj = songsArray.getJSONObject(j)
                    val song = Song(
                        videoId = sObj.optString("videoId", ""),
                        title = sObj.optString("title", ""),
                        artist = sObj.optString("artist", ""),
                        thumbnailUrl = sObj.optString("thumbnailUrl", null).takeIf { !it.isNullOrBlank() && it != "null" },
                        durationText = sObj.optString("durationText", null).takeIf { !it.isNullOrBlank() && it != "null" },
                        artistId = sObj.optString("artistId", null).takeIf { !it.isNullOrBlank() && it != "null" },
                        albumId = sObj.optString("albumId", null).takeIf { !it.isNullOrBlank() && it != "null" },
                        albumName = sObj.optString("albumName", null).takeIf { !it.isNullOrBlank() && it != "null" },
                        isVideo = sObj.optBoolean("isVideo", false),
                    )
                    songs.add(song)
                }
                val remoteId = obj.optString("remotePlaylistId", null)
                    .takeIf { !it.isNullOrBlank() && it != "null" }
                val syncedSet = mutableSetOf<String>()
                obj.optJSONArray("syncedVideoIds")?.let { arr ->
                    for (k in 0 until arr.length()) {
                        arr.optString(k).takeIf { it.isNotBlank() }?.let { syncedSet.add(it) }
                    }
                }
                val statusName = obj.optString("syncStatus", PlaylistSyncStatus.LOCAL_ONLY.name)
                val syncStatus = PlaylistSyncStatus.entries.firstOrNull { it.name == statusName }
                    ?: if (!remoteId.isNullOrBlank()) PlaylistSyncStatus.PARTIAL else PlaylistSyncStatus.LOCAL_ONLY
                val syncError = obj.optString("lastSyncError", null)
                    .takeIf { !it.isNullOrBlank() && it != "null" }
                val description = obj.optString("description", "")
                val privacyName = obj.optString("privacy", PlaylistPrivacy.PRIVATE.name)
                val privacy = PlaylistPrivacy.entries.firstOrNull { it.name == privacyName }
                    ?: PlaylistPrivacy.PRIVATE
                val sourceUrl = obj.optString("sourceUrl", null)
                    .takeIf { !it.isNullOrBlank() && it != "null" }
                list.add(
                    LocalPlaylist(
                        id = id,
                        title = title,
                        songs = songs,
                        remotePlaylistId = remoteId,
                        syncedVideoIds = syncedSet,
                        syncStatus = syncStatus,
                        lastSyncError = syncError,
                        description = description,
                        privacy = privacy,
                        sourceUrl = sourceUrl,
                    ),
                )
            }
            _playlists.value = list
        }
    }

    private fun normalizeSourceUrl(raw: String?): String? =
        raw?.trim()?.substringBefore('#')?.trimEnd('/')?.lowercase()?.takeIf { it.isNotBlank() }

    /**
     * Upserts an imported playlist into a single record keyed by [sourceUrl]
     * (when present) so re-importing the same URL updates that row in place
     * instead of creating a duplicate unsynced shadow playlist.
     */
    fun upsertImportedPlaylist(
        title: String,
        songs: List<Song>,
        sourceUrl: String?,
    ): LocalPlaylist {
        val normUrl = normalizeSourceUrl(sourceUrl)
        val existing = if (normUrl != null) {
            _playlists.value.firstOrNull { normalizeSourceUrl(it.sourceUrl) == normUrl }
        } else {
            null
        }
        if (existing != null) {
            val updatedItem = existing.copy(
                title = title,
                songs = songs,
                sourceUrl = sourceUrl?.trim(),
            )
            val updated = _playlists.value.map { if (it.id == existing.id) updatedItem else it }
            _playlists.value = updated
            persist(updated)
            return updatedItem
        }
        return savePlaylist(title = title, songs = songs, sourceUrl = sourceUrl?.trim())
    }

    fun savePlaylist(
        title: String,
        songs: List<Song>,
        remotePlaylistId: String? = null,
        syncedVideoIds: Set<String> = emptySet(),
        syncStatus: PlaylistSyncStatus = PlaylistSyncStatus.LOCAL_ONLY,
        lastSyncError: String? = null,
        sourceUrl: String? = null,
    ): LocalPlaylist {
        val id = "sp_local_" + System.currentTimeMillis()
        val playlist = LocalPlaylist(
            id = id,
            title = title,
            songs = songs,
            remotePlaylistId = remotePlaylistId?.removePrefix("VL")?.takeIf { it.isNotBlank() },
            syncedVideoIds = syncedVideoIds,
            syncStatus = syncStatus,
            lastSyncError = lastSyncError,
            sourceUrl = sourceUrl,
        )
        val updated = listOf(playlist) + _playlists.value.filterNot { it.id == id }
        _playlists.value = updated
        persist(updated)
        return playlist
    }

    fun updateSyncState(
        id: String,
        remotePlaylistId: String?,
        syncedVideoIds: Set<String>,
        syncStatus: PlaylistSyncStatus,
        lastSyncError: String?,
    ): LocalPlaylist? {
        val target = getPlaylist(id)?.id ?: return null
        val normalizedRemote = remotePlaylistId?.removePrefix("VL")?.takeIf { it.isNotBlank() }
        var result: LocalPlaylist? = null
        val updated = _playlists.value.map { playlist ->
            if (playlist.id != target) playlist
            else playlist.copy(
                remotePlaylistId = normalizedRemote,
                syncedVideoIds = syncedVideoIds,
                syncStatus = syncStatus,
                lastSyncError = lastSyncError,
            ).also { result = it }
        }
        _playlists.value = updated
        persist(updated)
        return result
    }

    fun markSyncedVideoIds(
        id: String,
        addedVideoIds: Collection<String>,
        syncStatus: PlaylistSyncStatus,
        lastSyncError: String? = null,
    ) {
        val target = getPlaylist(id)?.id ?: return
        val updated = _playlists.value.map { playlist ->
            if (playlist.id != target) playlist
            else playlist.copy(
                syncedVideoIds = playlist.syncedVideoIds + addedVideoIds,
                syncStatus = syncStatus,
                lastSyncError = lastSyncError,
            )
        }
        _playlists.value = updated
        persist(updated)
    }

    fun deletePlaylist(id: String) {
        val cleanId = id.removePrefix("local:playlist:").removePrefix("VL")
        val updated = _playlists.value.filterNot {
            it.id == id || it.browseId == id || it.id == cleanId
        }
        if (updated.size == _playlists.value.size) return
        _playlists.value = updated
        persist(updated)
    }

    fun unlinkRemotePlaylist(remotePlaylistId: String) {
        val cleanRemote = remotePlaylistId.removePrefix("VL").trim()
        if (cleanRemote.isBlank()) return
        val updated = _playlists.value.filterNot {
            it.remotePlaylistId?.removePrefix("VL") == cleanRemote
        }
        if (updated.size == _playlists.value.size) return
        _playlists.value = updated
        persist(updated)
    }

    /**
     * Replaces the track list of [idOrBrowseId] (for example after resolving
     * device/addon IDs into real YouTube Music videoIds), deduplicating by videoId
     * while preserving order.
     */
    fun replaceSongs(idOrBrowseId: String, songs: List<Song>): LocalPlaylist? {
        val target = getPlaylist(idOrBrowseId)?.id ?: return null
        val deduped = songs.distinctBy { it.videoId }
        var result: LocalPlaylist? = null
        val updated = _playlists.value.map { playlist ->
            if (playlist.id != target) playlist
            else playlist.copy(songs = deduped).also { result = it }
        }
        _playlists.value = updated
        persist(updated)
        return result
    }

    fun renamePlaylist(id: String, newTitle: String) {
        updateMetadata(id, title = newTitle)
    }

    fun updateMetadata(
        id: String,
        title: String? = null,
        description: String? = null,
        privacy: PlaylistPrivacy? = null,
    ): LocalPlaylist? {
        val target = getPlaylist(id)?.id ?: return null
        var result: LocalPlaylist? = null
        val updated = _playlists.value.map { playlist ->
            if (playlist.id != target) playlist
            else playlist.copy(
                title = title?.trim()?.takeIf { it.isNotBlank() } ?: playlist.title,
                description = description ?: playlist.description,
                privacy = privacy ?: playlist.privacy,
            ).also { result = it }
        }
        _playlists.value = updated
        persist(updated)
        return result
    }

    /**
     * Takes one row of [song] out of the playlist at [browseId]. The first
     * copy, when the playlist holds it twice: rows here carry no per-row id
     * to say which copy was picked, and they play the same either way.
     */
    fun removeSong(browseId: String, song: Song) {
        val updated = _playlists.value.map { playlist ->
            if (playlist.browseId != browseId) return@map playlist
            val index = playlist.songs.indexOfFirst { it.videoId == song.videoId }
            if (index < 0) playlist else playlist.copy(songs = playlist.songs.filterIndexed { i, _ -> i != index })
        }
        _playlists.value = updated
        persist(updated)
    }

    /** Puts [song] at the end of the playlist at [browseId], unless it is there already. */
    fun addSong(browseId: String, song: Song) {
        val target = getPlaylist(browseId)?.id ?: return
        val updated = _playlists.value.map { playlist ->
            if (playlist.id != target || playlist.songs.any { it.videoId == song.videoId }) {
                playlist
            } else {
                playlist.copy(songs = playlist.songs + song)
            }
        }
        _playlists.value = updated
        persist(updated)
    }

    fun getPlaylist(id: String?): LocalPlaylist? {
        if (id.isNullOrBlank()) return null
        val cleanId = id.removePrefix("local:playlist:").removePrefix("VL")
        return _playlists.value.firstOrNull {
            it.id == cleanId ||
                it.id == id ||
                it.browseId == id ||
                (cleanId.isNotBlank() && it.remotePlaylistId?.removePrefix("VL") == cleanId)
        }
    }

    fun getPlaylistByRemoteId(remoteBrowseId: String): LocalPlaylist? {
        val cleanRemote = remoteBrowseId.removePrefix("VL")
        return _playlists.value.firstOrNull {
            it.remotePlaylistId?.removePrefix("VL") == cleanRemote
        }
    }

    private fun persist(list: List<LocalPlaylist>) {
        if (!this::prefs.isInitialized) return
        runCatching {
            val jsonArray = JSONArray()
            for (playlist in list) {
                val pObj = JSONObject()
                pObj.put("id", playlist.id)
                pObj.put("title", playlist.title)
                if (!playlist.remotePlaylistId.isNullOrBlank()) {
                    pObj.put("remotePlaylistId", playlist.remotePlaylistId)
                }
                if (playlist.syncedVideoIds.isNotEmpty()) {
                    val syncedArray = JSONArray()
                    playlist.syncedVideoIds.forEach { syncedArray.put(it) }
                    pObj.put("syncedVideoIds", syncedArray)
                }
                pObj.put("syncStatus", playlist.syncStatus.name)
                if (!playlist.lastSyncError.isNullOrBlank()) {
                    pObj.put("lastSyncError", playlist.lastSyncError)
                }
                if (playlist.description.isNotEmpty()) {
                    pObj.put("description", playlist.description)
                }
                pObj.put("privacy", playlist.privacy.name)
                if (!playlist.sourceUrl.isNullOrBlank()) {
                    pObj.put("sourceUrl", playlist.sourceUrl)
                }
                val songsArray = JSONArray()
                for (song in playlist.songs) {
                    val sObj = JSONObject()
                    sObj.put("videoId", song.videoId)
                    sObj.put("title", song.title)
                    sObj.put("artist", song.artist)
                    sObj.put("thumbnailUrl", song.thumbnailUrl)
                    sObj.put("durationText", song.durationText)
                    sObj.put("artistId", song.artistId)
                    sObj.put("albumId", song.albumId)
                    sObj.put("albumName", song.albumName)
                    sObj.put("isVideo", song.isVideo)
                    songsArray.put(sObj)
                }
                pObj.put("songs", songsArray)
                jsonArray.put(pObj)
            }
            prefs.edit().putString(KEY_PLAYLISTS, jsonArray.toString()).apply()
        }
    }
}
