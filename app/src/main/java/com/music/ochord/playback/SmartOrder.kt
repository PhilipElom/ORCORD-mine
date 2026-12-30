package com.music.ochord.playback

import com.music.ochord.data.model.Song

/** Reorder recommendations only. Preserve manually queued items and provider ranking on ties. */
internal fun smartOrder(pool: List<Song>, tail: List<Song>): List<Song> {
    fun artist(song: Song) = song.artist.substringBefore(',').trim().lowercase()
    fun key(song: Song) = artist(song) to song.title.trim().lowercase()
    val seen = tail.mapTo(hashSetOf(), ::key)
    val remaining = pool.distinctBy { it.videoId }.filter { seen.add(key(it)) }.toMutableList()
    val recent = tail.map(::artist).takeLast(3).toMutableList()
    return buildList {
        while (remaining.isNotEmpty()) {
            val i = remaining.indexOfFirst { artist(it) !in recent }.takeIf { it >= 0 }
                ?: remaining.indexOfFirst { artist(it) != recent.lastOrNull() }.coerceAtLeast(0)
            val track = remaining.removeAt(i)
            add(track)
            recent.add(artist(track))
            if (recent.size > 3) recent.removeAt(0)
        }
    }
}
