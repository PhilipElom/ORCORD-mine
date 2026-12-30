package com.music.ochord.ui.components

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.ochord.data.LocalMediaRepository
import com.music.ochord.data.model.ShelfItem
import com.music.ochord.data.model.Song
import com.music.ochord.data.stats.*
import com.music.ochord.download.Downloads
import com.music.ochord.playback.LastPlayed
import com.music.ochord.playback.PlayerState
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.*
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
internal data class LibrarySet(
    val id: String,
    val kind: Int,
    val name: String,
    val members: List<String> = emptyList(),
    val rule: Int = 0,
    val match: String = "",
    val tracks: List<LastPlayed.StoredTrack> = emptyList(),
    val index: Int = 0,
    val position: Long = 0,
)

private object CollectionStore {
    private val mutex = Mutex()
    private val codec = Json { ignoreUnknownKeys = true }
    suspend fun read(context: Context, account: String, update: ((List<LibrarySet>) -> List<LibrarySet>)? = null) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val prefs = context.getSharedPreferences("collections_v1", Context.MODE_PRIVATE)
                val records = codec.decodeFromString<List<LibrarySet>>(prefs.getString(account, null) ?: "[]")
                if (update == null) records else {
                    val result = update(records)
                    check(prefs.edit().putString(account, codec.encodeToString(result)).commit())
                    result
                }
            }
        }
}

private val pages = listOf("Smart playlists", "Folders", "Saved queues")
private val conditions = listOf("Most played", "Favourites", "Recent plays", "Downloads", "Artist", "Genre")
private val accents by lazy { listOf(Icons.Rounded.AutoAwesome, Icons.Rounded.Folder, Icons.Rounded.QueueMusic) }

internal fun smartMatches(rule: Int, term: String, pool: List<Song>): List<Song> =
    pool.distinctBy { it.videoId }.filter { track ->
        when (rule) {
            4 -> track.artist.contains(term.trim(), ignoreCase = true)
            5 -> ArtistFacts.genresFor(track.artist).any { it.contains(term.trim(), true) }
            else -> true
        }
    }

