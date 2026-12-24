package com.music.ochord

import com.music.ochord.playback.audio.bitperfect.UpgradeHandoffPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BitPerfectHandoffInvariantTest {

    @Test
    fun exclusiveDacAlwaysBypassesCrossfade() {
        assertEquals(
            UpgradeHandoffPolicy.Mode.BIT_PERFECT_ATOMIC,
            UpgradeHandoffPolicy.decide(
                seamlessEnabled = true,
                bitPerfectReady = true,
                bitPerfectSinkActive = false,
                waitForNextTrackOnDac = false,
            ),
        )
        assertEquals(
            UpgradeHandoffPolicy.Mode.BIT_PERFECT_ATOMIC,
            UpgradeHandoffPolicy.decide(
                seamlessEnabled = true,
                bitPerfectReady = false,
                bitPerfectSinkActive = true,
                waitForNextTrackOnDac = false,
            ),
        )
        assertEquals(
            UpgradeHandoffPolicy.Mode.DEFERRED_NEXT_TRACK,
            UpgradeHandoffPolicy.decide(
                seamlessEnabled = true,
                bitPerfectReady = true,
                bitPerfectSinkActive = true,
                waitForNextTrackOnDac = true,
            ),
        )
    }

    @Test
    fun normalOutputUsesSeamlessWhenEnabledAndDirectReplaceWhenDisabled() {
        assertEquals(
            UpgradeHandoffPolicy.Mode.SEAMLESS_CROSSFADE,
            UpgradeHandoffPolicy.decide(
                seamlessEnabled = true,
                bitPerfectReady = false,
                bitPerfectSinkActive = false,
                waitForNextTrackOnDac = true,
            ),
        )
        assertEquals(
            UpgradeHandoffPolicy.Mode.DIRECT_REPLACE,
            UpgradeHandoffPolicy.decide(
                seamlessEnabled = false,
                bitPerfectReady = false,
                bitPerfectSinkActive = false,
                waitForNextTrackOnDac = false,
            ),
        )
    }

    @Test
    fun bitPerfectBypassesVolumeRampsAndBlendTrimCompletely() {
        for (step in 0..10) {
            val gains = UpgradeHandoffPolicy.blendGains(progress = step / 10f, bitPerfectActive = true)
            assertEquals(1f, gains.incoming, 0f)
            assertEquals(0f, gains.outgoing, 0f)
            assertEquals(1f, gains.headroomTrim, 0f)
        }
    }

    @Test
    fun normalOutputProducesEqualPowerCrossfadeAndHeadroomTrim() {
        val mid = UpgradeHandoffPolicy.blendGains(0.5f, bitPerfectActive = false)
        assertEquals(0.7071f, mid.incoming, 0.005f)
        assertEquals(0.7071f, mid.outgoing, 0.005f)
        assertTrue("Expected headroom trim < 1f at midpoint, got ${mid.headroomTrim}", mid.headroomTrim < 1f)
    }

    @Test
    fun adaptivePrebufferScalesWithThroughput() {
        val streamBps = 128_000L
        assertEquals(UpgradeHandoffPolicy.FAST_PREBUFFER_MS, UpgradeHandoffPolicy.adaptivePrebufferMs(500_000L, streamBps))
        assertEquals(UpgradeHandoffPolicy.BASE_PREBUFFER_MS, UpgradeHandoffPolicy.adaptivePrebufferMs(260_000L, streamBps))
        assertEquals(UpgradeHandoffPolicy.CAUTIOUS_PREBUFFER_MS, UpgradeHandoffPolicy.adaptivePrebufferMs(150_000L, streamBps))
    }
}
