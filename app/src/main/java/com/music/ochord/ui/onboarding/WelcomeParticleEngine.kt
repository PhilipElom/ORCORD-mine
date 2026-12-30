package com.music.ochord.ui.onboarding

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.*
import kotlin.random.Random

internal fun welcomePhase(seconds: Float, welcome: Boolean) = when {
    !welcome -> 4
    seconds < 2.2f -> 0
    seconds < 6.2f -> 1
    seconds < 9.6f -> 2
    else -> 3
}

internal fun grooveRadius(index: Int, noise: Float) = 57 + index % 28 * 2.5f + noise * .8f - .4f

internal fun clearOfLogo(dx: Float, dy: Float, unit: Float, radius: Float): Boolean {
    val guard = 40 * unit + radius
    return dx*dx + dy*dy >= guard*guard
}

internal class WelcomeParticleEngine(
    width: Int, height: Int, private val dp: Float, private val count: Int,
    private val preset: WelcomeParticlePreset, lines: List<String>, font: Typeface?,
    private val cx: Float, private val recordY: Float, private val unit: Float,
) {
    private val x = FloatArray(count)
    private val y = FloatArray(count)
    private val vx = FloatArray(count)
    private val vy = FloatArray(count)
    private val size = FloatArray(count)
    private val alpha = FloatArray(count)
    private val seed = FloatArray(count)
    private val colorIdx = IntArray(count)
    private val dustX = FloatArray(count)
    private val dustY = FloatArray(count)
    private val cymX = FloatArray(count)
    private val cymY = FloatArray(count)
    private val cymRing = IntArray(count)
    private val cymAngle = FloatArray(count)
    private val cymKind = IntArray(count)
    private val textX = FloatArray(count)
    private val textY = FloatArray(count)
    private val vinylR = FloatArray(count)
    private val vinylAngle = FloatArray(count)
    private val vinylKind = IntArray(count)
    private val cy = height * .46f
    private val mid = width * .5f
    // Factor each moving angle into a fixed particle basis and a per-frame rotation.
    private val sinSeed = FloatArray(count)
    private val cosSeed = FloatArray(count)
    private val recordCos = FloatArray(count)
    private val recordSin = FloatArray(count)
    private val specCos = FloatArray(count)
    private val specSin = FloatArray(count)
    private val waveCos = FloatArray(count)
    private val waveSin = FloatArray(count)
    private val breath = FloatArray(8)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        val random = Random(728)
        val dim = min(width, height).toFloat()
        val outer = min(dim * .42f, height * .27f)
        val waveGap = min(24 * dp, height * .04f)
        for (i in 0 until count) {
            val angle = i * 2.39996f
            seed[i] = random.nextFloat() * 6.283185f
            random.nextInt(5) // Preserve the established deterministic sequence.
            val radius = random.nextFloat().pow(.72f) * dim * .5f
            dustX[i] = cos(angle) * radius
            dustY[i] = sin(angle) * radius * 1.25f
            x[i] = mid + dustX[i] * 1.7f
            y[i] = cy + dustY[i] * 1.7f
            if (i < count * .68f) {
                val ring = i % 8
                cymRing[i] = ring
                val t = seed[i]
                val mod = min(if (ring < 4) (7 + ring * 2.2f) * dp else 12 * dp, dim * .045f)
                val r = 22 * dp + (outer - 22 * dp) * ring / 7 + mod * sin(preset.petals * t)
                cymX[i] = r * cos(t)
                cymY[i] = r * sin(t)
            } else {
                val row = i % 6
                val fx = random.nextFloat()
                cymKind[i] = 1
                cymX[i] = width * (.05f + .9f * fx)
                cymY[i] = cy + (if (row < 3) -1 else 1) * (outer + (row % 3 + 1.6f) * waveGap)
                cymAngle[i] = fx * PI.toFloat() * preset.petals + row
            }
            vinylAngle[i] = random.nextFloat() * 6.283185f
            if (i < count / 5) {
                vinylR[i] = (40 + 15 * random.nextFloat()) * unit
            } else {
                vinylKind[i] = 1
                vinylR[i] = grooveRadius(i, random.nextFloat()) * unit
            }
            sinSeed[i] = sin(seed[i])
            cosSeed[i] = cos(seed[i])
            recordCos[i] = vinylR[i] * cos(vinylAngle[i])
            recordSin[i] = vinylR[i] * sin(vinylAngle[i])
            specCos[i] = cos(2 * vinylAngle[i] - .8f)
            specSin[i] = sin(2 * vinylAngle[i] - .8f)
            waveCos[i] = cos(cymAngle[i])
            waveSin[i] = sin(cymAngle[i])
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = font
                textAlign = Paint.Align.CENTER
                textSize = min(width.toFloat(), height * 1.4f) * if (lines.size >= 3) .088f else .094f
            }
            ink.textSize *= min(1f, width * .91f / lines.maxOf { ink.measureText(it) })
            lines.forEachIndexed { i, line ->
                canvas.drawText(line, mid, cy + (i - (lines.size - 1) / 2f) * ink.textSize * 1.17f -
                    (ink.ascent() + ink.descent()) / 2, ink)
            }
            // Reservoir sampling keeps the scratch space bounded even on large tablets.
            val row = IntArray(width)
            var hits = 0
            val stride = if (width > 1300) 4 else 3
            for (py in 0 until height step stride) {
                bitmap.getPixels(row, 0, width, 0, py, width, 1)
                for (px in 0 until width step stride) if (row[px] ushr 24 > 140) {
                    val slot = if (++hits <= count) hits - 1 else random.nextInt(hits)
                    if (slot < count) {
                        textX[slot] = px.toFloat()
                        textY[slot] = py.toFloat()
                    }
                }
            }
            for (i in 0 until count) {
                val k = i % max(1, hits)
                textX[i] = (if (hits == 0) mid + dim * .35f * cos(seed[i]) else textX[k]) + random.nextFloat()*2.6f-1.3f
                textY[i] = (if (hits == 0) cy + dim * .2f * sin(seed[i]) else textY[k]) + random.nextFloat()*2.6f-1.3f
            }
        } finally {
            bitmap.recycle()
        }
    }

    fun step(dt: Float, timeSec: Float, phase: Int, pointerX: Float, pointerY: Float, pointerActive: Boolean) {
        val frames = dt.coerceIn(0f, .05f) * 60
        val ease = when (phase) { 1 -> .095f; 2 -> .14f; 3 -> .105f; else -> .045f }
        val damping = .72f.pow(frames)
        val t = if (phase == 4) timeSec * .22f else timeSec
        val spin = t * .42f
        val turn = t * .24f
        val c = cos(turn)
        val s = sin(turn)
        val touch = dp * 68
        val glowS = sin(t * 3)
        val glowC = cos(t * 3)
        val grooveS = sin(spin * .45f)
        val grooveC = cos(spin * .45f)
        val collarS = sin(spin * .72f)
        val collarC = cos(spin * .72f)
        val specS = sin(spin * .9f)
        val specC = cos(spin * .9f)
        val rowS = sin(t * 2.6f)
        val rowC = cos(t * 2.6f)
        if (phase == 1) for (ring in breath.indices) {
            breath[ring] = 1 + .034f * sin(t * 3 + ring * .5f)
        }
        for (i in 0 until count) {
            val tx: Float
            val ty: Float
            when (phase) {
                1 -> if (cymKind[i] == 0) {
                    val scale = breath[cymRing[i]]
                    tx = mid + cymX[i] * scale
                    ty = cy + cymY[i] * scale
                } else {
                    tx = cymX[i]
                    ty = cymY[i] + 14 * dp * (waveSin[i] * rowC + waveCos[i] * rowS)
                }
                2 -> { tx = textX[i]; ty = textY[i] }
                3 -> {
                    val rs = if (vinylKind[i] == 0) collarS else grooveS
                    val rc = if (vinylKind[i] == 0) collarC else grooveC
                    tx = cx + recordCos[i] * rc - recordSin[i] * rs
                    ty = recordY + recordSin[i] * rc + recordCos[i] * rs
                }
                else -> {
                    tx = mid + dustX[i] * c - dustY[i] * s
                    ty = cy + dustY[i] * c + dustX[i] * s
                }
            }
            if (dt == 0f) {
                x[i] = tx
                y[i] = ty
                vx[i] = 0f
                vy[i] = 0f
            } else {
                if (pointerActive) {
                    val dx = x[i] - pointerX
                    val dy = y[i] - pointerY
                    val squared = dx*dx + dy*dy
                    if (squared > 0f && squared < touch*touch) {
                        val dist = sqrt(squared)
                        val push = (1 - dist / touch) * 14 * dp * 2.2f * frames / dist
                        vx[i] += dx * push
                        vy[i] += dy * push
                    }
                }
                vx[i] = (vx[i] + (tx - x[i]) * ease * frames) * damping
                vy[i] = (vy[i] + (ty - y[i]) * ease * frames) * damping
                x[i] += vx[i] * frames
                y[i] += vy[i] * frames
            }
            val sparkle = .5f + .5f * (glowS * cosSeed[i] + glowC * sinSeed[i])
            size[i] = dp * (.65f + seed[i] * .11f)
            alpha[i] = .45f + .54f * sparkle
            colorIdx[i] = i % 5
            when (phase) {
                0 -> alpha[i] *= min(1f, t * 1.8f)
                2 -> {
                    val wave = sin(((x[i] + y[i]*.28f) / dp - t * 120) * .035f)
                    if (wave > .58f) colorIdx[i] = 0
                    alpha[i] = .88f
                    size[i] = dp * 1.28f
                }
                3 -> if (vinylKind[i] == 1) {
                    val spec = abs(specSin[i] * specC + specCos[i] * specS)
                    alpha[i] = .28f + spec * .58f
                    size[i] = unit * (.65f + spec * .50f)
                    colorIdx[i] = if (spec > .8f) 1 else 2
                } else {
                    size[i] = unit * (.5f + sparkle * .55f)
                    colorIdx[i] = i % 3
                }
                4 -> alpha[i] *= .38f
            }
        }
    }

    // Bucket round points by ink, opacity and diameter. A single contiguous vertex
    // buffer lets the renderer submit a batch per occupied bucket without boxing.
    private val vertices = FloatArray(count * 2)
    private val buckets = IntArray(count)
    private val offsets = IntArray(8 * 8 * 8)
    private val inks = preset.particles + preset.labelCore

    fun draw(canvas: Canvas, vinyl: Boolean) {
        offsets.fill(0)
        for (i in 0 until count) {
            if (vinyl && !clearOfLogo(x[i] - cx, y[i] - recordY, unit, size[i] + dp * .0625f)) {
                buckets[i] = -1
                continue
            }
            val ink = if (vinyl && vinylKind[i] == 0) 5 + min(2, colorIdx[i]) else colorIdx[i]
            val opacity = (alpha[i] * 8).toInt().coerceIn(0,7)
            val radius = (size[i] / dp * 8 - 4).roundToInt().coerceIn(0,7)
            val bucket = ink * 64 + opacity * 8 + radius
            buckets[i] = bucket
            offsets[bucket] += 2
        }
        var end = 0
        for (b in offsets.indices) {
            end += offsets[b]
            offsets[b] = end
        }
        for (i in 0 until count) {
            val b = buckets[i]
            if (b < 0) continue
            offsets[b] -= 2
            val index = offsets[b]
            vertices[index] = x[i]
            vertices[index+1] = y[i]
        }
        paint.strokeCap = Paint.Cap.ROUND
        for (b in offsets.lastIndex downTo 0) {
            val start = offsets[b]
            if (end == start) continue
            paint.color = inks[b / 64]
            paint.alpha = 16 + (b / 8 % 8) * 32
            paint.strokeWidth = (1 + (b % 8) * .25f) * dp
            canvas.drawPoints(vertices, start, end - start, paint)
            end = start
        }
    }
}
