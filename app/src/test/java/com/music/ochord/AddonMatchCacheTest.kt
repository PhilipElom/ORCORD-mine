package com.music.ochord

import com.music.ochord.data.sources.TrackMatcher
import com.music.ochord.data.sources.addon.AddonMatchCache
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AddonMatchCacheTest {

    private var fakeNow = 1_000_000L

    @Before
    fun setUp() {
        AddonMatchCache.resetForTest()
        AddonMatchCache.setClockForTest { fakeNow }
    }

    @After
    fun tearDown() {
        AddonMatchCache.resetForTest()
    }

    @Test
    fun hitAndMissByVideoIdAndConfigFingerprint() {
        val target = TrackMatcher.Target(title = "Song A", artist = "Artist 1", durationSec = 210)
        val trackKey = AddonMatchCache.trackKey("abc123", target)
        assertEquals("yt:abc123", trackKey)

        assertNull(AddonMatchCache.get(trackKey, "cfg1", "fp-v1"))

        AddonMatchCache.put(trackKey, "cfg1", "fp-v1", "track-99", "FLAC 24/96", 210)
        val hit = AddonMatchCache.get(trackKey, "cfg1", "fp-v1")
        assertNotNull(hit)
        assertEquals("track-99", hit?.trackId)
        assertEquals("FLAC 24/96", hit?.formatSummary)
        assertEquals(210, hit?.durationSec)

        // Fingerprint mismatch (e.g. quality/URL/proxy changed) misses cleanly.
        assertNull(AddonMatchCache.get(trackKey, "cfg1", "fp-v2"))
    }

    @Test
    fun normalizedMetadataKeyMatchesWhitespaceAndCase() {
        val key1 = AddonMatchCache.trackKey(null, TrackMatcher.Target("  My   Song ", "The Band", 180))
        val key2 = AddonMatchCache.trackKey(null, TrackMatcher.Target("my song", "the band", 180))
        assertEquals(key1, key2)
    }

    @Test
    fun invalidateOn404SourceEditAndClearAll() {
        AddonMatchCache.put("yt:1", "cfg1", "fp1", "tid-a", "FLAC", 200)
        AddonMatchCache.put("yt:2", "cfg1", "fp1", "tid-b", "FLAC", 205)
        AddonMatchCache.put("yt:3", "cfg2", "fp2", "tid-c", "FLAC", 210)

        AddonMatchCache.invalidateTrackId("cfg1", "tid-a")
        assertNull(AddonMatchCache.get("yt:1", "cfg1", "fp1"))
        assertNotNull(AddonMatchCache.get("yt:2", "cfg1", "fp1"))

        AddonMatchCache.invalidateSource("cfg1")
        assertNull(AddonMatchCache.get("yt:2", "cfg1", "fp1"))
        assertNotNull(AddonMatchCache.get("yt:3", "cfg2", "fp2"))

        AddonMatchCache.clearAll()
        assertNull(AddonMatchCache.get("yt:3", "cfg2", "fp2"))
    }

    @Test
    fun ttlExpiryEvictsStaleEntry() {
        AddonMatchCache.put("yt:exp", "cfg1", "fp1", "tid", "FLAC", 180)
        fakeNow += AddonMatchCache.DEFAULT_TTL_MS + 1L
        assertNull(AddonMatchCache.get("yt:exp", "cfg1", "fp1"))
    }

    @Test
    fun lruEvictsOldestBeyondMaxEntries() {
        for (i in 0 until AddonMatchCache.MAX_ENTRIES + 5) {
            AddonMatchCache.put("yt:$i", "cfg1", "fp1", "tid-$i", "FLAC", 180)
        }
        assertEquals(AddonMatchCache.MAX_ENTRIES, AddonMatchCache.size())
        assertNull(AddonMatchCache.get("yt:0", "cfg1", "fp1"))
        assertNotNull(AddonMatchCache.get("yt:${AddonMatchCache.MAX_ENTRIES + 4}", "cfg1", "fp1"))
    }
}
