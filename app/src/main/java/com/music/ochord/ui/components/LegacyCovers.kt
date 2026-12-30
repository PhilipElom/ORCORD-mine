package com.music.ochord.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.createBitmap
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Cover files are immutable and receive a unique name on each save.
private val stamped = LruCache<String, Boolean>(256)

@Composable
internal fun legacyCoverHasTitle(url: String): Boolean {
    if (!url.startsWith("file:") || !url.contains("/playlist_covers/")) return false
    val path = Uri.parse(url).path ?: return false
    if (File(path).parentFile != File(LocalContext.current.filesDir, "playlist_covers")) return false
    return key(path) {
        produceState(stamped.get(path) ?: true) {
            value = stamped.get(path) ?: withContext(Dispatchers.IO) {
                hasStudioStamp(path).also { stamped.put(path, it) }
            }
        }.value
    }
}

// Build 65 printed a white OCHORD mark at a fixed position on a shaded 768px image.
// Compare only that area. Never attempt to erase text from the user's original.
private val region = Rect(44, 536, 212, 568)
private val stampMask by lazy {
    val mask = createBitmap(region.width(), region.height())
    Canvas(mask).drawText("OCHORD", 52f - region.left, 562f - region.top, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        color = Color.WHITE
        textSize = 24f
        letterSpacing = .18f
    })
    mask
}

@Suppress("DEPRECATION")
internal fun hasStudioStamp(path: String): Boolean {
    return try {
        val decoder = BitmapRegionDecoder.newInstance(path, false) ?: return false
        val crop = try {
            if (decoder.width != 768 || decoder.height != 768) return false
            decoder.decodeRegion(region, null) ?: return false
        } finally {
            decoder.recycle()
        }
        try { matchesStamp(crop) } finally { crop.recycle() }
    } catch (_: Exception) {
        false
    }
}

private fun matchesStamp(crop: Bitmap): Boolean {
    var expected = 0
    var found = 0
    var extra = 0
    val mask = stampMask
    for (y in 0 until crop.height) for (x in 0 until crop.width) {
        val alpha = Color.alpha(mask.getPixel(x, y))
        val pixel = crop.getPixel(x, y)
        val white = minOf(Color.red(pixel), Color.green(pixel), Color.blue(pixel)) > 202
        if (alpha > 225) {
            expected++
            if (white) found++
        } else if (alpha < 15 && white) extra++
    }
    return found > expected * .75f && extra < expected
}
