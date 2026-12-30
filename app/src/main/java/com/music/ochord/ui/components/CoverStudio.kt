package com.music.ochord.ui.components

import android.content.Context
import android.graphics.*
import android.net.Uri
import android.widget.Toast
import androidx.core.graphics.createBitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.window.Dialog
import java.io.File
import kotlinx.coroutines.*

@Composable
internal fun CoverStudio(title: String, art: List<String>, single: String?, enabled: Boolean, picked: (Uri) -> Unit) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    OchordTextButton(enabled = enabled && !busy, onClick = { open = true }) {
        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Create playlist cover")
    }
    if (!open) return
    val styles = CoverStyles.originals + CoverStyles.records
    var choice by rememberSaveable { mutableStateOf("Vinyl") }
    var color by rememberSaveable { mutableStateOf("Coral") }
    val style = choice.takeIf { it in styles } ?: "Vinyl"
    val accent = CoverStyles.colors.getValue(color)
    val sources = when (style) {
        "Single" -> listOfNotNull(single)
        "Collage" -> art.ifEmpty { listOfNotNull(single) }.take(4)
        else -> emptyList()
    }
    val preview = key(style, accent, sources) {
        produceState<Result<Bitmap>?>(null) {
            value = try {
                Result.success(withContext(Dispatchers.Default) { renderCover(context, style, accent, sources) })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }.value
    val bitmap = preview?.getOrNull()
    Dialog(onDismissRequest = { if (!busy) open = false }) {
        Column(
            modifier = modalGlass().background(MaterialTheme.colorScheme.surface.copy(alpha = .76f)).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Playlist cover", style = MaterialTheme.typography.titleLarge)
            Column(
                Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(184.dp).clip(RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                    when {
                    bitmap != null -> {
                        Image(bitmap.asImageBitmap(), "Cover preview", Modifier.fillMaxSize())
                        ArtworkTitle(title, single.takeIf { style == "Single" })
                    }
                        preview == null -> CircularProgressIndicator()
                        else -> Text("Artwork unavailable. Choose another style.")
                    }
                }
                val ink = MaterialTheme.colorScheme.onSurface
                val focus = MaterialTheme.colorScheme.primary
                val shape = androidx.compose.foundation.shape.CircleShape
                for (group in listOf(CoverStyles.originals, CoverStyles.records)) {
                    Text(if (group == CoverStyles.originals) "Classics" else "Vinyl collection",
                        style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        maxItemsInEachRow = 3,
                    ) {
                        group.forEach { option ->
                            val selected = style == option
                            val available = when (option) {
                                "Single" -> single != null
                                "Collage" -> art.isNotEmpty() || single != null
                                else -> true
                            }
                            val tint = when {
                                !available -> ink.copy(alpha = .38f)
                                selected -> focus
                                else -> ink
                            }
                            Text(
                                option, color = tint, style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.ochordButtonFace(MaterialTheme.colorScheme.surface, tint)
                                    .then(if (selected) Modifier.border(1.dp, focus, shape) else Modifier)
                                    .selectable(selected, enabled = !busy && available, role = Role.RadioButton) { choice = option }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                            )
                        }
                    }
                }
                if (style in CoverStyles.records) {
                    Text("$style · $color", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        maxItemsInEachRow = 7,
                    ) {
                        CoverStyles.colors.forEach { (name, argb) ->
                            val selected = name == color
                            Box(
                                Modifier.size(40.dp).semantics { contentDescription = name }
                                    .selectable(selected, enabled = !busy, role = Role.RadioButton) { color = name }
                                    .padding(2.dp)
                                    .ochordButtonFace(MaterialTheme.colorScheme.surface, ink)
                                    .then(if (selected) Modifier.border(2.dp, focus, shape) else Modifier)
                                    .padding(5.dp).background(androidx.compose.ui.graphics.Color(argb), shape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(Modifier.size(5.dp).background(androidx.compose.ui.graphics.Color.Black, shape))
                            }
                        }
                    }
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                OchordTextButton(enabled = !busy, onClick = { open = false }) {
                    Text(androidx.compose.ui.res.stringResource(com.music.ochord.R.string.cancel))
                }
                OchordButton(enabled = enabled && !busy && bitmap != null, onClick = {
                    if (bitmap == null || busy) return@OchordButton
                    busy = true
                    scope.launch {
                        try {
                            val uri = withContext(Dispatchers.IO) {
                                val file = File.createTempFile("studio", ".jpg", context.cacheDir)
                                try {
                                    file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 94, it)) }
                                    Uri.fromFile(file)
                                } catch (e: Exception) {
                                    file.delete()
                                    throw e
                                }
                            }
                            picked(uri)
                            open = false
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Toast.makeText(context, "Could not create cover", Toast.LENGTH_SHORT).show()
                        } finally {
                            busy = false
                        }
                    }
                }) { Text(if (busy) "Saving…" else "Use cover") }
            }
        }
    }
}

