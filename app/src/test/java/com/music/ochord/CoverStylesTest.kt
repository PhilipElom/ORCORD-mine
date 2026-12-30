package com.music.ochord

import com.music.ochord.ui.components.CoverStyles
import org.junit.Assert.*
import org.junit.Test

class CoverStylesTest {
    @Test fun oneHundredDistinctCoversIncludingTheOriginalRecord() {
        val variants = CoverStyles.records.flatMap { style -> CoverStyles.colors.values.map { style to it } }
        assertEquals(100, CoverStyles.originals.distinct().size + variants.distinct().size)
        assertTrue("Vinyl" to 0xFFFF635E.toInt() in variants)
        assertEquals(listOf("Single", "Collage", "Sunset", "Midnight", "Dawn"), CoverStyles.originals)
        assertTrue(CoverStyles.records.intersect(setOf("Jade", "Prism", "Aurora")).isEmpty())
    }
}
