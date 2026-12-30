package com.music.ochord.ui.components

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.music.ochord.playback.PlaybackPosition
import com.music.ochord.ui.theme.LocalAccentColor
import androidx.compose.material3.MaterialTheme

internal fun playbackFraction(elapsed: Long, duration: Long): Float =
    if (duration <= 0L) 0f else (elapsed.toFloat() / duration).coerceIn(0f, 1f)

// Leave the capsule's rounded ends free. Only the draw pass observes playback ticks.
@Composable
internal fun BoxScope.PlaybackProgress(position: PlaybackPosition?, durationMs: Long, active: Boolean) {
    if (position == null || durationMs <= 0L || !active) return
    if (!com.music.ochord.data.settings.AppSettings.miniProgress.collectAsStateWithLifecycle().value) return
    val ink = LocalAccentColor.current
    val baseline = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    Canvas(Modifier.matchParentSize()) {
        if (size.height < 44.dp.toPx() || size.width < 130.dp.toPx()) return@Canvas
        val inset = (size.height / 2f + 6.dp.toPx()).coerceAtMost(size.width / 4f)
        val left = Offset(inset, size.height - 2.25.dp.toPx())
        val right = Offset(size.width - inset, left.y)
        val stroke = 1.75.dp.toPx()
        drawLine(baseline, left, right, stroke, StrokeCap.Round)
        val part = playbackFraction(position.positionMs, durationMs)
        if (part > 0f) {
            val rtl = layoutDirection == LayoutDirection.Rtl
            val start = if (rtl) right else left
            val end = if (rtl) left else right
            drawLine(ink, start, start + (end - start) * part, stroke, StrokeCap.Round)
        }
    }
}
