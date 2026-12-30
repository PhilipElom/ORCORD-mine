package com.music.ochord

import com.music.ochord.data.lyrics.LyricLine
import com.music.ochord.ui.player.wordGuideFor
import org.junit.Assert.*
import org.junit.Test

class WordGuideTest {
    @Test fun estimatesStayInsideLineAndDoNotReplaceMeasuredWords() {
        val rows = listOf(LyricLine(200,"first second third"), LyricLine(2200,"last"))
        val result = wordGuideFor(rows)
        assertEquals(3, result.first().words.size)
        assertEquals(200L, result.first().words.first().startMs)
        assertEquals(2200L, result.first().words.last().endMs)
        assertSame(result.first(), wordGuideFor(result).first())
        assertSame(rows.last(), result.last())
    }
    @Test fun unmarkedOrOverlappingLinesRemainUnchanged() {
        val rows = listOf(LyricLine(0,"first second"), LyricLine(0,"last"))
        assertEquals(rows, wordGuideFor(rows))
    }
}
