package com.music.ochord

import com.music.ochord.data.importplaylist.PlaylistImportManager
import com.music.ochord.data.spotify.isSyncableYoutubeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistImportNormalizationTest {

    @Test
    fun stripsAppleMusicNoiseForBollywoodTracks() {
        assertEquals("Sunn Raha Hai", PlaylistImportManager.cleanTitle("Sunn Raha Hai (Male)"))
        assertEquals("Phir Mohabbat", PlaylistImportManager.cleanTitle("""Phir Mohabbat (From "Murder 2")"""))
        assertEquals("Aasan Nahin Yahan", PlaylistImportManager.cleanTitle("Aasan Nahin Yahan [Official Audio]"))
        assertEquals("Anushka Shahaney", PlaylistImportManager.primaryArtist("Anushka Shahaney, Ami Mishra"))
        assertEquals("Mohammed Irfan", PlaylistImportManager.primaryArtist("Mohammed Irfan, Arijit, Saim Bhat"))
    }

    @Test
    fun buildsFallbackQueriesWithNormalizedTitleAndPrimaryArtist() {
        val queries = PlaylistImportManager.buildYoutubeQueries(
            rawTitle = """Phir Mohabbat (From "Murder 2")""",
            rawArtist = "Mohammed Irfan, Arijit, Saim Bhat",
        )
        assertTrue(queries.isNotEmpty())
        assertTrue(queries.any { it.contains("Phir Mohabbat", ignoreCase = true) && it.contains("Mohammed Irfan", ignoreCase = true) })
        assertTrue(queries.any { it.equals("Phir Mohabbat", ignoreCase = true) })
    }

    @Test
    fun cleansImportedPlaylistTitles() {
        assertEquals(
            "Soul Healing",
            com.music.ochord.data.importplaylist.PlaylistLinkParser.cleanImportedPlaylistTitle(
                "Soul Healing by Mohammad Aajib on Apple Music",
            ),
        )
        assertEquals(
            "Ankit",
            com.music.ochord.data.importplaylist.PlaylistLinkParser.cleanImportedPlaylistTitle(
                "Listen to Ankit by Mohammad Aajib on Apple Music",
            ),
        )
        assertEquals(
            "Roadtrip",
            com.music.ochord.data.importplaylist.PlaylistLinkParser.cleanImportedPlaylistTitle(
                "Roadtrip on Apple Music",
            ),
        )
    }

    @Test
    fun rejectsAddonAndLocalContentIdsAsNonSyncable() {
        assertTrue(isSyncableYoutubeId("dQw4w9WgXcQ"))
        assertFalse(isSyncableYoutubeId("src:ephemera:12345"))
        assertFalse(isSyncableYoutubeId("local:audio:99"))
        assertFalse(isSyncableYoutubeId("content://media/external/audio/media/42"))
        assertFalse(isSyncableYoutubeId(""))
    }
}
