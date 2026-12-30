package com.music.ochord.ui.replay

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import coil3.compose.AsyncImage
import com.music.ochord.R
import com.music.ochord.data.model.*
import com.music.ochord.data.stats.*
import com.music.ochord.ui.components.ochordButtonFace
import com.music.ochord.ui.icons.OchordIcons
import com.music.ochord.ui.theme.rememberArtworkPalette
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.pager.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.graphics.ColorUtils
import com.music.ochord.ui.player.MeshPalette
import kotlinx.coroutines.launch

@Composable
fun ReplayStories(
    summary: ReplaySummary,
    start: ReplayStoryPage,
    onClose: () -> Unit,
    /** Shares the card that was on screen when the button was pressed. */
    onShare: (ReplayStoryPage) -> Unit,
    /**
     * Holds the clock while something is up in front of the story.
     *
     * The share sheet is the case: it covers the lower half of the card, takes a
     * second to draw its picture, and behind it the story was still counting
     * down — so by the time anyone had chosen an app, the card they were sending
     * was two cards further on than the one on screen.
     */
    paused: Boolean = false,
    holder:String = "",
) {
    val pages = ReplayStoryPage.ordered
    val pagerState = rememberPagerState(
        initialPage = pages.indexOf(start).coerceAtLeast(0),
        pageCount = { pages.size },
    )
    val scope = rememberCoroutineScope()
    var held by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val current by remember { derivedStateOf { pagerState.settledPage } }

    /**
     * Where a tap sends the story.
     *
     * Two things here are the fix for two separate bugs, and both come from a
     * tap and the auto-advance being able to move the pager at the same time.
     *
     *  - **The step is taken from [PagerState.settledPage], not `currentPage`.**
     *    `currentPage` flips to the destination halfway through a scroll, so a
     *    tap landing during the auto-advance was computing "next" from the page
     *    the story was already on its way to — and skipping one. `settledPage`
     *    is the last page that actually came to rest, so the worst a mistimed
     *    tap can do is ask for the transition already in flight.
     *  - **It snaps rather than animating.** An `animateScrollToPage` that gets
     *    cancelled mid-flight — which is exactly what a second scroll request
     *    does to it — leaves the pager wherever it had got to, which is the
     *    story sitting between two cards with neither readable. A snap has no
     *    in-between state to be interrupted in. It is also what every story
     *    player does: tapping is meant to feel like turning a page, not like
     *    starting a transition.
     */
    fun goTo(target: Int, animate: Boolean) {
        val next = target.coerceIn(0, pages.lastIndex)
        scope.launch {
            progress.snapTo(0f)
            if (animate) pagerState.animateScrollToPage(next) else pagerState.scrollToPage(next)
        }
    }

    fun step(forward: Boolean) {
        val currentPage = pagerState.settledPage
        // On the last slide, forward tap closes the replay instead of staying put.
        if (forward && currentPage == pages.lastIndex) {
            scope.launch { onClose() }
            return
        }
        goTo(currentPage + if (forward) 1 else -1, animate = false)
    }

    LaunchedEffect(current) { progress.snapTo(0f) }
    LaunchedEffect(current, held, paused) {
        if (held || paused) return@LaunchedEffect
        if(current==pages.lastIndex){progress.snapTo(1f);return@LaunchedEffect}
        // Resumed from where the hold left it rather than restarted, so letting
        // go doesn't hand back a card that was nearly finished.
        val remaining = ((1f - progress.value) * PAGE_MILLIS).toInt().coerceAtLeast(0)
        progress.animateTo(1f, tween(remaining, easing = LinearEasing))
        // Handed to [goTo] rather than scrolled from here, and that is the whole
        // fix for a card that stopped three-quarters of the way across on its
        // own but slid cleanly when tapped. This effect is keyed on the current
        // page; `animateScrollToPage` flips that key at the halfway mark, which
        // cancels the effect — and with it the very animation that flipped it.
        // The pager was left wherever the cancellation caught it. [goTo] runs on
        // the composition's scope, which the page change has no bearing on.
        goTo(current + 1, animate = true)
    }

    val p = printPalette(summary)
    Box(Modifier.fillMaxSize().paper(p).safeDrawingPadding()) {
        StoryFrame {
            Column(Modifier.fillMaxSize().padding(horizontal=20.dp,vertical=8.dp)) {
                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    pages.indices.forEach { i ->
                        Box(Modifier.weight(1f).height(2.5.dp).background(p.rule)) {
                            val amount=when { i<current -> 1f; i==current -> progress.value; else -> 0f }
                            Spacer(Modifier.fillMaxHeight().fillMaxWidth(amount).background(p.ink))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top=8.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text(summary.period.localizedChip(LocalContext.current).uppercase(),Modifier.weight(1f),color=p.accent,fontSize=12.sp,letterSpacing=1.sp)
                    PrintButton(p,Icons.Rounded.Close,stringResource(R.string.close),height=36.dp,action=onClose)
                }
                HorizontalPager(state=pagerState,modifier=Modifier.weight(1f).pointerInput(Unit){
                    detectTapGestures(onPress={ held=true; try { tryAwaitRelease() } finally { held=false } },
                        onLongPress={},onTap={step(it.x>=size.width*BACK_ZONE)})
                }) { index ->
                    PrintSlide(summary,pages[index],p,holder)
                }
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                    PrintLabel("OCHORD",p)
                    PrintButton(p,Icons.Rounded.IosShare,stringResource(R.string.share),true,height=40.dp){onShare(pages[current])}
                }
            }
        }
    }
}

