package com.music.ochord.playback

import kotlin.math.abs
import kotlin.math.sqrt

internal data class BeatProfile(val periodMs: Int, val rms: Float)

// One sink owns one envelope. Decode callbacks never lock, allocate or retain PCM.
// Only block energy is shared, in 10 ms bins. The controller analyses completed windows.
internal class EnergyWindow {
    private var id: String? = null
    private var count = 0
    private var sum = 0f
    private var index = 0
    private val bins = arrayOf(FloatArray(800), FloatArray(800))
    private var slot = 0

    fun feed(track: String, samples: FloatArray, frames: Int, channels: Int, rate: Int) {
        if (id != track) {
            id = track
            count = 0
            sum = 0f
            index = 0
        }
        val stride = (rate / 100).coerceAtLeast(1)
        var frame = 0
        while (frame < frames) {
            val stop = minOf(frames, frame + stride - count)
            while (frame < stop) {
                val s = samples[frame * channels]
                sum += s * s
                frame++
                count++
            }
            if (count >= stride) {
                bins[slot][index++] = sqrt(sum / count)
                count = 0
                sum = 0f
                if (index == bins[slot].size) {
                    SmartFade.publish(track, bins[slot])
                    slot = 1 - slot
                    index = 0
                }
            }
        }
    }
}

internal object SmartFade {
    @Volatile var listening: String? = null
    @Volatile private var ready: FloatArray? = null
    @Volatile private var owner: String? = null
    private val recent = LinkedHashMap<String, BeatProfile>()

    fun publish(id: String, levels: FloatArray) {
        if (id != listening) return
        owner = id
        ready = levels
    }

    // Called on the playback controller thread. Keep only measured tempo and level.
    fun observe(track: String?) {
        val window = ready
        if (window != null) {
            ready = null
            val id = owner
            if (id != null && id == listening) {
                recent.remove(id)
                recent[id] = analyse(window)
                if (recent.size > 128) recent.remove(recent.keys.first())
            }
        }
        listening = track
    }

    fun analyse(levels: FloatArray): BeatProfile {
        var power = 0f
        var weight = 0f
        val onset = FloatArray(levels.size)
        for (i in levels.indices) {
            power += levels[i] * levels[i]
            if (i > 0) {
                val rise = (levels[i] - levels[i-1]).coerceAtLeast(0f)
                onset[i] = rise
                weight += rise * rise
            }
        }
        var best = weight * 0.24f
        var period = 0
        for (lag in 32..92) {
            var score = 0f
            for (i in lag until onset.size) score += onset[i] * onset[i-lag]
            if (score > best) {
                best = score
                period = lag * 10
            }
        }
        return BeatProfile(period, sqrt(power / levels.size.coerceAtLeast(1)))
    }

    fun bias(current: String?, next: String?): Float {
        val a = recent[current]?.rms ?: return 0f
        val b = recent[next]?.rms ?: return 0f
        return ((a - b) * 2f).coerceIn(-0.35f, 0.35f)
    }

    // Delay a stronger incoming signal or advance a quieter one, keeping both endpoints exact.
    fun progress(t: Float, bias: Float): Float = t + bias.coerceIn(-0.35f, 0.35f) * t * (1f - t)

    fun duration(maxMs: Long, length: Long, current: String?, next: String?) =
        overlap(maxMs, length, recent[current], recent[next])

    fun overlap(maxMs: Long, length: Long, out: BeatProfile?, incoming: BeatProfile?): Long {
        val cap = minOf(maxMs, length / 5).coerceAtLeast(0L)
        if (out == null || cap < 500) return cap
        val mismatch = incoming != null && (
            abs(out.rms - incoming.rms) > 0.12f ||
                (out.periodMs > 0 && incoming.periodMs > 0 && abs(out.periodMs - incoming.periodMs) > out.periodMs / 6))
        val target = when {
            mismatch -> cap / 2
            out.rms > 0.19f -> cap * 2 / 3
            out.rms < 0.055f -> cap
            else -> cap * 5 / 6
        }
        val beat = out.periodMs
        return if (beat > 0 && target >= beat * 2) target / (beat * 2) * (beat * 2) else target
    }
}

internal fun albumSequence(a: com.music.ochord.data.model.Song, b: com.music.ochord.data.model.Song): Boolean {
    if (a.videoId == b.videoId) return false
    val same = if (!a.albumId.isNullOrBlank() && !b.albumId.isNullOrBlank()) a.albumId == b.albumId
        else !a.albumName.isNullOrBlank() && a.albumName.equals(b.albumName, true) &&
            a.artist.isNotBlank() && a.artist.equals(b.artist, true)
    if (!same) return false
    val first = a.trackNumber
    val next = b.trackNumber
    return if (first != null && next != null) next == first + 1
        else !a.albumId.isNullOrBlank() && a.albumId == b.albumId &&
            (a.playbackSourceId == a.albumId || (a.playbackSourceId == null && b.playbackSourceId == null))
}
