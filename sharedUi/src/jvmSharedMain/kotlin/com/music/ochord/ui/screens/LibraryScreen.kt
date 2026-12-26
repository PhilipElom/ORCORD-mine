package com.music.ochord.ui.screens

import com.music.ochord.sharedui.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import coil3.compose.AsyncImage
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import com.music.ochord.ui.components.SearchField
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import com.music.ochord.ui.components.ShelfRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.ochord.data.YtMusicRepository
import com.music.ochord.data.model.HomeShelf
import com.music.ochord.data.model.LibraryPage
import com.music.ochord.data.model.ShelfItem
import com.music.ochord.data.model.UiState
import com.music.ochord.data.settings.LibrarySort
import com.music.ochord.ui.AppUi
import com.music.ochord.ui.icons.BitChordIcons
import com.music.ochord.ui.components.FavouriteSongsTile
import com.music.ochord.ui.components.LIBRARY_GRID_SPACING
import com.music.ochord.ui.components.MessageState
import com.music.ochord.ui.components.PAGE_GUTTER
import com.music.ochord.ui.components.PullToRefresh
import com.music.ochord.ui.components.SHELF_CARD_WIDTH
import com.music.ochord.ui.components.displayFavouriteSongsTitle
import com.music.ochord.ui.components.isFavouriteSongsId
import com.music.ochord.ui.components.libraryGrid
import com.music.ochord.ui.components.librarySkeleton

