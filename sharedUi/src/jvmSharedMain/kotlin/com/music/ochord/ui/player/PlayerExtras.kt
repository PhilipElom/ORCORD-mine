package com.music.ochord.ui.player

import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.ochord.data.lyrics.LyricLine
import com.music.ochord.data.lyrics.LyricWord

@Composable
internal fun Modifier.livingCover(playing: Boolean): Modifier {
    val enabled by PlayerSettings.sleeveMotion.collectAsStateWithLifecycle()
    if (!enabled) return this
    val phase = remember { Animatable(0f) }
    LaunchedEffect(playing) {
        if (playing) {
            phase.animateTo(1f, infiniteRepeatable(tween(12000, easing = FastOutSlowInEasing), RepeatMode.Reverse))
        } else phase.animateTo(0f, tween(420))
    }
    return clipToBounds().graphicsLayer {
        val t = phase.value
        scaleX = 1f + t * 0.045f
        scaleY = scaleX
        translationX = -size.width * t * 0.009f
        translationY = size.height * t * 0.006f
    }
}

private val tokens = Regex("\\S+")

internal fun wordGuideFor(source: List<LyricLine>): List<LyricLine> =
    source.mapIndexed { i, line ->
        if (line.isGap || line.words.isNotEmpty() || line.timingSource != null || line.timeMs < 0)
            return@mapIndexed line
        val end = line.sungUntilMs ?: source.getOrNull(i+1)?.timeMs ?: return@mapIndexed line
        val span = end - line.timeMs
        if (span !in 600L..12000L) return@mapIndexed line
        val matches = tokens.findAll(line.text).toList()
        if (matches.size < 2 || span < matches.size * 65L) return@mapIndexed line
        val weight = matches.sumOf { it.value.length + 1 }
        var pos = 0
        line.copy(words = matches.map {
            val start = line.timeMs + span * pos / weight
            pos += it.value.length + 1
            LyricWord(start, line.timeMs + span * pos / weight, it.value)
        })
    }
