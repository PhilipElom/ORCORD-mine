package com.music.ochord

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.music.ochord.data.stats.ReplayPeriod
import com.music.ochord.data.stats.ReplaySummary
import com.music.ochord.ui.replay.*
import org.junit.Assert.*
import org.junit.Test

class ReplayPrintTest {
    @Test fun slideOrder() {
        assertEquals(listOf("MINUTES","SONGS","ARTISTS","ALBUMS","SUMMARY"),
            ReplayStoryPage.ordered.map { it.name })
    }

    @Test fun barcodeSeparatesPlaysAndDistinctCounts() {
        val summary = ReplaySummary(ReplayPeriod.THIS_WEEK,"",326*60000L,93,
            emptyList(),emptyList(),emptyList(),emptyList(),emptyList(),null,0,70,46,3,null)
        assertEquals("0 326093 070046", summary.digits())
        val guards = mutableListOf<Int>()
        bars(summary.digits()) { index, guard ->
            assertTrue(index in 0..94)
            if(guard) guards.add(index)
        }
        assertEquals(listOf(0,2,46,48,92,94), guards)
    }

    @Test fun lowContrastSeedIsAdjustedOnLightDarkAndBlackPaper() {
        for(paper in listOf(Color(0xfff6f4ec),Color(0xff232021),Color.Black)) {
            val ink = if(paper.luminance()>.5f) Color.Black else Color.White
            val a = readable(paper,paper,ink).luminance()
            val b = paper.luminance()
            assertTrue((maxOf(a,b)+.05f)/(minOf(a,b)+.05f)>=4.5f)
        }
    }
}
