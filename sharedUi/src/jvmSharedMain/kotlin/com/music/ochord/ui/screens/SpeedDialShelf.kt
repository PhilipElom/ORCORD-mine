package com.music.ochord.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.ochord.data.model.CARD_ART_PX
import com.music.ochord.data.model.HomeShelf
import com.music.ochord.data.model.ShelfItem
import com.music.ochord.data.model.Song
import com.music.ochord.data.model.artworkAt
import com.music.ochord.ui.components.LocalHomeGutter
import com.music.ochord.ui.components.PAGE_GUTTER
import com.music.ochord.ui.components.SearchPlayingBars
import com.music.ochord.ui.components.SectionHeaderSkeleton
import com.music.ochord.ui.components.ShimmerBox
import com.music.ochord.ui.components.contextClick
import com.music.ochord.ui.components.longPressMenuClickable
import com.music.ochord.ui.components.thumbnailBorder
import com.music.ochord.ui.haptics.Haptic
import com.music.ochord.ui.haptics.rememberHaptics
import com.music.ochord.ui.player.rememberArtworkColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val SPEED_DIAL_ROWS = 3
private const val SPEED_DIAL_COLS = 3
private const val SPEED_DIAL_PER_PAGE = SPEED_DIAL_ROWS * SPEED_DIAL_COLS
private const val SPEED_DIAL_SONG_PAGES = 5

private const val SPEED_DIAL_ART_PX = 320
private val SPEED_DIAL_LABEL_SCRIM = Brush.verticalGradient(
    listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)),
)
private val SPEED_DIAL_GAP = 8.dp
private val SPEED_DIAL_TILE_SHAPE = RoundedCornerShape(10.dp)
private val SPEED_DIAL_TILE_MAX = 148.dp

/** Decelerating hop intervals (ms) for the live Feeling Lucky roulette. */
private val ROULETTE_DELAYS_MS = longArrayOf(
    55L, 60L, 65L, 70L, 80L, 92L, 108L, 126L, 148L, 175L, 205L, 240L,
)

/** Standard 3×3 die face masks (1 through 6, plus the iconic Dial diagonal). */
private val DICE_FACES: List<Set<Int>> = listOf(
    setOf(0, 4, 8),                // Dial diagonal 3
    setOf(4),                      // 1
    setOf(0, 8),                   // 2
    setOf(0, 2, 6, 8),             // 4
    setOf(0, 2, 4, 6, 8),          // 5
    setOf(0, 2, 3, 5, 6, 8),       // 6
)

private val SPEED_DIAL_SOURCE_TITLES = listOf(
    "Speed dial",
    "Panggilan cepat",
    "Quay số nhanh",
    "スピードダイヤル",
    "스피드 다이얼",
    "Listen again",
    "Nghe lại",
    "もう一度聴く",
    "Dengarkan lagi",
    "Putar ulang",
    "다시 듣기",
)

/** Whether a Home shelf is the one Speed dial is drawn from. */
fun isSpeedDialSource(title: String): Boolean {
    val trimmed = title.trim()
    return SPEED_DIAL_SOURCE_TITLES.any { it.equals(trimmed, ignoreCase = true) }
}

private fun speedDialGridTileSize(available: Dp, gutter: Dp): Dp {
    val inner = available - gutter * 2 - SPEED_DIAL_GAP * (SPEED_DIAL_COLS - 1)
    return minOf((inner / SPEED_DIAL_COLS).coerceAtLeast(64.dp), SPEED_DIAL_TILE_MAX)
}

/**
 * Speed dial — strictly separated left-anchored 3×3 pages scrolling rightward:
 * - Page 1: up to 8 pure songs + full-size adaptive Feeling Lucky dice tile fixed
 *   at slot 9 (bottom-right) when Feeling Lucky is ON (otherwise 9 songs).
 * - Pages 2–5: up to 9 pure songs each (5 song pages total, never mixes).
 * - Extra Mixes page at the end: up to 9 random mixes — ONLY shown when Mixes Dial
 *   is ON and mixes exist.
 */
