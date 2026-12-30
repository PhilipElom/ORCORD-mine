package com.music.ochord.ui.replay

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
@Composable
fun ReplayScreen(
    state: ReplayState,
    /** The signed-in account name embossed on the Replay cards. */
    holder: String,
    onPeriodChange: (ReplayPeriod) -> Unit,
    onOpenStory: (ReplayStoryPage) -> Unit,
    onPlaySong: (Song) -> Unit,
    /**
     * Opens the artist's page. The browse id is null for most rows — an artist
     * is counted by name, and the id only rides along when the track that
     * credited them carried one — so the caller has to be able to find the page
     * from the name alone. Same for the album below.
     */
    onOpenArtist: (String?, String) -> Unit,
    onOpenAlbum: (String?, String, String?, String?) -> Unit,
    onShare: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    landingPage: ReplayStoryPage = ReplayStoryPage.INTRO,
) {
    val context = LocalContext.current
    val summary = state.summary
    val p = printPalette(summary)
    val sections = listOf(ReplayStoryPage.SONGS, ReplayStoryPage.ARTISTS, ReplayStoryPage.ALBUMS, ReplayStoryPage.GENRES)
    val headings = listOf(R.string.top_songs,R.string.top_artists,R.string.top_albums,R.string.top_genres)
    var landed by androidx.compose.runtime.saveable.rememberSaveable(landingPage) { mutableStateOf(false) }
    LaunchedEffect(summary,landingPage) {
        if (!landed && summary != null && !summary.isEmpty) {
            val i = sections.indexOf(landingPage)
            if (i >= 0) listState.scrollToItem(i+1)
            landed = true
        }
    }
    Box(modifier.fillMaxSize().paper(p)) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal=20.dp),state=listState,contentPadding=contentPadding) {
            item {
                Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,
                    verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    if (summary != null && !summary.isEmpty) {
                        Box(Modifier.height(270.dp),contentAlignment=Alignment.Center) {
                            PrintArt(summary.songRows(1).firstOrNull()?.artworkUrl,240.dp,p,feather=true)
                        }
                        PrintText(stringResource(R.string.replay),28,p.ink,bold=true)
                        PrintText(context.replayCount((summary.totalMs/60000).toInt(),R.plurals.replay_minutes_unit)+" · "+summary.period.localizedChip(context),17,p.ink)
                        PrintText(summary.playsText(context)+" · "+summary.counts(context),12,p.muted,lines=2)
                        Row(Modifier.padding(vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            PrintButton(p,OchordIcons.Play,stringResource(R.string.play_story),true,true){onOpenStory(ReplayStoryPage.MINUTES)}
                            PrintButton(p,Icons.Rounded.IosShare,stringResource(R.string.share),action=onShare)
                        }
                    }
                    val haptic = LocalHapticFeedback.current
                    Row(Modifier.fillMaxWidth().ochordButtonFace(p.glassTint,p.ink,CircleShape).padding(4.dp)) {
                        listOf(ReplayPeriod.THIS_WEEK to R.string.print_week,ReplayPeriod.THIS_MONTH to R.string.print_month,
                            ReplayPeriod.THIS_YEAR to R.string.print_year).forEach { (period,label) ->
                            val selected = period == state.period
                            val bg by animateColorAsState(if(selected) p.ink else Color.Transparent,tween(180))
                            val fg by animateColorAsState(if(selected) p.paper else p.ink,tween(180))
                            Box(Modifier.weight(1f).height(38.dp).clip(CircleShape).background(bg).clickable {
                                if (!selected) {
                                    if(com.music.ochord.ui.haptics.HapticsSettings.enabled)
                                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    onPeriodChange(period)
                                }
                            },contentAlignment=Alignment.Center){ PrintText(stringResource(label),14,fg,bold=selected) }
                        }
                    }
                    if (summary == null || summary.isEmpty) {
                        Spacer(Modifier.height(44.dp))
                        if (state.loading) CircularProgressIndicator(color=p.ink.copy(alpha=.6f))
                        else PrintText(stringResource(R.string.replay_empty_description),16,p.muted,lines=5)
                    }
                }
            }
            if(summary != null && !summary.isEmpty) {
                sections.forEachIndexed { index,page ->
                    item {
                        val rows = summary.printRows(page)
                        if(rows.isNotEmpty()) {
                            Spacer(Modifier.height(30.dp))
                            PrintLabel(stringResource(headings[index]),p)
                            Spacer(Modifier.height(10.dp))
                            rows.forEachIndexed { i,row ->
                                val click: (() -> Unit)? = when(page) {
                                    ReplayStoryPage.SONGS -> ({onPlaySong(summary.songs[i].song)})
                                    ReplayStoryPage.ARTISTS -> ({onOpenArtist(summary.artists[i].browseId,row.title)})
                                    ReplayStoryPage.ALBUMS -> ({onOpenAlbum(summary.albums[i].browseId,row.title,row.subtitle,row.artworkUrl)})
                                    else -> null
                                }
                                PrintLine(row,page,p,rows.maxOf { it.ms },click)
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(32.dp))
                    PrintFooter(summary,p,holder,false)
                    Spacer(Modifier.height(64.dp))
                }
            }
        }
        Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(40.dp)
            .background(Brush.verticalGradient(listOf(Color.Transparent,p.paper))))
    }
}