internal val ledger = listOf(ReplayStoryPage.SONGS to R.string.top_song,ReplayStoryPage.ARTISTS to R.string.top_artist,
    ReplayStoryPage.ALBUMS to R.string.top_album,ReplayStoryPage.GENRES to R.string.top_genre)

@Composable
private fun PrintSlide(s:ReplaySummary,page:ReplayStoryPage,p:ReplayPrintPalette,holder:String) {
    val c=LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical=8.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
        when(page) {
            ReplayStoryPage.MINUTES -> {
                PrintLabel(stringResource(R.string.minutes_listened),p)
                androidx.compose.foundation.text.BasicText(formatMinutes(s.totalMs),style=LocalTextStyle.current.copy(color=p.ink,fontWeight=FontWeight.ExtraBold,fontFeatureSettings="tnum",lineHeight=TextUnit.Unspecified),maxLines=1,autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(32.sp,88.sp))
                PrintText(formatListening(c,s.totalMs)+" · "+s.playsText(c),14,p.accent)
                HorizontalDivider(Modifier.padding(vertical=22.dp).width(48.dp),color=p.rule)
                PrintText(s.counts(c),12,p.muted)
                Spacer(Modifier.height(68.dp))
                PrintText(stringResource(R.string.tap_right_to_continue),12,p.muted)
            }
            ReplayStoryPage.SUMMARY -> {
                PrintLabel(stringResource(R.string.print_summary),p)
                Row(Modifier.fillMaxWidth().padding(vertical=16.dp),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        androidx.compose.foundation.text.BasicText(formatMinutes(s.totalMs),style=LocalTextStyle.current.copy(color=p.ink,fontWeight=FontWeight.ExtraBold,fontFeatureSettings="tnum",lineHeight=TextUnit.Unspecified),maxLines=1,autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(24.sp,58.sp))
                        PrintText(stringResource(R.string.minutes)+" · "+s.period.localizedChip(c),14,p.accent)
                    }
                    PrintArt(s.songRows(1).firstOrNull()?.artworkUrl,64.dp,p)
                }
                ledger.forEach { (category,label) ->
                    HorizontalDivider(thickness=.75.dp,color=p.rule)
                    Row(Modifier.fillMaxWidth().padding(vertical=14.dp),verticalAlignment=Alignment.CenterVertically) {
                        PrintText(stringResource(label),13,p.muted,Modifier.width(90.dp))
                        PrintText(s.printRows(category).firstOrNull()?.title ?: "—",17,
                            if(category==ReplayStoryPage.GENRES) p.accent else p.ink,bold=true)
                    }
                }
                PrintFooter(s,p,holder,true)
            }
            else -> {
                val rows=s.printRows(page)
                PrintLabel(stringResource(ledger.first { it.first==page }.second),p)
                Spacer(Modifier.height(10.dp))
                val lead=rows.firstOrNull()
                if(lead==null) PrintText("—",28,p.ink) else {
                    PrintArt(lead.artworkUrl,160.dp,p,page==ReplayStoryPage.ARTISTS,true)
                    Text(lead.title,color=p.ink,fontWeight=FontWeight.Bold,fontSize=28.sp,lineHeight=31.sp,
                        textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis)
                    lead.subtitle?.let { PrintText(it,15,p.muted) }
                    PrintText(formatListening(c,lead.ms),14,p.accent)
                    Spacer(Modifier.height(14.dp))
                    rows.drop(1).forEach { row ->
                        HorizontalDivider(thickness=.75.dp,color=p.rule)
                        Row(Modifier.fillMaxWidth().padding(vertical=11.dp),verticalAlignment=Alignment.CenterVertically) {
                            PrintText("0"+row.rank,13,p.muted,Modifier.width(24.dp))
                            PrintText(row.title,16,p.ink,Modifier.weight(1f).padding(end=12.dp))
                            PrintText(formatListening(c,row.ms),13,p.muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StoryFrame(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val fitsByWidth = maxWidth / maxHeight < STORY_ASPECT
        Box(
            Modifier
                .then(if (fitsByWidth) Modifier.fillMaxWidth() else Modifier.fillMaxHeight())
                .aspectRatio(STORY_ASPECT),
        ) {
            content()
        }
    }
}
@Composable
internal fun Segment(fraction: Float, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(2.5.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color.White.copy(alpha = 0.28f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(2.5.dp)
                .background(Color.White),
        )
    }
}
@Composable
internal fun Cover(
    url: String?,
    fallbackText: String,
    size: Dp,
    shape: Shape,
    px: Int,
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
) {
    val base = modifier
        .size(size)
        .let { if (elevated) it.shadow(18.dp, shape, clip = false) else it }
        .clip(shape)
    when {
        url != null -> AsyncImage(
            model = url.artworkAt(px),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = base,
        )
        fallbackText.isNotBlank() -> Box(base) { InitialTile(fallbackText, size, shape) }
        else -> Box(base.background(Color.White.copy(alpha = 0.10f)))
    }
}
internal fun MeshPalette.rotated(degrees: Float): MeshPalette {
    if (degrees == 0f) return this
    return MeshPalette(
        colors.map { color ->
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(color.toArgb(), hsl)
            hsl[0] = (hsl[0] + degrees) % 360f
            Color(ColorUtils.HSLToColor(hsl))
        },
    )
}

/**
 * How much room [StoryChrome] takes above a card's content — the cross, the
 * segments and the two words, measured rather than guessed at because the
 * chrome is drawn over the pager and cannot push anything down.
 */
internal val CHROME_HEIGHT = 96.dp

/** How far down a chart a card goes. */
private const val STORY_ROWS = 5

/**
 * The shape of a story card, everywhere. See [StoryFrame] for why it is fixed
 * rather than following the screen.
 */
private const val STORY_ASPECT = 9f / 16f

/** How long a card holds before moving on, unless a finger is on the screen. */
private const val PAGE_MILLIS = 8_000f

/** The share of the width that means "back" — the left edge, as everywhere else. */
internal const val BACK_ZONE = 0.32f
