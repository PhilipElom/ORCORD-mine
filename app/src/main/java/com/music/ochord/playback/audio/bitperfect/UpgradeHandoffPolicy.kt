package com.music.ochord.playback.audio.bitperfect

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure policy governing how a proved quality upgrade is handed off from the
 * active player to the spare player.
 *
 * Enforces the strict Exclusive DAC Bit-Perfect invariant: whenever a
 * bit-perfect output is ready or actively routing samples, dual-player mixing,
 * equal-power volume ramps, and `LoudnessProcessor.setBlendTrim` headroom
 * attenuation are completely bypassed.
 */
object UpgradeHandoffPolicy {

    enum class Mode(val logName: String) {
        SEAMLESS_CROSSFADE("seamless-crossfade"),
        BIT_PERFECT_ATOMIC("bit-perfect-atomic"),
        DEFERRED_NEXT_TRACK("deferred-next-track"),
        DIRECT_REPLACE("direct-replace"),
    }

    data class BlendGains(val incoming: Float, val outgoing: Float, val headroomTrim: Float)

    fun decide(
        seamlessEnabled: Boolean,
        bitPerfectReady: Boolean,
        bitPerfectSinkActive: Boolean,
        waitForNextTrackOnDac: Boolean,
    ): Mode {
        val exclusive = bitPerfectReady || bitPerfectSinkActive
        return when {
            exclusive && waitForNextTrackOnDac -> Mode.DEFERRED_NEXT_TRACK
            exclusive -> Mode.BIT_PERFECT_ATOMIC
            seamlessEnabled -> Mode.SEAMLESS_CROSSFADE
            else -> Mode.DIRECT_REPLACE
        }
    }

    /**
     * Equal-power gains for a normal-output handoff, or hard-cut unity gains
     * (`incoming = 1f`, `outgoing = 0f`, `headroomTrim = 1f`) when bit-perfect
     * output is active so samples are never scaled or mixed.
     */
    fun blendGains(progress: Float, bitPerfectActive: Boolean): BlendGains {
        if (bitPerfectActive) {
            return BlendGains(incoming = 1f, outgoing = 0f, headroomTrim = 1f)
        }
        val t = progress.coerceIn(0f, 1f)
        val angle = t * (PI / 2.0)
        val inGain = sin(angle).toFloat()
        val outGain = cos(angle).toFloat()
        val trim = (1.0 / sqrt((inGain + outGain).coerceAtLeast(1.0f).toDouble())).toFloat()
        return BlendGains(incoming = inGain, outgoing = outGain, headroomTrim = trim)
    }

    /** Adaptive prebuffer duration in ms based on observed download throughput vs stream bitrate. */
    fun adaptivePrebufferMs(measuredBytesPerSec: Long, streamBytesPerSec: Long): Long {
        if (streamBytesPerSec <= 0L || measuredBytesPerSec <= 0L) return BASE_PREBUFFER_MS
        val ratio = measuredBytesPerSec.toDouble() / streamBytesPerSec.toDouble()
        return when {
            ratio >= 3.0 -> FAST_PREBUFFER_MS
            ratio >= 1.8 -> BASE_PREBUFFER_MS
            else -> CAUTIOUS_PREBUFFER_MS
        }
    }

    const val FAST_PREBUFFER_MS = 3_000L
    const val BASE_PREBUFFER_MS = 3_800L
    const val CAUTIOUS_PREBUFFER_MS = 5_500L
}
