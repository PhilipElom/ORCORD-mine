package com.music.ochord.ui.screens

import com.music.ochord.data.canvas.AlbumQuality
import com.music.ochord.data.canvas.edition
import com.music.ochord.data.canvas.matchEdition
import com.music.ochord.data.canvas.searchEdition
import com.music.ochord.data.model.Song
import java.time.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Test

class AlbumCreditsTest {
    private val track = Song(videoId = "a", title = "Rain", artist = "A", thumbnailUrl = null, durationText = "3:09")
    private val record = Json.parseToJsonElement(
        """{"id":"1","attributes":{"name":"Rain - Single","artistName":"A & B",
           "releaseDate":"2024-02-29","trackCount":1,"genreNames":["Music","Folk"],
           "audioTraits":["lossless","hi-res-lossless"],"upc":"036000291452","copyright":"Label"}}"""
    ).jsonObject

    @Test fun releaseMustMatchArtistEditionYearAndTrackCount() {
        val hits = listOf(record)
        assertEquals(record, matchEdition(hits, "Rain", "A, B", "2024", 1))
        assertNull(matchEdition(hits, "Rain", "A", "2024", 1))
        assertNull(matchEdition(hits, "Rain (Deluxe)", "A, B", "2024", 1))
        assertNull(matchEdition(hits, "Rain", "A, B", "2023", 1))
        assertNull(matchEdition(hits, "Rain", "A, B", "2024", 2))
        assertNull(matchEdition(hits + record, "Rain", "A, B", "2024", 1))
    }

    @Test fun explicitAndCleanEditionsMustNotSwapBarcodes() {
        fun rated(rating: String) = Json.parseToJsonElement(
            """{"attributes":{"name":"Rain","artistName":"A","trackCount":1,"contentRating":"$rating"}}"""
        ).jsonObject
        val clean = rated("clean")
        val explicit = rated("explicit")
        val both = listOf(clean, explicit)
        assertEquals(explicit, matchEdition(both, "Rain", "A", null, 1, true))
        assertEquals(clean, matchEdition(both, "Rain", "A", null, 1, false))
        assertNull(matchEdition(both, "Rain", "A", null, 1))
        assertNull(matchEdition(listOf(clean), "Rain", "A", null, 1, true))
    }

    @Test fun publicSearchFallbackOnlyFillsKnownFieldsForTheRightEdition() {
        val item = Json.parseToJsonElement(
            """{"collectionType":"Album","collectionName":"Rain - Single","artistName":"A","trackCount":1,
               "primaryGenreName":"Soul","releaseDate":"2024-02-29T00:00:00Z","copyright":"Label"}"""
        ).jsonObject
        val info = requireNotNull(searchEdition(listOf(item), "Rain", "A", "2024", 1, false))
        assertEquals("Soul", info.genre)
        assertEquals(LocalDate.of(2024, 2, 29), info.date)
        assertEquals("Label", info.rights)
        assertNull(info.code)
        assertNull(info.quality)
        assertNull(searchEdition(listOf(item), "Rain", "B", "2024", 1, false))
    }

    @Test fun readsRealCreditsAndHandlesMissingFields() {
        val info = record.edition()
        assertEquals("Folk", info.genre)
        assertEquals("Label", info.rights)
        assertEquals("036000291452", info.code)
        assertEquals(AlbumQuality.HI_RES, info.quality)
        assertEquals(LocalDate.of(2024, 2, 29), info.date)
        val missing = Json.parseToJsonElement("""{"attributes":{"releaseDate":"2022","audioTraits":null}}""").jsonObject.edition()
        assertEquals("2022", missing.year)
        assertNull(missing.date)
        assertNull(missing.quality)
        assertNull(missing.code)
    }

    @Test fun barcodeRequiresACompleteValidProductCode() {
        val upc = barcodeBars("036000291452")
        assertEquals(95, upc?.size)
        assertArrayEquals(upc, barcodeBars("0036000291452"))
        assertEquals(95, barcodeBars("4006381333931")?.size)
        for (bad in listOf(null, "", "03600029145", "036000291451", "abc123456789", "4006381333932")) {
            assertNull(barcodeBars(bad))
        }
    }

    @Test fun durationIncludesSecondsWithoutShowingPartialTotals() {
        assertEquals("3:09", albumDuration(listOf(track)))
        assertEquals("1:00:02", albumDuration(listOf(track, track.copy(durationText = "56:53"))))
        assertNull(albumDuration(listOf(track, track.copy(durationText = null))))
        assertNull(albumDuration(emptyList()))
    }

    @Test fun localFilesAndDownloadsOverrideCatalogueQuality() {
        val hi = AlbumQuality.HI_RES
        val cd = AlbumQuality.LOSSLESS
        val flac = track.copy(localUri = "content://media/5", localPath = "/Albums/a.flac")
        assertEquals(cd, albumQuality(listOf(flac), hi))
        assertNull(albumQuality(listOf(flac, track.copy(downloadFormat = "AAC · 128 kbps")), hi))
        assertNull(albumQuality(listOf(track.copy(sourceQuality = "HIGH")), hi))
        assertNull(albumQuality(listOf(track), null))
        assertEquals(hi, albumQuality(listOf(track), hi))
        assertEquals(hi, albumQuality(listOf(track.copy(sourceQuality = "LOSSLESS", sourceHiRes = true)), null))
    }
}
