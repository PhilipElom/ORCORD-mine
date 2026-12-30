package com.music.ochord

import com.music.ochord.ui.performance.requestFastFrames
import com.music.ochord.ui.player.settlePlayerOpen
import com.music.ochord.ui.player.dockSpring
import com.music.ochord.ui.player.dockVelocity
import com.music.ochord.ui.player.dragProgress
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.runtime.BroadcastFrameClock
import com.music.ochord.ui.player.PlayerDock
import com.music.ochord.ui.player.PlayerSheetMotion
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Test

class DisplayAndDockTest {
    @Test fun interruptedDragStaysUnderTheFinger() {
        for (travel in listOf(1920f, 2307f, 2406f)) {
            var p = 1f
            for (target in listOf(.8f,.5f,.25f,.05f,0f,.05f,.25f,.5f,.8f,1f)) {
                val delta = (p - target) * travel
                p = dragProgress(p, delta, travel)
                assertEquals(target, p, .000001f)
            }
        }
    }

    @Test fun releasesNeverOvershootOrLeaveASpringTail() {
        for (hz in listOf(60,90,120,144)) for (stiffness in listOf(750f,1600f,3500f)) {
            for (target in listOf(0f,1f)) for (start in listOf(.001f,.05f,.25f,.5f,.8f,.999f,1f-target)) {
                for (speed in listOf(-12f,0f,12f)) {
                    val animation = TargetBasedAnimation(
                        dockSpring(stiffness, 2406f), Float.VectorConverter, start, target,
                        dockVelocity(start, target, speed, stiffness),
                    )
                    var previous = start
                    var time = 0L
                    while (time < animation.durationNanos) {
                        val p = animation.getValueFromNanos(time)
                        assertTrue(p in 0f..1f)
                        assertTrue(if (target == 1f) p >= previous-.000001f else p <= previous+.000001f)
                        previous = p
                        time += 1_000_000_000L / hz
                    }
                    assertEquals(target, animation.getValueFromNanos(time), 0f)
                    assertTrue(kotlin.math.abs(previous - target)*2406f < 1.1f)
                }
            }
        }
    }

    @Test fun interruptedSpringsCannotDismissTheReopenedPlayer() {
        val clock = BroadcastFrameClock()
        runBlocking(clock) {
            var shown = true
            var dismissals = 0
            val dock = PlayerDock()
            val motion = PlayerSheetMotion(this, dock, { shown }) {
                shown = it
                if (!shown) dismissals++
            }
            // Without a window the controller uses unit travel.
            motion.flingVelocity = 1f
            motion.onSheetShown()
            var frame = 0L
            suspend fun tick() {
                yield()
                clock.sendFrame(++frame * 8_333_333L)
                yield()
            }
            try {
                repeat(40) {
                    motion.drag(.15f)
                    motion.release(2f)
                    tick()
                    tick()
                    val caught = dock.progress
                    assertTrue(caught > 0f && caught < .85f)
                    motion.drag(-.05f)
                    assertEquals(caught + .05f, dock.progress, .00001f)
                    tick()
                    assertEquals(caught + .05f, dock.progress, .00001f)
                    assertTrue(shown)
                    motion.drag(-1f)
                }
                assertEquals(0, dismissals)
                motion.drag(.15f)
                motion.release(2f)
                repeat(120) { tick() }
                assertEquals(1, dismissals)
                assertFalse(shown)
                assertEquals(0f, dock.progress, 0f)
            } finally {
                motion.onSheetGone()
            }
        }
    }

    @Test fun boostRequiresInteractionAndNormalPower() {
        assertTrue(requestFastFrames(true,true,false,true))
        assertFalse(requestFastFrames(true,true,true,true))
        assertFalse(requestFastFrames(true,false,false,true))
        assertFalse(requestFastFrames(true,true,false,false))
        assertFalse(requestFastFrames(false,true,false,true))
    }
    @Test fun playerSnapsAccordingToReleaseDirection() {
        assertTrue(settlePlayerOpen(850f,1000f,-1450f,1200f))
        assertFalse(settlePlayerOpen(100f,1000f,1300f,1200f))
        assertTrue(settlePlayerOpen(522f,1000f,-300f,1200f))
        assertFalse(settlePlayerOpen(478f,1000f,300f,1200f))
    }
    @Test fun settledAndUnmeasuredBoundsAreSafe() {
        assertTrue(settlePlayerOpen(0f,1000f,0f,1200f))
        assertFalse(settlePlayerOpen(1000f,1000f,0f,1200f))
        assertFalse(settlePlayerOpen(0f,0f,0f,1200f))
    }
}
