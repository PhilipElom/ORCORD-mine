package com.music.ochord

import androidx.compose.ui.unit.dp
import com.music.ochord.data.model.ShelfItem
import com.music.ochord.ui.components.isReleaseArtwork
import com.music.ochord.ui.player.*
import org.junit.Assert.*
import org.junit.Test

class LibraryPlayerTest {
    @Test fun releaseTitlesExcludeSongsArtistsAndShortcuts() {
        fun item(id: String) = ShelfItem("Title", "", null, null, id)
        for (id in listOf("VLExample", "MPREb1", "local:offline:example", "local:playlist:MPREb1", "local:playlist:VLExample")) {
            assertTrue(item(id).isReleaseArtwork())
            assertFalse(item(id).copy(videoId = "song").isReleaseArtwork())
        }
        for (id in listOf("UCexample", "local:downloads", "app:albums", "local:all")) {
            assertFalse(item(id).isReleaseArtwork())
        }
    }

    @Test fun splitOnlyTakesOverEnabledLandscapeTablets() {
        assertTrue(useTabletPlayer(true, 1280.dp, 800.dp))
        assertFalse(useTabletPlayer(false, 1280.dp, 800.dp))
        assertFalse(useTabletPlayer(true, 800.dp, 1280.dp))
        assertFalse(useTabletPlayer(true, 880.dp, 410.dp))
    }

    @Test fun pronunciationAndTranslationCanBeUsedTogetherOrSeparately() {
        var translate = false
        var pronounce = false
        val pill = LyricTranslation(false, false, { pronounce = it }, { translate = it })
        pill.setPronounce(true)
        assertTrue(pronounce && !translate)
        pill.setEnabled(true)
        assertTrue(pronounce && translate)
        pill.setPronounce(false)
        assertTrue(translate && !pronounce)
    }
}
