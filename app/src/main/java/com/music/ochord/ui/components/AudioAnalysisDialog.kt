package com.music.ochord.ui.components

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.nio.ByteOrder
import kotlin.math.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private const val N = 1024
private const val COLUMNS = 160

private class Analysis(val rows: List<Pair<String, String>>, val spectrum: List<FloatArray>)

@Composable
internal fun AudioAnalysisDialog(uri: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val result by produceState<Result<Analysis>?>(null, uri) {
        value = withContext(Dispatchers.Default) { runCatching { analyse(context, Uri.parse(uri)) { ensureActive() } } }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                val ink = MaterialTheme.colorScheme.onBackground
                val muted = MaterialTheme.colorScheme.onSurfaceVariant
                val accent = MaterialTheme.colorScheme.primary
                val back = MaterialTheme.colorScheme.surfaceVariant
                Text("Audio analysis", color = ink, style = MaterialTheme.typography.titleLarge)
                val analysis = result?.getOrNull()
                if (analysis == null) {
                    Text(if (result == null) "Analysing…" else "This file couldn’t be analysed.", color = muted)
                } else {
                    analysis.rows.forEach { (label, value) ->
                        Text(label, Modifier.padding(top = 10.dp), color = muted, style = MaterialTheme.typography.labelSmall)
                        Text(value, color = ink)
                    }
                    Text("Spectrogram", Modifier.padding(vertical = 10.dp), color = muted)
                    Canvas(Modifier.fillMaxWidth().height(160.dp)) {
                        val w = size.width / analysis.spectrum.size.coerceAtLeast(1)
                        analysis.spectrum.forEachIndexed { x, column ->
                            val h = size.height / column.size
                            column.forEachIndexed { y, level ->
                                val colour = if (level < 0.6f) lerp(back, accent, level / 0.6f)
                                else lerp(accent, Color.Yellow, (level - 0.6f) / 0.4f)
                                drawRect(colour, Offset(x * w, size.height - (y + 1) * h), Size(w + 1, h + 1))
                            }
                        }
                    }
                }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    }
}