@Composable
private fun ToolLine(label: String, caption: String, icon: ImageVector,
    artwork: String? = null, favourite: Boolean = false, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = click).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.secondary.copy(alpha = .11f)), contentAlignment = Alignment.Center) {
            if (favourite) FavouriteSongsTile(Modifier.fillMaxSize())
            else if (!artwork.isNullOrBlank()) AsyncImage(artwork, null, modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            else Icon(icon, null, tint = MaterialTheme.colorScheme.secondary)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
            Text(caption, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PersonalLibrary(
    account: String, playlists: List<ShelfItem>, liked: List<Song>, history: List<Song>,
    library: List<Song>, player: PlayerState, onOpen: (ShelfItem) -> Unit,
    onPlay: (List<Song>, Int, Long?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var page by rememberSaveable(account) { mutableStateOf(-1) }
    val ink = MaterialTheme.colorScheme.secondary
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        pages.forEachIndexed { i, label ->
            val tint = if (page == i) ink else MaterialTheme.colorScheme.onSurface
            Column(
                modifier = Modifier.weight(1f)
                    .then(settingsGlass(RoundedCornerShape(15.dp)))
                    .clickable(role = androidx.compose.ui.semantics.Role.Button) { page = i }
                    .padding(horizontal = 4.dp, vertical = 13.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(accents[i], null, tint = tint, modifier = Modifier.size(24.dp))
                Spacer(Modifier.height(6.dp))
                Text(label, color = tint, style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    if (page !in pages.indices) return
    var records by remember(account) { mutableStateOf<List<LibrarySet>?>(null) }
    var selected by remember { mutableStateOf<LibrarySet?>(null) }
    var editing by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    LaunchedEffect(account) {
        runCatching { CollectionStore.read(context, account) }.onSuccess { records = it }.onFailure { error = true }
    }
    fun save(entry: LibrarySet, remove: Boolean = false) {
        if (pending) return
        pending = true
        scope.launch {
            runCatching {
                CollectionStore.read(context, account) { old ->
                    val rest = old.filterNot { it.id == entry.id }
                    if (remove) rest else listOf(entry) + rest
                }
            }.onSuccess {
                records = it
                selected = if (remove) null else entry
                editing = false
                error = false
            }.onFailure { error = true }
            pending = false
        }
    }
    val activePage = page
    val picked = selected
    val entries = records.orEmpty().filter { it.kind == activePage }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { page = -1 }, sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
        fun back() {
            if (editing) editing = false else if (selected != null) selected = null else page = -1
        }
        BackHandler(enabled = editing || selected != null) { back() }
        Column(Modifier.fillMaxWidth().fillMaxHeight(.82f).imePadding().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OchordTextButton(onClick = { back() }) { Text(if (picked != null || editing) "Back" else "Done", color = ink) }
                Spacer(Modifier.weight(1f))
                if (picked != null && !editing) {
                    OchordTextButton(onClick = { editing = true }) { Text("Edit", color = ink) }
                    IconButton(onClick = { confirm = true }) { Icon(Icons.Rounded.DeleteOutline, "Delete") }
                }
            }
            Text(if (editing) (if (picked == null) "New " else "Edit ") +
                listOf("smart playlist","folder","saved queue")[activePage] else picked?.name ?: pages[activePage],
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 2,
                overflow = TextOverflow.Ellipsis)
            if (error) Text("Couldn’t read or save this collection.", color = MaterialTheme.colorScheme.error)
            if (pending || records == null && !error) LinearProgressIndicator(Modifier.fillMaxWidth())
            when {
                editing -> {
                    var name by remember { mutableStateOf(picked?.name.orEmpty()) }
                    var rule by remember { mutableIntStateOf(picked?.rule ?: 0) }
                    var term by remember { mutableStateOf(picked?.match.orEmpty()) }
                    var members by remember { mutableStateOf(picked?.members.orEmpty()) }
                    val ready = !pending && name.isNotBlank() && when(activePage) {
                        0 -> rule < 4 || term.isNotBlank()
                        2 -> picked != null || player.queue.isNotEmpty()
                        else -> true
                    }
                    OutlinedTextField(name, { name = it.take(60) }, label = { Text("Name") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (activePage == 0 && rule >= 4) OutlinedTextField(term, { term = it.take(80) },
                        label = { Text(conditions[rule]) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OchordButton(onClick = {
                        val entry = picked ?: LibrarySet(UUID.randomUUID().toString(), activePage, name.trim())
                        if (activePage == 2 && picked == null) {
                            val queue = player.queue
                            if (queue.isEmpty()) return@OchordButton
                            val index = player.queueIndex.coerceIn(queue.indices)
                            val ms = player.position.positionMs.coerceAtLeast(0)
                            pending = true
                            scope.launch {
                                val songs = withContext(Dispatchers.Default) { queue.map { LastPlayed.StoredTrack.from(it) } }
                                pending = false
                                save(entry.copy(tracks = songs, index = index, position = ms))
                            }
                        } else save(entry.copy(name = name.trim(), rule = rule, match = term.trim(), members = members))
                        }, enabled = ready, modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
                        Text("Save")
                    }
                    when(activePage) {
                        0 -> LazyColumn {
                            items(conditions.size) { i ->
                                Row(Modifier.fillMaxWidth().clickable { rule = i }, verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(rule == i, onClick = { rule = i })
                                    Text(conditions[i])
                                }
                            }
                        }
                        1 -> {
                            var dropZone by remember { mutableStateOf(Rect.Zero) }
                            var dragging by remember { mutableStateOf<String?>(null) }
                            var over by remember { mutableStateOf(false) }
                            val latestMembers by rememberUpdatedState(members)
                            val cover = playlists.firstOrNull { it.browseId == members.firstOrNull() }
                            Row(Modifier.fillMaxWidth().onGloballyPositioned { dropZone = it.boundsInRoot() }
                                .clip(RoundedCornerShape(14.dp)).background(ink.copy(alpha = if (over) .24f else .08f))
                                .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (isFavouriteSongsId(members.firstOrNull())) {
                                    FavouriteSongsTile(Modifier.size(46.dp), RoundedCornerShape(9.dp))
                                } else if (cover?.thumbnailUrl != null) {
                                    AsyncImage(cover.thumbnailUrl, null, modifier = Modifier.size(46.dp).clip(RoundedCornerShape(9.dp)))
                                    Spacer(Modifier.width(10.dp))
                                }
                                Text(if (dragging == null) "Hold and drag a playlist here to add it and use its cover."
                                    else if (over) "Release to set cover" else "Drag here · " + dragging,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            LazyColumn {
                                if (playlists.isEmpty()) item { Text("Add playlists to your library first.") }
                                items(playlists) { p ->
                                    val id = p.browseId ?: return@items
                                    val checked = id in members
                                    val toggle = { members = if (checked) members - id else members + id }
                                    var origin by remember(id) { mutableStateOf(Offset.Zero) }
                                    Row(Modifier.fillMaxWidth().onGloballyPositioned { origin = it.boundsInRoot().topLeft }
                                        .pointerInput(id) {
                                            var cursor = Offset.Zero
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { cursor = origin + it; dragging = p.title },
                                                onDragCancel = { dragging = null; over = false },
                                                onDragEnd = {
                                                    if (over) members = listOf(id) + (latestMembers - id)
                                                    dragging = null
                                                    over = false
                                                },
                                            ) { change, delta ->
                                                change.consume()
                                                cursor += delta
                                                over = dropZone.contains(cursor)
                                            }
                                        }.clickable { toggle() }, verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked, { toggle() })
                                        Text(p.title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Icon(Icons.Rounded.DragHandle, "Drag to folder", tint = ink)
                                    }
                                }
                            }
                        }
                        2 -> Text(if (picked != null) "Renaming keeps the saved position." else
                            "Save the current queue of ${player.queue.size} tracks and its playback position on this device.")
                    }
                }
                picked == null -> LazyColumn {
                    item {
                        OchordTextButton(onClick = { editing = true }, enabled = records != null && !pending &&
                            (activePage != 2 || player.queue.isNotEmpty())) {
                            Icon(Icons.Rounded.Add, null, tint = ink)
                            Text(listOf("Create smart playlist","Create folder","Save current queue")[activePage], color = ink)
                        }
                        if (activePage == 2 && player.queue.isEmpty()) Text("Start playback to save your queue.")
                    }
                    items(entries, key = { it.id }) { record ->
                        val cover = if (activePage == 1) playlists.firstOrNull { it.browseId == record.members.firstOrNull() }?.thumbnailUrl
                            else record.tracks.firstOrNull()?.artwork
                        ToolLine(record.name, when(activePage) {
                            0 -> conditions[record.rule] + if (record.rule >= 4) " · " + record.match else ""
                            1 -> "${record.members.size} playlists"
                            else -> "${record.tracks.size} tracks · Track ${record.index + 1}"
                        }, accents[activePage], cover,
                            favourite = (activePage == 0 && record.rule == 1) ||
                                (activePage == 1 && isFavouriteSongsId(record.members.firstOrNull()))) { selected = record }
                    }
                }
                activePage == 1 -> LazyColumn {
                    val byId = playlists.associateBy { it.browseId }
                    val visible = picked.members.mapNotNull { byId[it] }
                    if (visible.isEmpty()) item { Text("No linked playlists available. Tap Edit to choose playlists.") }
                    items(visible) { p ->
                        ToolLine(p.title, p.subtitle, Icons.Rounded.QueueMusic, p.thumbnailUrl, isFavouriteSongsId(p.browseId)) {
                            page = -1
                            onOpen(p)
                        }
                    }
                }
                else -> {
                    val tracks by produceState<List<Song>?>(null, picked, liked, history, library) {
                        value = try { withContext(Dispatchers.IO) {
                            if (activePage == 2) picked.tracks.map { it.toSong() } else {
                                val pool = when (picked.rule) {
                                    0 -> ListeningStats.summary(ReplayPeriod.ALL_TIME).songs.map { it.song }
                                    1 -> liked
                                    2 -> history
                                    3 -> Downloads.getDownloadedSongs(context)
                                    else -> library + liked + history + Downloads.getDownloadedSongs(context) +
                                        if (LocalMediaRepository.hasStoragePermission(context)) LocalMediaRepository.getLocalMusic(context)
                                        else emptyList()
                                }
                                smartMatches(picked.rule, picked.match, pool)
                            }
                        } } catch (cancel: CancellationException) { throw cancel } catch (_: Exception) { error = true; emptyList() }
                    }
                    val songs = tracks.orEmpty()
                    if (tracks == null) CircularProgressIndicator() else if (songs.isEmpty()) {
                        Text("No matching tracks yet. This list updates when you open it.")
                    } else {
                        OchordButton(onClick = {
                            page = -1
                            onPlay(songs, picked.index.coerceIn(songs.indices), picked.position.takeIf { activePage == 2 })
                        }, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                            Text(if (activePage == 2) "Resume · ${picked.position / 60000}m ${picked.position / 1000 % 60}s"
                                else "Play · ${songs.size} tracks")
                        }
                        LazyColumn {
                            items(songs.size) { i ->
                                val s = songs[i]
                                ToolLine(s.title, s.artist, Icons.Rounded.MusicNote, s.thumbnailUrl) {
                                    page = -1
                                    onPlay(songs, i, if (activePage == 2) 0L else null)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (confirm && picked != null) AlertDialog(modifier = com.music.ochord.ui.components.modalGlass(), containerColor = androidx.compose.ui.graphics.Color.Transparent, onDismissRequest = { confirm = false },
        title = { Text("Remove ${picked.name}?") }, text = { Text("Original tracks and playlists will stay in your library.") },
        confirmButton = { OchordTextButton(onClick = { confirm = false; save(picked, true) }) { Text("Remove") } },
        dismissButton = { OchordTextButton(onClick = { confirm = false }) { Text("Cancel") } })
}
