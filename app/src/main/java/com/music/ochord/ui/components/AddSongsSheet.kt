package com.music.ochord.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import com.music.ochord.data.PlaylistCovers
import com.music.ochord.data.YtMusicRepository
import com.music.ochord.data.model.HomeShelf
import com.music.ochord.data.model.ROW_ART_PX
import com.music.ochord.data.model.SearchFilter
import com.music.ochord.data.model.SearchResult
import com.music.ochord.data.model.ShelfItem
import com.music.ochord.data.model.Song
import com.music.ochord.data.model.UiState
import com.music.ochord.data.model.artworkAt
import com.music.ochord.data.matchesSearch
import com.music.ochord.data.sources.SourceKind
import com.music.ochord.data.sources.SourceRegistry
import com.music.ochord.data.spotify.LocalPlaylistStore
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private enum class AddSongsCategory(val title: String) {
    ARTISTS("Artists"),
    ALBUMS("Albums"),
    SONGS("Songs"),
    PLAYLISTS("Playlists"),
    RECENTLY_ADDED("Recently Added"),
}

private sealed interface AddSongsRoute {
    data object Root : AddSongsRoute
    data class Category(val kind: AddSongsCategory) : AddSongsRoute
    data class Collection(
        val browseId: String,
        val title: String,
        val subtitle: String,
        val thumbnailUrl: String?,
        val isArtist: Boolean = false,
        val isAlbum: Boolean = false,
    ) : AddSongsRoute
}

private sealed interface SourceSearchState {
    data object Idle : SourceSearchState
    data object Loading : SourceSearchState
    data class Success(val songs: List<Song>) : SourceSearchState
    data class Error(val message: String) : SourceSearchState
}

private data class AddonSourceResult(
    val sourceName: String,
    val state: SourceSearchState,
)

private const val ADD_SEARCH_DEBOUNCE_MS = 320L
private const val ADDON_SOURCE_TIMEOUT_MS = 6_000L
private val AppleBlue = Color(0xFF007AFF)