private fun analyse(context: Context, uri: Uri, check: () -> Unit): Analysis {
    val extractor = MediaExtractor()
    var codec: MediaCodec? = null
    try {
        extractor.setDataSource(context, uri, null)
        val track = (0 until extractor.trackCount).first {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)!!.startsWith("audio/")
        }
        extractor.selectTrack(track)
        val input = extractor.getTrackFormat(track)
        val duration = input.getLong(MediaFormat.KEY_DURATION)
        val decoder = MediaCodec.createDecoderByType(input.getString(MediaFormat.KEY_MIME)!!)
        codec = decoder
        decoder.configure(input, null, null, 0)
        decoder.start()

        var rate = input.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var channels = input.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        var float = false
        var frames = 0L
        var first = -1L
        var last = 0L
        var peak = 0f
        var ll = 0.0
        var rr = 0.0
        var lr = 0.0
        val window = FloatArray(N)
        var filled = 0
        var nextColumn = 0L
        val spectrum = mutableListOf<FloatArray>()
        val strongest = DoubleArray(N / 2)
        val info = MediaCodec.BufferInfo()
        var inputDone = false

        while (true) {
            check()
            if (!inputDone) {
                val i = decoder.dequeueInputBuffer(10_000)
                if (i >= 0) {
                    val read = extractor.readSampleData(decoder.getInputBuffer(i)!!, 0)
                    if (read < 0) {
                        decoder.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        decoder.queueInputBuffer(i, 0, read, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }
            val o = decoder.dequeueOutputBuffer(info, 10_000)
            if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val f = decoder.outputFormat
                rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                float = f.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                    f.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
            }
            if (o < 0) continue
            val buffer = decoder.getOutputBuffer(o)!!.order(ByteOrder.nativeOrder())
            buffer.position(info.offset)
            buffer.limit(info.offset + info.size)
            val width = if (float) 4 else 2
            while (buffer.remaining() >= width * channels) {
                val start = buffer.position()
                val l = if (float) buffer.float else buffer.short / 32768f
                val r = if (channels < 2) l else if (float) buffer.float else buffer.short / 32768f
                buffer.position(start + width * channels)
                val loud = max(abs(l), abs(r))
                peak = max(peak, loud)
                if (loud > 0.001f) {
                    if (first < 0) first = frames
                    last = frames
                }
                ll += l * l
                rr += r * r
                lr += l * r
                if (frames >= nextColumn) {
                    window[filled++] = (l + r) / 2
                    if (filled == N) {
                        val power = powers(window)
                        for (k in power.indices) strongest[k] = max(strongest[k], power[k])
                        spectrum += FloatArray(N / 8) { y ->
                            val p = (0 until 4).maxOf { power[y * 4 + it] }
                            ((10 * log10(p / (N * N / 16.0) + 1e-12) + 90) / 90).toFloat().coerceIn(0f, 1f)
                        }
                        filled = 0
                        nextColumn = max(frames + 1, duration * rate / 1_000_000 * spectrum.size / COLUMNS)
                    }
                }
                frames++
            }
            decoder.releaseOutputBuffer(o, false)
            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
        }

        // Highest frequency that comes within 60 dB of the loudest.
        val floor = (strongest.maxOrNull() ?: 0.0) * 1e-6
        val cutoff = strongest.indexOfLast { it > floor }.coerceAtLeast(0) * rate / N
        fun db(x: Double) = if (x > 0) "%.1f dB".format(10 * log10(x)) else "Silent"
        val rows = mutableListOf(
            "Sample rate" to "${rate / 1000.0} kHz",
            "Spectral cutoff (approx.)" to "%.1f kHz".format(cutoff / 1000.0),
            "Sample peak" to db((peak * peak).toDouble()),
            "RMS level" to db((ll + rr) / (2.0 * max(1L, frames))),
            "Leading silence" to "%.2f s".format(max(0L, first).toDouble() / rate),
            "Trailing silence" to "%.2f s".format((frames - 1 - last).toDouble() / rate),
            "Samples" to "%,d".format(frames),
        )
        if (channels >= 2 && ll > 0 && rr > 0) {
            rows += "Stereo correlation" to "%.2f".format(lr / sqrt(ll * rr))
            rows += "Balance (right − left)" to "%+.2f dB".format(10 * log10(rr / ll))
            rows += "Side/Mid" to db((ll + rr - 2 * lr) / (ll + rr + 2 * lr))
        }
        return Analysis(rows, spectrum)
    } finally {
        codec?.release()
        extractor.release()
    }
}

/** Power of each frequency bin, from a Hann-windowed radix-2 FFT. */
private fun powers(samples: FloatArray): DoubleArray {
    val re = DoubleArray(N) { samples[it] * (0.5 - 0.5 * cos(2 * PI * it / N)) }
    val im = DoubleArray(N)
    var j = 0
    for (i in 1 until N) {
        var bit = N shr 1
        while (j and bit != 0) {
            j = j xor bit
            bit = bit shr 1
        }
        j = j or bit
        if (i < j) re[i] = re[j].also { re[j] = re[i] }
    }
    var len = 2
    while (len <= N) {
        for (start in 0 until N step len) {
            for (k in 0 until len / 2) {
                val c = cos(-2 * PI * k / len)
                val s = sin(-2 * PI * k / len)
                val a = start + k
                val b = a + len / 2
                val tr = re[b] * c - im[b] * s
                val ti = re[b] * s + im[b] * c
                re[b] = re[a] - tr
                im[b] = im[a] - ti
                re[a] += tr
                im[a] += ti
            }
        }
        len *= 2
    }
    return DoubleArray(N / 2) { re[it] * re[it] + im[it] * im[it] }
}
