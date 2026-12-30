package com.music.ochord.ui.player

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.WindowInfo
import com.music.ochord.data.settings.AppSettings
import com.music.ochord.ui.components.AppMotion
import com.music.ochord.ui.components.MiniPlayerPull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/** One clock for taps, flings and interrupted drags. The player never moves its input surface. */
@Stable
class PlayerSheetMotion(
    private val scope: CoroutineScope,
    private val dock: PlayerDock,
    private val shown: () -> Boolean,
    private val setShown: (Boolean) -> Unit,
) : MiniPlayerPull {
    var windowInfo: WindowInfo? = null
    var flingVelocity = 0f

    private var settle: Job? = null
    private var closing = false
    private var dragging = false
    private var pullStartNanos = 0L
    private var pullStartAt = 0f
    private var travel = 1f

    private fun distance() = dock.travelPx((windowInfo?.containerSize?.height ?: 1).toFloat())

    fun onSheetShown() {
        // A widget, restored state or deep link can also request the player directly.
        if (!dragging && settle?.isActive != true) dock.progress = 1f
    }

    fun onSheetGone() {
        settle?.cancel()
        settle = null
        dragging = false
        closing = false
        dock.progress = 0f
    }

    fun open() {
        if (shown() && !closing && !dragging) return
        if (!shown()) {
            dock.progress = 0f
            setShown(true)
        }
        settleTo(open = true)
    }

    fun close() {
        if (!shown() || closing) return
        if (!dock.attached && !dragging) {
            onSheetGone()
            setShown(false)
        } else {
            settleTo(open = false)
        }
    }

    private fun catchMotion() {
        settle?.cancel()
        settle = null
        closing = false
        dragging = true
        travel = distance()
        pullStartAt = dock.progress
        pullStartNanos = System.nanoTime()
    }

    override fun drag(delta: Float) {
        if (!dragging) {
            if (!shown()) {
                if (delta >= 0f) return
                dock.progress = 0f
                setShown(true)
            }
            catchMotion()
        }
        dock.progress = dragProgress(dock.progress, delta, travel)
    }

    override fun release(velocity: Float) {
        if (!dragging) return
        val seconds = (System.nanoTime() - pullStartNanos) / 1e9f
        val average = if (seconds > 0f) (pullStartAt - dock.progress) * travel / seconds else 0f
        val speed = if (seconds < .12f && velocity * average >= 0f && abs(average) > abs(velocity)) average else velocity
        val open = settlePlayerOpen((1f - dock.progress) * travel, travel, speed, flingVelocity)
        settleTo(open, speed)
    }

    private fun settleTo(open: Boolean, speed: Float = 0f) {
        settle?.cancel()
        dragging = false
        closing = !open
        val target = if (open) 1f else 0f
        settle = scope.launch(com.music.ochord.OchordApplication.playerScale) {
            // Never run the spring into an empty first frame. Cancellation has no
            // completion handler that can dismiss a newly grabbed player.
            if (open) snapshotFlow { dock.attached }.first { it }
            val from = dock.progress
            if (from != target) {
                val travelPx = distance()
                val stiffness = AppMotion.slideStiffness(AppSettings.playerAnimationSpeed.value) * 2.5f
                animate(
                    initialValue = from,
                    targetValue = target,
                    initialVelocity = dockVelocity(from, target, -speed / travelPx, stiffness),
                    animationSpec = dockSpring(stiffness, travelPx),
                ) { value, _ -> dock.progress = value.coerceIn(0f, 1f) }
            }
            dock.progress = target
            closing = false
            if (!open) setShown(false)
        }
    }

    // Children (seek, track swipe, queue, lyrics) get first refusal at rest.
    // Catch an in-flight spring on DOWN, before a control can steal the reversal.
    fun gestures(): Modifier = Modifier.pointerInput(this) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val catching = settle?.isActive == true
            if (catching) {
                catchMotion()
                down.consume()
            }
            val pass = if (catching) PointerEventPass.Initial else PointerEventPass.Main
            val tracker = VelocityTracker()
            tracker.addPointerInputChange(down)
            var started = false
            var previous = down.position
            while (true) {
                val change = awaitPointerEvent(pass).changes.firstOrNull { it.id == down.id } ?: break
                // A child may have consumed DOWN for a click. Only its first
                // consumed move claims a competing drag.
                if (!change.previousPressed) continue
                if (!change.pressed || (!catching && change.isConsumed)) break
                tracker.addPointerInputChange(change)
                val displacement = change.position - down.position
                if (!started) {
                    if (displacement.getDistance() < viewConfiguration.touchSlop) continue
                    if (abs(displacement.x) > abs(displacement.y) || (!catching && displacement.y < 0f)) break
                    started = true
                }
                change.consume()
                drag(change.position.y - previous.y)
                previous = change.position
            }
            if (started) {
                release(tracker.calculateVelocity().y)
            } else if (catching) {
                settleTo(open = true)
            }
        }
    }
}

internal fun dragProgress(p: Float, deltaPx: Float, travelPx: Float) =
    (p - deltaPx / travelPx).coerceIn(0f, 1f)

internal fun dockSpring(stiffness: Float, travelPx: Float) = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = stiffness,
    visibilityThreshold = .25f / travelPx,
)

// The critical solution reaches its target monotonically if v0 <= omega * remaining distance.
internal fun dockVelocity(from: Float, target: Float, velocity: Float, stiffness: Float): Float {
    val limit = (target - from) * sqrt(stiffness)
    return velocity.coerceIn(minOf(0f, limit), maxOf(0f, limit))
}

internal fun settlePlayerOpen(held: Float, travel: Float, speed: Float, threshold: Float): Boolean {
    if (travel <= 0f || !travel.isFinite()) return false
    if (threshold > 0f && abs(speed) >= threshold) return speed < 0f
    return held + speed * 0.095f < travel * 0.5f
}
