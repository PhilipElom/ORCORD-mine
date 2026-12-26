package com.music.ochord.data

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Local durable custom artwork for user-created playlists.
 *
 * YouTube Music's API does not accept custom playlist cover uploads, so covers
 * picked from the Apple Music-style New Playlist modal are copied into app
 * storage and mapped by normalized playlist ID (without the "VL" prefix) without
 * modifying any existing database or sync identifiers.
 */
object PlaylistCovers {
    private const val PREF_NAME = "ochord_playlist_covers"
    private const val COVERS_DIR = "playlist_covers"

    private lateinit var prefs: SharedPreferences
    private val _covers = MutableStateFlow<Map<String, String>>(emptyMap())
    val covers: StateFlow<Map<String, String>> = _covers.asStateFlow()

    fun init(context: Context) {
        if (this::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val loaded = prefs.all.mapNotNull { (k, v) ->
            val path = v as? String ?: return@mapNotNull null
            when {
                path.startsWith("file:") && File(Uri.parse(path).path.orEmpty()).exists() -> k to path
                path.startsWith("http://") || path.startsWith("https://") -> k to path
                else -> null
            }
        }.toMap()
        _covers.value = loaded
    }

    fun normalizeId(id: String?): String? =
        id?.removePrefix("local:playlist:")?.removePrefix("VL")?.takeIf { it.isNotBlank() }

    fun urlFor(browseId: String?): String? {
        val key = normalizeId(browseId) ?: return null
        return _covers.value[key] ?: _covers.value[browseId?.removePrefix("VL")]
    }

    fun delete(context: Context, vararg browseIds: String?) {
        val keys = browseIds.flatMap { raw ->
            listOfNotNull(
                normalizeId(raw),
                raw?.removePrefix("VL")?.takeIf { it.isNotBlank() },
            )
        }.toSet()
        if (keys.isEmpty()) return
        init(context)
        val editor = prefs.edit()
        val updated = _covers.value.toMutableMap()
        var changed = false
        for (key in keys) {
            val existing = updated.remove(key) ?: prefs.getString(key, null)
            if (existing != null) {
                changed = true
                editor.remove(key)
                if (existing.startsWith("file:")) {
                    runCatching {
                        val path = Uri.parse(existing).path
                        if (!path.isNullOrBlank()) File(path).delete()
                    }
                }
            }
        }
        if (changed) {
            editor.apply()
            _covers.value = updated
        }
    }

    fun saveUrl(context: Context, browseId: String, remoteUrl: String): String? {
        val key = normalizeId(browseId) ?: return null
        val trimmed = remoteUrl.trim().takeIf { it.isNotBlank() } ?: return null
        init(context)
        val previous = _covers.value[key] ?: prefs.getString(key, null)
        if (previous != null && previous != trimmed && previous.startsWith("file:")) {
            runCatching {
                val path = Uri.parse(previous).path
                if (!path.isNullOrBlank()) File(path).delete()
            }
        }
        prefs.edit().putString(key, trimmed).apply()
        _covers.value = _covers.value + (key to trimmed)
        return trimmed
    }

    suspend fun save(context: Context, browseId: String, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            val key = normalizeId(browseId) ?: return@withContext null
            init(context)
            runCatching {
                val dir = File(context.applicationContext.filesDir, COVERS_DIR).apply { mkdirs() }
                val safeName = key.replace(Regex("[^A-Za-z0-9_-]"), "_")
                val dest = File(dir, "$safeName-${System.currentTimeMillis()}.jpg")
                context.applicationContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                } ?: return@withContext null
                val fileUri = Uri.fromFile(dest).toString()
                prefs.edit().putString(key, fileUri).apply()
                _covers.value = _covers.value + (key to fileUri)
                fileUri
            }.getOrNull()
        }
}
