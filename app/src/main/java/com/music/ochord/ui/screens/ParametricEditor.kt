package com.music.ochord.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.music.ochord.data.settings.AppSettings
import com.music.ochord.playback.ParametricEq
import com.music.ochord.playback.ParametricEq.Band
import com.music.ochord.playback.ParametricEq.Type
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private fun tenth(v: Float) = (v * 10).roundToInt() / 10f

/** Band by band editor for the profile the player is using. */
@Composable
internal fun ParametricEditor(onDismiss: () -> Unit) {
    val start = remember { ParametricEq.active }
    var preamp by remember { mutableStateOf(start?.preampDb ?: 0f) }
    var bands by remember { mutableStateOf(start?.bands ?: listOf(Band(Type.PEAK, 1000f, 0f, 1f))) }
    var picked by remember { mutableStateOf(0) }
    val index = picked.coerceIn(0, bands.lastIndex.coerceAtLeast(0))

    fun save() = AppSettings.setAutoEq(if (bands.isEmpty()) null else ParametricEq.format(preamp, bands))
    fun change(band: Band) {
        bands = bands.mapIndexed { i, old -> if (i == index) band else old }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.92f),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 20.dp)) {
                val pad = Modifier.padding(horizontal = 20.dp)
                val ink = MaterialTheme.colorScheme.onBackground
                val accent = MaterialTheme.colorScheme.primary
                val grid = MaterialTheme.colorScheme.outline
                Text("Parametric equalizer", pad, color = ink, style = MaterialTheme.typography.titleLarge)

                Canvas(pad.fillMaxWidth().height(120.dp)) {
                    drawLine(grid, Offset(0f, center.y), Offset(size.width, center.y))
                    val path = Path()
                    for (step in 0..100) {
                        val db = ParametricEq.responseDb(bands, 20.0 * 1000.0.pow(step / 100.0))
                        val x = size.width * step / 100
                        val y = center.y - db.coerceIn(-15f, 15f) / 15f * center.y
                        if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, accent, style = Stroke(2.dp.toPx()))
                }

                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                    bands.forEachIndexed { i, band ->
                        TextButton(onClick = { picked = i }) {
                            Text("${band.hz.roundToInt()} Hz", color = if (i == index) accent else ink)
                        }
                    }
                    if (bands.size < 32) {
                        TextButton(onClick = {
                            bands = bands + Band(Type.PEAK, 1000f, 0f, 1f)
                            picked = bands.lastIndex
                            save()
                        }) { Text("+ Add") }
                    }
                }

                bands.getOrNull(index)?.let { band ->
                    Row(pad) {
                        listOf(Type.LOW_SHELF to "Low shelf", Type.PEAK to "Peak", Type.HIGH_SHELF to "High shelf")
                            .forEach { (type, label) ->
                                TextButton(onClick = { change(band.copy(type = type)); save() }) {
                                    Text(label, color = if (band.type == type) accent else ink)
                                }
                            }
                    }
                    Text("Gain ${band.gainDb} dB", pad, color = ink)
                    Slider(band.gainDb, { change(band.copy(gainDb = tenth(it))) }, pad,
                        valueRange = -15f..15f, onValueChangeFinished = { save() })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Knob(
                            label = "Freq ${band.hz.roundToInt()}",
                            position = ln(band.hz / 20f) / ln(1000f),
                            onTurn = { change(bands[index].copy(hz = (20f * 1000f.pow(it)).roundToInt().toFloat())) },
                            onDone = { save() },
                        )
                        Knob(
                            label = "Q ${band.q}",
                            position = ln(band.q / 0.1f) / ln(100f),
                            onTurn = { change(bands[index].copy(q = (10f * 100f.pow(it)).roundToInt() / 100f)) },
                            onDone = { save() },
                        )
                    }
                    TextButton(onClick = {
                        bands = bands.filterIndexed { i, _ -> i != index }
                        save()
                    }, modifier = pad) { Text("Remove band", color = MaterialTheme.colorScheme.error) }
                }

                Text("Preamp $preamp dB", pad, color = ink)
                Slider(preamp, { preamp = tenth(it) }, pad,
                    valueRange = -15f..6f, onValueChangeFinished = { save() })
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Done") }
            }
        }
    }
}

/** Drag up or right to raise, down or left to lower. [position] runs from 0 to 1. */
@Composable
private fun Knob(label: String, position: Float, onTurn: (Float) -> Unit, onDone: () -> Unit) {
    val current by rememberUpdatedState(position)
    val turn by rememberUpdatedState(onTurn)
    val done by rememberUpdatedState(onDone)
    val face = MaterialTheme.colorScheme.surfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            Modifier.size(96.dp).pointerInput(Unit) {
                var value = 0f
                detectDragGestures(onDragStart = { value = current }, onDragEnd = { done() }) { change, drag ->
                    change.consume()
                    value = (value + (drag.x - drag.y) / 600f).coerceIn(0f, 1f)
                    turn(value)
                }
            },
        ) {
            drawCircle(face, radius = size.minDimension * 0.36f)
            val sweep = 270f * position.coerceIn(0f, 1f)
            drawArc(accent, 135f, sweep, useCenter = false, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            val angle = Math.toRadians(135.0 + sweep)
            val dot = size.minDimension * 0.24f
            drawCircle(accent, 4.dp.toPx(), center + Offset(cos(angle).toFloat() * dot, sin(angle).toFloat() * dot))
        }
        Text(label, color = MaterialTheme.colorScheme.onBackground)
    }
}
