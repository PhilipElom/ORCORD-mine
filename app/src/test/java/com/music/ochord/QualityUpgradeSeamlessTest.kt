package com.music.ochord

import com.music.ochord.data.sources.SourceStream
import com.music.ochord.data.sources.StreamFormat
import com.music.ochord.playback.QualityUpgrade
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class QualityUpgradeSeamlessTest {

    private val flac = SourceStream(
        url = "https://example.invalid/track.flac",
        format = StreamFormat(codec = "flac", bitDepth = 24, sampleRateHz = 96000),
        durationSec = 200,
    )

    @Before
    fun setUp() {
        QualityUpgrade.forgetLastSession()
    }

    @After
    fun tearDown() {
        QualityUpgrade.forgetLastSession()
    }

    @Test
    fun shelveAndUnshelveLifecycle() {
        QualityUpgrade.markAnsweredForTest("vid1")
        assertTrue(QualityUpgrade.hasAnsweredFor("vid1"))

        QualityUpgrade.shelve("vid1", flac)
        assertNotNull(QualityUpgrade.shelvedFor("vid1"))
        // Shelving re-opens the track so a return visit can re-offer it.
        assertFalse(QualityUpgrade.hasAnsweredFor("vid1"))

        QualityUpgrade.unshelve("vid1")
        assertNull(QualityUpgrade.shelvedFor("vid1"))
    }

    @Test
    fun auditionFlagLifecycleAndCancelCleanup() {
        assertFalse(QualityUpgrade.isAuditioning("vid2"))
        QualityUpgrade.beginAudition("vid2")
        assertTrue(QualityUpgrade.isAuditioning("vid2"))

        QualityUpgrade.forget("vid2")
        assertFalse(QualityUpgrade.isAuditioning("vid2"))
        assertNull(QualityUpgrade.shelvedFor("vid2"))
    }

    @Test
    fun upgradedUriIncrementsGenerationAndStripsDirectYoutube() {
        val base = "bitchord://watch?v=abc&n=Song&a=Artist&direct_youtube=1"
        val first = QualityUpgrade.upgradedUri(base)
        assertEquals("bitchord://watch?v=abc&n=Song&a=Artist&q=hifi", first)

        val second = QualityUpgrade.upgradedUri(first)
        assertEquals("bitchord://watch?v=abc&n=Song&a=Artist&q=hifi-2", second)

        val fromOriginal = QualityUpgrade.upgradedUri("bitchord://watch?v=abc&direct_youtube=1&q=original")
        assertEquals("bitchord://watch?v=abc&q=hifi", fromOriginal)
    }

    @Test
    fun effectiveTargetDurationProtectsCatalogueLengthOnSevereMismatch() {
        assertEquals(302, QualityUpgrade.effectiveTargetDuration(expectedSec = 302, playingSec = 209))
        assertEquals(201, QualityUpgrade.effectiveTargetDuration(expectedSec = 200, playingSec = 201))
        assertEquals(185, QualityUpgrade.effectiveTargetDuration(expectedSec = null, playingSec = 185))
    }

    @Test
    fun continueAfterLossySwapReturnsFalseWhenNoFollowUpQueued() {
        assertFalse(QualityUpgrade.continueAfterLossySwap("vid3"))
    }
}
