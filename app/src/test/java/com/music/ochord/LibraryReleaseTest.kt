package com.music.ochord

import com.music.ochord.data.LibraryIndex
import com.music.ochord.data.matchesSearch
import com.music.ochord.data.model.Song
import com.music.ochord.playback.LastPlayed
import com.music.ochord.playback.albumSequence
import com.music.ochord.ui.components.LibrarySet
import com.music.ochord.ui.components.smartMatches
import kotlinx.serialization.*
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class LibraryReleaseTest {
    private val first = Song("a","Summer","François", null, albumId="9", albumName="Gold",trackNumber=1)
    private val second = first.copy(videoId="b",title="New",trackNumber=2)
    @Test fun nextSongKeepsOriginalTransition() {
        assertTrue(albumSequence(first, second))
        assertFalse(albumSequence(second, first))
        assertFalse(albumSequence(first, second.copy(albumId="10")))
        assertFalse(albumSequence(first, first))
        assertFalse(albumSequence(first, second.copy(trackNumber=5)))
    }
    @Test fun searchHonoursAlbumsUnicodeAndPartialWords() {
        val songs = listOf(first, second, Song("c","Azul","مرحبا",null))
        val index = LibraryIndex(songs)
        for (query in listOf("SUM","MM","ranç","FRANÇOIS","gold","Z","رح","XYZ"))
            assertEquals(songs.filter { it.matchesSearch(query) },index.find(query))
    }
    @Test fun smartRulesDeduplicateAndFilter() {
        assertEquals(listOf(first, second),smartMatches(4,"fran", listOf(first,second,first)))
        assertTrue(smartMatches(4,"unavailable",listOf(first)).isEmpty())
    }
    @Test fun savedQueuePreservesPositionOrderAndAlbum() {
        val saved = LibrarySet("id",2,"Train",tracks=listOf(first,second,first).map { LastPlayed.StoredTrack.from(it) },
            index=1,position=44500L)
        val result = Json.decodeFromString<LibrarySet>(Json.encodeToString(saved))
        assertEquals(saved,result)
        assertEquals(2,result.tracks[1].toSong().trackNumber)
        assertEquals("9",result.tracks[0].toSong().albumId)
    }
    @Test fun folderOrderSurvivesRestart() {
        val folder = LibrarySet("id",1,"Trips",members=listOf("b","a"))
        assertEquals(folder, Json.decodeFromString<LibrarySet>(Json.encodeToString(folder)))
    }
}
