package com.music.ochord.playback.audio

import kotlin.math.*

enum class OrbitPreset(val label: String) {
    SOFT("Soft Orbit"), SPACE("Deep Space"), CLASSIC("Classic 8D"), CONCERT("Concert"), CUSTOM("Custom")
}
enum class OrbitSpeed(val label: String, val seconds: Float) {
    SLOW("Slow", 24f), NORMAL("Normal", 12f), FAST("Fast", 6f), CUSTOM("Custom", 0f)
}
enum class OrbitDirection(val label: String) {
    CLOCKWISE("Clockwise"), ANTICLOCKWISE("Anticlockwise"), ALTERNATING("Alternating")
}
enum class OrbitDistance(val label: String) { NEAR("Near"), MEDIUM("Medium"), FAR("Far") }

data class OrbitSettings(
    val enabled: Boolean = false,
    val headphonesOnly: Boolean = true,
    val preset: OrbitPreset = OrbitPreset.SOFT,
    val speed: OrbitSpeed = OrbitSpeed.SLOW,
    val seconds: Float = 16f,
    val direction: OrbitDirection = OrbitDirection.CLOCKWISE,
    val intensity: Int = 35,
    val distance: OrbitDistance = OrbitDistance.NEAR,
    val reverb: Int = 8,
) {
    fun select(choice: OrbitPreset): OrbitSettings {
        val base = OrbitSettings(enabled, headphonesOnly, choice)
        return when (choice) {
            OrbitPreset.SOFT -> base
            OrbitPreset.SPACE -> base.copy(distance = OrbitDistance.FAR, intensity = 84, reverb = 52)
            OrbitPreset.CLASSIC -> base.copy(speed = OrbitSpeed.NORMAL, intensity = 75,
                distance = OrbitDistance.MEDIUM, reverb = 15)
            OrbitPreset.CONCERT -> base.copy(direction = OrbitDirection.ALTERNATING,
                intensity = 45, distance = OrbitDistance.MEDIUM, reverb = 39)
            OrbitPreset.CUSTOM -> copy(preset = choice)
        }
    }

    fun allowed(headphones: Boolean, exclusive: Boolean) =
        enabled && !exclusive && (!headphonesOnly || headphones)
}

/** Stereo float DSP. One instance per decoder. All delay storage is allocated at configure time. */
internal class OrbitProcessor {
    private var rate = 0
    private var left = FloatArray(0)
    private var right = FloatArray(0)
    private var roomL = FloatArray(0)
    private var roomR = FloatArray(0)
    private var cursor = 0
    private var lPos = 0
    private var rPos = 0
    private var phase = 0.0
    private var travel = 0.0
    private var fade = 0f
    private var depth = 0f
    private var room = 0f
    private var far = 0f
    private var lowL = 0f
    private var lowR = 0f
    private var velocity = 0.0
    private var smooth = 0f

    fun configure(sampleRate: Int, channels: Int) {
        rate = if (channels == 2 && sampleRate in 8000..768000) sampleRate else 0
        if (rate > 0) {
            left = FloatArray(rate / 1000 + 4)
            right = FloatArray(left.size)
            roomL = FloatArray((rate * .0311).roundToInt())
            roomR = FloatArray((rate * .0437).roundToInt())
            smooth = 1f / (.035f * rate)
        }
        flush()
    }

    fun flush() {
        left.fill(0f)
        right.fill(0f)
        roomL.fill(0f)
        roomR.fill(0f)
        cursor = 0
        lPos = 0
        rPos = 0
        phase = 0.0
        travel = 0.0
        velocity = 0.0
        lowL = 0f
        lowR = 0f
        fade = 0f
        depth = 0f
        room = 0f
        far = 0f
    }

    private fun delayed(buffer: FloatArray, delay: Float): Float {
        val whole = delay.toInt()
        var i = cursor - whole
        if (i < 0) i += buffer.size
        val j = if (i == 0) buffer.lastIndex else i - 1
        return buffer[i] + (buffer[j] - buffer[i]) * (delay - whole)
    }

    fun process(block: AudioBlock, config: OrbitSettings, active: Boolean): Boolean {
        if (rate == 0 || block.channelCount != 2 || (!active && fade == 0f)) return false
        val samples = block.samples
        val seconds = if (config.speed == OrbitSpeed.CUSTOM) config.seconds else config.speed.seconds
        val step = 2 * PI / (rate * seconds.coerceIn(3f, 60f))
        val gainStep = 1f / (.12f * rate)
        val targetDepth = config.intensity.coerceIn(0,100) * .01f
        val targetRoom = config.reverb.coerceIn(0,100) * .01f
        val targetFar = config.distance.ordinal * .5f
        val filter = 1f - exp(-2f * PI.toFloat() * 3000f / rate)
        for (frame in 0 until block.frameCount) {
            fade = if (active) min(1f, fade + gainStep) else max(0f, fade - gainStep)
            if (fade == 0f) {
                flush()
                break
            }
            depth += (targetDepth - depth) * smooth
            room += (targetRoom - room) * smooth
            far += (targetFar - far) * smooth
            val direction = when (config.direction) {
                OrbitDirection.CLOCKWISE -> 1.0
                OrbitDirection.ANTICLOCKWISE -> -1.0
                OrbitDirection.ALTERNATING -> if (travel < 2 * PI) 1.0 else -1.0
            }
            velocity += (direction * step - velocity) * smooth
            travel += step
            if (travel >= 4 * PI) travel -= 4 * PI
            phase += velocity
            if (abs(phase) >= 2 * PI) phase %= 2 * PI
            val pan = sin(phase).toFloat() * depth
            val rear = (1f - cos(phase).toFloat()) * .5f * depth
            val i = frame * 2
            val a = samples[i]
            val b = samples[i+1]
            // Move a portion of the stereo pair across the head, preserving stereo detail.
            val blend = depth * .32f
            left[cursor] = a + (b - a) * blend
            right[cursor] = b + (a - b) * blend
            val lag = rate * .00064f
            val x = delayed(left, max(0f, pan) * lag)
            val y = delayed(right, max(0f, -pan) * lag)
            if (++cursor == left.size) cursor = 0
            lowL += filter * (x - lowL)
            lowR += filter * (y - lowR)
            // High frequencies attenuate at the far ear and behind the listener.
            val shade = .32f * rear + .12f * far
            val scale = 1f - .19f * far - .09f * rear
            val l = (x + (lowL-x) * (shade + .48f * max(0f,pan))) * sqrt(1f-.78f*pan) * scale
            val r = (y + (lowR-y) * (shade + .48f * max(0f,-pan))) * sqrt(1f+.78f*pan) * scale
            val echoL = roomL[lPos]
            val echoR = roomR[rPos]
            val decay = .36f + .22f * far
            roomL[lPos] = l + (echoL + echoR) * decay * .7071f
            roomR[rPos] = r + (echoL - echoR) * decay * .7071f
            if (++lPos == roomL.size) lPos = 0
            if (++rPos == roomR.size) rPos = 0
            val wet = room * .33f
            samples[i] = a + fade * (l + wet * (echoL - l) - a)
            samples[i+1] = b + fade * (r + wet * (echoR - r) - b)
        }
        return true
    }
}
