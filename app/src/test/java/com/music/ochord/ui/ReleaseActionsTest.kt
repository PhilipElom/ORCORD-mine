package com.music.ochord.ui

import com.music.ochord.data.model.BrowseType
import org.junit.Assert.*
import org.junit.Test

class ReleaseActionsTest {
    private val releases = mapOf(BrowseType.ALBUM to "MPREb123", BrowseType.PLAYLIST to "VLPL123")

    @Test fun unsavedReleaseShowsAddFirstAndOffersDownloadInMenu() {
        releases.forEach { (type, id) ->
            val actions = releaseActions(type, id)
            assertEquals(ReleaseAction.ADD, actions.primary)
            assertTrue(actions.download)
            assertFalse(actions.removeFromLibrary)
        }
    }

    @Test fun shelfAndHeaderCanIndependentlyConfirmMembership() {
        releases.forEach { (type, id) ->
            listOf(
                releaseActions(type, id, onShelf = true),
                releaseActions(type, id, pageSaved = true),
            ).forEach {
                assertEquals(ReleaseAction.DOWNLOAD, it.primary)
                assertTrue(it.download && it.removeFromLibrary)
            }
        }
    }

    @Test fun saveThenRemoveWinsOverStaleMembership() {
        releases.forEach { (type, id) ->
            val saved = releaseActions(type, id, latestSaved = true)
            assertEquals(ReleaseAction.DOWNLOAD, saved.primary)
            assertTrue(saved.removeFromLibrary)
            val removed = releaseActions(type, id, onShelf = true, pageSaved = true, latestSaved = false)
            assertEquals(ReleaseAction.ADD, removed.primary)
            assertTrue(removed.download)
            assertFalse(removed.removeFromLibrary)
        }
    }

    @Test fun ownedAndBuiltInPlaylistsSkipAddAndRemove() {
        listOf("VLPLmine", "VLLM").forEach {
            val actions = releaseActions(BrowseType.PLAYLIST, it, owned = true)
            assertEquals(ReleaseActions(ReleaseAction.DOWNLOAD, download = true), actions)
        }
    }

    @Test fun linkedSpotifyLibraryDoesNotSendWritesToYouTube() {
        val actions = releaseActions(BrowseType.PLAYLIST, "spotify:playlist:test")
        assertEquals(ReleaseActions(ReleaseAction.DOWNLOAD, download = true), actions)
    }

    @Test fun localAndNonReleasePagesNeverOfferRemoteLibraryWrites() {
        assertEquals(ReleaseActions(), releaseActions(BrowseType.ALBUM, "local:album:1"))
        assertEquals(ReleaseActions(), releaseActions(BrowseType.PLAYLIST, "local:downloads"))
        assertEquals(ReleaseActions(), releaseActions(BrowseType.ARTIST, "UC123"))
        assertEquals(ReleaseActions(), releaseActions(BrowseType.ALBUM, null))
        assertEquals(
            ReleaseActions(ReleaseAction.DOWNLOAD, download = true),
            releaseActions(BrowseType.PLAYLIST, "local:playlist:sp_local_42"),
        )
    }
}
