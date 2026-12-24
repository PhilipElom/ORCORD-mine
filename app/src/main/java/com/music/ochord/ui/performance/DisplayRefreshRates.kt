package com.music.ochord.ui.performance

import android.view.Display
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MIN_PERFORMANCE_REFRESH_RATE = 50
private const val MAX_REASONABLE_REFRESH_RATE = 240

/** Refresh rates the current display can actually select, normalized for UI labels. */
fun Display?.supportedPerformanceRefreshRates(): List<Int> {
    val fallback = this?.refreshRate?.roundToInt()?.coerceAtLeast(MIN_PERFORMANCE_REFRESH_RATE) ?: 60
    return this?.supportedModes
        ?.asSequence()
        ?.map { it.refreshRate.roundToInt() }
        ?.filter { it in MIN_PERFORMANCE_REFRESH_RATE..MAX_REASONABLE_REFRESH_RATE }
        ?.distinct()
        ?.sorted()
        ?.toList()
        ?.ifEmpty { listOf(fallback) }
        ?: listOf(fallback)
}

/** Maps a saved preference to a real mode, including preferences restored on another device. */
fun Display?.resolvePerformanceRefreshRate(preferred: Int): Int =
    supportedPerformanceRefreshRates().minBy { abs(it - preferred) }

/**
 * Picks the exact [Display.Mode] at the current native resolution whose refresh rate
 * best matches [preferred] (or the highest available refresh rate when [preferred] <= 0).
 * ColorOS / OxygenOS / OneUI require setting `preferredDisplayModeId` alongside
 * `preferredRefreshRate` to stay locked at 120Hz/144Hz.
 */
fun Display?.bestModeForRefreshRate(preferred: Int = 0): Display.Mode? {
    val display = this ?: return null
    val current = display.mode ?: return null
    val modes = display.supportedModes ?: return current
    val sameResolution = modes.filter {
        it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight
    }.ifEmpty { modes.toList() }
    return if (preferred <= 0) {
        sameResolution.maxByOrNull { it.refreshRate }
    } else {
        sameResolution.minByOrNull { abs(it.refreshRate - preferred.toFloat()) }
    }
}
