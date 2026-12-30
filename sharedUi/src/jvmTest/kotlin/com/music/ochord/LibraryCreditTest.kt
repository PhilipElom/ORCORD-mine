package com.music.ochord

import com.music.ochord.data.model.ShelfItem
import com.music.ochord.ui.screens.libraryCredit
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryCreditTest {
    private fun credit(text: String, artist: String? = null, id: String = "MPRE1") =
        ShelfItem("Title", text, null, null, id, libraryArtist = artist).libraryCredit()

    @Test fun linkedArtistTakesPriorityOverFlattenedMetadata() {
        assertEquals("A & B", credit("Album • A & B, C • 2026", "A & B"))
    }

    @Test fun plainCreditsUseFirstArtist() {
        assertEquals("Moon Jelly Society", credit("Album • Moon Jelly Society • 2026"))
        assertEquals("First", credit("2026 · First & Second"))
        assertEquals("First", credit("First, Second feat. Third"))
        assertEquals("First", credit("Playlist • By First • 10 songs", id = "VLPL1"))
    }

    @Test fun noArtistLeavesAnEmptyCaption() {
        assertEquals("", credit("Playlist • 12 songs", id = "VLPL1"))
        assertEquals("", credit("On this device", id = "local:playlist:abc"))
        assertEquals("", credit("Album • 2026"))
        assertEquals("", credit(""))
    }
}
