package com.music.ochord

import com.music.ochord.playback.EqLayout
import com.music.ochord.playback.crossfadeAngle
import com.music.ochord.ui.components.*
import com.music.ochord.ui.screens.manualBands
import org.junit.Assert.*
import org.junit.Test

class PlayerOptionsTest {
    @Test fun equalPowerFadeStaysBoundedAndNeverReverses() {
        for (bias in listOf(-.35f, 0f, .35f)) {
            val angles = (-1..101).map { crossfadeAngle(it / 100f, bias) }
            assertEquals(0.0, angles.first(), 0.0)
            assertEquals(Math.PI / 2, angles.last(), 0.0)
            assertTrue(angles.zipWithNext().all { (a, b) -> a <= b })
        }
        assertEquals(Math.PI / 4, crossfadeAngle(.5f, 0f), .0001)
    }
    @Test fun onlyCompleteFiniteManualEqualizerSettingsAreRestored() {
        val values = List(EqLayout.MANUAL_COUNT) { it.toFloat() }
        assertEquals(values, manualBands(values.joinToString(",")))
        assertNull(manualBands("1,broken"))
        assertNull(manualBands((values.drop(1) + Float.NaN).joinToString(",")))
    }
    @Test fun localCoversKeepTheSameKeyAfterLogin() {
        assertEquals("PLabc", com.music.ochord.data.PlaylistCovers.normalizeId("VLPLabc"))
        assertEquals("PLabc", com.music.ochord.data.PlaylistCovers.normalizeId("local:playlist:PLabc"))
    }
}
