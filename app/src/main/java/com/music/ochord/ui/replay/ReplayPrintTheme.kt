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
import coil3.compose.SubcomposeAsyncImage
import com.music.ochord.R
import com.music.ochord.data.model.*
import com.music.ochord.data.stats.*
import com.music.ochord.ui.components.ochordButtonFace
import com.music.ochord.ui.icons.OchordIcons
import com.music.ochord.ui.theme.rememberArtworkPalette

@Immutable
data class ReplayPrintPalette(
    val paper: Color, val ink: Color, val accent: Color, val muted: Color, val dark: Boolean,
) {
    val rule = ink.copy(alpha = if (dark) .14f else .11f)
    val glassTint = paper.copy(alpha = if (dark) .62f else .72f)
    val grainAlpha = if (dark) .025f else .06f
    val primaryBg = ink
    val primaryFg = paper
}

internal fun readable(seed: Color, paper: Color, ink: Color): Color {
    for (step in 0..20) {
        val candidate = lerp(seed.copy(alpha = 1f), ink, step / 20f)
        val a = candidate.luminance()
        val b = paper.luminance()
        if ((maxOf(a,b) + .05f) / (minOf(a,b) + .05f) >= 4.5f) return candidate
    }
    return ink
}

@Composable
internal fun printPalette(summary: ReplaySummary?): ReplayPrintPalette {
    val base = MaterialTheme.colorScheme.background
    val dark = base.luminance() < .5f
    val art = rememberArtworkPalette(summary?.songs?.firstOrNull()?.song?.thumbnailUrl,
        dark = dark, artPx = HEADER_ART_PX, album = false)
    return remember(art, base) {
        val paper = when {
            base == Color.Black -> Color.Black
            dark -> lerp(art.background, Color.Black, .32f)
            else -> lerp(art.background, Color(0xFFF6F4EC), .10f)
        }
        val ink = lerp(if (dark) Color(0xFFFFFCF6) else Color(0xFF090909), art.accent, .04f)
        ReplayPrintPalette(paper, ink, readable(art.accent,paper,ink),
            readable(art.onBackgroundVariant.compositeOver(paper),paper,ink), dark)
    }
}

internal val paperNoise by lazy {
    val random = kotlin.random.Random(73)
    android.graphics.Bitmap.createBitmap(IntArray(128*128) {
        val v = random.nextInt(256)
        android.graphics.Color.rgb(v,v,v)
    },128,128,android.graphics.Bitmap.Config.ARGB_8888)
}

internal fun Modifier.paper(p: ReplayPrintPalette) = background(p.paper).drawWithCache {
    val brush = ShaderBrush(ImageShader(paperNoise.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    onDrawBehind { drawRect(brush, alpha = p.grainAlpha) }
}

internal fun ReplaySummary.digits() = "0 " + listOf((totalMs/60000).toInt(), totalPlays, distinctSongs, distinctArtists)
    .joinToString("") { (it % 1000).toString().padStart(3,'0') }.chunked(6).joinToString(" ")

internal fun bars(digits: String, draw: (Int, Boolean) -> Unit) {
    val codes = listOf("0001101","0011001","0010011","0111101","0100011","0110001","0101111","0111011","0110111","0001011")
    val data = digits.filter(Char::isDigit).takeLast(12)
    val bits = "101" + data.take(6).map { codes[it.digitToInt()] }.joinToString("") +
        "01010" + data.takeLast(6).map { codes[it.digitToInt()] }.joinToString("").map { if(it=='0') '1' else '0' }.joinToString("") + "101"
    bits.forEachIndexed { i, c -> if (c == '1') draw(i, i < 3 || i in 45..49 || i >= 92) }
}

@Composable
internal fun PrintBarcode(digits: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier.width(126.dp).alpha(.8f), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.fillMaxWidth().height(44.dp)) {
            val unit = size.width / 95
            bars(digits) { i, guard ->
                drawRect(color, androidx.compose.ui.geometry.Offset(i*unit,0f),
                    androidx.compose.ui.geometry.Size(unit, size.height * if(guard) 1f else .88f))
            }
        }
        Text(digits, color = color, fontSize = 12.sp, letterSpacing = .55.sp,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"))
    }
}

@Composable
internal fun PrintButton(p: ReplayPrintPalette, icon: ImageVector, label: String, text: Boolean = false,
    primary: Boolean = false, modifier: Modifier = Modifier, enabled: Boolean = true,
    height: Dp = 44.dp, action: () -> Unit) {
    val face = if (primary) Modifier.shadow(8.dp,CircleShape,spotColor=p.ink.copy(alpha=.22f))
        .background(p.ink,CircleShape) else Modifier.ochordButtonFace(p.glassTint,p.ink,CircleShape)
    val tint = if(primary) p.paper else p.ink
    Row(modifier.alpha(if(enabled) 1f else .5f).then(face).clip(CircleShape)
        .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = action)
        .then(if(text) Modifier.heightIn(min=height).padding(horizontal=if(primary) 24.dp else 15.dp) else Modifier.size(height)),
        horizontalArrangement=Arrangement.Center, verticalAlignment=Alignment.CenterVertically) {
        Icon(icon, if(text) null else label, Modifier.size(if(primary) 16.dp else 20.dp), tint=tint)
        if(text) {
            Spacer(Modifier.width(7.dp))
            Text(label,color=tint,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
        }
    }
}

@Composable
internal fun PrintArt(url: String?, size: Dp, p: ReplayPrintPalette, circle: Boolean=false, feather: Boolean=false) {
    val mask = if(feather && !circle) Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(Brush.radialGradient(0f to Color.Black,.54f to Color.Black,1f to Color.Transparent,
                radius=this.size.minDimension/2),blendMode=BlendMode.DstIn)
        } else Modifier.clip(if(circle) CircleShape else RoundedCornerShape(6.dp))
    Box(Modifier.size(size).then(mask).background(p.rule), contentAlignment=Alignment.Center) {
        SubcomposeAsyncImage(
            model=url?.takeIf { it.isNotBlank() }?.artworkAt(HEADER_ART_PX),
            contentDescription=null,
            modifier=Modifier.fillMaxSize(),
            contentScale=ContentScale.Crop,
            error={
                Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                    Icon(OchordIcons.MusicNote,null,Modifier.size(size*.38f),tint=p.muted)
                }
            },
        )
    }
}