@Composable
internal fun SpeedDialShelf(
    shelf: HomeShelf,
    title: String,
    mixesItems: List<ShelfItem> = emptyList(),
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    currentSong: Song?,
    isPlaying: Boolean,
) {
    val mixesEnabled by SpeedDialSetting.mixesDial.collectAsState()
    val luckyEnabled by SpeedDialSetting.feelingLucky.collectAsState()
    val showDiceSlot = luckyEnabled && (SpeedDialSetting.onFeelingLuckyPick != null || SpeedDialSetting.onFeelingLucky != null)
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()

    // Adaptive color pulled directly from the currently playing song's cover art.
    val playingPalette = rememberArtworkColors(currentSong?.thumbnailUrl)
    val fallbackAccent = MaterialTheme.colorScheme.primary
    val rawPrimary = if (currentSong != null) playingPalette.colors.firstOrNull() ?: fallbackAccent else fallbackAccent
    val rawSecondary = if (currentSong != null) playingPalette.colors.getOrNull(1) ?: rawPrimary else rawPrimary
    val diceAccent by animateColorAsState(
        targetValue = rawPrimary,
        animationSpec = tween(durationMillis = 480),
        label = "speedDialDiceAccent",
    )
    val diceSecondary by animateColorAsState(
        targetValue = rawSecondary,
        animationSpec = tween(durationMillis = 480),
        label = "speedDialDiceSecondary",
    )

    var highlightedPage by remember { mutableIntStateOf(0) }
    var highlightedSlot by remember { mutableStateOf<Int?>(null) }
    var diceFaceIndex by remember { mutableIntStateOf(0) }
    var rolling by remember { mutableStateOf(false) }
    var rollJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        onDispose { rollJob?.cancel() }
    }

    val page1Count = if (showDiceSlot) SPEED_DIAL_PER_PAGE - 1 else SPEED_DIAL_PER_PAGE
    val songPages = remember(shelf.items, showDiceSlot, page1Count) {
        buildList {
            val first = shelf.items.take(page1Count)
            if (first.isNotEmpty() || showDiceSlot) add(first)
            var offset = page1Count
            repeat(SPEED_DIAL_SONG_PAGES - 1) {
                val slice = shelf.items.drop(offset).take(SPEED_DIAL_PER_PAGE)
                if (slice.isNotEmpty()) {
                    add(slice)
                    offset += SPEED_DIAL_PER_PAGE
                } else {
                    return@repeat
                }
            }
        }
    }
    val page1Items = songPages.firstOrNull().orEmpty()
    val mixesPage = remember(mixesEnabled, mixesItems) {
        if (mixesEnabled && mixesItems.isNotEmpty()) mixesItems.take(SPEED_DIAL_PER_PAGE) else null
    }

    val pages = remember(songPages, mixesPage) {
        buildList {
            addAll(songPages)
            if (mixesPage != null) add(mixesPage)
        }
    }
    if (pages.isEmpty()) return

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pages.size })
    val allItems = remember(pages) { pages.flatten() }
    val isCurrentItem = remember(allItems, currentSong) { allItems.playingItemMatcher(currentSong) }
    val isMixesPage = mixesPage != null && pagerState.currentPage == pages.lastIndex && pages.size >= 2
    val activeTitle = if (isMixesPage) "Mixes" else title

    val rollPool = remember(pages) {
        buildList {
            pages.forEachIndexed { pageIdx, items ->
                items.forEachIndexed { slotIdx, item ->
                    add(Triple(pageIdx, slotIdx, item))
                }
            }
        }
    }

    val startDiceRoll: () -> Unit = {
        haptics.play(Haptic.Select)
        if (!rolling) {
            if (rollPool.isEmpty()) {
                SpeedDialSetting.onFeelingLucky?.invoke()
            } else {
                rolling = true
                rollJob?.cancel()
                rollJob = scope.launch {
                    try {
                        val hopSize = page1Items.size.coerceAtLeast(1)
                        var current = Random.nextInt(hopSize)
                        for (step in ROULETTE_DELAYS_MS.indices) {
                            if (hopSize > 1) {
                                var next = Random.nextInt(hopSize)
                                while (next == current) next = Random.nextInt(hopSize)
                                current = next
                            }
                            highlightedPage = 0
                            highlightedSlot = if (page1Items.isNotEmpty()) current else null
                            diceFaceIndex = (step + 1) % DICE_FACES.size
                            haptics.play(Haptic.Tick)
                            delay(ROULETTE_DELAYS_MS[step])
                        }
                        // Pick across ALL Speed Dial pages (pages 1, 2, and 3).
                        val (winningPage, winningSlot, winningItem) = rollPool.random()
                        if (winningPage != pagerState.currentPage) {
                            pagerState.animateScrollToPage(winningPage)
                        }
                        highlightedPage = winningPage
                        highlightedSlot = winningSlot
                        haptics.play(Haptic.Slam)
                        diceFaceIndex = 0
                        delay(220L)
                        if (winningItem.videoId != null) {
                            SpeedDialSetting.onFeelingLuckyPick?.invoke(winningItem)
                                ?: onItemClick(winningItem)
                        } else {
                            onItemClick(winningItem)
                        }
                        delay(200L)
                    } finally {
                        highlightedSlot = null
                        highlightedPage = 0
                        diceFaceIndex = 0
                        rolling = false
                    }
                }
            }
        }
    }

    val gutter = LocalHomeGutter.current
    Column(Modifier.padding(bottom = 26.dp)) {
        SectionHeader(activeTitle, large = true)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val tile = speedDialGridTileSize(maxWidth, gutter)
            val gridWidth = tile * SPEED_DIAL_COLS + SPEED_DIAL_GAP * (SPEED_DIAL_COLS - 1)
            val gridHeight = tile * SPEED_DIAL_ROWS + SPEED_DIAL_GAP * (SPEED_DIAL_ROWS - 1)
            HorizontalPager(
                state = pagerState,
                pageSize = PageSize.Fixed(gridWidth),
                contentPadding = PaddingValues(horizontal = gutter),
                pageSpacing = 12.dp,
                beyondViewportPageCount = 0,
                modifier = Modifier.fillMaxWidth(),
            ) { pageIndex ->
                val pageItems = pages[pageIndex]
                val placeDiceAtLast = pageIndex == 0 && showDiceSlot
                Column(
                    verticalArrangement = Arrangement.spacedBy(SPEED_DIAL_GAP),
                    modifier = Modifier.height(gridHeight),
                ) {
                    for (row in 0 until SPEED_DIAL_ROWS) {
                        Row(horizontalArrangement = Arrangement.spacedBy(SPEED_DIAL_GAP)) {
                            for (col in 0 until SPEED_DIAL_COLS) {
                                val slot = row * SPEED_DIAL_COLS + col
                                if (placeDiceAtLast && slot == SPEED_DIAL_PER_PAGE - 1) {
                                    FeelingLuckyDiceTile(
                                        size = tile,
                                        activePips = DICE_FACES[diceFaceIndex],
                                        accentColor = diceAccent,
                                        secondaryColor = diceSecondary,
                                        rolling = rolling,
                                        onClick = startDiceRoll,
                                    )
                                } else {
                                    val item = pageItems.getOrNull(slot)
                                    if (item != null) {
                                        val isHighlighted = highlightedPage == pageIndex && highlightedSlot == slot
                                        SpeedDialTile(
                                            item = item,
                                            size = tile,
                                            highlighted = isHighlighted,
                                            highlightColor = diceAccent,
                                            onClick = {
                                                haptics.play(Haptic.Tap)
                                                onItemClick(item)
                                            },
                                            onLongPress = onItemLongPress?.let { { it(item) } },
                                            showPlaying = isCurrentItem(item) && isPlaying,
                                        )
                                    } else {
                                        Spacer(Modifier.size(tile))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (pages.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                pages.indices.forEach { index ->
                    val selected = pagerState.currentPage == index
                    val dotColor = if (selected) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f)
                    }
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }
        }
    }
}

/**
 * Full-size 9th-slot dice tile adapting smoothly to the currently playing
 * song's artwork color and cycling die faces live during the roulette roll.
 */
@Composable
private fun FeelingLuckyDiceTile(
    size: Dp,
    activePips: Set<Int>,
    accentColor: Color,
    secondaryColor: Color,
    rolling: Boolean,
    onClick: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surfaceBase = if (isDark) Color(0xFF1E1E22) else Color(0xFFF4F4F7)
    val startTint = lerp(surfaceBase, accentColor, if (isDark) 0.42f else 0.28f)
    val endTint = lerp(surfaceBase, secondaryColor, if (isDark) 0.30f else 0.20f)
    val activePip = if (startTint.luminance() < 0.45f) Color.White else lerp(Color(0xFF121214), accentColor, 0.35f)
    val idlePip = if (startTint.luminance() < 0.45f) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.11f)
    val pipSize = size * 0.16f
    val pipGap = size * 0.08f
    val scale by animateFloatAsState(
        targetValue = if (rolling) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "diceScale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(SPEED_DIAL_TILE_SHAPE)
            .border(
                width = if (rolling) 2.dp else 1.dp,
                color = if (rolling) accentColor.copy(alpha = 0.85f) else accentColor.copy(alpha = 0.28f),
                shape = SPEED_DIAL_TILE_SHAPE,
            )
            .background(Brush.linearGradient(listOf(startTint, endTint)))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Feeling Lucky" },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(pipGap)) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(pipGap)) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val on = idx in activePips
                        Box(
                            modifier = Modifier
                                .size(pipSize)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (on) activePip else idlePip),
                        )
                    }
                }
            }
        }
    }
}

