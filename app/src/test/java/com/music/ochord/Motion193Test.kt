package com.music.ochord

import com.music.ochord.ui.utils.rubberBand
import com.music.ochord.ui.player.barReveal
import org.junit.Assert.*
import org.junit.Test

class Motion193Test {
    @Test fun bothEdgesTranslateWithDiminishingResistance() {
        assertEquals(0f, rubberBand(0f, 1000f), 0f)
        var previous = 0f
        var delta = 10f
        for (pull in 10..10000 step 10) {
            val y = rubberBand(pull.toFloat(), 1000f)
            assertEquals(y, -rubberBand(-pull.toFloat(), 1000f), 0f)
            assertTrue(y > previous && y - previous <= delta + .001f)
            delta = y - previous
            previous = y
        }
    }
    @Test fun barProgressReversesWithoutAnEndpointJump() {
        assertEquals(1f,barReveal(0f),0f)
        assertEquals(0f,barReveal(1f),0f)
        var last = 1f
        for (step in 1..1000) {
            val r = barReveal(step / 1000f)
            assertTrue(last-r in 0f..0.003f)
            last = r
        }
    }
}
