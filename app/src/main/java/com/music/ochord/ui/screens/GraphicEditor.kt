package com.music.ochord.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.music.ochord.data.settings.AppSettings
import com.music.ochord.playback.ParametricEq
import kotlin.math.roundToInt

private val FREQUENCIES = listOf(31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)

/** Ten fixed bands. Saving replaces whatever profile is loaded. */
@Composable
internal fun GraphicEditor(onDismiss: () -> Unit) {
    var gains by remember {
        val current = ParametricEq.active?.bands.orEmpty()
        mutableStateOf(FREQUENCIES.map { hz -> current.firstOrNull { it.hz == hz }?.gainDb ?: 0f })
    }

    fun save() {
        val bands = FREQUENCIES.mapIndexed { i, hz ->
            ParametricEq.Band(ParametricEq.Type.PEAK, hz, gains[i], 1.41f)
        }
        // Lower the whole signal by the biggest boost so it doesn't clip.
        AppSettings.setAutoEq(ParametricEq.format(-maxOf(0f, gains.maxOrNull() ?: 0f), bands))
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.92f),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                val ink = MaterialTheme.colorScheme.onBackground
                Text("Graphic equalizer", color = ink, style = MaterialTheme.typography.titleLarge)
                Text(
                    "Moving a slider replaces the loaded headphone or parametric profile.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                FREQUENCIES.forEachIndexed { i, hz ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (hz >= 1000f) "${(hz / 1000).roundToInt()}k" else "${hz.roundToInt()}",
                            Modifier.width(36.dp),
                            color = ink,
                        )
                        Slider(
                            value = gains[i],
                            onValueChange = { v ->
                                gains = gains.mapIndexed { j, old -> if (j == i) (v * 10).roundToInt() / 10f else old }
                            },
                            modifier = Modifier.weight(1f),
                            valueRange = -12f..12f,
                            onValueChangeFinished = { save() },
                        )
                        Text("${gains[i]}", Modifier.width(44.dp).padding(start = 6.dp), color = ink)
                    }
                }
                Row {
                    TextButton(onClick = { gains = FREQUENCIES.map { 0f }; save() }) { Text("Reset") }
                    TextButton(onClick = onDismiss) { Text("Done") }
                }
            }
        }
    }
}
