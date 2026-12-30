package com.music.ochord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.em
import com.music.ochord.data.model.ShelfItem

val LocalPrintArtworkTitles = compositionLocalOf { false }

val LocalCoverHasTitle = compositionLocalOf<@Composable (String) -> Boolean> { { false } }

internal fun ShelfItem.isReleaseArtwork(): Boolean {
    val id = browseId ?: return false
    return videoId == null && (id.startsWith("VL") || id.startsWith("MPRE") ||
        id.startsWith("local:offline:") || id.startsWith("local:playlist:") || id.startsWith("local:album:") ||
        id.startsWith("spotify:playlist:") || id.startsWith("spotify:album:") ||
        isFavouriteSongsId(id))
}

@Composable
internal fun LibraryArtworkTitle(item: ShelfItem) {
    if (LocalPrintArtworkTitles.current && item.isReleaseArtwork()) {
        ArtworkTitle(displayFavouriteSongsTitle(item.browseId, item.title), item.thumbnailUrl)
    }
}

// Draw above the original art so renames and the library switch never rewrite an image.
@Composable
fun ArtworkTitle(title: String, url: String? = null) {
    if (!LocalPrintArtworkTitles.current || title.isBlank()) return
    if (url != null && LocalCoverHasTitle.current(url)) return
    BoxWithConstraints(Modifier.fillMaxSize().clearAndSetSemantics {}) {
        val side = minOf(maxWidth, maxHeight)
        val density = LocalDensity.current
        Column(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(0f to Color.Transparent, .42f to Color.Transparent,
                    1f to Color.Black.copy(alpha = .78f)))
                .padding(horizontal = side * .06f, vertical = side * .07f),
            verticalArrangement = Arrangement.Bottom,
        ) {
            val size = with(density) { (side * .099f).toSp() }
            val brand = with(density) { (side * .034f).toSp() }
            Text("OCHORD", color = Color.White, maxLines = 1,
                style = TextStyle(fontSize = brand, lineHeight = brand * 1.1f, letterSpacing = .16.em, fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(side * .014f))
            androidx.compose.foundation.text.BasicText(title.trim().replace(Regex("\\s+"), " "), maxLines = 2, overflow = TextOverflow.Ellipsis,
                autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(size * .72f, size, size * .04f),
                style = TextStyle(color = Color.White, lineHeight = 1.09.em,
                    letterSpacing = (-.022).em, fontWeight = FontWeight.Bold))
        }
    }
}
