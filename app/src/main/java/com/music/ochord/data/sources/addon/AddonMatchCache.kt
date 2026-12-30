package com.music.ochord.data.sources.addon

import android.content.Context
import android.content.SharedPreferences
import com.music.ochord.data.sources.TrackMatcher
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Bounded persistent LRU cache mapping a track identity + addon config + config
 * fingerprint to that addon's resolved track ID and metadata.
 *
 * Intentionally never stores signed stream URLs (those expire on the addon's
 * schedule); a cache hit skips `/search` and goes straight to `/stream` (or
 * [com.music.ochord.playback.AudioCache] bytes already on disk).
 */
object AddonMatchCache {

    const val MAX_ENTRIES = 512
    const val DEFAULT_TTL_MS = 7L * 24 * 60 * 60 * 1000L // 7 days

    private const val PREFS_NAME = "ochord_addon_match_cache"
    private const val KEY_ENTRIES = "entries_v1"

    @Serializable
    data class Entry(
        val key: String,
        val trackId: String,
        val formatSummary: String,
        val durationSec: Int? = null,
        val cachedAtMs: Long,
        val configId: String,
        val configFingerprint: String,
    )

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val writer = Executors.newSingleThreadExecutor { task ->
        Thread(task, "OCHORD-MatchCache").apply { isDaemon = true }
    }

    @Volatile
    private var prefs: SharedPreferences? = null

    private var clock: () -> Long = System::currentTimeMillis

    private val lock = Any()
    private val map = object : LinkedHashMap<String, Entry>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean =
            size > MAX_ENTRIES
    }

    @Volatile
    private var persistScheduled = false

    fun init(context: Context) {
        val store = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = store
        val raw = store.getString(KEY_ENTRIES, null) ?: return
        val restored = runCatching { json.decodeFromString<List<Entry>>(raw) }.getOrNull() ?: return
        val now = clock()
        synchronized(lock) {
            map.clear()
            for (entry in restored) {
                if (now - entry.cachedAtMs <= DEFAULT_TTL_MS && entry.trackId.isNotBlank()) {
                    map[entry.key] = entry
                }
            }
        }
    }

    /** Stable identity for a lookup: YouTube video ID when known, otherwise normalized metadata. */
    fun trackKey(videoId: String?, target: TrackMatcher.Target): String {
        val vid = videoId?.trim()?.takeIf { it.isNotEmpty() }
        if (vid != null) return "yt:$vid"
        val title = target.title.trim().lowercase(Locale.ROOT).replace(WHITESPACE, " ")
        val artist = target.artist.trim().lowercase(Locale.ROOT).replace(WHITESPACE, " ")
        val dur = target.durationSec?.toString() ?: "?"
        return "meta:$title|$artist|$dur"
    }

    /** Composite cache key incorporating config identity and configuration fingerprint. */
    fun cacheKey(trackKey: String, configId: String, configFingerprint: String): String =
        "${configId.length}:$configId|${configFingerprint.length}:$configFingerprint|$trackKey"

    fun get(
        trackKey: String,
        configId: String,
        configFingerprint: String,
        nowMs: Long = clock(),
    ): Entry? {
        val key = cacheKey(trackKey, configId, configFingerprint)
        synchronized(lock) {
            val entry = map[key] ?: return null
            if (nowMs - entry.cachedAtMs > DEFAULT_TTL_MS || entry.configFingerprint != configFingerprint) {
                map.remove(key)
                schedulePersist()
                return null
            }
            return entry
        }
    }

    fun put(
        trackKey: String,
        configId: String,
        configFingerprint: String,
        trackId: String,
        formatSummary: String,
        durationSec: Int?,
        nowMs: Long = clock(),
    ) {
        if (trackId.isBlank() || configId.isBlank()) return
        val key = cacheKey(trackKey, configId, configFingerprint)
        synchronized(lock) {
            if (map.size >= MAX_ENTRIES || map.size % 32 == 0) {
                map.entries.removeIf { nowMs - it.value.cachedAtMs > DEFAULT_TTL_MS }
            }
            map[key] = Entry(
                key = key,
                trackId = trackId,
                formatSummary = formatSummary,
                durationSec = durationSec,
                cachedAtMs = nowMs,
                configId = configId,
                configFingerprint = configFingerprint,
            )
            schedulePersist()
        }
    }

    fun invalidateEntry(trackKey: String, configId: String, configFingerprint: String) {
        val key = cacheKey(trackKey, configId, configFingerprint)
        synchronized(lock) {
            if (map.remove(key) != null) schedulePersist()
        }
    }

    fun invalidateTrackId(configId: String, trackId: String) {
        synchronized(lock) {
            val removed = map.entries.removeIf { (_, e) -> e.configId == configId && e.trackId == trackId }
            if (removed) schedulePersist()
        }
    }

    fun invalidateSource(configId: String) {
        synchronized(lock) {
            val removed = map.entries.removeIf { (_, e) -> e.configId == configId }
            if (removed) schedulePersist()
        }
    }

    fun clearAll() {
        synchronized(lock) {
            if (map.isEmpty()) return
            map.clear()
            schedulePersist()
        }
    }

    internal fun size(): Int = synchronized(lock) { map.size }

    internal fun setClockForTest(testClock: () -> Long) {
        clock = testClock
    }

    internal fun resetForTest() {
        synchronized(lock) {
            map.clear()
            prefs = null
            persistScheduled = false
        }
        clock = System::currentTimeMillis
    }

    private fun schedulePersist() {
        val store = prefs ?: return
        if (persistScheduled) return
        persistScheduled = true
        writer.execute {
            val snapshot = synchronized(lock) {
                persistScheduled = false
                map.values.toList()
            }
            runCatching {
                store.edit()
                    .putString(KEY_ENTRIES, json.encodeToString(snapshot))
                    .apply()
            }
        }
    }

    private val WHITESPACE = Regex("\\s+")
}
