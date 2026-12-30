package com.music.ochord

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.shadow.DropShadowPainter
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.music.ochord.ui.player.*
import org.jetbrains.skia.Bitmap
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.roundToInt

/** Exercise the production draw modifiers with a high-contrast cover and two stationary dock slots. */
@OptIn(ExperimentalComposeUiApi::class)
class PlayerDockRenderTest {
    // Dispatch and render on one UI thread so snapshot observers run before each frame.
    @Test fun renderOpenCloseAndInterruptedDrags() = javax.swing.SwingUtilities.invokeAndWait {
        for ((side, corner) in listOf(20 to 2, 26 to 6, 34 to 17, 32 to 10, 28 to 10)) {
            checkFrames(Color.Black, 576, side, corner)
            checkFrames(Color.White, 602, side, corner)
        }
    }

    @Test fun circularMiniatureUsesSquarePreviewInLandscape() = javax.swing.SwingUtilities.invokeAndWait {
        checkFrames(Color.Black, 576, 34, 17, landscape = true)
        checkFrames(Color.White, 602, 34, 17, landscape = true)
    }

    private fun checkFrames(page: Color, pillTop: Int, thumb: Int, corner: Int, landscape: Boolean = false) {
        val inset = (38 - thumb) / 2
        val dock = PlayerDock()
        var placements = 0
        var compositions = 0
        val scene = ImageComposeScene(320, 700, Density(1f)) {
            compositions++
            val moving = remember { androidx.compose.runtime.derivedStateOf { dock.openFraction() < 1f } }
            val sleeve = rememberGraphicsLayer()
            val preview = rememberGraphicsLayer()
            val shadow = remember {
                DropShadowPainter(RoundedCornerShape(17.dp), Shadow(
                    radius = 16.dp, spread = (-3).dp, offset = DpOffset(0.dp, 7.dp),
                    color = Color(0xff0a1121),
                ))
            }
            val frame = remember { DockFrame().apply {
                this.sleeve = Rect(22f, 88f, 298f, 364f)
                landscapeArt = this.sleeve
                openRadius = 17f
            } }
            Box(Modifier.fillMaxSize().background(page)) {
                Box(Modifier.offset(15.dp, pillTop.dp).size(290.dp, 38.dp)
                    .onGloballyPositioned { dock.reportPill(it) }
                    .drawWithContent {
                        val offset = miniBarOffset(miniControlsAlpha(dock.openFraction()), size.height)
                        translate(top = offset) { this@drawWithContent.drawContent() }
                    }
                    .graphicsLayer { alpha = miniControlsAlpha(dock.openFraction()) }
                    .background(Color.Gray, RoundedCornerShape(19.dp))) {
                    Box(Modifier.offset(12.dp, inset.dp).size(thumb.dp)
                        .onGloballyPositioned { dock.reportMiniArt(it, corner.toFloat(), preview) }
                        .clip(RoundedCornerShape(corner.dp))
                        .drawWithContent {
                            if (!dock.coversMiniArt) {
                                preview.record { this@drawWithContent.drawContent() }
                                drawLayer(preview)
                            }
                        }.background(Color.Magenta))
                }
                Box(Modifier.fillMaxSize().renderPlayerDock(
                    dock, frame, sleeve, shadow, landscape, { 1f }, { .28f * dock.progress }, { landscape && dock.progress < .9f },
                ).background(Color(0xff4377cc))) {
                    Box(Modifier.offset(22.dp, 88.dp).size(276.dp)
                        .onGloballyPositioned { placements++ }
                        .recordDockSleeve(sleeve) { moving.value }
                        .background(Color.Magenta))
                }
            }
        }
        try {
            scene.render(0L).close()
            scene.render(16_000_000L).close()
            val initialLayout = placements
            val initialCompositions = compositions
            val steps = (0..100) + (99 downTo 0) + listOf(5,80,50,25,5,100,95,1,0,25,80,20,0)
            for ((i, step) in steps.withIndex()) {
                val p = step / 100f
                dock.progress = p
                androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
                val label = "thumb=$thumb top=$pillTop frame=$i p=$p"
                val left = 27f + (22f-27f)*p
                val top = (pillTop+inset)*(1f-p) + 88f*p
                val side = thumb + (276f-thumb)*p
                val cx = (left + side/2).roundToInt()
                val cy = (top + side/2).roundToInt()
                scene.render((i+2)*16_000_000L).use { image ->
                    Bitmap.makeFromImage(image).use { pixels ->
                        fun isArt(x: Int, y: Int): Boolean {
                            val rgb = pixels.getColor(x, y)
                            return (rgb shr 16 and 255) > 210 && (rgb shr 8 and 255) < 40 && (rgb and 255) > 210
                        }
                        // A duplicate, stale, absent or one-frame-late sleeve changes these runs.
                        val horizontal = (0 until 320).filter { isArt(it, cy) }
                        val vertical = (0 until 700).filter { isArt(cx, it) }
                        assertTrue(label, horizontal.isNotEmpty() && vertical.isNotEmpty())
                        assertEquals(label, left, horizontal.first().toFloat(), 1.1f)
                        assertEquals(label, top, vertical.first().toFloat(), 1.1f)
                        assertEquals(label, side, horizontal.size.toFloat(), 2f)
                        assertEquals(label, side, vertical.size.toFloat(), 2f)
                        val edge = (pillTop*(1f-p)).roundToInt()
                        if (edge > 1) assertEquals(label, pixels.getColor(0,0), pixels.getColor(160,edge-2))
                        // A magnified circular preview loses this interior corner.
                        if (landscape && p in 0.5f..0.95f) {
                            assertTrue(label, isArt((left + 12).roundToInt(), (top + 12).roundToInt()))
                        }
                        if (!landscape && p >= .25f && p <= .8f) {
                            assertNotEquals(label, pixels.getColor(0,0), pixels.getColor(160,edge+2))
                            val bottom = (top+side).roundToInt()
                            // Compare on the same row, away from the shadow. The rising edge
                            // of the pill can cross a sample taken 25px lower.
                            assertTrue(label, (pixels.getColor(cx,bottom+1) and 255) <
                                (pixels.getColor(280,bottom+1) and 255))
                        }
                    }
                }
            }
            assertEquals(initialLayout, placements)
            assertEquals(initialCompositions, compositions)
        } finally {
            scene.close()
        }
    }
}
