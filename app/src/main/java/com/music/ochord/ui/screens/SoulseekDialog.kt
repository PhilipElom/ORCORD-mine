package com.music.ochord.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.music.ochord.data.Soulseek
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Kept while the app runs, so reopening the page doesn't log in again. */
private val soulseek = Soulseek()

@Composable
internal fun SoulseekDialog(onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var online by remember { mutableStateOf(soulseek.connected) }
    var results by remember { mutableStateOf(emptyList<Soulseek.Result>()) }
    val arriving = remember { java.util.concurrent.ConcurrentLinkedQueue<Soulseek.Result>() }

    DisposableEffect(Unit) {
        soulseek.onResult = { arriving.add(it) }
        onDispose { soulseek.onResult = {} }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            online = soulseek.connected
            val batch = generateSequence { arriving.poll() }.toList()
            if (batch.isNotEmpty()) {
                results = (results + batch).sortedWith(
                    compareByDescending<Soulseek.Result> { it.freeSlot }.thenByDescending { it.speed },
                ).take(300)
            }
        }
    }
    fun run(action: () -> Unit) {
        scope.launch {
            message = runCatching { withContext(Dispatchers.IO) { action() } }
                .exceptionOrNull()?.message.orEmpty()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.92f),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(Modifier.padding(20.dp)) {
                val ink = MaterialTheme.colorScheme.onBackground
                val muted = MaterialTheme.colorScheme.onSurfaceVariant
                Text("Soulseek", color = ink, style = MaterialTheme.typography.titleLarge)
                if (!online) {
                    OutlinedTextField(user, { user = it }, Modifier.fillMaxWidth(), label = { Text("Username") }, singleLine = true)
                    OutlinedTextField(
                        password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Password") },
                        singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    )
                    TextButton(onClick = {
                        message = "Connecting…"
                        run { soulseek.login(user.trim(), password) }
                    }) { Text("Log in") }
                } else {
                    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Search") }, singleLine = true)
                    TextButton(onClick = {
                        results = emptyList()
                        arriving.clear()
                        if (query.isNotBlank()) run { soulseek.search(query.trim()) }
                    }) { Text("Search") }
                }
                Text(message, color = muted)
                LazyColumn(Modifier.weight(1f)) {
                    items(results) { item ->
                        Column(Modifier.padding(vertical = 8.dp)) {
                            Text(item.path.substringAfterLast('\\'), color = ink)
                            val rate = if (item.bitrate > 0) "${item.bitrate} kbps · " else ""
                            val slot = if (item.freeSlot) "free slot" else "queued"
                            Text(
                                "$rate%.1f MB · $slot · ${item.user}".format(item.size / 1_000_000.0),
                                color = muted, style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    }
}
