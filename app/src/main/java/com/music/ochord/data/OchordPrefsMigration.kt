package com.music.ochord.data

import android.content.Context
import android.content.SharedPreferences
import com.music.ochord.auth.EncryptedPrefs
import java.io.File

/**
 * One-time, idempotent migration from legacy `bitchord_*` SharedPreferences
 * stores to `ochord_*` equivalents so existing OCHORD users keep every saved
 * setting, playlist, cache index, and login on upgrade.
 */
internal object OchordPrefsMigration {

    private const val TAG = "OCHORD"
    private const val MARKER_PREFS = "ochord_settings"
    private const val MARKER_KEY = "prefs_migrated_ochord_v2"

    private val PLAIN_PAIRS = listOf(
        "bitchord_settings" to "ochord_settings",
        "bitchord_drive_backup" to "ochord_drive_backup",
        "bitchord_last_played" to "ochord_last_played",
        "bitchord_bounded_context" to "ochord_bounded_context",
        "bitchord_party_queue_stash" to "ochord_party_queue_stash",
        "bitchord_listen_together" to "ochord_listen_together",
        "bitchord_local_playlists" to "ochord_local_playlists",
        "bitchord_offline_playlists" to "ochord_offline_playlists",
        "bitchord_original_versions" to "ochord_original_versions",
        "bitchord_playlist_sync" to "ochord_playlist_sync",
        "bitchord_scrobble_outbox" to "ochord_scrobble_outbox",
        "bitchord_usb_volume" to "ochord_usb_volume",
        "bitchord_widget" to "ochord_widget",
    )

    private data class EncryptedPair(
        val oldSecure: String,
        val oldPlain: String,
        val newSecure: String,
        val newPlain: String,
    )

    private val ENCRYPTED_PAIRS = listOf(
        EncryptedPair("bitchord_auth", "bitchord_auth_plain", "ochord_auth", "ochord_auth_plain"),
        EncryptedPair("bitchord_sources", "bitchord_sources_plain", "ochord_sources", "ochord_sources_plain"),
        EncryptedPair("bitchord_connect_secure", "bitchord_connect", "ochord_connect_secure", "ochord_connect"),
        EncryptedPair("bitchord_party_secret", "bitchord_party_secret_plain", "ochord_party_secret", "ochord_party_secret_plain"),
        EncryptedPair("bitchord_tester_secure", "bitchord_tester", "ochord_tester_secure", "ochord_tester"),
        EncryptedPair("bitchord_addon_auth_secure", "bitchord_addon_auth", "ochord_addon_auth_secure", "ochord_addon_auth"),
    )

    fun run(context: Context) {
        val marker = context.getSharedPreferences(MARKER_PREFS, Context.MODE_PRIVATE)
        if (marker.getBoolean(MARKER_KEY, false)) return

        val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
        fun exists(name: String) = File(prefsDir, "$name.xml").exists() ||
            File(prefsDir, "$name.xml.bak").exists()
        fun plain(name: String) = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        var complete = true

        // Record each successful store separately. Retrying an unrelated locked
        // store must never restore data a user later changed or signed out of.
        fun migrate(name: String, copy: () -> Unit) {
            val done = "migration_done_$name"
            if (marker.getBoolean(done, false)) return
            runCatching {
                copy()
                check(marker.edit().putBoolean(done, true).commit())
            }.onFailure {
                complete = false
                DebugLog.w(TAG, "Migration deferred for $name")
            }
        }

        for ((oldName, newName) in PLAIN_PAIRS) {
            if (!exists(oldName)) continue
            migrate(oldName) {
                val entries = plain(oldName).all
                if (copyMissing(entries, plain(newName))) context.deleteSharedPreferences(oldName)
            }
        }

        for (pair in ENCRYPTED_PAIRS) {
            val secure = exists(pair.oldSecure)
            val fallback = exists(pair.oldPlain)
            if (!secure && !fallback) continue
            migrate(pair.oldSecure) {
                // Never repair/delete a legacy keyset or downgrade secrets to
                // plaintext when the device Keystore is temporarily unavailable.
                val entries = mutableMapOf<String, Any?>()
                if (secure) entries.putAll(checkNotNull(EncryptedPrefs.openSecure(context, pair.oldSecure)).all)
                if (fallback) entries.putAll(plain(pair.oldPlain).all)
                val target = checkNotNull(EncryptedPrefs.openSecure(context, pair.newSecure))
                // EncryptedSharedPreferences can represent a cleared string as null.
                // It carries no value and must not abort copying the other account fields.
                if (copyMissing(entries.filterValues { it != null }, target)) {
                    if (secure) context.deleteSharedPreferences(pair.oldSecure)
                    if (fallback) context.deleteSharedPreferences(pair.oldPlain)
                }
            }
        }

        if (complete) marker.edit().putBoolean(MARKER_KEY, true).commit()
    }

    // Never overwrite a newer value. Keep conflicting or empty source files
    // intact, and only authorize deletion after durable write and readback.
    private fun copyMissing(entries: Map<String, *>, target: SharedPreferences): Boolean {
        if (entries.isEmpty()) return false
        val existing = target.all
        val edit = target.edit()
        for ((key, value) in entries) {
            if (key in existing) continue
            when (value) {
                is String -> edit.putString(key, value)
                is Boolean -> edit.putBoolean(key, value)
                is Int -> edit.putInt(key, value)
                is Long -> edit.putLong(key, value)
                is Float -> edit.putFloat(key, value)
                is Set<*> -> edit.putStringSet(key, value.filterIsInstance<String>().toSet())
                else -> error("Unsupported preference type")
            }
        }
        check(edit.commit())
        val stored = target.all
        check(entries.all { (key, value) -> key in existing || stored[key] == value })
        return entries.all { (key, value) -> stored[key] == value }
    }
}
