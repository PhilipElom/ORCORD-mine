package com.music.ochord.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Genre, year and date added of the device's audio, keyed by content URI. */
object LocalTags {
    class Tags(val genre: String?, val year: Int, val added: Long)

    @Volatile private var byUri: Map<String, Tags> = emptyMap()

    fun of(uri: String?): Tags? = byUri[uri]

    class Played(val plays: Int, val last: Long)

    @Volatile private var byId: Map<String, Played> = emptyMap()

    fun played(videoId: String): Played? = byId[videoId]

    /** Adds up the app's own listening history across its monthly files. */
    suspend fun refreshPlays() {
        runCatching {
            byId = com.music.ochord.data.stats.ListeningStats.exportAll()
                .flatMap { it.tracks }
                .groupBy { it.id }
                .mapValues { (_, months) -> Played(months.sumOf { it.plays }, months.maxOf { it.last }) }
        }
    }

    /** "December 2026" for a time in seconds. */
    fun month(added: Long): String = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(added * 1000))

    fun refresh(context: Context) {
        val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val columns = mutableListOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.YEAR, MediaStore.Audio.Media.DATE_ADDED)
        // Android only lists genre with the track from version 11.
        if (Build.VERSION.SDK_INT >= 30) columns += MediaStore.Audio.Media.GENRE
        runCatching {
            context.contentResolver.query(base, columns.toTypedArray(), null, null, null)?.use { c ->
                val found = HashMap<String, Tags>()
                while (c.moveToNext()) {
                    val uri = ContentUris.withAppendedId(base, c.getLong(0)).toString()
                    found[uri] = Tags(if (c.columnCount > 3) c.getString(3) else null, c.getInt(1), c.getLong(2))
                }
                byUri = found
            }
        }
    }
}
