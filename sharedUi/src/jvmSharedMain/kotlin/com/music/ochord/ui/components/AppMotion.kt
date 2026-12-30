package com.music.ochord.ui.components

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single app-wide animation-spec helper driven by the "App Animation Speed"
 * setting (0 = Slow, 1 = Classic, 2 = Smooth, 3 = Snappy, 4 = Fast).
 *
 * Player transitions, popups, 3-dot menus, long-press context menus, Settings
 * menus, account-switch sheets, dialogs, and bottom sheets all read from here
 * so changing the preset adjusts motion feel consistently across the app.
 */
object AppMotion {
    var windowScaled = false
    private val _level = MutableStateFlow(2)
    val level: StateFlow<Int> = _level.asStateFlow()

    /** Callback wired by Android host to open audio/playback quality settings from the player badge dialog. */
    var onOpenAudioQualitySettings: (() -> Unit)? = null

    fun setLevel(value: Int) {
        _level.value = value.coerceIn(0, 4)
    }

    /** Critically-damped spring stiffness for full-screen player ↔ mini-player slide. */
    fun slideStiffness(preset: Int = _level.value): Float = when (if (windowScaled) 2 else preset) {
        0 -> 300f   // Slow
        1 -> 440f   // Classic
        2 -> 640f   // Smooth
        3 -> 920f   // Snappy
        4 -> 1400f  // Fast
        else -> 640f
    }

    /** Spring spec for popups, 3-dot dropdowns, and dialogs. */
    fun <T> popupSpring(preset: Int = _level.value): SpringSpec<T> {
        val stiffness = when (if (windowScaled) 2 else preset) {
            0 -> 260f
            1 -> 400f
            2 -> 600f
            3 -> 920f
            4 -> 1450f
            else -> 600f
        }
        return spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness)
    }

    /** Slightly lively spring spec for held long-press context menus. */
    fun <T> contextSpring(preset: Int = _level.value): SpringSpec<T> {
        val stiffness = when (if (windowScaled) 2 else preset) {
            0 -> 240f
            1 -> 340f
            2 -> 460f
            3 -> 780f
            4 -> 1250f
            else -> 460f
        }
        return spring(dampingRatio = 0.76f, stiffness = stiffness)
    }

    fun enterDurationMs(preset: Int = _level.value): Int = when (if (windowScaled) 2 else preset) {
        0 -> 360
        1 -> 260
        2 -> 190
        3 -> 135
        4 -> 90
        else -> 190
    }

    fun exitDurationMs(preset: Int = _level.value): Int = when (if (windowScaled) 2 else preset) {
        0 -> 280
        1 -> 210
        2 -> 160
        3 -> 115
        4 -> 75
        else -> 160
    }

    fun <T> enterTween(
        preset: Int = _level.value,
        easing: Easing = FastOutSlowInEasing,
    ): TweenSpec<T> = tween(durationMillis = enterDurationMs(preset), easing = easing)

    fun <T> exitTween(
        preset: Int = _level.value,
        easing: Easing = FastOutSlowInEasing,
    ): TweenSpec<T> = tween(durationMillis = exitDurationMs(preset), easing = easing)
}
