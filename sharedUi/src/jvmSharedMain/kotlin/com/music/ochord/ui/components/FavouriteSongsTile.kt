package com.music.ochord.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Returns true when [browseId] refers to the user's Favourite Songs (formerly
 * "Liked Music" / "Liked songs") collection — YouTube `VLLM` / `LM`, local
 * offline `local:offline:liked`, or its downloaded page `local:playlist:VLLM`.
 */
fun isFavouriteSongsId(browseId: String?): Boolean {
    if (browseId.isNullOrBlank()) return false
    val stripped = browseId
        .removePrefix("local:playlist:")
        .removePrefix("VL")
    return stripped == "LM" || browseId == "local:offline:liked"
}

/**
 * Normalizes user-facing display labels for Favourite Songs without renaming
 * database keys, browse IDs, or sync identifiers.
 */
fun displayFavouriteSongsTitle(browseId: String?, title: String): String =
    if (isFavouriteSongsId(browseId) ||
        title.equals("Liked Music", ignoreCase = true) ||
        title.equals("Liked songs", ignoreCase = true) ||
        title.equals("Liked Songs", ignoreCase = true)
    ) {
        "Favourite Songs"
    } else {
        title
    }

private val FavouriteStarRed = Color(0xFFFA2D48)
private val FavouriteLightSurface = Color(0xFFF2F2F7)
private val FavouriteDarkSurface = Color(0xFF2C2C2E)

/**
 * Rounded-square light surface (dark-adapted in dark mode) containing a
 * centered rounded red 5-point star, matching the Apple Music Favourite Songs
 * tile artwork.
 */
@Composable
fun FavouriteSongsTile(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    starFraction: Float = 0.56f,
    darkTheme: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
) {
    val surface = if (darkTheme) FavouriteDarkSurface else FavouriteLightSurface
    Box(
        modifier = modifier
            .clip(shape)
            .background(surface),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize(starFraction)) {
            val outer = min(size.width, size.height) * 0.5f
            val inner = outer * 0.43f
            val center = Offset(size.width / 2f, size.height / 2f)
            val path = Path()
            val startAngle = -PI / 2.0
            for (i in 0 until 10) {
                val radius = if (i % 2 == 0) outer else inner
                val angle = startAngle + i * (PI / 5.0)
                val x = center.x + (radius * cos(angle)).toFloat()
                val y = center.y + (radius * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(
                path = path,
                color = FavouriteStarRed,
                style = Fill,
            )
            // Softly round star vertices by stroking with a rounded corner join.
            drawPath(
                path = path,
                color = FavouriteStarRed,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = outer * 0.14f,
                    pathEffect = PathEffect.cornerPathEffect(outer * 0.12f),
                ),
            )
        }
    }
}
