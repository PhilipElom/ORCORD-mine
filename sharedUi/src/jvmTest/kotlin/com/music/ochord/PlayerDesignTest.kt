package com.music.ochord

import com.music.ochord.ui.player.*
import com.music.ochord.data.model.*
import org.junit.Assert.*
import org.junit.Test

class PlayerDesignTest {
    @Test fun defaultPlayerLeavesTheExistingLayoutAndTimingIntact() {
        val design = PlayerDesign()
        assertFalse(design.adjustableSplit)
        assertNull(design.captions)
    }
    @Test fun lyricsTranslationCanBeDisabledWhileKeepingPronunciation() {
        var enabled = true
        val toggle = LyricTranslation(enabled) { enabled = it }
        toggle.setEnabled(false)
        assertFalse(enabled)
        val captions = Captions(pronunciation = mapOf("original" to "romanized"))
        assertEquals("romanized", captions.below("original"))
        assertNull(captions.below("other"))
    }
    @Test fun madeForYouCanFollowEveryHomeSection() {
        val mix = HomeSectionPref(HomeLayout.MADE_FOR_YOU, "Made for you")
        val rest = listOf(HomeLayout.TOP_PICKS, "shelf:daily", HomeLayout.FIND_YOUR_MOOD, "shelf:recent")
            .map { HomeSectionPref(it, it) }
        for (i in 0..rest.size) {
            val layout = HomeLayout(rest.toMutableList().apply { add(i, mix) })
            assertEquals(i, layout.arrange(listOf(mix) + rest).indexOf(mix))
            assertEquals(1, layout.arrange(rest + mix + mix).count { it == mix })
        }
        assertFalse(HomeLayout(listOf(mix.copy(visible = false))).arrange(rest + mix).contains(mix))
    }
    @Test fun seeksRemainReversible() {
        for (offset in listOf(-2300, 0, 3600))
            assertEquals(18000L, adjustedLyricsSeekTarget(adjustedLyricsPosition(18000L, offset), offset))
    }
    @Test fun secondaryTextPreservesSourceWhenSwapped() {
        val captions = Captions(mapOf("one" to "two"), mapOf("one" to "three"))
        assertEquals("two\nthree", captions.below("one"))
        assertEquals("one\nthree", captions.copy(swap = true).below("one"))
        assertNull(captions.below("unknown"))
    }
}