/**
 * Apple Music-style tall rounded modal sheet triggered by tapping "+ Add Songs"
 * inside any playlist. Supports:
 * - Debounced multi-source search (YouTube, Local/in-app Library, configured Addons)
 *   with per-source loading/error/empty states
 * - Nested Library drill-downs (Artists, Albums, Songs, Playlists, Recently Added)
 *   with bulk "+" adding on every Playlist and Album header
 * - 4-row-per-page horizontal carousels for Suggested Songs, Recently Played,
 *   and From Your Replay
 * - Live single-song & bulk duplicate-safe adding into the target playlist
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSongsSheet(
    targetBrowseId: String,
    targetTitle: String,
    existingVideoIds: Set<String>,
    suggestedSongs: List<Song>,
    recentlyPlayed: List<Song>,
    recentlyFavourited: List<Song>,
    fromYourReplay: List<Song> = emptyList(),
    libraryShelves: List<HomeShelf>,
    librarySongs: List<Song>,
    localPlaylists: List<ShelfItem>,
    likedVideoIds: Set<String>,
    onAddSongs: (songs: List<Song>, onResult: (added: Int, skipped: Int, failed: Int) -> Unit) -> Unit,
    onNotice: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    val closeSheet: () -> Unit = {
        if (!closing) {
            closing = true
            scope.launch {
                runCatching {
                    if (sheetState.isVisible) sheetState.hide()
                }
            }.invokeOnCompletion { onDismiss() }
        }
    }

    val navStack = remember { mutableStateListOf<AddSongsRoute>(AddSongsRoute.Root) }
    val currentRoute = navStack.lastOrNull() ?: AddSongsRoute.Root
    var query by remember { mutableStateOf("") }

    // Optimistic local tracking merged with live existingVideoIds from the target playlist.
    var locallyAddedIds by remember(targetBrowseId) { mutableStateOf<Set<String>>(emptySet()) }
    val addedIds = remember(existingVideoIds, locallyAddedIds) { existingVideoIds + locallyAddedIds }

    // Multi-source search states (YouTube, Local/Library, configured Addons).
    var ytState by remember { mutableStateOf<SourceSearchState>(SourceSearchState.Idle) }
    var localState by remember { mutableStateOf<SourceSearchState>(SourceSearchState.Idle) }
    var addonStates by remember { mutableStateOf<List<AddonSourceResult>>(emptyList()) }

    val cleanTargetTitle = displayFavouriteSongsTitle(targetBrowseId, targetTitle)

    val addBatch: (List<Song>) -> Unit = { incoming ->
        val distinct = incoming.distinctBy { it.videoId }
        val toAdd = distinct.filterNot { it.videoId in addedIds }
        if (toAdd.isEmpty()) {
            onNotice(if (distinct.size == 1) "Already in playlist" else "All songs already in playlist")
        } else {
            onAddSongs(toAdd) { added, skipped, failed ->
                if (added > 0 && failed == 0) {
                    locallyAddedIds = locallyAddedIds + toAdd.map { it.videoId }
                }
                val msg = when {
                    added == 1 && failed == 0 -> "Added 1 song"
                    added > 1 && skipped > 0 && failed == 0 -> "Added $added songs ($skipped skipped)"
                    added > 1 && failed == 0 -> "Added $added songs"
                    added > 0 && failed > 0 -> "Added $added songs ($failed couldn't be matched)"
                    failed > 0 -> "Couldn't add selected track(s)"
                    else -> "Already in playlist"
                }
                onNotice(msg)
            }
        }
    }

    // Debounced multi-source search querying YouTube, Local/Library, and Addons in parallel.
    LaunchedEffect(query, librarySongs, recentlyPlayed, recentlyFavourited) {
        val term = query.trim()
        if (term.isEmpty()) {
            ytState = SourceSearchState.Idle
            localState = SourceSearchState.Idle
            addonStates = emptyList()
            return@LaunchedEffect
        }
        ytState = SourceSearchState.Loading
        localState = SourceSearchState.Loading
        val activeAddons = runCatching {
            SourceRegistry.activeForPlayback().filter { it.kind != SourceKind.YOUTUBE }
        }.getOrDefault(emptyList())
        addonStates = activeAddons.map { AddonSourceResult(it.displayName, SourceSearchState.Loading) }

        delay(ADD_SEARCH_DEBOUNCE_MS)

        try {
            coroutineScope {
                val ytJob = async {
                    runCatching {
                        YtMusicRepository.search(term, SearchFilter.SONGS)
                            .getOrThrow()
                            .mapNotNull { res ->
                                when (res) {
                                    is SearchResult.TopTrack -> res.song
                                    is SearchResult.Track -> res.song
                                    is SearchResult.Browse -> null
                                }
                            }
                            .filter { it.videoId.isNotBlank() }
                            .distinctBy { it.videoId }
                    }
                }
                val localJob = async {
                    runCatching {
                        (librarySongs + recentlyFavourited + recentlyPlayed)
                            .filter { it.videoId.isNotBlank() }
                            .distinctBy { it.videoId }
                            .filter { it.matchesSearch(term) }
                    }.getOrDefault(emptyList())
                }
                val addonJobs = activeAddons.map { source ->
                    source to async {
                        runCatching {
                            withTimeout(ADDON_SOURCE_TIMEOUT_MS) {
                                source.search(term, 15)
                                    .filter { it.videoId.isNotBlank() }
                                    .distinctBy { it.videoId }
                            }
                        }
                    }
                }

                ytState = ytJob.await().fold(
                    onSuccess = { SourceSearchState.Success(it) },
                    onFailure = { SourceSearchState.Error(it.message ?: "YouTube search failed") },
                )
                localState = SourceSearchState.Success(localJob.await())
                addonStates = addonJobs.map { (source, job) ->
                    val result = job.await().fold(
                        onSuccess = { SourceSearchState.Success(it) },
                        onFailure = { SourceSearchState.Error(it.message ?: "Search unavailable") },
                    )
                    AddonSourceResult(source.displayName, result)
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            ytState = SourceSearchState.Error(t.message ?: "Search unavailable")
        }
    }

    ModalBottomSheet(
        onDismissRequest = closeSheet,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
    ) {
        BackHandler {
            if (navStack.size > 1) navStack.removeAt(navStack.lastIndex)
            else if (query.isNotEmpty()) query = ""
            else closeSheet()
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.95f)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Centered context title at top matching Apple Music Add Music modal.
            Text(
                text = "Add to \"$cleanTargetTitle\"",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 14.dp, bottom = 2.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        if (navStack.size > 1) navStack.removeAt(navStack.lastIndex)
                        else closeSheet()
                    },
                ) {
                    Icon(
                        imageVector = if (navStack.size > 1) {
                            Icons.AutoMirrored.Rounded.ArrowBack
                        } else {
                            Icons.Rounded.Close
                        },
                        contentDescription = if (navStack.size > 1) "Back" else "Cancel",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Adds apply live",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = closeSheet) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Done",
                        tint = AppleBlue,
                    )
                }
            }

            if (currentRoute is AddSongsRoute.Root) {
                SearchField(
                    query = query,
                    onQueryChange = { query = it },
                    onSubmit = {},
                    placeholder = "Artists, Songs, Lyrics and more",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PAGE_GUTTER)
                        .padding(top = 4.dp, bottom = 12.dp),
                )
            }

            when (val route = currentRoute) {
                AddSongsRoute.Root -> {
                    if (query.isNotBlank()) {
                        MultiSourceSearchResults(
                            ytState = ytState,
                            localState = localState,
                            addonStates = addonStates,
                            addedIds = addedIds,
                            likedVideoIds = likedVideoIds,
                            onAddSong = { addBatch(listOf(it)) },
                        )
                    } else {
                        val filteredSuggested = remember(suggestedSongs, addedIds) {
                            suggestedSongs
                                .filter { it.videoId.isNotBlank() && it.videoId !in addedIds }
                                .distinctBy { it.videoId }
                        }
                        val safeRecentPlayed = remember(recentlyPlayed) {
                            recentlyPlayed
                                .filter { it.videoId.isNotBlank() }
                                .distinctBy { it.videoId }
                                .take(20)
                        }
                        val safeReplaySongs = remember(fromYourReplay) {
                            fromYourReplay
                                .filter { it.videoId.isNotBlank() }
                                .distinctBy { it.videoId }
                                .take(20)
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 28.dp),
                        ) {
                            item(key = "lib_heading") {
                                SectionHeadingText("Library")
                            }
                            item(key = "lib_rows") {
                                val rows = listOf(
                                    Triple(AddSongsCategory.ARTISTS, Icons.Rounded.Mic, "Artists"),
                                    Triple(AddSongsCategory.ALBUMS, Icons.Rounded.Album, "Albums"),
                                    Triple(AddSongsCategory.SONGS, Icons.Rounded.MusicNote, "Songs"),
                                    Triple(AddSongsCategory.PLAYLISTS, Icons.AutoMirrored.Rounded.QueueMusic, "Playlists"),
                                    Triple(AddSongsCategory.RECENTLY_ADDED, Icons.Rounded.Schedule, "Recently Added"),
                                )
                                Column(Modifier.padding(bottom = 14.dp)) {
                                    rows.forEachIndexed { index, (kind, icon, label) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 50.dp)
                                                .clickable { navStack.add(AddSongsRoute.Category(kind)) }
                                                .padding(horizontal = PAGE_GUTTER),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onBackground,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Spacer(Modifier.width(14.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        if (index < rows.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(start = PAGE_GUTTER + 34.dp),
                                                thickness = 0.5.dp,
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                            )
                                        }
                                    }
                                }
                            }
                            if (filteredSuggested.isNotEmpty()) {
                                item(key = "suggested_carousel") {
                                    AddSongsCarouselSection(
                                        title = "Suggested Songs",
                                        songs = filteredSuggested,
                                        addedIds = addedIds,
                                        likedVideoIds = likedVideoIds,
                                        onAddSong = { addBatch(listOf(it)) },
                                    )
                                }
                            }
                            if (safeRecentPlayed.isNotEmpty()) {
                                item(key = "recent_played_carousel") {
                                    AddSongsCarouselSection(
                                        title = "Recently Played",
                                        songs = safeRecentPlayed,
                                        addedIds = addedIds,
                                        likedVideoIds = likedVideoIds,
                                        onAddSong = { addBatch(listOf(it)) },
                                    )
                                }
                            }
                            if (safeReplaySongs.isNotEmpty()) {
                                item(key = "from_your_replay_carousel") {
                                    AddSongsCarouselSection(
                                        title = "From Your Replay",
                                        songs = safeReplaySongs,
                                        addedIds = addedIds,
                                        likedVideoIds = likedVideoIds,
                                        onAddSong = { addBatch(listOf(it)) },
                                    )
                                }
                            }
                        }
                    }
                }

                is AddSongsRoute.Category -> {
                    AddSongsCategoryView(
                        kind = route.kind,
                        targetBrowseId = targetBrowseId,
                        libraryShelves = libraryShelves,
                        librarySongs = librarySongs,
                        recentlyFavourited = recentlyFavourited,
                        recentlyPlayed = recentlyPlayed,
                        localPlaylists = localPlaylists,
                        addedIds = addedIds,
                        likedVideoIds = likedVideoIds,
                        onOpenCollection = { col -> navStack.add(col) },
                        onAddSong = { addBatch(listOf(it)) },
                        onBulkAddCollection = { browseId, isArtist ->
                            scope.launch {
                                val loaded = loadCollectionSongs(browseId, isArtist)
                                if (loaded.isNotEmpty()) addBatch(loaded)
                                else onNotice("No tracks found to add")
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                is AddSongsRoute.Collection -> {
                    AddSongsCollectionView(
                        collection = route,
                        addedIds = addedIds,
                        likedVideoIds = likedVideoIds,
                        onAddSong = { addBatch(listOf(it)) },
                        onBulkAdd = { songs -> addBatch(songs) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeadingText(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER)
            .padding(top = 10.dp, bottom = 6.dp),
    )
}

@Composable
private fun AddSongsCarouselSection(
    title: String,
    songs: List<Song>,
    addedIds: Set<String>,
    likedVideoIds: Set<String>,
    onAddSong: (Song) -> Unit,
) {
    val pages = remember(songs) { songs.distinctBy { it.videoId }.chunked(4) }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val columnWidth = (screenWidthDp * 0.86f).coerceIn(220.dp, 360.dp)
    Column(Modifier.padding(bottom = 18.dp)) {
        SectionHeadingText(title)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 4.dp, end = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(
                count = pages.size,
                key = { idx -> "$title:page:$idx" },
            ) { idx ->
                Column(
                    modifier = Modifier.width(columnWidth),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    pages[idx].forEach { song ->
                        AddSongTrackRow(
                            song = song,
                            added = song.videoId in addedIds,
                            starred = song.videoId in likedVideoIds,
                            horizontalPadding = 0.dp,
                            onAdd = { onAddSong(song) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiSourceSearchResults(
    ytState: SourceSearchState,
    localState: SourceSearchState,
    addonStates: List<AddonSourceResult>,
    addedIds: Set<String>,
    likedVideoIds: Set<String>,
    onAddSong: (Song) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item(key = "src_youtube") {
            SourceSectionBlock(
                sourceTitle = "YouTube Music",
                state = ytState,
                addedIds = addedIds,
                likedVideoIds = likedVideoIds,
                onAddSong = onAddSong,
            )
        }
        item(key = "src_local") {
            SourceSectionBlock(
                sourceTitle = "Library & Local",
                state = localState,
                addedIds = addedIds,
                likedVideoIds = likedVideoIds,
                onAddSong = onAddSong,
            )
        }
        if (addonStates.isNotEmpty()) {
            items(addonStates, key = { "addon:${it.sourceName}" }) { addon ->
                SourceSectionBlock(
                    sourceTitle = addon.sourceName,
                    state = addon.state,
                    addedIds = addedIds,
                    likedVideoIds = likedVideoIds,
                    onAddSong = onAddSong,
                )
            }
        } else {
            item(key = "addon_none") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
                ) {
                    Text(
                        text = "Addons",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "No addons configured.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceSectionBlock(
    sourceTitle: String,
    state: SourceSearchState,
    addedIds: Set<String>,
    likedVideoIds: Set<String>,
    onAddSong: (Song) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Text(
            text = sourceTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 6.dp),
        )
        when (state) {
            SourceSearchState.Idle -> Unit
            SourceSearchState.Loading -> Row(
                modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                Text(
                    text = "Searching $sourceTitle…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            is SourceSearchState.Error -> Text(
                text = state.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 6.dp),
            )
            is SourceSearchState.Success -> {
                if (state.songs.isEmpty()) {
                    Text(
                        text = "No results from $sourceTitle",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 6.dp),
                    )
                } else {
                    state.songs.forEachIndexed { idx, song ->
                        AddSongTrackRow(
                            song = song,
                            added = song.videoId in addedIds,
                            starred = song.videoId in likedVideoIds,
                            onAdd = { onAddSong(song) },
                        )
                        if (idx < state.songs.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = ADD_SONG_DIVIDER_INSET),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddSongsCategoryView(
    kind: AddSongsCategory,
    targetBrowseId: String,
    libraryShelves: List<HomeShelf>,
    librarySongs: List<Song>,
    recentlyFavourited: List<Song>,
    recentlyPlayed: List<Song>,
    localPlaylists: List<ShelfItem>,
    addedIds: Set<String>,
    likedVideoIds: Set<String>,
    onOpenCollection: (AddSongsRoute.Collection) -> Unit,
    onAddSong: (Song) -> Unit,
    onBulkAddCollection: (browseId: String, isArtist: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item(key = "cat_title") {
            SectionHeadingText(kind.title)
        }
        when (kind) {
            AddSongsCategory.ARTISTS -> {
                val artists = libraryShelves
                    .firstOrNull { it.title == "Subscriptions" }
                    ?.items
                    .orEmpty()
                    .distinctBy { it.browseId ?: it.title }
                if (artists.isEmpty()) {
                    item { EmptyCategoryHint("No subscribed artists yet.") }
                } else {
                    items(artists, key = { it.browseId ?: it.title }) { artist ->
                        AddSongsBrowseRow(
                            item = artist,
                            showBulkAdd = false,
                            onClick = {
                                artist.browseId?.let { id ->
                                    onOpenCollection(
                                        AddSongsRoute.Collection(
                                            browseId = id,
                                            title = artist.title,
                                            subtitle = "Artist",
                                            thumbnailUrl = artist.thumbnailUrl,
                                            isArtist = true,
                                        ),
                                    )
                                }
                            },
                            onBulkAdd = {},
                        )
                    }
                }
            }
            AddSongsCategory.ALBUMS -> {
                val albums = libraryShelves
                    .firstOrNull { it.title == "Albums" }
                    ?.items
                    .orEmpty()
                    .distinctBy { it.browseId ?: it.title }
                if (albums.isEmpty()) {
                    item(key = "albums_empty") { EmptyCategoryHint("No saved albums yet.") }
                } else {
                    items(albums, key = { "album:${it.browseId ?: it.title}" }) { album ->
                        AddSongsBrowseRow(
                            item = album,
                            showBulkAdd = album.browseId != null,
                            onClick = {
                                album.browseId?.let { id ->
                                    onOpenCollection(
                                        AddSongsRoute.Collection(
                                            browseId = id,
                                            title = album.title,
                                            subtitle = album.subtitle,
                                            thumbnailUrl = album.thumbnailUrl,
                                            isAlbum = true,
                                        ),
                                    )
                                }
                            },
                            onBulkAdd = { album.browseId?.let { onBulkAddCollection(it, false) } },
                        )
                    }
                }
            }
            AddSongsCategory.PLAYLISTS -> {
                val cleanTarget = targetBrowseId.removePrefix("VL")
                val remote = libraryShelves
                    .firstOrNull { it.title == YtMusicRepository.PLAYLISTS_SHELF }
                    ?.items
                    .orEmpty()
                val playlists = (localPlaylists + remote)
                    .distinctBy { (it.browseId ?: it.title).removePrefix("VL") }
                    .filterNot { it.browseId?.removePrefix("VL") == cleanTarget }
                if (playlists.isEmpty()) {
                    item { EmptyCategoryHint("No other playlists found.") }
                } else {
                    items(playlists, key = { it.browseId ?: it.title }) { pl ->
                        val cover = PlaylistCovers.urlFor(pl.browseId) ?: pl.thumbnailUrl
                        val title = displayFavouriteSongsTitle(pl.browseId, pl.title)
                        AddSongsBrowseRow(
                            item = pl.copy(title = title, thumbnailUrl = cover),
                            showBulkAdd = pl.browseId != null,
                            onClick = {
                                pl.browseId?.let { id ->
                                    onOpenCollection(
                                        AddSongsRoute.Collection(
                                            browseId = id,
                                            title = title,
                                            subtitle = pl.subtitle,
                                            thumbnailUrl = cover,
                                        ),
                                    )
                                }
                            },
                            onBulkAdd = { pl.browseId?.let { onBulkAddCollection(it, false) } },
                        )
                    }
                }
            }
            AddSongsCategory.SONGS -> {
                val songs = (recentlyFavourited + librarySongs).distinctBy { it.videoId }
                if (songs.isEmpty()) {
                    item { EmptyCategoryHint("No library songs available.") }
                } else {
                    items(songs, key = { it.videoId }) { song ->
                        AddSongTrackRow(
                            song = song,
                            added = song.videoId in addedIds,
                            starred = song.videoId in likedVideoIds,
                            onAdd = { onAddSong(song) },
                        )
                    }
                }
            }
            AddSongsCategory.RECENTLY_ADDED -> {
                val songs = (recentlyFavourited + recentlyPlayed + librarySongs).distinctBy { it.videoId }.take(50)
                if (songs.isEmpty()) {
                    item { EmptyCategoryHint("No recently added songs yet.") }
                } else {
                    items(songs, key = { it.videoId }) { song ->
                        AddSongTrackRow(
                            song = song,
                            added = song.videoId in addedIds,
                            starred = song.videoId in likedVideoIds,
                            onAdd = { onAddSong(song) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddSongsCollectionView(
    collection: AddSongsRoute.Collection,
    addedIds: Set<String>,
    likedVideoIds: Set<String>,
    onAddSong: (Song) -> Unit,
    onBulkAdd: (List<Song>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var songsState by remember(collection.browseId) {
        mutableStateOf<UiState<List<Song>>>(UiState.Loading)
    }
    LaunchedEffect(collection.browseId, collection.isArtist) {
        songsState = UiState.Loading
        val loaded = runCatching { loadCollectionSongs(collection.browseId, collection.isArtist) }
        songsState = loaded.fold(
            onSuccess = { UiState.Success(it) },
            onFailure = { UiState.Error(it.message ?: "Couldn't load tracks") },
        )
    }

    val loadedSongs = (songsState as? UiState.Success)?.data.orEmpty()
    val allAdded = loadedSongs.isNotEmpty() && loadedSongs.all { it.videoId in addedIds }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item(key = "col_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PAGE_GUTTER, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isFavouriteSongsId(collection.browseId)) {
                    FavouriteSongsTile(
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.size(64.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!collection.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = collection.thumbnailUrl.artworkAt(ROW_ART_PX),
                                contentDescription = collection.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = displayFavouriteSongsTitle(collection.browseId, collection.title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (collection.subtitle.isNotBlank()) {
                        Text(
                            text = collection.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (loadedSongs.isNotEmpty()) {
                        Text(
                            text = if (loadedSongs.size == 1) "1 song" else "${loadedSongs.size} songs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (loadedSongs.isNotEmpty()) {
                    IconButton(onClick = { onBulkAdd(loadedSongs) }) {
                        Icon(
                            imageVector = if (allAdded) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline,
                            contentDescription = "Add all songs",
                            tint = if (allAdded) AppleBlue else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        }
        when (val st = songsState) {
            UiState.Loading -> item(key = "col_loading") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp)) }
            }
            is UiState.Error -> item(key = "col_error") {
                EmptyCategoryHint(st.message)
            }
            is UiState.Success -> {
                val safeSongs = st.data.filter { it.videoId.isNotBlank() }.distinctBy { it.videoId }
                if (safeSongs.isEmpty()) {
                    item(key = "col_empty") { EmptyCategoryHint("No songs found here.") }
                } else {
                    items(safeSongs, key = { "col_song:${it.videoId}" }) { song ->
                        AddSongTrackRow(
                            song = song,
                            added = song.videoId in addedIds,
                            starred = song.videoId in likedVideoIds,
                            onAdd = { onAddSong(song) },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = ADD_SONG_DIVIDER_INSET),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddSongsBrowseRow(
    item: ShelfItem,
    showBulkAdd: Boolean,
    onClick: () -> Unit,
    onBulkAdd: () -> Unit,
) {
    val isFav = isFavouriteSongsId(item.browseId)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = PAGE_GUTTER, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isFav) {
            FavouriteSongsTile(
                shape = RoundedCornerShape(7.dp),
                modifier = Modifier.size(46.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (!item.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl.artworkAt(ROW_ART_PX),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = displayFavouriteSongsTitle(item.browseId, item.title),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank() && !isFav) {
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showBulkAdd) {
            IconButton(onClick = onBulkAdd) {
                Icon(
                    imageVector = Icons.Rounded.AddCircleOutline,
                    contentDescription = "Add all",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

private val ADD_SONG_STAR_GUTTER = 16.dp
private val ADD_SONG_LIST_START = PAGE_GUTTER + 2.dp
private val ADD_SONG_DIVIDER_INSET = ADD_SONG_LIST_START + 46.dp + 12.dp

@Composable
private fun AddSongTrackRow(
    song: Song,
    added: Boolean,
    starred: Boolean,
    horizontalPadding: androidx.compose.ui.unit.Dp = PAGE_GUTTER,
    onAdd: () -> Unit,
) {
    val startInset = if (horizontalPadding == 0.dp) ADD_SONG_STAR_GUTTER else ADD_SONG_LIST_START
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !added, onClick = onAdd),
    ) {
        if (starred) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(startInset),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = Color(0xFFFFC107),
                    modifier = Modifier.size(9.dp),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = startInset, end = horizontalPadding, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (!song.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = song.thumbnailUrl.artworkAt(ROW_ART_PX),
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (song.artist.isNotBlank()) {
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onAdd, enabled = !added) {
                Icon(
                    imageVector = if (added) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline,
                    contentDescription = if (added) "Added" else "Add song",
                    tint = if (added) AppleBlue else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptyCategoryHint(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER, vertical = 20.dp),
    )
}

private suspend fun loadCollectionSongs(browseId: String, isArtist: Boolean): List<Song> {
    LocalPlaylistStore.getPlaylist(browseId)?.let { return it.songs }
    return runCatching {
        if (isArtist) {
            YtMusicRepository.artistPage(browseId).getOrNull()?.songs.orEmpty()
        } else {
            YtMusicRepository.browseSongs(browseId).getOrNull()?.songs.orEmpty()
        }
    }.getOrDefault(emptyList())
}
