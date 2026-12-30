package com.music.ochord

import com.music.ochord.playback.BeatProfile
import com.music.ochord.playback.SmartFade
import org.junit.Assert.*
import org.junit.Test

class SmartFadeTest {
    @Test fun adaptiveCurveKeepsBothEndpointsAndNeverReverses() {
        for (bias in listOf(-1f, 0f, 1f)) {
            val steps = (0..100).map { SmartFade.progress(it / 100f, bias) }
            assertEquals(0f, steps.first())
            assertEquals(1f, steps.last())
            assertTrue(steps.zipWithNext().all { (a,b) -> a < b })
        }
    }
    @Test fun pulseTrainAt120BpmProducesHalfSecondBeat() {
        val beat = SmartFade.analyse(FloatArray(800) { if (it % 50 == 0) 0.8f else 0.02f })
        assertEquals(500, beat.periodMs)
        assertTrue(beat.rms in 0.1f..0.15f)
    }
    @Test fun silenceDoesNotInventTempo() {
        assertEquals(BeatProfile(0,0f), SmartFade.analyse(FloatArray(800)))
    }
    @Test fun unknownTempoRespectsLimitAndShortTracks() {
        assertEquals(6000L, SmartFade.overlap(6000, 200000, null, null))
        assertEquals(1500L, SmartFade.overlap(6000, 7500, null, null))
        assertEquals(0L, SmartFade.overlap(0, 200000, null, null))
    }
    @Test fun changingTempoShortensOverlap() {
        val a = BeatProfile(500,0.12f)
        assertEquals(5000L, SmartFade.overlap(6000, 180000, a, a))
        assertEquals(3000L, SmartFade.overlap(6000, 180000, a, BeatProfile(700,0.12f)))
    }
    @Test fun intenseAudioGetsShorterFade() {
        val quiet = SmartFade.overlap(6000, 180000, BeatProfile(500,0.03f), null)
        val loud = SmartFade.overlap(6000, 180000, BeatProfile(500,0.24f), null)
        assertTrue(loud < quiet)
    }
}
