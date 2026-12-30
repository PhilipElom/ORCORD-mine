package com.music.ochord

import com.music.ochord.ui.components.playbackFraction
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackProgressTest {
    @Test fun unknownDurationsDoNotDrawProgress() {
        assertEquals(0f, playbackFraction(200, 0))
        assertEquals(0f, playbackFraction(200, Long.MIN_VALUE))
    }

    @Test fun seeksStayWithinTheBar() {
        assertEquals(0f, playbackFraction(-100, 100))
        assertEquals(1f, playbackFraction(150, 100))
        assertEquals(0.5f, playbackFraction(50, 100))
    }
}
