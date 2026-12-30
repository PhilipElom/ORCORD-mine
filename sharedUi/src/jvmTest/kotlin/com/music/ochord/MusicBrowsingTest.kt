package com.music.ochord

import androidx.compose.ui.unit.dp
import com.music.ochord.data.model.*
import com.music.ochord.ui.components.adaptiveGridColumns
import com.music.ochord.ui.screens.filterCollection
import com.music.ochord.ui.screens.groupMusicResults
import org.junit.Assert.*
import org.junit.Test

class MusicBrowsingTest {
    @Test fun pinchStepsKeepSupportedColumnCounts() {
        val counts = listOf(2,3,4,6)
        assertEquals(listOf(3,4,6,6),counts.map { com.music.ochord.ui.screens.zoomColumns(it,false) })
        assertEquals(listOf(2,2,3,4),counts.map { com.music.ochord.ui.screens.zoomColumns(it,true) })
    }
    @Test fun gridAdaptsAcrossSplitScreenPhoneAndTabletWidths() {
        val widths = listOf(220, 257, 258, 320, 449, 450, 480, 549, 550, 580, 639, 640, 760)
        assertEquals(listOf(2, 2, 3, 3, 3, 4, 4, 4, 5, 5, 5, 6, 6),
            widths.map { adaptiveGridColumns(it.dp) })
    }

    private val saved = listOf(
        ShelfItem("Night Drive", "Local", null, null, "local:1"),
        ShelfItem("ambient", "Moira", null, null, "VL42"),
        ShelfItem("Night Drive", "Eli", null, null, "VL88"),
    )

    @Test fun titleAndCreditCanBeCombinedInAnyOrder() {
        assertEquals(listOf(saved.last()), filterCollection(saved, "  ELI  night   "))
        assertEquals(listOf(saved.first(), saved.last()), filterCollection(saved, "Driv"))
        assertTrue(filterCollection(saved, "missing").isEmpty())
    }

    @Test fun clearingSearchRestoresTheSameSortedCollection() {
        assertSame(saved, filterCollection(saved, "   "))
    }

    private fun browse(type: BrowseType) =
        SearchResult.Browse(BrowseItem(type.name, "Example", "", null, type))

    private val top = SearchResult.TopTrack(Song("A", "Popular", "Q", null))
    private val track = SearchResult.Track(Song("B", "Blue", "R", null))

    @Test fun mixedResultsSeparatePromotedTrackAndKeepQueueOrder() {
        val rows = listOf(top, browse(BrowseType.ALBUM), track, browse(BrowseType.ARTIST),
            browse(BrowseType.PLAYLIST), browse(BrowseType.OTHER))
        val result = groupMusicResults(rows, SearchFilter.ALL)
        assertEquals(top, result.top)
        assertEquals(listOf(top.song, track.song), result.tracks)
        assertEquals(listOf(SearchFilter.SONGS, SearchFilter.ARTISTS, SearchFilter.ALBUMS,
            SearchFilter.PLAYLISTS, null), result.sections.map { it.filter })
        assertEquals(5, result.sections.sumOf { it.rows.size })
        assertTrue(result.sections.none { top in it.rows })
    }

    @Test fun filteredResultsRetainSourceOrder() {
        val rows = listOf(browse(BrowseType.PLAYLIST), track, browse(BrowseType.ALBUM))
        assertEquals(rows, groupMusicResults(rows, SearchFilter.LIBRARY).sections.single().rows)
    }

    @Test fun emptySearchDoesNotCreateEmptyHeaders() {
        val empty = groupMusicResults(emptyList(), SearchFilter.ALL)
        assertNull(empty.top)
        assertTrue(empty.sections.isEmpty())
        assertTrue(empty.tracks.isEmpty())
    }
}
