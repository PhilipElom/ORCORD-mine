package com.music.ochord.data

import com.music.ochord.data.model.Song

/** Index character pairs, then verify the original fields to keep substring searches exact. */
internal class LibraryIndex(val songs: List<Song>) {
    private val buckets = arrayOfNulls<IntArray>(4096)
    private val counts = IntArray(4096)
    private fun code(c: Char) = c.uppercaseChar().lowercaseChar().code
    private fun bucket(s: String, i: Int) = (code(s[i]) * 131 + code(s[i+1])) and 4095
    init {
        val seen = IntArray(4096) { -1 }
        fun add(s: String, id: Int) {
            for (i in 0 until s.lastIndex) {
                val b = bucket(s,i)
                if (seen[b] == id) continue
                seen[b] = id
                val count = counts[b]++
                var arr = buckets[b] ?: IntArray(8)
                if (count == arr.size) arr = arr.copyOf(count * 2)
                arr[count] = id
                buckets[b] = arr
            }
        }
        songs.forEachIndexed { i, song ->
            add(song.title,i)
            add(song.artist,i)
            add(song.albumName.orEmpty(),i)
        }
    }
    private var lastTerm = ""
    private var results = emptyList<Song>()
    @Synchronized fun find(term: String): List<Song> {
        if (term.isNotEmpty() && term == lastTerm) return results
        val next = if (lastTerm.isNotEmpty() && term.startsWith(lastTerm) && results.size < songs.size/3)
            results.filter { it.matchesSearch(term) } else search(term)
        lastTerm = term
        results = next
        return next
    }
    private fun search(term: String): List<Song> {
        if (term.length < 2) return songs.filter { it.matchesSearch(term) }
        val best = (0 until term.lastIndex).minBy { counts[bucket(term,it)] }
        val b = bucket(term,best)
        val ids = buckets[b] ?: return emptyList()
        return buildList {
            for (i in 0 until counts[b]) {
                val song = songs[ids[i]]
                if (song.matchesSearch(term)) add(song)
            }
        }
    }
}
