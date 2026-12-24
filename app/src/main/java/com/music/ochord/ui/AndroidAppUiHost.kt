package com.music.ochord.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.ochord.data.AppleCatalogue
import com.music.ochord.data.YtMusicRepository
import com.music.ochord.data.canvas.AppleArtistArtRepository
import com.music.ochord.data.canvas.CanvasArtwork
import com.music.ochord.data.canvas.CanvasRepository
import com.music.ochord.data.settings.AppSettings
import com.music.ochord.download.Downloads

/** The shared pages' settings and downloads, answered from the phone's own stores. */
object AndroidAppUiHost : AppUiHost {
    override val swipeToPlayNext = AppSettings.swipeToPlayNext
    override val pinnedPlaylists = AppSettings.pinnedPlaylists
    override val librarySort = AppSettings.librarySort

    @Composable
    override fun downloadedIds(): Set<String> {
        val saved by Downloads.saved.collectAsStateWithLifecycle()
        return saved.keys
    }

    override suspend fun releaseMotion(album: String, artist: String): CanvasArtwork? {
        if (!AppSettings.animatedCanvas.value || album.isBlank() || artist.isBlank()) return null
        return CanvasRepository.canvasForAlbum(album, artist)
    }

    /** Artist looping videos are removed — always show the artist's still photo. */
    override suspend fun artistMotion(browseId: String, artistName: String): CanvasArtwork? = null
}
