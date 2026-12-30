package com.music.ochord

import com.music.ochord.ui.onboarding.*
import org.junit.Assert.*
import org.junit.Test

class WelcomeTest {
    @Test fun sceneBoundaries() {
        listOf(0f, 2.2f, 6.2f, 9.6f).forEachIndexed { phase, t ->
            assertEquals(phase, welcomePhase(t, true))
            assertEquals(4, welcomePhase(t, false))
        }
        assertEquals(3, welcomePhase(9.9f, true))
        assertEquals(3, welcomePhase(11.5f, true))
    }

    @Test fun grooveSpacingAndJitter() {
        for (n in listOf(1200, 2600)) {
            val grooves = (n/5 until n).map { grooveRadius(it, .5f) }.distinct().sorted()
            assertEquals(28, grooves.size)
            grooves.zipWithNext().forEach { (a,b) -> assertEquals(2.5f,b-a,.001f) }
            assertTrue(grooveRadius(27, 1f) < 125f)
            assertTrue(grooveRadius(0, 0f) > 55f)
        }
    }

    @Test fun exclusionIncludesParticleEdges() {
        for (density in listOf(1f, 2.75f, 4f)) {
            assertFalse(clearOfLogo(24*density,32*density,density,density))
            assertFalse(clearOfLogo(0f,-40.9f*density,density,density))
            assertTrue(clearOfLogo(-42*density,0f,density,density))
        }
    }
}
