package com.music.ochord

import com.music.ochord.data.model.Song
import com.music.ochord.data.sources.MusicSource
import com.music.ochord.data.sources.SourceHealth
import com.music.ochord.data.sources.SourceKind
import com.music.ochord.data.sources.SourceResolver
import com.music.ochord.data.sources.SourceStream
import com.music.ochord.data.sources.StreamFormat
import com.music.ochord.data.sources.StreamRequest
import com.music.ochord.data.sources.TrackMatcher
import com.music.ochord.data.sources.addon.AddonHealthTracker
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.system.measureTimeMillis

class SourceResolverBestAcrossTest {

    private val target = TrackMatcher.Target(title = "Track One", artist = "Artist One", durationSec = 200)

    private class FakeSource(
        override val configId: String,
        override val displayName: String,
        private val delayMs: Long,
        private val format: StreamFormat?,
    ) : MusicSource {
        override val kind: SourceKind = SourceKind.ADDON
        override suspend fun health(): SourceHealth = SourceHealth.Ok()

        override suspend fun search(
            query: String,
            limit: Int,
            waitForAll: Boolean,
            request: StreamRequest?,
            target: TrackMatcher.Target?,
        ): List<Song> {
            delay(delayMs)
            if (format == null) return emptyList()
            return listOf(
                Song(
                    videoId = "$configId:t1",
                    title = "Track One",
                    artist = "Artist One",
                    thumbnailUrl = null,
                    durationText = "3:20",
                    fromAutoplay = false,
                    sourceQuality = if (format.isLossless == true) "LOSSLESS" else "HIGH",
                ),
            )
        }

        override suspend fun stream(trackId: String, request: StreamRequest): SourceStream? {
            if (format == null) return null
            return SourceStream(url = "https://example.invalid/$configId.flac", format = format)
        }
    }

    @Before
    fun setUp() {
        AddonHealthTracker.resetAll()
    }

    @After
    fun tearDown() {
        AddonHealthTracker.resetAll()
        AddonHealthTracker.resetClockForTest()
    }

    @Test
    fun directLosslessSkipsHigherRankWaitForVerifiedAnswer() = runBlocking {
        val slow = FakeSource("p1", "Primary", 3000, StreamFormat(codec = "flac", bitDepth = 24, sampleRateHz = 96000))
        val quick = FakeSource("p2", "Alternate", 20, StreamFormat(codec = "flac", bitDepth = 16, sampleRateHz = 44100))
        val elapsed = measureTimeMillis {
            val result = SourceResolver.bestAcross(
                sources = listOf(slow, quick), target = target, request = StreamRequest.Lossless,
                firstVerifiedLossless = true, higherRankGraceMs = 1800L,
            )
            assertEquals("p2", result?.first?.configId)
        }
        assertTrue("Unexpected wait of " + elapsed + "ms", elapsed < 1200L)
    }

    @Test
    fun directPathReturnsImmediatelyOnHighestRankedLossless() = runBlocking {
        val rank0 = FakeSource("r0", "Primary", delayMs = 30, format = StreamFormat(codec = "flac", bitDepth = 16, sampleRateHz = 44100))
        val rank1 = FakeSource("r1", "Slow", delayMs = 4_000, format = StreamFormat(codec = "flac", bitDepth = 24, sampleRateHz = 96000))

        var winner: Pair<MusicSource, SourceStream>? = null
        val elapsed = measureTimeMillis {
            winner = SourceResolver.bestAcross(
                sources = listOf(rank0, rank1),
                target = target,
                request = StreamRequest.Lossless,
                waitForAll = false,
                higherRankGraceMs = 1_200L,
            )
        }
        assertNotNull(winner)
        assertEquals("r0", winner?.first?.configId)
        assertTrue("Expected fast return (<1000ms), got ${elapsed}ms", elapsed < 1_000L)
    }

    @Test
    fun directPathGraceWindowAllowsHigherRankToWinBriefly() = runBlocking {
        val rank0 = FakeSource("r0", "Primary", delayMs = 150, format = StreamFormat(codec = "flac", bitDepth = 24, sampleRateHz = 96000))
        val rank1 = FakeSource("r1", "FastSecondary", delayMs = 20, format = StreamFormat(codec = "flac", bitDepth = 16, sampleRateHz = 44100))

        val winner = SourceResolver.bestAcross(
            sources = listOf(rank0, rank1),
            target = target,
            request = StreamRequest.Lossless,
            waitForAll = false,
            higherRankGraceMs = 500L,
        )
        assertEquals("r0", winner?.first?.configId)
    }

    @Test
    fun upgradePathUsesGraceWindowInsteadOfWaitingIndefinitelyOnStalledHigherRank() = runBlocking {
        val stalledRank0 = FakeSource("r0", "Stalled", delayMs = 5_000, format = StreamFormat(codec = "flac", bitDepth = 24, sampleRateHz = 192000))
        val fastRank1 = FakeSource("r1", "Healthy", delayMs = 30, format = StreamFormat(codec = "flac", bitDepth = 16, sampleRateHz = 44100))

        var winner: Pair<MusicSource, SourceStream>? = null
        val elapsed = measureTimeMillis {
            winner = SourceResolver.bestAcross(
                sources = listOf(stalledRank0, fastRank1),
                target = target,
                request = StreamRequest.Lossless,
                waitForAll = true,
                higherRankGraceMs = 250L,
            )
        }
        assertEquals("r1", winner?.first?.configId)
        assertTrue("Expected grace-bounded return (<1500ms), got ${elapsed}ms", elapsed < 1_500L)
    }

    @Test
    fun circuitBreakerSkipsRepeatedlyFailingSource() = runBlocking {
        var now = 10_000L
        AddonHealthTracker.setClockForTest { now }
        repeat(3) { AddonHealthTracker.recordFailure("bad", now) }
        assertTrue(AddonHealthTracker.isCoolingDown("bad", now))

        val bad = FakeSource("bad", "Dead", delayMs = 3_000, format = StreamFormat(codec = "flac"))
        val good = FakeSource("good", "Alive", delayMs = 20, format = StreamFormat(codec = "flac", bitDepth = 16, sampleRateHz = 44100))

        var winner: Pair<MusicSource, SourceStream>? = null
        val elapsed = measureTimeMillis {
            winner = SourceResolver.bestAcross(
                sources = listOf(bad, good),
                target = target,
                request = StreamRequest.Lossless,
                waitForAll = true,
                higherRankGraceMs = 2_000L,
            )
        }
        assertEquals("good", winner?.first?.configId)
        assertTrue("Expected dead source skipped (<1000ms), got ${elapsed}ms", elapsed < 1_000L)
    }
}
