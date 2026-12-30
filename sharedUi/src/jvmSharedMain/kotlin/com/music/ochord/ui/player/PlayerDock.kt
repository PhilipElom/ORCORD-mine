package com.music.ochord.ui.player

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.toSize
import kotlin.math.sqrt

/** Both ends live in the activity's root. Only placement can change the destination. */
@Stable
class PlayerDock {
    var progress by mutableFloatStateOf(0f)
    var attached by mutableStateOf(false)
        internal set

    private var pillOwner: LayoutCoordinates? = null
    private var artOwner: LayoutCoordinates? = null
    internal var pill by mutableStateOf<Rect?>(null)
        private set
    private var slot by mutableStateOf<Rect?>(null)
    internal var cornerPx by mutableFloatStateOf(0f)
        private set
    internal val thumbnail by derivedStateOf {
        val bar = pill
        val rect = slot
        if (bar == null || rect == null) null else fitThumbnail(bar, rect, cornerPx)
    }

    val thumbnailShift: Offset
        get() {
            val measured = slot ?: return Offset.Zero
            val target = thumbnail ?: return Offset.Zero
            return target.topLeft - measured.topLeft
        }

    internal var preview: GraphicsLayer? = null
        private set

    private fun LayoutCoordinates.rootRect() = Rect(localToRoot(Offset.Zero), size.toSize())

    fun reportPill(coordinates: LayoutCoordinates) {
        pillOwner = coordinates
        pill = coordinates.rootRect()
    }

    fun releasePill(coordinates: LayoutCoordinates) {
        if (pillOwner === coordinates) {
            pillOwner = null
            pill = null
        }
    }

    fun reportMiniArt(coordinates: LayoutCoordinates, radiusPx: Float, layer: GraphicsLayer) {
        artOwner = coordinates
        slot = coordinates.rootRect()
        cornerPx = radiusPx
        preview = layer
    }

    fun releaseMiniArt(coordinates: LayoutCoordinates) {
        if (artOwner === coordinates) {
            artOwner = null
            slot = null
            preview = null
        }
    }

    // Mapping a delta to the actual top-edge travel keeps the sheet under the finger.
    fun travelPx(viewportHeight: Float): Float =
        pill?.top?.takeIf { it > 0f } ?: viewportHeight.coerceAtLeast(1f)

    fun openFraction() = if (attached) progress else 0f

    private val inFlight = derivedStateOf { openFraction() > 0f }
    val coversMiniArt: Boolean get() = inFlight.value
}

val LocalPlayerDock = staticCompositionLocalOf<PlayerDock?> { null }

// The optional content-position slider can put a thumbnail inside a pill's
// curved end. Move only invalid placements to the closest fully visible point.
// Apply the same correction to the idle cover and the moving endpoint.
internal fun fitThumbnail(pill: Rect, slot: Rect, corner: Float): Rect {
    val y = slot.top.coerceIn(pill.top, maxOf(pill.top, pill.bottom - slot.height))
    val radius = minOf(pill.height, pill.width) * .5f
    val inner = (radius - corner).coerceAtLeast(0f)
    val gap = minOf(y - pill.top, pill.bottom - y - slot.height)
    val dy = (inner - gap).coerceAtLeast(0f)
    val inset = inner - sqrt((inner*inner - dy*dy).coerceAtLeast(0f))
    val left = pill.left + inset
    val right = pill.right - inset - slot.width
    val x = slot.left.coerceIn(left, maxOf(left, right))
    return if (x == slot.left && y == slot.top) slot else Rect(Offset(x, y), slot.size)
}

/** A single viewport-space transform. Never round the sheet and sleeve independently. */
internal class DockGeometry {
    var sheet = Rect.Zero
        private set
    var art = Rect.Zero
        private set
    var sheetRadius = 0f
        private set
    var artRadius = 0f
        private set

    fun update(
        p: Float, viewport: Size, pill: Rect, thumb: Rect, expanded: Rect,
        thumbCorner: Float, expandedCorner: Float,
    ) {
        sheet = lerp(pill, Rect(Offset.Zero, viewport), p)
        art = lerp(thumb, expanded, p)
        sheetRadius = minOf(pill.width, pill.height) * .5f * (1f - p)
        artRadius = (thumbCorner + (expandedCorner - thumbCorner) * p)
            .coerceIn(0f, minOf(art.width, art.height) * .5f)
    }
}

internal fun dockSmoothStep(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal fun dockOverlayAlpha(p: Float) = p * (2f - p)
internal fun dockControlsAlpha(p: Float) = dockSmoothStep((p - .35f) / .5f)
fun miniControlsAlpha(p: Float) = dockSmoothStep(1f - p / .35f)

// Draw from above the resting position. The artwork always uses the unshifted slot.
fun miniBarOffset(reveal: Float, height: Float) = -.5f * height * (1f - reveal.coerceIn(0f, 1f))
fun barReveal(open: Float) = 1f - open.coerceIn(0f, 1f)
