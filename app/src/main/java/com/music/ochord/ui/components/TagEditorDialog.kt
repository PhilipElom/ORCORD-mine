package com.music.ochord.ui.components

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.music.ochord.data.Id3
import com.music.ochord.data.Mp4Tags
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val FIELDS = listOf(
    "TIT2" to "Title", "TPE1" to "Artist", "TALB" to "Album", "TPE2" to "Album artist",
    "TCON" to "Genre", "YEAR" to "Year", "TRCK" to "Track", "TPUB" to "Record label",
)

/** Edits an MP3 or M4A file's own tags, by hand or from a MusicBrainz match. */
@Composable
internal fun TagEditorDialog(uri: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val target = Uri.parse(uri)
    val scope = rememberCoroutineScope()
    var values by remember { mutableStateOf<Map<String, String>?>(null) }
    var matches by remember { mutableStateOf(emptyList<Map<String, String>>()) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(uri) {
        runCatching { withContext(Dispatchers.IO) { readAll(context, target).let { if (isM4a(it)) Mp4Tags.read(it) else Id3.read(it) } } }
            .onSuccess { found -> values = FIELDS.associate { it.first to found[it.first].orEmpty() } }
            .onFailure { message = it.message ?: "Couldn’t read this file" }
    }

    fun save() {
        val wanted = values ?: return
        busy = true
        scope.launch {
            message = runCatching { withContext(Dispatchers.IO) { writeTags(context, target, wanted) } }
                .fold({ "Saved to the file" }, { "Not saved: ${it.message}" })
            busy = false
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        if (it.resultCode == Activity.RESULT_OK) save() else message = "Not saved: permission refused"
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                val ink = MaterialTheme.colorScheme.onBackground
                Text("Edit tags", color = ink, style = MaterialTheme.typography.titleLarge)
                values?.let { current ->
                    FIELDS.forEach { (id, label) ->
                        OutlinedTextField(
                            value = current[id].orEmpty(),
                            onValueChange = { values = current + (id to it) },
                            label = { Text(label) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    TextButton(enabled = !busy, onClick = {
                        busy = true
                        message = "Searching…"
                        scope.launch {
                            runCatching { withContext(Dispatchers.IO) { search(current["TIT2"].orEmpty(), current["TPE1"].orEmpty()) } }
                                .onSuccess { matches = it; message = if (it.isEmpty()) "No matches" else "Tap a match to fill the fields" }
                                .onFailure { message = "MusicBrainz couldn’t be reached" }
                            busy = false
                        }
                    }) { Text("Find on MusicBrainz") }
                    matches.forEach { match ->
                        TextButton(onClick = { values = current + match.filterValues { it.isNotBlank() }; matches = emptyList() }) {
                            Text(listOf("TPE1", "TIT2", "TALB", "YEAR").mapNotNull { match[it] }.filter { it.isNotBlank() }.joinToString(" · "))
                        }
                    }
                    TextButton(enabled = !busy, onClick = {
                        if (Build.VERSION.SDK_INT >= 30) {
                            val request = MediaStore.createWriteRequest(context.contentResolver, listOf(target))
                            permission.launch(IntentSenderRequest.Builder(request.intentSender).build())
                        } else {
                            save()
                        }
                    }) { Text("Save to file") }
                }
                Text(message, color = ink)
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    }
}

private fun readAll(context: Context, uri: Uri): ByteArray =
    context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }

private fun isM4a(bytes: ByteArray) = bytes.size > 8 && String(bytes, 4, 4, Charsets.ISO_8859_1) == "ftyp"

private fun replace(context: Context, uri: Uri, bytes: ByteArray) {
    context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(bytes) }
}

/** Keeps a backup until the new file has been read back and matches. */
private fun writeTags(context: Context, uri: Uri, values: Map<String, String>) {
    val original = readAll(context, uri)
    val m4a = isM4a(original)
    require(m4a || String(original, 0, 3, Charsets.ISO_8859_1) == "ID3" || original[0] == 0xFF.toByte()) {
        "Only MP3 and M4A files can be edited"
    }
    val updated = if (m4a) Mp4Tags.write(original, values) else Id3.write(original, values)
    val backup = File(context.filesDir, "tag-backup-${uri.lastPathSegment}")
    backup.writeBytes(original)
    try {
        replace(context, uri, updated)
        check(readAll(context, uri).contentEquals(updated)) { "The file didn’t save correctly" }
    } catch (e: Exception) {
        replace(context, uri, original)
        throw e
    }
    backup.delete()
    context.contentResolver.query(uri, arrayOf(MediaStore.Audio.Media.DATA), null, null, null)?.use {
        if (it.moveToFirst()) android.media.MediaScannerConnection.scanFile(context, arrayOf(it.getString(0)), null, null)
    }
}

private fun search(title: String, artist: String): List<Map<String, String>> {
    fun quoted(text: String) = "\"" + text.replace("\\", " ").replace("\"", " ") + "\""
    var query = "recording:${quoted(title)}"
    if (artist.isNotBlank()) query += " AND artist:${quoted(artist)}"
    val url = java.net.URL(
        "https://musicbrainz.org/ws/2/recording?fmt=json&limit=5&query=" + java.net.URLEncoder.encode(query, "UTF-8"),
    )
    val connection = url.openConnection() as java.net.HttpURLConnection
    connection.connectTimeout = 10000
    connection.readTimeout = 10000
    connection.setRequestProperty("User-Agent", "OCHORD/1.1 (https://github.com/moaajib/OCHORD)")
    val body = connection.inputStream.bufferedReader().use { it.readText() }
    val found = org.json.JSONObject(body).getJSONArray("recordings")
    return (0 until found.length()).map { i ->
        val hit = found.getJSONObject(i)
        val credits = hit.optJSONArray("artist-credit")
        val by = (0 until (credits?.length() ?: 0)).joinToString("") {
            val credit = credits!!.getJSONObject(it)
            credit.optString("name") + credit.optString("joinphrase")
        }
        mapOf(
            "TIT2" to hit.optString("title"),
            "TPE1" to by,
            "TALB" to (hit.optJSONArray("releases")?.optJSONObject(0)?.optString("title") ?: ""),
            "YEAR" to hit.optString("first-release-date").take(4),
        )
    }
}