/**
 * The signed-in library: the saved collections, as shelves of cards.
 *
 * Deliberately only the collections. This page used to end with two runs of
 * track rows — "Liked Music" and "Songs" — which are two overlapping answers
 * to the same question and read as one list that couldn't make up its mind: a
 * track that stopped being liked didn't leave the page, it moved down it, into
 * a section most people had taken for more of the same. Liked Music is a
 * playlist, and it is reached the way every other playlist here is, by opening
 * its card.
 *
 * The liked list is still fetched — it is what the rest of the app reads a
 * track's rating off (see MainViewModel's `likeStatuses`); it just isn't a
 * second place to browse it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    signedIn: Boolean,
    state: UiState<LibraryPage>,
    listState: LazyListState,
    onShelfItemClick: (ShelfItem) -> Unit,
    onShelfItemLongPress: (ShelfItem) -> Unit,
    onNewPlaylist: () -> Unit,
    onImportSpotifyPlaylist: (() -> Unit)? = null,
    /**
     * A shelf's "Show all" — every shelf's row here stops at five cards (see
     * [LibraryGridShelf]), so this is the only way to reach whatever didn't
     * fit.
     */
    onShowAll: (HomeShelf) -> Unit,
    /**
     * The way in to Replay at the head of the page — the row of Replay cards,
     * their placeholders while the history is read, or nothing at all.
     */
    replay: @Composable () -> Unit,
    onSignIn: () -> Unit,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: PullToRefreshState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    /**
     * The device's folders — downloads, local files, the remote libraries this
     * build supports — drawn as a list under the Replay cards. Built by the
     * app, since which of those exist is the platform's business.
     */
    links: List<LibraryLink>,
    /**
     * Left unused on phones where downloaded playlists remain in their normal
     * playlist cards when offline (Apple Music style) instead of duplicating
     * an "On device" section in Library.
     */
    deviceItems: List<ShelfItem> = emptyList(),
    /** True when the device has no validated internet connection. */
    isOffline: Boolean = false,
    /** Normalized playlist IDs (without "VL" prefix) that have at least one downloaded song. */
    downloadedPlaylistIds: Set<String> = emptySet(),
    /** Saved playlist cards (using their normal browseIds) for offline display when Library can't fetch. */
    offlineFallbackPlaylists: List<ShelfItem> = emptyList(),
    /** Locally imported playlists (URL/file/Spotify without account), shown inside the normal Playlists grid. */
    localPlaylists: List<ShelfItem> = emptyList(),
    /** The big "Library" heading; the desktop's pages carry none. */
    showTitle: Boolean = true,
    /**
     * When true, renders this exact screen as an offline-only mirror of Library
     * for the Downloaded page: keeps only downloaded pinned items in their
     * Library positions, renders [links] (Playlists/Artists/Albums), displays
     * [recentItems] under [recentSectionTitle], and hides non-downloaded items.
     */
    downloadedOnly: Boolean = false,
    recentSectionTitle: String? = null,
    recentItems: List<ShelfItem> = emptyList(),
    emptyMessage: String? = null,
) {
    val pinnedPlaylists by AppUi.host.pinnedPlaylists.collectAsStateWithLifecycle()
    val playlistsShelf = remember(state) {
        (state as? UiState.Success)?.data?.shelves?.firstOrNull { it.title == PLAYLISTS }
    }
    val downloadedIdSet = remember(downloadedPlaylistIds) {
        downloadedPlaylistIds.map { it.removePrefix("VL") }.toSet()
    }
    val normalizedPinnedIds = remember(pinnedPlaylists) {
        pinnedPlaylists.map { it.removePrefix("local:playlist:").removePrefix("VL") }
    }
    val offlineMode = isOffline || downloadedOnly
    val availablePlaylists = remember(playlistsShelf, offlineFallbackPlaylists, localPlaylists, offlineMode, downloadedIdSet) {
        val base = if (offlineMode) {
            (offlineFallbackPlaylists + playlistsShelf?.items.orEmpty())
                .distinctBy { (it.browseId ?: it.title).removePrefix("VL") }
        } else {
            (playlistsShelf?.items.orEmpty() + offlineFallbackPlaylists)
                .distinctBy { (it.browseId ?: it.title).removePrefix("VL") }
        }
        val remoteFiltered = if (offlineMode) {
            base.filter { item ->
                val clean = item.browseId?.removePrefix("VL")
                clean != null && clean in downloadedIdSet
            }
        } else {
            playlistsShelf?.items.orEmpty()
        }
        val localFiltered = if (downloadedOnly) {
            localPlaylists.filter { item ->
                val clean = item.browseId?.removePrefix("VL")
                clean != null && clean in downloadedIdSet
            }
        } else {
            localPlaylists
        }
        (localFiltered + remoteFiltered).distinctBy { (it.browseId ?: it.title).removePrefix("VL") }
    }
    val pinnedCandidates = remember(availablePlaylists, recentItems, downloadedOnly, downloadedIdSet) {
        if (downloadedOnly) {
            (availablePlaylists + recentItems)
                .filter { item ->
                    val clean = item.browseId?.removePrefix("local:playlist:")?.removePrefix("VL")
                    clean != null && clean in downloadedIdSet
                }
                .distinctBy { (it.browseId ?: it.title).removePrefix("local:playlist:").removePrefix("VL") }
        } else {
            availablePlaylists
        }
    }
    val pinnedItems = remember(pinnedCandidates, normalizedPinnedIds) {
        if (normalizedPinnedIds.isEmpty() || pinnedCandidates.isEmpty()) emptyList()
        else {
            val byId = pinnedCandidates
                .filter { it.browseId != null }
                .associateBy { it.browseId!!.removePrefix("local:playlist:").removePrefix("VL") }
            normalizedPinnedIds.mapNotNull { byId[it] }
        }
    }
    if (downloadedOnly) {
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            contentPadding = contentPadding,
        ) {
            if (pinnedItems.isEmpty() && recentItems.isEmpty()) {
                item(key = "downloaded_empty") {
                    MessageState(
                        message = emptyMessage ?: "No downloaded music yet.\nDownload a playlist, Favourite Songs, or a saved album to listen offline.",
                    )
                }
                return@LazyColumn
            }
            if (pinnedItems.isNotEmpty()) {
                item(key = "pinned_grid") {
                    PinnedPlaylistsGrid(
                        items = pinnedItems,
                        onItemClick = onShelfItemClick,
                        onItemLongPress = onShelfItemLongPress,
                    )
                }
            }
            if (links.isNotEmpty()) {
                item(key = "links") { LibraryLinkList(links = links, onClick = onShelfItemClick) }
            }
            if (recentItems.isNotEmpty()) {
                item(key = "recent_downloaded_header") {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        SectionHeader(title = recentSectionTitle ?: "Recently Downloaded")
                    }
                }
                val rows = recentItems.chunked(2)
                items(
                    count = rows.size,
                    key = { idx ->
                        "recent_dl_row:" + rows[idx].joinToString("|") { it.browseId ?: it.title }
                    },
                ) { idx ->
                    val row = rows[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PAGE_GUTTER)
                            .padding(bottom = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
                    ) {
                        row.forEach { item ->
                            ShelfCard(
                                item = item,
                                onClick = { onShelfItemClick(item) },
                                onLongPress = { onShelfItemLongPress(item) },
                                modifier = Modifier.weight(1f),
                                isPinned = item.browseId?.removePrefix("local:playlist:")?.removePrefix("VL") in normalizedPinnedIds,
                                showPinIcon = false,
                                showSubtitle = false,
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        return
    }
    PullToRefresh(
        refreshing = refreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = if (showTitle) {
                PaddingValues(
                    top = (contentPadding.calculateTopPadding() - 52.dp).coerceAtLeast(0.dp),
                    bottom = contentPadding.calculateBottomPadding(),
                )
            } else {
                contentPadding
            },
        ) {
            if (showTitle) {
                item(key = "title") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .padding(start = PAGE_GUTTER, end = 148.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = stringResource(Res.string.library),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
            // Pinned playlists 3×2 grid (up to 6), matching Apple Music's top Library grid.
            // Offline: only pinned playlists with at least one downloaded song remain.
            if ((signedIn || offlineMode) && pinnedItems.isNotEmpty()) {
                item(key = "pinned_grid") {
                    PinnedPlaylistsGrid(
                        items = pinnedItems,
                        onItemClick = onShelfItemClick,
                        onItemLongPress = onShelfItemLongPress,
                    )
                }
            }
            if (links.isNotEmpty()) {
                item(key = "links") { LibraryLinkList(links = links, onClick = onShelfItemClick) }
            }
            // No duplicate "On Device" section in Library — downloaded tracks live
            // inside Downloads, and playlists with downloaded songs stay in their
            // normal place below (and in Pinned Playlists above) even offline.
            if (!signedIn) {
                val lowerPlaylists = hidePinnedFavouriteSongs(availablePlaylists, normalizedPinnedIds)
                if (lowerPlaylists.isNotEmpty()) {
                    item(key = "playlists_grid_header") {
                        PlaylistTwoColumnHeader(
                            onNewPlaylist = onNewPlaylist,
                            onImportSpotifyPlaylist = onImportSpotifyPlaylist,
                        )
                    }
                    val offlineRows = lowerPlaylists.chunked(2)
                    items(
                        count = offlineRows.size,
                        key = { idx ->
                            "offline_playlist_row:" + offlineRows[idx].joinToString("|") { it.browseId ?: it.title }
                        },
                    ) { idx ->
                        val row = offlineRows[idx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = PAGE_GUTTER)
                                .padding(bottom = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
                        ) {
                            row.forEach { item ->
                                ShelfCard(
                                    item = item,
                                    onClick = { onShelfItemClick(item) },
                                    onLongPress = { onShelfItemLongPress(item) },
                                    modifier = Modifier.weight(1f),
                                    isPinned = item.browseId?.removePrefix("local:playlist:")?.removePrefix("VL") in normalizedPinnedIds,
                                    showPinIcon = false,
                                    showSubtitle = false,
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    item(key = "playlists_header") {
                        PlaylistTwoColumnSection(
                            items = emptyList(),
                            pinnedPlaylists = emptyList(),
                            onItemClick = onShelfItemClick,
                            onItemLongPress = onShelfItemLongPress,
                            onNewPlaylist = onNewPlaylist,
                            onImportSpotifyPlaylist = onImportSpotifyPlaylist,
                        )
                    }
                }
                item {
                    MessageState(
                        message = stringResource(Res.string.library_sign_in_description),
                        actionLabel = stringResource(Res.string.sign_in),
                        onAction = onSignIn,
                    )
                }
                return@LazyColumn
            }
            if (offlineMode) {
                // Offline Apple Music mode: keep only playlists that have at least one
                // downloaded song, in their normal 2×N form. Playlists with none vanish.
                val lowerPlaylists = hidePinnedFavouriteSongs(availablePlaylists, normalizedPinnedIds)
                if (lowerPlaylists.isNotEmpty()) {
                    item(key = "playlists_grid_header") {
                        PlaylistTwoColumnHeader(
                            onNewPlaylist = onNewPlaylist,
                            onImportSpotifyPlaylist = onImportSpotifyPlaylist,
                        )
                    }
                    val offlineRows = lowerPlaylists.chunked(2)
                    items(
                        count = offlineRows.size,
                        key = { idx ->
                            "playlist_row:" + offlineRows[idx].joinToString("|") { it.browseId ?: it.title }
                        },
                    ) { idx ->
                        val row = offlineRows[idx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = PAGE_GUTTER)
                                .padding(bottom = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
                        ) {
                            row.forEach { item ->
                                ShelfCard(
                                    item = item,
                                    onClick = { onShelfItemClick(item) },
                                    onLongPress = { onShelfItemLongPress(item) },
                                    modifier = Modifier.weight(1f),
                                    isPinned = item.browseId?.removePrefix("local:playlist:")?.removePrefix("VL") in normalizedPinnedIds,
                                    showPinIcon = false,
                                    showSubtitle = false,
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                return@LazyColumn
            }
            when (state) {
                is UiState.Loading -> librarySkeleton()
                is UiState.Error -> item {
                    MessageState(state.message, actionLabel = stringResource(Res.string.retry), onAction = onRetry)
                }
                is UiState.Success -> {
                    val remoteSorted = playlistsShelf?.pinnedFirst(pinnedPlaylists)?.items.orEmpty()
                    val albumsShelfItems = state.data.shelves
                        .firstOrNull { it.title == "Albums" }
                        ?.items
                        .orEmpty()
                    val recentlyAdded = hidePinnedFavouriteSongs(
                        (localPlaylists + remoteSorted + albumsShelfItems)
                            .distinctBy { (it.browseId ?: it.title).removePrefix("VL") },
                        normalizedPinnedIds,
                    )
                    item(key = "playlists_grid_header") {
                        PlaylistTwoColumnHeader(
                            onNewPlaylist = onNewPlaylist,
                            onImportSpotifyPlaylist = onImportSpotifyPlaylist,
                        )
                    }
                    val rows = recentlyAdded.chunked(2)
                    items(
                        count = rows.size,
                        key = { idx ->
                            val row = rows[idx]
                            "playlist_row:" + row.joinToString("|") { it.browseId ?: it.title }
                        },
                    ) { idx ->
                        val row = rows[idx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = PAGE_GUTTER)
                                .padding(bottom = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
                        ) {
                            row.forEach { item ->
                                ShelfCard(
                                    item = item,
                                    onClick = { onShelfItemClick(item) },
                                    onLongPress = { onShelfItemLongPress(item) },
                                    modifier = Modifier.weight(1f),
                                    isPinned = item.browseId?.removePrefix("local:playlist:")?.removePrefix("VL") in normalizedPinnedIds,
                                    showPinIcon = false,
                                    showSubtitle = false,
                                )
                            }
                            if (row.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One of the Library's folder rows: the page [item] opens, behind [icon]. */
/** [logo], when set, is drawn in place of [icon] — a service's own mark. */
data class LibraryLink(val item: ShelfItem, val icon: ImageVector, val logo: DrawableResource? = null)

/**
 * Hides "Favourite Songs" from the lower Playlists grid when it is already
 * shown in the top Pinned row. All other pinned playlists stay visible below.
 */
private fun hidePinnedFavouriteSongs(
    items: List<ShelfItem>,
    normalizedPinnedIds: List<String>,
): List<ShelfItem> = items.filterNot { item ->
    val norm = item.browseId?.removePrefix("local:playlist:")?.removePrefix("VL")
    isFavouriteSongsId(item.browseId) && norm != null && norm in normalizedPinnedIds
}

/**
 * The folders as a plain list — icon, name, chevron, hairlines between — the
 * way a music app's library has always opened, rather than as cards that all
 * look alike because none of them has artwork.
 */
@Composable
private fun LibraryLinkList(links: List<LibraryLink>, onClick: (ShelfItem) -> Unit) {
    Column(Modifier.padding(top = 4.dp, bottom = 20.dp)) {
        links.forEachIndexed { index, link ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable { onClick(link.item) }
                    .padding(start = PAGE_GUTTER + LINK_LEADING_INSET, end = PAGE_GUTTER),
            ) {
                Box(
                    modifier = Modifier.width(LINK_ICON_SIZE),
                    contentAlignment = Alignment.Center,
                ) {
                    if (link.logo != null) {
                        Icon(
                            painter = painterResource(link.logo),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(LINK_ICON_SIZE),
                        )
                    } else {
                        Icon(
                            imageVector = link.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(LINK_ICON_SIZE),
                        )
                    }
                }
                Spacer(Modifier.width(LINK_ICON_GAP))
                Text(
                    text = link.item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = BitChordIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .5f),
                    modifier = Modifier.size(18.dp),
                )
            }
            if (index < links.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(
                        start = PAGE_GUTTER + LINK_LEADING_INSET + LINK_ICON_SIZE + LINK_ICON_GAP,
                        end = PAGE_GUTTER,
                    ),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

private val LINK_LEADING_INSET = 6.dp
private val LINK_ICON_SIZE = 24.dp
private val LINK_ICON_GAP = 16.dp

/** Up to 6 pinned playlists in a crisp Apple-Music-style 3×2 grid. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PinnedPlaylistsGrid(
    items: List<ShelfItem>,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
) {
    val rows = items.chunked(3)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER)
            .padding(top = 6.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { item ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                onClick = { onItemClick(item) },
                                onLongClick = { onItemLongPress(item) },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isFavouriteSongsId(item.browseId)) {
                                FavouriteSongsTile(
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                AsyncImage(
                                    model = item.thumbnailUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Text(
                            text = displayFavouriteSongsTitle(item.browseId, item.title),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 5.dp),
                        )
                    }
                }
                repeat(3 - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PlaylistTwoColumnHeader(
    onNewPlaylist: () -> Unit,
    onImportSpotifyPlaylist: (() -> Unit)? = null,
) {
    Column(Modifier.padding(bottom = 8.dp)) {
        SectionHeader(title = "Recently Added")
    }
}

@Composable
private fun PlaylistTwoColumnSection(
    items: List<ShelfItem>,
    pinnedPlaylists: List<String>,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    onNewPlaylist: () -> Unit,
    onImportSpotifyPlaylist: (() -> Unit)? = null,
) {
    PlaylistTwoColumnHeader(
        onNewPlaylist = onNewPlaylist,
        onImportSpotifyPlaylist = onImportSpotifyPlaylist,
    )
}

/**
 * The one shelf on this page that can be written to: it leads with the tile
 * that creates a playlist, and holding a card gets rename and delete on top of
 * the queue actions every other shelf's menu offers.
 */
@Composable
private fun PlaylistShelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    onNewPlaylist: () -> Unit,
    onImportSpotifyPlaylist: (() -> Unit)? = null,
    onShowAll: () -> Unit,
    pinnedPlaylists: List<String> = emptyList(),
) {
    val creationCards: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING)) {
            NewShelfCard(
                icon = BitChordIcons.Plus,
                label = stringResource(Res.string.new_playlist),
                subtitle = stringResource(Res.string.saved_to_youtube_music),
                onClick = onNewPlaylist,
            )
            if (onImportSpotifyPlaylist != null) {
                NewShelfCard(
                    icon = BitChordIcons.Download,
                    label = stringResource(Res.string.import_spotify),
                    subtitle = stringResource(Res.string.import_spotify_subtitle),
                    onClick = onImportSpotifyPlaylist,
                    logo = Res.drawable.spotify_logo,
                )
            }
        }
    }

    val hasPlaylists = shelf.items.isNotEmpty()

    LibraryGridShelf(
        shelf = shelf,
        onItemClick = onItemClick,
        onItemLongPress = onItemLongPress,
        onShowAll = onShowAll,
        pinnedPlaylists = pinnedPlaylists,
        leadingCard = if (!hasPlaylists) creationCards else null,
        trailingCard = if (hasPlaylists) creationCards else null,
    )
}

/** A Library shelf's preview row never swipes past this many cards. */
private const val LIBRARY_ROW_MAX_ITEMS = 5

/**
 * A Library shelf: a sideways-scrolling row of [SHELF_CARD_WIDTH] cards, the
 * same as every other shelf, but stopped at [LIBRARY_ROW_MAX_ITEMS] rather
 * than left to run the shelf's whole length — with a "Show all" beside the
 * title whenever there's more than that, opening the rest as a
 * vertically-scrolling grid instead. See [LibraryGridPage].
 *
 * [leadingCard], if given, occupies the first slot and counts against that
 * cap — see [PlaylistShelf].
 */
@Composable
internal fun LibraryGridShelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    onShowAll: () -> Unit,
    leadingCard: (@Composable () -> Unit)? = null,
    trailingCard: (@Composable () -> Unit)? = null,
    pinnedPlaylists: List<String> = emptyList(),
) {
    val extraCount = (if (leadingCard != null) 1 else 0) + (if (trailingCard != null) 1 else 0)
    val visibleItems = shelf.items.take((LIBRARY_ROW_MAX_ITEMS - extraCount).coerceAtLeast(0))
    val cardKeys = remember(visibleItems) { shelfCardKeys(visibleItems) }
    Column(Modifier.padding(bottom = 26.dp)) {
        SectionHeader(
            title = shelf.title,
            subtitle = shelf.subtitle,
            onShowAll = onShowAll.takeIf { shelf.items.size + extraCount > LIBRARY_ROW_MAX_ITEMS },
        )
        ShelfRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
            flingBehavior = ScrollableDefaults.flingBehavior(),
        ) {
            leadingCard?.let { card -> item(key = "leading") { card() } }
            items(visibleItems.size, key = { cardKeys[it] }) { index ->
                val item = visibleItems[index]
                ShelfCard(
                    item = item,
                    onClick = { onItemClick(item) },
                    onLongPress = { onItemLongPress(item) },
                    isPinned = item.browseId != null && item.browseId in pinnedPlaylists,
                )
            }
            trailingCard?.let { card -> item(key = "trailing") { card() } }
        }
    }
}

/**
 * One key per card in a shelf row, unique however the cards repeat. A lazy row
 * throws on a key it has seen twice, and two cards can share a browse id (a
 * shelf that lists one twice) or, with none, a title. Prefixed so no card's
 * key can be the row's "leading" or "trailing" card's.
 */
internal fun shelfCardKeys(items: List<ShelfItem>): List<String> {
    val seen = HashMap<String, Int>()
    return items.map { item ->
        val base = "card:" + (item.browseId ?: item.videoId ?: item.title)
        val count = (seen[base] ?: 0) + 1
        seen[base] = count
        if (count == 1) base else "$base#$count"
    }
}

/**
 * Apple Music-style vertical Playlists page with large bold title, rounded
 * "Search in Playlists" bar (reusing the exact Settings [SearchField]),
 *Favourite Songs red-star tile, star indicators on pinned/favourite rows, and
 * existing [LibrarySort] ordering. No standalone "New playlist" tile.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistsListPage(
    shelf: HomeShelf,
    listState: LazyListState,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    contentPadding: PaddingValues,
    downloadedOnly: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val pinnedPlaylists by AppUi.host.pinnedPlaylists.collectAsStateWithLifecycle()
    val librarySort by AppUi.host.librarySort.collectAsStateWithLifecycle()
    val normalizedPinnedIds = remember(pinnedPlaylists) {
        pinnedPlaylists.map { it.removePrefix("local:playlist:").removePrefix("VL") }.toSet()
    }
    var query by rememberSaveable { mutableStateOf("") }
    val sorted = remember(shelf, pinnedPlaylists, librarySort) {
        val normalizedShelf = shelf.copy(
            items = shelf.items.map { item ->
                item.copy(title = displayFavouriteSongsTitle(item.browseId, item.title))
            },
        )
        normalizedShelf.pinnedFirst(pinnedPlaylists).sortedForLibrary(librarySort).items
    }
    val visible = remember(sorted, query) {
        val q = query.trim()
        if (q.isEmpty()) sorted
        else sorted.filter { it.title.contains(q, ignoreCase = true) }
    }
    val starGold = Color(0xFFFFC107)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item(key = "playlists_title") {
            Text(
                text = if (downloadedOnly) "Downloaded Playlists" else shelf.title,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
            )
        }
        item(key = "playlists_search") {
            SearchField(
                query = query,
                onQueryChange = { query = it },
                onSubmit = {},
                placeholder = "Search in Playlists",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PAGE_GUTTER)
                    .padding(top = 4.dp, bottom = 12.dp),
            )
        }
        if (visible.isEmpty()) {
            item(key = "playlists_empty") {
                MessageState(
                    message = when {
                        query.isNotBlank() -> "No playlists match \"${query.trim()}\""
                        downloadedOnly -> "No downloaded playlists yet."
                        else -> "No playlists yet."
                    },
                )
            }
        } else {
            items(
                count = visible.size,
                key = { idx ->
                    val item = visible[idx]
                    "pl_row:${item.browseId ?: item.title}:$idx"
                },
            ) { idx ->
                val item = visible[idx]
                val isFav = isFavouriteSongsId(item.browseId)
                val cleanId = item.browseId?.removePrefix("local:playlist:")?.removePrefix("VL")
                val isPinned = cleanId != null && cleanId in normalizedPinnedIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { onItemClick(item) },
                            onLongClick = { onItemLongPress(item) },
                        )
                        .padding(start = 6.dp, end = PAGE_GUTTER, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.width(14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isFav || isPinned) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = starGold,
                                modifier = Modifier.size(10.dp),
                            )
                        }
                    }
                    if (isFav) {
                        FavouriteSongsTile(
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.size(52.dp),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            if (!item.thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = item.thumbnailUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = displayFavouriteSongsTitle(item.browseId, item.title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.subtitle.isNotBlank() && !isFav) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (idx < visible.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 6.dp + 14.dp + 52.dp + 14.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                    )
                }
            }
        }
    }
}

/**
 * Everything a Library shelf's "Show all" opens onto — the same cards, at the
 * same [libraryGrid] width, run down the screen instead of stopping at one row.
 */
@Composable
fun LibraryGridPage(
    shelf: HomeShelf,
    gridState: LazyGridState,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onNewPlaylist: (() -> Unit)? = null,
) {
    // Re-read live rather than trusting [shelf] to already be sorted: this page
    // is opened from a snapshot (see `AppRoute.LibraryShowAll`), and a
    // pin toggled from this page's own long-press menu must move the card
    // immediately rather than waiting for the row underneath to be revisited.
    val pinnedPlaylists by AppUi.host.pinnedPlaylists.collectAsStateWithLifecycle()
    val librarySort by AppUi.host.librarySort.collectAsStateWithLifecycle()
    // Pinning wins over the default order, but an explicit sort is a stronger,
    // more deliberate signal than a pin and is left to reorder the whole grid,
    // pinned cards included.
    val sortedShelf = shelf.pinnedFirst(pinnedPlaylists).sortedForLibrary(librarySort)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val grid = libraryGrid(maxWidth - PAGE_GUTTER * 2)
        LazyVerticalGrid(
            columns = GridCells.Fixed(grid.columns),
            state = gridState,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(horizontal = PAGE_GUTTER),
        ) {
            if (onNewPlaylist != null) {
                item(key = "leading") {
                    NewShelfCard(
                        icon = BitChordIcons.Plus,
                        label = stringResource(Res.string.new_playlist),
                        subtitle = stringResource(Res.string.saved_to_youtube_music),
                        onClick = onNewPlaylist,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            items(sortedShelf.items, key = { it.browseId ?: it.title }) { item ->
                ShelfCard(
                    item = item,
                    onClick = { onItemClick(item) },
                    onLongPress = { onItemLongPress(item) },
                    modifier = Modifier.fillMaxWidth(),
                    isPinned = item.browseId != null && item.browseId in pinnedPlaylists,
                )
            }
        }
    }
}

/**
 * Moves whichever of this shelf's cards are in [pinned] to the front, in the
 * order they were pinned, leaving everything else in its existing order behind
 * them.
 *
 * A no-op on any shelf that isn't Playlists: [pinned] only ever holds playlist
 * browse ids, so an album or artist shelf never has a card that matches.
 */
private fun HomeShelf.pinnedFirst(pinned: List<String>): HomeShelf {
    if (pinned.isEmpty()) return this
    fun norm(id: String) = id.removePrefix("local:playlist:").removePrefix("VL")
    val byId = items.filter { it.browseId != null }.associateBy { norm(it.browseId!!) }
    val pinnedItems = pinned.mapNotNull { byId[norm(it)] }.distinctBy { norm(it.browseId!!) }
    if (pinnedItems.isEmpty()) return this
    val pinnedSet = pinnedItems.mapTo(HashSet()) { norm(it.browseId!!) }
    return copy(items = pinnedItems + items.filter { it.browseId == null || norm(it.browseId!!) !in pinnedSet })
}

/**
 * A card's title is all a Library shelf carries, so [LibrarySort.DEFAULT] is
 * the only option that isn't alphabetical — everything else sorts on it.
 */
private fun HomeShelf.sortedForLibrary(sort: LibrarySort): HomeShelf = when (sort) {
    LibrarySort.DEFAULT -> this
    LibrarySort.TITLE_ASC -> copy(items = items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }))
    LibrarySort.TITLE_DESC -> copy(
        items = items.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title }),
    )
}

/** The library feed whose cards are the account's own — see [PlaylistShelf]. */
private const val PLAYLISTS = YtMusicRepository.PLAYLISTS_SHELF
