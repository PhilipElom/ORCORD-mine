package com.music.ochord.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test

class AlbumPaletteTest {
    @Test fun foregroundFollowsArtwork() {
        for (color in listOf(Color.White, Color(0xffede9cf), Color(0xff590610), Color(0xff003536), Color.Black)) {
            val p = albumPalette(color, color)
            assertEquals(if (color.luminance() < .179f) Color.White else Color.Black, p.onBackground)
            assertEquals(p.background, p.wash)
        }
    }
    @Test fun readableAcrossGrays() {
        for (v in 0..255) {
            val gray = Color(v, v, v)
            val p = albumPalette(gray, gray)
            val a = p.background.luminance()
            val b = p.onBackgroundVariant.luminance()
            assertTrue("gray $v", (maxOf(a,b)+.05f)/(minOf(a,b)+.05f) >= 4.5f)
        }
    }
}
