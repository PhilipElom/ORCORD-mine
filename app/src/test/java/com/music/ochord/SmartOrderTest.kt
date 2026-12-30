package com.music.ochord

import com.music.ochord.data.model.Song
import com.music.ochord.playback.smartOrder
import org.junit.Assert.*
import org.junit.Test

class SmartOrderTest {
    private fun song(id: String, artist: String, title: String = id) = Song(id, title, artist, null)
    @Test fun artistSpacingPreservesUniqueAlternatives() {
        val list = listOf(song("1","A"), song("2","B"), song("3","C"))
        assertEquals(listOf("2","3","1"), smartOrder(list, listOf(song("0","a"))).map { it.videoId })
    }
    @Test fun duplicatesAreExcludedEvenWithAlternativeIds() {
        val a = song("1","X","Name")
        assertEquals(listOf(a), smartOrder(listOf(a, song("2","x","NAME"), a), emptyList()))
        assertTrue(smartOrder(listOf(a), listOf(a)).isEmpty())
    }
}
