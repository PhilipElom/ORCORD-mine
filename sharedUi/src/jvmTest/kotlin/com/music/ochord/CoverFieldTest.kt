package com.music.ochord


import com.music.ochord.data.settings.PlayerTheme
import org.junit.Assert.*
import org.junit.Test
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.music.ochord.ui.player.DockGeometry
import com.music.ochord.ui.player.fitThumbnail
import com.music.ochord.ui.player.barReveal
import com.music.ochord.ui.player.dockControlsAlpha
import com.music.ochord.ui.player.dockOverlayAlpha
import com.music.ochord.ui.player.miniControlsAlpha

class CoverFieldTest {
    @Test fun diagonalIsReversibleInsideAllFourSheetEdges() {
        val viewport = Size(1272f, 2800f)
        val frame = DockGeometry()
        for (pill in listOf(Rect(60f,2307f,1212f,2459f), Rect(60f,2406f,1212f,2562f))) {
            for (side in listOf(60f, 100f, 136f)) for (rounding in listOf(6f, .2f*side, .325f*side, .36f*side, side/2f)) {
                val thumb = Rect(108f, pill.center.y-side/2, 108f+side, pill.center.y+side/2)
                for (expanded in listOf(Rect(86f,350f,1186f,1450f), Rect(127f,391f,1145f,1409f),
                        Rect(0f,0f,1272f,1750f), Rect(0f,0f,1272f,2800f))) {
                    val endRadius = if (expanded.top == 0f) 0f else 51f
                    var previous = thumb.center
                    for (step in 0..2000) {
                        val p = 1f - kotlin.math.abs(step - 1000) / 1000f
                        frame.update(p, viewport, pill, thumb, expanded, rounding, endRadius)
                        val art = frame.art
                        val sheet = frame.sheet
                        assertEquals(pill.top * (1-p), sheet.top, .001f)
                        assertEquals(pill.left * (1-p), sheet.left, .001f)
                        assertEquals(pill.right + (1272-pill.right)*p, sheet.right, .001f)
                        assertEquals(pill.bottom + (2800-pill.bottom)*p, sheet.bottom, .001f)
                        assertEquals(thumb.left+(expanded.left-thumb.left)*p, art.left, .001f)
                        assertEquals(thumb.top+(expanded.top-thumb.top)*p, art.top, .001f)
                        assertEquals(thumb.right+(expanded.right-thumb.right)*p, art.right, .001f)
                        assertEquals(thumb.bottom+(expanded.bottom-thumb.bottom)*p, art.bottom, .001f)
                        assertEquals(rounding+(endRadius-rounding)*p, frame.artRadius, .001f)
                        assertEquals((1-p)*pill.height/2f, frame.sheetRadius, .001f)
                        // Erode the rounded sheet by the artwork corner radius and
                        // test all four corner centres, including the pill end caps.
                        val dx = minOf(art.left-sheet.left,sheet.right-art.right)
                        val dy = minOf(art.top-sheet.top,sheet.bottom-art.bottom)
                        assertTrue(dx >= -.001f && dy >= -.001f)
                        val radius = (frame.sheetRadius-frame.artRadius).coerceAtLeast(0f)
                        val x = (radius-dx).coerceAtLeast(0f)
                        val y = (radius-dy).coerceAtLeast(0f)
                        assertTrue(x*x + y*y <= radius*radius + .01f)
                        if (step in 1..1000) assertTrue(art.center.x > previous.x && art.center.y < previous.y)
                        if (step > 1000) assertTrue(art.center.x < previous.x && art.center.y > previous.y)
                        previous = art.center
                    }
                    assertEquals(thumb, frame.art)
                    assertEquals(pill, frame.sheet)
                }
            }
        }
    }

    @Test fun extremeContentOffsetsStayInsideTheRoundedCaps() {
        val pill = Rect(20f, 600f, 380f, 650f)
        for (left in listOf(-200f,20f,50f,210f,340f,600f)) {
            for (corner in listOf(2f, 9.2f, 15f, 23f)) {
                val slot = Rect(left, 602f, left+46f, 648f)
                val actual = fitThumbnail(pill, slot, corner)
                if (left == 50f || left == 210f) assertEquals(slot, actual)
                val gap = minOf(actual.left-pill.left, pill.right-actual.right)
                val radius = 25f-corner
                val dx = (radius-gap).coerceAtLeast(0f)
                val dy = (radius-2f).coerceAtLeast(0f)
                assertTrue(dx*dx + dy*dy <= radius*radius + .001f)
            }
        }
    }

    @Test fun fadesCompleteAtTheSameEndpoint() {
        for (i in 0..1000) {
            val p = i / 1000f
            assertEquals(1f-p, barReveal(p), .00001f)
            assertEquals(p == 0f, dockOverlayAlpha(p) == 0f)
            if (p >= .5f) assertTrue(dockOverlayAlpha(p) >= .75f)
            if (p <= .35f) assertEquals(0f, dockControlsAlpha(p), 0f)
            if (p >= .85f) assertEquals(1f, dockControlsAlpha(p), .00001f)
            if (p >= .35f) assertEquals(0f, miniControlsAlpha(p), 0f)
            val y = com.music.ochord.ui.player.miniBarOffset(miniControlsAlpha(p), 100f)
            assertTrue(y in -50f..0f)
            if (p == 0f) assertEquals(0f, y, 0f)
            if (p > 0f && p < .35f) assertTrue(y < 0f && (1f - barReveal(p)) > 0f)
            assertEquals(0f, miniControlsAlpha(p) * dockControlsAlpha(p), 0f)
        }
        assertEquals(1f, miniControlsAlpha(0f), 0f)
    }

    @Test fun greyCoversKeepNeutralColours() {
        PlayerTheme.entries.forEach { theme ->
            for (c in com.music.ochord.ui.player.coverStops(intArrayOf(-1,0xff000000.toInt()),theme)) {
                assertEquals(c.red,c.blue,.005f)
                assertEquals(c.red,c.green,.005f)
            }
        }
    }

    @Test fun tenFinishesAndMigration() {
        assertEquals(10, PlayerTheme.entries.size)
        assertEquals(PlayerTheme.LEGACY, PlayerTheme.restore("LEGACY"))
        assertEquals(PlayerTheme.APPLE_DYNAMIC, PlayerTheme.restore(null))
        assertEquals(PlayerTheme.CINEMA_VIGNETTE, PlayerTheme.restore("DARK_ADAPTIVE"))
        assertEquals(PlayerTheme.SPECTRUM, PlayerTheme.restore("PRISM"))
        for (style in PlayerTheme.entries) assertEquals(style, PlayerTheme.restore(style.name))
    }

    @Test fun allThemesFollowTheArtwork() {
        val red = IntArray(256) { 0xffdd3322.toInt() }
        val blue = IntArray(256) { 0xff2233dd.toInt() }
        val styles = PlayerTheme.entries.map { theme ->
            val warm = com.music.ochord.ui.player.coverStops(red, theme)
            val cool = com.music.ochord.ui.player.coverStops(blue, theme)
            assertTrue(warm.all { it.red > it.blue })
            assertTrue(cool.all { it.blue > it.red })
            assertNotEquals(warm.first(), warm.last())
            warm
        }
        assertTrue(styles.distinct().size >= 5)
    }
}
