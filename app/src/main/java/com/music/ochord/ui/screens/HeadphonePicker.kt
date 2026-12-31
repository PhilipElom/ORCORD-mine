package com.music.ochord.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.music.ochord.data.settings.AppSettings
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PROFILES = "autoeq.zip"
private const val SHOWN = 30

/** Searchable list of the bundled AutoEQ profiles. */
@Composable
internal fun HeadphonePicker(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var chosen by remember { mutableStateOf<String?>(null) }
    val names by produceState(emptyList<String>()) {
        value = withContext(Dispatchers.IO) { profileNames(context) }
    }
    chosen?.let { name ->
        androidx.compose.runtime.LaunchedEffect(name) {
            val text = withContext(Dispatchers.IO) { readProfile(context, name) }
            if (text != null) AppSettings.setAutoEq(text)
            onDismiss()
        }
    }
    val words = query.trim().split(' ').filter { it.isNotEmpty() }
    val matches = if (words.isEmpty()) emptyList() else {
        names.filter { name -> words.all { name.contains(it, ignoreCase = true) } }.take(SHOWN)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.85f),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(Modifier.padding(vertical = 20.dp)) {
                Text(
                    "Headphones",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.padding(14.dp),
                        decorationBox = { field ->
                            if (query.isEmpty()) Text("Search", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            field()
                        },
                    )
                }
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (matches.isNotEmpty()) {
                        SettingsGroup(topSpacing = 0.dp) {
                            matches.forEachIndexed { index, name ->
                                if (index > 0) RowDivider()
                                SettingsRow(
                                    title = name.substringBefore(" | "),
                                    subtitle = name.substringAfter(" | "),
                                    onClick = { chosen = name },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun profileNames(context: Context): List<String> =
    ZipInputStream(context.assets.open(PROFILES)).use { zip ->
        generateSequence { zip.nextEntry }.map { it.name }.toList()
    }

private fun readProfile(context: Context, name: String): String? =
    ZipInputStream(context.assets.open(PROFILES)).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            if (entry.name == name) return@use zip.readBytes().decodeToString()
        }
        null
    }