internal suspend fun renderCover(context: Context, style: String, accent: Int, sources: List<String>): Bitmap {
    val bitmap = createBitmap(768, 768)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    if (style == "Collage" || style == "Single") {
        val columns = if (style == "Single") 1 else 2
        val side = bitmap.width / columns
        val images = sources.mapNotNull { url ->
            val request = ImageRequest.Builder(context).data(url).size(side).allowHardware(false).build()
            SingletonImageLoader.get(context).execute(request).image?.toBitmap()
        }
        check(images.isNotEmpty())
        repeat(columns * columns) { i ->
            val src = images[i % images.size]
            val crop = minOf(src.width, src.height)
            val left = (src.width - crop) / 2
            val top = (src.height - crop) / 2
            val x = i % columns * side
            val y = i / columns * side
            canvas.drawBitmap(src, Rect(left, top, left + crop, top + crop), Rect(x, y, x + side, y + side), paint)
        }
    } else if (style in CoverStyles.records) {
        drawRecord(canvas, paint, style, accent)
    } else {
        val colors = when (style) {
            "Sunset" -> intArrayOf(0xFFFF764A.toInt(), 0xFFDB144C.toInt(), 0xFF391349.toInt())
            "Midnight" -> intArrayOf(0xFF2EDDD0.toInt(), 0xFF3131A7.toInt(), 0xFF111122.toInt())
            "Dawn" -> intArrayOf(0xFFFFE8BB.toInt(), 0xFFEF865F.toInt(), 0xFF673F83.toInt())
            else -> error("Unknown cover style")
        }
        paint.shader = LinearGradient(100f, 0f, 668f, 768f, colors, null, Shader.TileMode.CLAMP)
        canvas.drawPaint(paint)
        paint.shader = null
        paint.color = 0x35FFFFFF
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        when (style) {
            "Dawn" -> {
                paint.style = Paint.Style.FILL
                paint.color = 0x99FFF1C6.toInt()
                canvas.drawCircle(384f, 310f, 160f, paint)
                repeat(11) { canvas.drawRect(0f, 396f + it * 23, 768f, 400f + it * 23, paint) }
            }
            else -> repeat(24) { canvas.drawCircle(590f, 196f, 80f + it * 13, paint) }
        }
    }
    return bitmap
}

private fun drawRecord(canvas: Canvas, paint: Paint, style: String, accent: Int) {
    val dark = 0xFF08080B.toInt()
    val cream = 0xFFFFF6E1.toInt()
    fun mix(color: Int, ratio: Float) = androidx.core.graphics.ColorUtils.blendARGB(accent, color, ratio)
    val background = when (style) {
        "Tint" -> intArrayOf(mix(cream, .72f), accent, mix(dark, .4f))
        "Split" -> intArrayOf(cream, mix(cream, .64f), mix(cream, .25f))
        "Orbit" -> intArrayOf(mix(dark, .32f), mix(dark, .7f), dark)
        "Sleeve" -> intArrayOf(mix(cream, .9f), mix(cream, .5f), accent)
        else -> intArrayOf(0xFF444755.toInt(), 0xFF16161D.toInt(), dark)
    }
    paint.shader = LinearGradient(100f, 0f, 668f, 768f, background, null, Shader.TileMode.CLAMP)
    canvas.drawPaint(paint)
    paint.shader = null

    fun disc(x: Float, y: Float, radius: Float, label: Int, tinted: Boolean = false) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(radius / 376f, radius / 376f)
        if (style != "Vinyl") {
            val base = if (tinted) mix(dark, .17f) else dark
            val sheen = if (tinted) mix(cream, .42f) else 0xFF434352.toInt()
            paint.shader = SweepGradient(0f, 0f, intArrayOf(base, sheen, base, base, sheen, base),
                floatArrayOf(0f, .155f, .25f, .50f, .655f, 1f))
            canvas.drawCircle(0f, 0f, 376f, paint)
            paint.shader = null
            if (style == "Split") {
                paint.color = accent
                canvas.drawArc(-376f, -376f, 376f, 376f, -55f, 180f, true, paint)
            }
        }
        paint.color = 0x35FFFFFF
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        repeat(40) { canvas.drawCircle(0f, 0f, 96f + it * 7, paint) }
        paint.style = Paint.Style.FILL
        paint.color = label
        canvas.drawCircle(0f, 0f, 88f, paint)
        paint.color = Color.BLACK
        canvas.drawCircle(0f, 0f, 10f, paint)
        canvas.restore()
    }
    when (style) {
        "Tint" -> disc(384f, 384f, 330f, cream, tinted = true)
        "Orbit" -> {
            disc(240f, 270f, 255f, accent)
            disc(520f, 490f, 290f, cream, tinted = true)
        }
        "Sleeve" -> {
            disc(485f, 366f, 261f, accent)
            paint.color = mix(dark, .22f)
            canvas.drawRect(46f, 98f, 492f, 638f, paint)
            paint.color = accent
            canvas.drawCircle(270f, 368f, 171f, paint)
            paint.color = cream
            repeat(4) { canvas.drawRect(46f, 320f + 26 * it, 492f, 332f + 26 * it, paint) }
        }
        "Split" -> disc(384f, 384f, 348f, cream)
        else -> disc(384f, 384f, 376f, accent)
    }
}