internal fun ReplaySummary.printRows(page:ReplayStoryPage) = when(page) {
    ReplayStoryPage.SONGS -> songRows(5)
    ReplayStoryPage.ARTISTS -> artistRows(5)
    ReplayStoryPage.ALBUMS -> albumRows(5)
    else -> genreRows(5)
}
internal fun ReplaySummary.playsText(c:android.content.Context) = c.replayCount(totalPlays,R.plurals.replay_play_count)
internal fun ReplaySummary.counts(c:android.content.Context) =
    c.replayCount(distinctSongs,R.plurals.replay_song_count)+" · "+c.replayCount(distinctArtists,R.plurals.replay_artist_count)
internal fun ReplaySummary.printDate(c:android.content.Context) =
    if(period == ReplayPeriod.THIS_WEEK) java.text.DateFormat.getDateInstance().format(java.util.Date()) else localizedLabel(c)

@Composable
internal fun PrintText(value:String, size:Int, color:Color, modifier:Modifier=Modifier,bold:Boolean=false,lines:Int=1) {
    Text(value,modifier,color=color,fontSize=size.sp,lineHeight=(size*1.18f).sp,
        fontWeight=if(bold) FontWeight.Bold else FontWeight.Normal,
        style=LocalTextStyle.current.copy(fontFeatureSettings="tnum"),maxLines=lines,overflow=TextOverflow.Ellipsis)
}

@Composable
internal fun PrintLabel(value:String,p:ReplayPrintPalette) {
    Text(value.uppercase(),color=p.muted,fontSize=12.sp,fontWeight=FontWeight.SemiBold,
        letterSpacing=if(java.util.Locale.getDefault().language=="fa") 0.sp else 1.4.sp)
}

@Composable
internal fun PrintLine(row:ReplayRow,page:ReplayStoryPage,p:ReplayPrintPalette,maxMs:Long=1,click:(()->Unit)?=null) {
    val ink = if(row.rank==1) p.accent else p.ink
    if(page==ReplayStoryPage.GENRES) {
        Column(Modifier.padding(vertical=9.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                PrintText(row.title,16,ink,Modifier.weight(1f).padding(end=12.dp),row.rank==1)
                PrintText(formatListening(LocalContext.current,row.ms),13,p.muted)
            }
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).background(p.rule)) {
                Spacer(Modifier.fillMaxHeight().fillMaxWidth((row.ms.toFloat()/maxMs.coerceAtLeast(1)).coerceIn(0f,1f))
                    .background(if(row.rank==1) ink else ink.copy(alpha=.45f)))
            }
        }
        return
    }
    HorizontalDivider(thickness=.75.dp,color=p.rule)
    Row(Modifier.fillMaxWidth().then(if(click==null) Modifier else Modifier.clickable(onClick=click)).padding(vertical=10.dp),
        verticalAlignment=Alignment.CenterVertically) {
        PrintText(if(row.rank==1) "• 01" else "   0"+row.rank,13,if(row.rank==1) ink else p.muted,Modifier.width(40.dp))
        PrintArt(row.artworkUrl,40.dp,p,page==ReplayStoryPage.ARTISTS)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            PrintText(row.title,16,ink,bold=row.rank==1)
            if(page!=ReplayStoryPage.ARTISTS) row.subtitle?.let { PrintText(it,12,p.muted) }

        }
        Spacer(Modifier.width(12.dp))
        PrintText(formatListening(LocalContext.current,row.ms),13,if(row.rank==1) ink else p.muted)
    }
}

@Composable
internal fun PrintFooter(s:ReplaySummary,p:ReplayPrintPalette,holder:String,story:Boolean) {
    val c=LocalContext.current
    HorizontalDivider(thickness=.75.dp,color=p.rule)
    Row(Modifier.fillMaxWidth().padding(top=16.dp),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end=8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            PrintText((if(story) s.playsText(c) else c.replayCount(s.distinctSongs,R.plurals.replay_song_count))+" · "+formatListening(c,s.totalMs),13,p.ink,lines=2)
            if(!story) Row(verticalAlignment=Alignment.CenterVertically) {
                Canvas(Modifier.size(26.dp,14.dp)) {
                    val path=Path()
                    for(i in 0..80) {
                        val y=size.height*(.5f+.36f*kotlin.math.sin(i*.23f))
                        if(i==0) path.moveTo(0f,y) else path.lineTo(size.width*i/80,y)
                    }
                    drawPath(path,p.muted,style=androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                }
                Spacer(Modifier.width(6.dp))
                PrintLabel(stringResource(R.string.local_print),p)
            }
            PrintText(s.printDate(c),12,p.muted)
            PrintText("℗ "+java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)+" OCHORD"+if(holder.isBlank()) "" else " · "+holder,12,p.muted,lines=2)
        }
        PrintBarcode(s.digits(),p.ink)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ReplayCardRow(
    cards: List<ReplayHeroCard>,
    holder: String,
    memberSince: String?,
    onCardClick: (ReplayStoryPage) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
) {
    val rowState = rememberLazyListState()
    LazyRow(
        modifier = modifier,
        state = rowState,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberSnapFlingBehavior(lazyListState = rowState),
    ) {
        items(cards.size, key = { cards[it].page.name }) { index ->
            val card = cards[index]
            ReplayRecordCard(
                number = index + 1,
                label = card.label,
                value = card.value,
                detail = card.detail,
                artworkUrl = card.artworkUrl,
                holder = holder,
                memberSince = memberSince,
                onClick = { onCardClick(card.page) },
                modifier = Modifier.width(312.dp),
            )
        }
    }
}
