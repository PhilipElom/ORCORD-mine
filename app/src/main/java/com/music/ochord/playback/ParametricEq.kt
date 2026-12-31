package com.music.ochord.playback

import kotlin.math.*

/** Parametric EQ read from an AutoEQ "ParametricEQ.txt" profile. */
class ParametricEq(val preampDb: Float, val bands: List<Band>) {
    enum class Type { PEAK, LOW_SHELF, HIGH_SHELF }
    data class Band(val type: Type, val hz: Float, val gainDb: Float, val q: Float)

    /** Filter memory; each processor owns one, so crossfading players don't share it. */
    class Filter(private val eq: ParametricEq, sampleRate: Int, private val channels: Int) {
        private val c = eq.bands.filter { it.hz < sampleRate * 0.49f }.map { coefficients(it, sampleRate) }
        private val z = DoubleArray(c.size * channels * 2)
        private val preamp = 10.0.pow(eq.preampDb / 20.0)

        fun matches(other: ParametricEq) = eq === other

        fun process(sample: Float, channel: Int): Float {
            var x = sample * preamp
            for (i in c.indices) {
                val k = c[i]
                val s = (i * channels + channel) * 2
                val y = k[0] * x + z[s]
                z[s] = k[1] * x - k[3] * y + z[s + 1]
                z[s + 1] = k[2] * x - k[4] * y
                x = y
            }
            return x.toFloat()
        }
    }

    companion object {
        @Volatile var active: ParametricEq? = null

        private val PREAMP = Regex("""(?i)^\s*Preamp:\s*(-?[\d.]+)\s*dB""")
        private val FILTER = Regex(
            """(?i)^\s*Filter\s*\d*:\s*ON\s+(PK|LSC?|HSC?)\s+Fc\s+([\d.]+)\s*Hz\s+Gain\s+(-?[\d.]+)\s*dB(?:\s+Q\s+([\d.]+))?"""
        )

        /** Returns null when the text holds no usable filter. */
        fun parse(text: String): ParametricEq? {
            var preamp = 0f
            val bands = mutableListOf<Band>()
            for (line in text.lineSequence()) {
                PREAMP.find(line)?.let { preamp = it.groupValues[1].toFloatOrNull() ?: 0f }
                val m = FILTER.find(line) ?: continue
                val (kind, hz, gain, q) = m.destructured
                val type = when (kind.uppercase().first()) {
                    'L' -> Type.LOW_SHELF
                    'H' -> Type.HIGH_SHELF
                    else -> Type.PEAK
                }
                val f = hz.toFloatOrNull() ?: continue
                val g = gain.toFloatOrNull() ?: continue
                if (f <= 0f) continue
                bands += Band(type, f, g.coerceIn(-30f, 30f), (q.toFloatOrNull() ?: 0.707f).coerceIn(0.1f, 20f))
            }
            return if (bands.isEmpty()) null else ParametricEq(preamp.coerceIn(-30f, 12f), bands.take(32))
        }

        /** Writes the same text format [parse] reads. */
        fun format(preampDb: Float, bands: List<Band>): String = buildString {
            append("Preamp: $preampDb dB\n")
            bands.forEachIndexed { i, b ->
                val kind = when (b.type) { Type.PEAK -> "PK"; Type.LOW_SHELF -> "LSC"; Type.HIGH_SHELF -> "HSC" }
                append("Filter ${i + 1}: ON $kind Fc ${b.hz} Hz Gain ${b.gainDb} dB Q ${b.q}\n")
            }
        }

        /** Combined level change of the bands at [hz], for drawing the curve. */
        fun responseDb(bands: List<Band>, hz: Double, rate: Int = 48000): Float {
            val w = 2 * PI * hz / rate
            var db = 0.0
            for (band in bands) {
                val k = coefficients(band, rate)
                fun power(c0: Double, c1: Double, c2: Double): Double {
                    val re = c0 + c1 * cos(w) + c2 * cos(2 * w)
                    val im = c1 * sin(w) + c2 * sin(2 * w)
                    return re * re + im * im
                }
                db += 10 * log10(power(k[0], k[1], k[2]) / power(1.0, k[3], k[4]))
            }
            return db.toFloat()
        }

        /** RBJ cookbook biquad as b0, b1, b2, a1, a2. */
        private fun coefficients(b: Band, rate: Int): DoubleArray {
            val a = 10.0.pow(b.gainDb / 40.0)
            val w = 2 * PI * b.hz / rate
            val cs = cos(w)
            val al = sin(w) / (2 * b.q)
            val r = 2 * sqrt(a) * al
            val v = when (b.type) {
                Type.PEAK -> doubleArrayOf(1 + al * a, -2 * cs, 1 - al * a, 1 + al / a, -2 * cs, 1 - al / a)
                Type.LOW_SHELF -> doubleArrayOf(
                    a * (a + 1 - (a - 1) * cs + r), 2 * a * (a - 1 - (a + 1) * cs), a * (a + 1 - (a - 1) * cs - r),
                    a + 1 + (a - 1) * cs + r, -2 * (a - 1 + (a + 1) * cs), a + 1 + (a - 1) * cs - r)
                Type.HIGH_SHELF -> doubleArrayOf(
                    a * (a + 1 + (a - 1) * cs + r), -2 * a * (a - 1 + (a + 1) * cs), a * (a + 1 + (a - 1) * cs - r),
                    a + 1 - (a - 1) * cs + r, 2 * (a - 1 - (a + 1) * cs), a + 1 - (a - 1) * cs - r)
            }
            return doubleArrayOf(v[0] / v[3], v[1] / v[3], v[2] / v[3], v[4] / v[3], v[5] / v[3])
        }
    }
}