/** Matching 3×3 left-anchored skeleton at the head of Home while the feed loads. */
fun LazyListScope.speedDialSkeleton() {
    item(key = "skeleton:speed-dial") {
        val gutter = LocalHomeGutter.current
        Column(Modifier.padding(bottom = 26.dp)) {
            SectionHeaderSkeleton()
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = gutter),
            ) {
                val tile = minOf(
                    ((maxWidth - SPEED_DIAL_GAP * (SPEED_DIAL_COLS - 1)) / SPEED_DIAL_COLS).coerceAtLeast(64.dp),
                    SPEED_DIAL_TILE_MAX,
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(SPEED_DIAL_GAP),
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    repeat(SPEED_DIAL_ROWS) {
                        Row(horizontalArrangement = Arrangement.spacedBy(SPEED_DIAL_GAP)) {
                            repeat(SPEED_DIAL_COLS) {
                                ShimmerBox(Modifier.size(tile), SPEED_DIAL_TILE_SHAPE)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpeedDialTile(
    item: ShelfItem,
    size: Dp,
    highlighted: Boolean,
    highlightColor: Color,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    showPlaying: Boolean,
) {
    val scaleModifier = if (highlighted) {
        val scale by animateFloatAsState(
            targetValue = 1.055f,
            animationSpec = spring(stiffness = Spring.StiffnessHigh),
            label = "speedDialTileScale",
        )
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    } else {
        Modifier
    }
    Box(
        modifier = Modifier
            .size(size)
            .then(scaleModifier)
            .clip(SPEED_DIAL_TILE_SHAPE)
            .then(
                if (highlighted) {
                    Modifier.border(2.5.dp, highlightColor, SPEED_DIAL_TILE_SHAPE)
                } else {
                    Modifier.thumbnailBorder(SPEED_DIAL_TILE_SHAPE)
                },
            )
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .contextClick(onLongPress),
    ) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(SPEED_DIAL_ART_PX),
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (highlighted) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(highlightColor.copy(alpha = 0.20f)),
            )
        }
        Text(
            text = item.title,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(SPEED_DIAL_LABEL_SCRIM)
                .padding(start = 7.dp, end = 7.dp, top = 10.dp, bottom = 5.dp),
        )
        if (showPlaying) SearchPlayingBars(Modifier.align(Alignment.Center))
    }
}

/**
 * Speed dial settings in Content Preferences, plugged in at app start so Home
 * reads them without adding more parameters to MainActivity's root composable.
 */
object SpeedDialSetting {
    var enabled: StateFlow<Boolean> = MutableStateFlow(false)
    var mixesDial: StateFlow<Boolean> = MutableStateFlow(true)
    var feelingLucky: StateFlow<Boolean> = MutableStateFlow(true)
    @Volatile var onFeelingLucky: (() -> Unit)? = null
    @Volatile var onFeelingLuckyPick: ((ShelfItem) -> Unit)? = null
}
