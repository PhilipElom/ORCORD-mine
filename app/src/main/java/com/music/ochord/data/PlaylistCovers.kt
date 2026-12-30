package com.music.ochord.data

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import android.graphics.BitmapFactory
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Local durable custom artwork for user-created playlists.
 *
 * Covers stay available even without YouTube upload access. Images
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

    @Synchronized
    fun init(context: Context) {
        if (this::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val loaded = prefs.all.mapNotNull { (k, v) ->
            val path = v as? String ?: return@mapNotNull null
            when {
                path.startsWith("file:") && File(Uri.parse(path).path.orEmpty()).isFile -> k to path
                path.startsWith("content://") -> k to path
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
        _covers.value[key]?.let { return it }
        val local = com.music.ochord.data.spotify.LocalPlaylistStore.getPlaylist(browseId)
        return _covers.value[browseId?.removePrefix("VL")] ?: _covers.value[local?.id]
            ?: _covers.value[normalizeId(local?.remotePlaylistId)]
    }

    @Synchronized
    fun delete(context: Context, vararg browseIds: String?) {
        val keys = browseIds.flatMap { raw ->
            listOfNotNull(normalizeId(raw), raw?.removePrefix("VL")?.takeIf { it.isNotBlank() })
        }.toSet()
        if (keys.isNotEmpty()) update(context, keys, null)
    }

    @Synchronized
    private fun update(context: Context, keys: Set<String>, url: String?) {
        init(context)
        val previous = _covers.value
        val updated = previous.toMutableMap()
        val editor = prefs.edit()
        for (key in keys) {
            if (url == null) {
                updated.remove(key)
                editor.remove(key)
            } else {
                updated[key] = url
                editor.putString(key, url)
            }
        }
        editor.apply()
        _covers.value = updated
        // Presets can point to the music library. Only retire private copies we own.
        val old = keys.mapNotNull(previous::get).filter { it.startsWith("file:") && it !in updated.values }
        if (old.isEmpty()) return
        val dir = File(context.filesDir, COVERS_DIR)
        val inUse = updated.values.filter { it.startsWith("file:") }.mapNotNull { Uri.parse(it).path }
        old.distinct().forEach { value ->
            Uri.parse(value).path?.let { deleteUnusedCover(dir, File(it), inUse) }
        }
    }

    fun saveUrl(context: Context, browseId: String, remoteUrl: String, vararg aliases: String?): String? {
        val key = normalizeId(browseId) ?: return null
        val trimmed = remoteUrl.trim()
        if (Uri.parse(trimmed).scheme !in setOf("http", "https", "content", "file")) return null
        update(context, aliases.mapNotNull(::normalizeId).toSet() + key, trimmed)
        return trimmed
    }

    suspend fun save(context: Context, browseId: String, sourceUri: Uri, vararg aliases: String?): String? =
        withContext(Dispatchers.IO) {
            if (normalizeId(browseId) == null) return@withContext null
            val app = context.applicationContext
            var pending: File? = null
            try {
                val generated = when (sourceUri.scheme) {
                    "content" -> null
                    "file" -> File(sourceUri.path ?: return@withContext null).canonicalFile.also {
                        require(it.parentFile == app.cacheDir.canonicalFile && it.name.startsWith("studio") && it.extension == "jpg")
                    }
                    else -> return@withContext null
                }
                val dir = File(app.filesDir, COVERS_DIR).apply { mkdirs() }
                val file = File.createTempFile("cover-", ".jpg", dir)
                pending = file
                app.contentResolver.openInputStream(sourceUri)?.use { input ->
                    file.outputStream().use { output -> copyCover(input, output) }
                } ?: return@withContext null
                val info = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.path, info)
                require(info.outWidth > 0 && info.outHeight > 0 && info.outWidth.toLong() * info.outHeight <= 120_000_000L)
                currentCoroutineContext().ensureActive()
                val url = saveUrl(app, browseId, Uri.fromFile(file).toString(), *aliases) ?: return@withContext null
                pending = null
                generated?.delete()
                url
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            } finally {
                pending?.delete()
            }
        }
}

internal fun deleteUnusedCover(directory: File, candidate: File, active: Collection<String>): Boolean = runCatching {
    val file = candidate.canonicalFile
    file.parentFile == directory.canonicalFile && file.isFile &&
        active.none { File(it).canonicalFile == file } && file.delete()
}.getOrDefault(false)

internal fun copyCover(input: InputStream, output: OutputStream, limit: Int = 32 * 1024 * 1024) {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var remaining = limit
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        require(count > 0 && count <= remaining)
        output.write(buffer, 0, count)
        remaining -= count
    }
    require(remaining < limit)
}
