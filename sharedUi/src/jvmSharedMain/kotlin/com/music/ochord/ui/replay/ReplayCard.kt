package com.music.ochord.ui.replay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.music.ochord.data.model.CARD_ART_PX
import com.music.ochord.data.model.artworkAt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.ochord.sharedui.resources.*
import org.jetbrains.compose.resources.stringResource
import com.music.ochord.ui.player.rememberArtworkColors
import java.util.Locale

/** Replay highlights share a record label and a sleeve sampled from the featured artwork. */
@Composable
fun ReplayRecordCard(
    number: Int,
    label: String,
    value: String,
    detail: String?,
    artworkUrl: String?,
    holder: String,
    memberSince: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = rememberArtworkColors(artworkUrl).colors
    val accent = colors.getOrNull((number - 1) % colors.size.coerceAtLeast(1)) ?: Color(0xFF7567C7)
    val ink = Color(0xFF10111D)
    val tint = lerp(accent, Color.White, .72f)
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier.clip(shape)
            .background(Brush.linearGradient(listOf(lerp(ink, accent, .34f), ink)))
            .border(1.dp, tint.copy(alpha = .22f), shape)
            .clickable(onClick = onClick),
    ) {
        Box(
            Modifier.align(Alignment.TopEnd).offset(x = 36.dp, y = (-14).dp)
                .size(150.dp).clip(CircleShape).background(Color(0xFF0B0B12)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.matchParentSize()) {
                repeat(15) { i ->
                    drawCircle(
                        tint.copy(alpha = if (i % 5 == 0) .32f else .14f),
                        radius = (37 + i * 2.5f).dp.toPx(), style = Stroke(.65.dp.toPx()),
                    )
                }
            }
            Box(Modifier.size(68.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl.artworkAt(CARD_ART_PX), contentDescription = null,
                        contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize(),
                    )
                }
                Spacer(Modifier.size(8.dp).background(ink, CircleShape).border(1.dp, tint, CircleShape))
            }
        }
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(end = 102.dp)) {
                Text(
                    "OCHORD   /   " + number.toString().padStart(2, '0'),
                    color = tint, fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    label, color = tint, fontSize = 13.sp, lineHeight = 17.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    value, color = Color.White,
                    fontSize = when {
                        number == 1 && value.length <= 6 -> 38.sp
                        number == 1 -> 28.sp
                        value.length > 12 -> 21.sp
                        else -> 24.sp
                    },
                    lineHeight = if (number == 1) 56.sp else 28.sp, fontWeight = FontWeight.ExtraBold,
                    minLines = if (number == 1) 1 else 2, maxLines = if (number == 1) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                detail.orEmpty(), color = Color.White, fontSize = 13.sp, lineHeight = 18.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.padding(vertical = 10.dp).fillMaxWidth().height(1.dp).background(tint.copy(alpha = .22f)))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    holder.ifBlank { stringResource(Res.string.default_replay_holder) },
                    modifier = Modifier.weight(1f), fontSize = 12.sp, color = tint,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (memberSince != null) {
                    Text(
                        stringResource(Res.string.member_since) + " " + memberSince,
                        fontSize = 11.sp, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * A rank badge. Number one is the accent; the rest are quiet, because a chart
 * where every position shouts has no first place.
 */
@Composable
fun RankBadge(rank: Int, accent: Color, modifier: Modifier = Modifier) {
    Text(
        text = rank.toString(),
        style = if (rank == 1) {
            MaterialTheme.typography.titleLarge
        } else {
            MaterialTheme.typography.titleMedium
        },
        fontWeight = FontWeight.W800,
        color = if (rank == 1) accent else Color.White.copy(alpha = 0.45f),
        modifier = modifier.width(28.dp),
    )
}

/**
 * A stand-in cover for a row that has no artwork — a genre, which is a word
 * rather than a release. Its initial on a colour derived from the word itself,
 * so the same genre is the same colour every time the page is opened.
 */
@Composable
fun InitialTile(text: String, size: Dp, shape: Shape) {
    val hue = (text.hashCode().toFloat() % 360f + 360f) % 360f
    val color = Color.hsl(hue, 0.55f, 0.45f)
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.55f)))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text.take(1).uppercase(Locale.ROOT),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.W800,
            color = Color.White,
        )
    }
}
