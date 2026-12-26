package com.music.ochord.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import coil3.compose.LocalPlatformContext
import com.music.ochord.ui.graphics.argbPixels
import com.music.ochord.ui.graphics.forPixelAccess
import com.music.ochord.ui.graphics.imageBitmapOf
import com.music.ochord.ui.graphics.toImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.music.ochord.ui.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import com.music.ochord.data.model.CARD_ART_PX
import com.music.ochord.data.model.QueueEntryIdentity
import com.music.ochord.data.model.ROW_ART_PX
import com.music.ochord.data.model.artworkAt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * The artwork's own colours, upside down and reduced to a mesh, for the player
 * to stand on.
 *
 * [MeshGradientBackground] answers a different question: it asks the quantiser
 * what colours a sleeve is *about* and paints four blobs of them. That is why a
 * cover that is nine-tenths black with a red stripe came out as a red screen —
 * the quantiser reports red because red is the interesting answer, and nothing
 * downstream knows how little of the picture it was. It also has no idea *where*
 * in the frame that red was.
 *
 * This is the other approach: no quantiser at all. The sleeve is averaged into a
 * [MESH_GRID] square of means; the row against the seam is kept in place, and
 * everything below it is flipped and then rotated sideways — see
 * [rotatedBelowSeam]. What the backdrop holds is the cover's own colours,
 * roughly in the cover's own proportions (nine-tenths black stays nine-tenths
 * black) and with each cell's neighbours exactly what they were in the source,
 * but not lined up in the cover's own *position*: a flip on its own reads as a
 * reflection on any cover with real structure to it — a face, a horizon, a
 * logo — however coarse the grid, because the layout still lines up column for
 * column with what's on screen above it. The rotation is what actually breaks
 * that column-for-column match; the coarseness just keeps any one cell from
 * being recognisable on its own.
 *
 * Held as a tiny bitmap rather than a list of colours because that is exactly
 * what the hardware wants: one [DrawScope.drawImage] with bilinear filtering
 * interpolates the whole mesh in the sampler. The alternative — a blob per cell,
 * as the old backdrop draws — would be thirty-six full-screen radial gradients.
 */
@Immutable
class ArtworkMesh internal constructor(internal val image: ImageBitmap)

/**
 * One pre-blurred bitmap for the full-cover player backdrop.
 *
 * This deliberately does not use Compose's full-screen `Modifier.blur`: that is
 * a live RenderEffect and the first frame which makes it visible can pay for a
 * screen-sized blur while the player is already animating. Instead a 128px copy
 * is decoded from Coil's existing artwork request, blurred once on a worker
 * thread, and cached by URL. Drawing it thereafter is one bilinear image sample.
 * The small decode and CPU pass are staggered by the caller after a song change,
 * so they never land on the track hand-off itself.
 *
 * Hold the last blur until the selected cover is ready. Clear it on failure
 * or when there is no selected cover, rather than retaining a stale bitmap.
 */
@Composable
fun rememberFullArtworkBlurImage(
    imageUrl: String?,
    artPx: Int = CARD_ART_PX,
    prepare: Boolean = true,
): ImageBitmap? = rememberFullArtworkBlurImage(imageUrl, artPx, prepare, seed = null)

@Composable
internal fun rememberFullArtworkBlurImage(
    imageUrl: String?, artPx: Int, prepare: Boolean, seed: ImageBitmap?,
    currentSelectionOnly: Boolean = false,
): ImageBitmap? {
    val context = LocalPlatformContext.current
    var loaded by remember { mutableStateOf(imageUrl to (seed ?: cachedFullArtworkBlur(imageUrl))) }

    LaunchedEffect(imageUrl, artPx, prepare, seed) {
        val image = seed ?: cachedFullArtworkBlur(imageUrl) ?: if (prepare && imageUrl != null) {
            loadFullArtworkBlur(context, imageUrl, artPx)
        } else null
        loaded = imageUrl to image
    }
    return if (currentSelectionOnly && loaded.first != imageUrl) cachedFullArtworkBlur(imageUrl) else loaded.second
}

private suspend fun loadFullArtworkBlur(context: PlatformContext, imageUrl: String, artPx: Int): ImageBitmap? {
    val request = artworkPixelsRequest(context, imageUrl, artPx, FULL_BLUR_SOURCE_PX)
    val result = SingletonImageLoader.get(context).execute(request)
    val bitmap = (result as? SuccessResult)?.image?.toImageBitmap() ?: return null
    val ready = withContext(Dispatchers.Default) { bitmap.boxBlurred(FULL_BLUR_PASSES) }
    fullBlurCache[imageUrl] = ready
    return ready
}

// Read the same artwork URL as the sleeve, so small pixel reads can share its disk entry.
private fun artworkPixelsRequest(
    context: PlatformContext,
    imageUrl: String,
    artPx: Int,
    decodePx: Int,
): ImageRequest = ImageRequest.Builder(context)
    .data(imageUrl.artworkAt(artPx))
    .size(decodePx)
    .forPixelAccess()
    .build()

/**
 * The player's backdrop wherever there is no sleeve to hang a mesh off: the
 * lyrics, the queue and a tablet — and the main player too under
 * [PlayerTheme.SIMPLE][com.music.ochord.data.settings.PlayerTheme.SIMPLE]. One
 * copy of the cover cropped across the complete bounds and blurred in place,
 * with any artwork above feathering its own bottom edge into it.
 *
 * The blur is baked into [image] (see [rememberFullArtworkBlurImage]), so this
 * is a plain image draw: nothing here re-blurs while the player moves or a
 * clip plays over it. A new cover crossfades in over the last one.
 *
 * It looks the same in all three states and reads nothing that moves, so moving
 * between them never redraws it: only what sits on top of it changes.
 */
@Composable
fun FullArtworkBlurBackdrop(
    image: ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    FullArtworkBlurBackdrop(image, modifier, immediate = false)
}

@Composable
internal fun FullArtworkBlurBackdrop(
    image: ImageBitmap?, modifier: Modifier,
    immediate: Boolean = false,
) {
    Box(modifier = modifier.fillMaxSize().background(FallbackBackdrop)) {
        val history = remember { BlurLayers() }
        FullBlurTrackFade(image, history, draw = true, immediate = immediate)

        // Everything on this is white: the lyrics, the queue and the main
        // player's controls. Preserve the cover's colour and layout, but keep
        // bright sleeves from lowering contrast.
        Canvas(Modifier.fillMaxSize()) { drawRect(brush = FullArtworkScrim) }
    }
}

private class BlurLayers {
    var target: ImageBitmap? = null
    var layers: List<Pair<ImageBitmap, State<Float>>>? = null
}

/** The ordinary Crossfade behavior, with its visible layers accessible for the AutoMix hold. */
@Composable
private fun FullBlurTrackFade(image: ImageBitmap?, history: BlurLayers, draw: Boolean, immediate: Boolean) {
    val fade = updateTransition(image, label = "preparedBackdropImage")
    val visible = remember { mutableStateListOf(fade.currentState) }
    if (immediate || (fade.currentState == fade.targetState && visible.size > 1)) {
        visible.removeAll { it != fade.targetState }
    }
    if (fade.targetState !in visible) visible.add(fade.targetState)
    val layers = visible.mapNotNull { bitmap ->
        key(bitmap) {
            val alpha = fade.animateFloat(transitionSpec = { if (immediate) snap() else tween(320, easing = FastOutSlowInEasing) }) {
                if (it == bitmap) 1f else 0f
            }
            bitmap?.let {
                if (draw) FullBlurImage(it, Modifier.fillMaxSize().graphicsLayer { this.alpha = if (immediate) 1f else alpha.value })
                it to alpha
            }
        }
    }
    SideEffect {
        if (draw) {
            history.target = image
            history.layers = layers
        }
    }
}

@Composable
private fun FullBlurImage(bitmap: ImageBitmap, modifier: Modifier) {
    val painter = remember(bitmap) { BitmapPainter(bitmap) }
    Image(painter = painter, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
}

/**
 * The mesh for the artwork at [imageUrl], or null until one has been read.
 *
 * [canvasFrame] — a frame grabbed off a playing motion cover — takes over when
 * one arrives, for the reason [rememberArtworkColors] describes: a clip is
 * frequently graded nothing like the still sleeve it replaces. A caller that
 * keeps sending fresh ones gets a backdrop that follows the clip; see
 * [CanvasArtworkPlayer]'s `frameCapturePx` for what one of them costs.
 */
@Composable
fun rememberArtworkMesh(
    imageUrl: String?,
    canvasFrame: ImageBitmap? = null,
    /**
     * The artwork size to read, which should be the one the caller already has
     * on screen. Nothing here survives being averaged into thirty-six cells, so
     * resolution buys nothing and a shared disk-cache entry buys everything —
     * ask for a size no one is showing and the backdrop sits flat until a
     * second copy of the same cover comes over the wire.
     */
    artPx: Int = CARD_ART_PX,
): ArtworkMesh? = rememberArtworkMesh(imageUrl, canvasFrame, artPx, seed = null)

@Composable
internal fun rememberArtworkMesh(
    imageUrl: String?, canvasFrame: ImageBitmap?, artPx: Int, seed: ArtworkMesh?,
    clipKey: Any? = imageUrl,
): ArtworkMesh? {
    val context = LocalPlatformContext.current
    // Keep the old single displayed mesh, but scope clip-derived pixels to the
    // clip owner and let the backdrop fade to fallback when a still is missing.
    var mesh by remember(imageUrl, clipKey) {
        mutableStateOf(seed ?: clipMeshFor(clipKey) ?: imageUrl?.let(meshCache::get))
    }

    LaunchedEffect(imageUrl, artPx, clipKey) {
        if (imageUrl == null || mesh != null) return@LaunchedEffect
        val request = artworkPixelsRequest(context, imageUrl, artPx, MESH_PX)
        // Tried more than once, because this effect is keyed on the artwork and
        // nothing else: a read that fails is not retried by Coil and cannot be
        // re-triggered from here, so one dropped connection used to leave the
        // backdrop flat — no colour behind the player at all — until the track
        // changed. The cover on top of it has the same guard for the same
        // reason; see [NowPlayingScreen]'s artAttempt.
        repeat(MESH_ATTEMPTS) { attempt ->
            if (attempt > 0) delay(MESH_RETRY_DELAY_MS)
            val result = SingletonImageLoader.get(context).execute(request)
            val bitmap = (result as? SuccessResult)?.image?.toImageBitmap()
            if (bitmap != null) {
                val found = cacheStillMesh(imageUrl, bitmap)
                if (found != null) mesh = found
                // A cover that decoded but had no mesh in it — see [meshOf] —
                // is an answer, not a failure. Asking again gets the same one.
                return@LaunchedEffect
            }
        }
    }

    LaunchedEffect(imageUrl, clipKey, canvasFrame) {
        val frame = canvasFrame ?: return@LaunchedEffect
        // Reject frames that are too dark or uniform — they are almost always
        // the first read after a surface recreation, before ExoPlayer has
        // decoded real content.  A frame whose mean luminance is below this
        // threshold is discarded; the last valid mesh is kept instead.
        val found = withContext(Dispatchers.Default) {
            if (isLikelyBlackFrame(frame)) null else meshOf(frame, imageUrl?.hashCode() ?: 0)
        } ?: return@LaunchedEffect
        mesh = found
        if (clipKey != null) lastClipMesh = ClipMesh(clipKey, found)
    }
    return mesh
}

/**
 * The player's backdrop: [mesh] hung from where the artwork stops, and stretched
 * over everything below it.
 *
 * The mesh is anchored rather than centred. Its first row is the sleeve's own
 * bottom edge and it is drawn starting at [seam], so the colour immediately
 * under the artwork is the colour the artwork ended on and there is no join to
 * hide. Above [seam] that first row is simply held — that stretch is behind the
 * artwork, and holding it means the backdrop is continuous everywhere rather
 * than only below the sleeve.
 *
 * ### What this costs
 *
 * One bilinear draw of a 32-texel texture, stretched by the sampler, and no
 * `RenderEffect`. The softness a full-screen blur used to supply is baked into
 * that texture off the main thread when it is read — see [MESH_BLUR_RADIUS] — so
 * nothing here has to be re-blurred as it changes, whatever it is sitting under.
 * A skip or a clip's new colours cost one fade of two such draws, and between
 * them the backdrop is only composited, however the player above it moves.
 *
 * The old backdrop paid a 60Hz blur permanently, for blobs orbiting behind a
 * screen nobody was looking at; see [MeshGradientBackground]'s note.
 */
@Composable
fun ArtworkMeshBackdrop(
    mesh: ArtworkMesh?,
    modifier: Modifier = Modifier,
    /**
     * How far down the surface the artwork's bottom edge sits. Zero for a
     * surface with no artwork over it, which puts the whole mesh on screen. Read
     * in the draw, so a seam that moves costs no composition.
     */
    seam: () -> Dp = { 0.dp },
    /** What the surface is before any artwork has been read. */
    fallback: Color = FallbackBackdrop,
) {
    ArtworkMeshBackdrop(mesh, modifier, seam, fallback, directSelection = null, directStill = false)
}

@Composable
internal fun ArtworkMeshBackdrop(
    mesh: ArtworkMesh?, modifier: Modifier, seam: () -> Dp, fallback: Color = FallbackBackdrop,
    directSelection: Pair<Long, QueueEntryIdentity>? = null, directStill: Boolean = false,
) {
    var shown by remember { mutableStateOf(mesh) }
    var incoming by remember { mutableStateOf<ArtworkMesh?>(null) }
    var fadingToFallback by remember { mutableStateOf(false) }
    val fade = remember { Animatable(0f) }
    var appliedDirect by remember { mutableStateOf<Pair<Long, QueueEntryIdentity>?>(null) }
    val immediate = directSelection != null && (appliedDirect != directSelection || directStill)

    LaunchedEffect(mesh, directSelection, directStill) {
        val next = mesh
        if (immediate) {
            shown = next
            incoming = null
            fadingToFallback = false
            appliedDirect = directSelection
            return@LaunchedEffect
        }
        incoming?.let { shown = it }
        incoming = null
        fadingToFallback = false
        val current = shown
        if (next === current) return@LaunchedEffect

        if (current == null) {
            shown = next
            return@LaunchedEffect
        }
        incoming = next
        fadingToFallback = next == null
        fade.snapTo(0f)
        fade.animateTo(1f, tween(MESH_FADE_MS, easing = FastOutSlowInEasing))
        shown = next
        incoming = null
        fadingToFallback = false
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(fallback),
    ) {
        val seamY = seam().toPx().coerceIn(0f, size.height)
        val base = if (immediate) mesh else shown
        val baseAlpha = if (!immediate && fadingToFallback) 1f - fade.value else 1f
        val overlay = incoming.takeUnless { immediate }
        base?.let { drawMesh(it, seamY, alpha = baseAlpha) }
        overlay?.let { drawMesh(it, seamY, alpha = fade.value) }

        // Minimal scrim to preserve white-text legibility without darkening clean sleeves.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.02f),
                    Color.Black.copy(alpha = 0.14f),
                ),
            ),
        )
    }
}

private data class DrawnMesh(
    var wasDrawn: Boolean = false,
    var base: ArtworkMesh? = null,
    var baseAlpha: Float = 1f,
    var overlay: ArtworkMesh? = null,
    var alpha: Float = 0f,
)

/**
 * Paints [mesh] over the whole surface: the grid from [seamY] down, and its
 * first row held from there up. Two draws of one small texture, both stretched
 * by the sampler.
 */
private fun DrawScope.drawMesh(mesh: ArtworkMesh, seamY: Float, alpha: Float) {
    if (alpha <= 0.001f) return
    val image = mesh.image
    val width = size.width.roundToInt()

    // Above the seam: the sleeve's bottom edge, held. Skipped when the seam is
    // at the very top, where there is no such stretch to fill.
    if (seamY > 0.5f) {
        drawImage(
            image = image,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(image.width, 1),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(width, seamY.roundToInt()),
            alpha = alpha,
            filterQuality = FilterQuality.Medium,
        )
    }

    // From the seam down: the mesh itself, stretched over whatever is left.
    drawImage(
        image = image,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(image.width, image.height),
        dstOffset = IntOffset(0, seamY.roundToInt()),
        dstSize = IntSize(width, (size.height - seamY).roundToInt()),
        alpha = alpha,
        filterQuality = FilterQuality.Medium,
    )
}

/** Pure smooth vector-gradient player themes adapting dynamically to each cover's colours. */
enum class StyledBackdropMode {
    APPLE_DYNAMIC,
    DOMINANT_WASH,
    DARK_ADAPTIVE,
    LIGHT_ADAPTIVE,
    DUAL_ANGLE,
    HORIZONTAL_SWEEP,
    OPPOSITE_DIAGONAL,
    RADIAL_SPOTLIGHT,
    DUAL_CORNER_GLOW,
    TOP_BLOOM,
    BOTTOM_BLOOM,
    SOFT_TRI_TONE,
    HORIZON_SPLIT,
    VIBRANT_VIVID,
    WARM_SUNSET,
    COOL_DEEP_FADE,
    CINEMA_VIGNETTE,
}

private data class ThemeStops(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val dominant: Color,
    val secondary: Color,
    val light: Color,
)

private val themeStopsCache = object : LinkedHashMap<String, ThemeStops>(0, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<String, ThemeStops>) = size > 128
}

@Composable
internal fun PlayerStyledBackdrop(
    imageUrl: String?,
    mode: StyledBackdropMode,
    modifier: Modifier = Modifier,
    alpha: () -> Float = { 1f },
    artPx: Int = CARD_ART_PX,
) {
    val mesh = rememberArtworkMesh(imageUrl = imageUrl, artPx = artPx)
    val rawPalette = rememberArtworkColors(imageUrl = imageUrl)
    val cachedPalette = remember(imageUrl) { cachedArtworkPalette(imageUrl) }
    val lastValidStops = remember { arrayOfNulls<ThemeStops>(1) }
    val targetStops = remember(imageUrl, mesh, rawPalette, cachedPalette) {
        val cached = imageUrl?.let(themeStopsCache::get)
        val hasRealData = mesh != null || cachedPalette != null
        val resolved = when {
            cached != null -> cached
            hasRealData -> extractThemeStops(mesh?.image, rawPalette.colors).also { stops ->
                if (imageUrl != null && mesh != null) {
                    themeStopsCache[imageUrl] = stops
                }
            }
            else -> lastValidStops[0] ?: extractThemeStops(null, rawPalette.colors)
        }
        lastValidStops[0] = resolved
        resolved
    }
    val spec = tween<Color>(durationMillis = 380, easing = FastOutSlowInEasing)
    val top by androidx.compose.animation.animateColorAsState(targetStops.top, spec, label = "tt")
    val mid by androidx.compose.animation.animateColorAsState(targetStops.mid, spec, label = "tm")
    val bottom by androidx.compose.animation.animateColorAsState(targetStops.bottom, spec, label = "tb")
    val dominant by androidx.compose.animation.animateColorAsState(targetStops.dominant, spec, label = "td")
    val secondary by androidx.compose.animation.animateColorAsState(targetStops.secondary, spec, label = "ts")
    val light by androidx.compose.animation.animateColorAsState(targetStops.light, spec, label = "tl")

    // Pure flat Compose Brush gradients — zero noise, zero grain, zero bitmap artifacts.
    // Tuned directly against the 10 Apple Music reference screens (bright, clean, vibrant).
    Canvas(modifier = modifier.fillMaxSize()) {
        val overallAlpha = alpha().coerceIn(0f, 1f)
        if (overallAlpha <= 0.001f) return@Canvas
        val w = size.width
        val h = size.height
        when (mode) {
            StyledBackdropMode.APPLE_DYNAMIC -> {
                // Exact Apple Music look: clean, bright, vibrant flat vertical colour gradient
                // derived directly from the cover's top, overall, and bottom colours (no black crush).
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to top.appleTone(satScale = 1.0f, satCap = 0.82f, minL = 0.34f, maxL = 0.56f),
                        0.55f to mid.appleTone(satScale = 1.0f, satCap = 0.80f, minL = 0.30f, maxL = 0.52f),
                        1f to bottom.appleTone(satScale = 0.96f, satCap = 0.78f, minL = 0.25f, maxL = 0.46f),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.DOMINANT_WASH -> {
                // Vibrant plain gradient built purely from the cover's dominant colour.
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to dominant.appleTone(satScale = 1.06f, satCap = 0.86f, minL = 0.38f, maxL = 0.56f),
                        0.60f to dominant.appleTone(satScale = 1.02f, satCap = 0.82f, minL = 0.31f, maxL = 0.48f),
                        1f to dominant.appleTone(satScale = 0.94f, satCap = 0.76f, minL = 0.23f, maxL = 0.40f),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.DARK_ADAPTIVE -> {
                // Clean smooth dark adaptive flat gradient (zero grain, rich colour tint).
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to dominant.appleTone(satScale = 0.88f, satCap = 0.65f, minL = 0.22f, maxL = 0.32f),
                        0.55f to mid.appleTone(satScale = 0.78f, satCap = 0.54f, minL = 0.14f, maxL = 0.22f),
                        1f to dominant.appleTone(satScale = 0.62f, satCap = 0.40f, minL = 0.08f, maxL = 0.13f),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.LIGHT_ADAPTIVE -> {
                // Luminous, airy pastel-bright flat gradient matching light sleeves.
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to light.appleTone(satScale = 0.90f, satCap = 0.68f, minL = 0.50f, maxL = 0.66f),
                        0.55f to mid.appleTone(satScale = 0.92f, satCap = 0.72f, minL = 0.40f, maxL = 0.56f),
                        1f to bottom.appleTone(satScale = 0.88f, satCap = 0.66f, minL = 0.30f, maxL = 0.44f),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.DUAL_ANGLE -> {
                // Bright clean diagonal two-tone blend from dominant (top-left) to secondary (bottom-right).
                drawRect(
                    brush = Brush.linearGradient(
                        0f to dominant.appleTone(satScale = 1.04f, satCap = 0.84f, minL = 0.36f, maxL = 0.56f),
                        0.50f to mid.appleTone(satScale = 0.98f, satCap = 0.78f, minL = 0.31f, maxL = 0.50f),
                        1f to secondary.appleTone(satScale = 1.02f, satCap = 0.82f, minL = 0.28f, maxL = 0.48f),
                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                        end = androidx.compose.ui.geometry.Offset(w, h),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.HORIZONTAL_SWEEP -> {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to dominant.appleTone(satScale = 1.02f, satCap = 0.80f, minL = 0.34f, maxL = 0.54f),
                        0.52f to mid.appleTone(satScale = 0.98f, satCap = 0.76f, minL = 0.29f, maxL = 0.49f),
                        1f to secondary.appleTone(satScale = 1.02f, satCap = 0.80f, minL = 0.27f, maxL = 0.47f),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.OPPOSITE_DIAGONAL -> {
                drawRect(
                    brush = Brush.linearGradient(
                        0f to secondary.appleTone(satScale = 1.04f, satCap = 0.82f, minL = 0.34f, maxL = 0.55f),
                        0.52f to mid.appleTone(satScale = 0.98f, satCap = 0.76f, minL = 0.29f, maxL = 0.48f),
                        1f to dominant.appleTone(satScale = 1.02f, satCap = 0.82f, minL = 0.24f, maxL = 0.44f),
                        start = androidx.compose.ui.geometry.Offset(0f, h),
                        end = androidx.compose.ui.geometry.Offset(w, 0f),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.RADIAL_SPOTLIGHT -> {
                drawRect(
                    brush = Brush.radialGradient(
                        0f to light.appleTone(satScale = 1.0f, satCap = 0.78f, minL = 0.42f, maxL = 0.58f),
                        0.55f to mid.appleTone(satScale = 0.98f, satCap = 0.76f, minL = 0.27f, maxL = 0.44f),
                        1f to bottom.appleTone(satScale = 0.90f, satCap = 0.70f, minL = 0.14f, maxL = 0.26f),
                        center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.34f),
                        radius = maxOf(w, h) * 0.82f,
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.DUAL_CORNER_GLOW -> {
                drawRect(
                    color = mid.appleTone(satScale = 0.94f, satCap = 0.72f, minL = 0.24f, maxL = 0.40f),
                    alpha = overallAlpha,
                )
                drawRect(
                    brush = Brush.radialGradient(
                        0f to dominant.appleTone(satScale = 1.05f, satCap = 0.82f, minL = 0.40f, maxL = 0.58f).copy(alpha = 0.78f),
                        1f to Color.Transparent,
                        center = androidx.compose.ui.geometry.Offset(w * 0.08f, h * 0.12f),
                        radius = maxOf(w, h) * 0.78f,
                    ),
                    alpha = overallAlpha,
                )
                drawRect(
                    brush = Brush.radialGradient(
                        0f to secondary.appleTone(satScale = 1.04f, satCap = 0.80f, minL = 0.34f, maxL = 0.52f).copy(alpha = 0.76f),
                        1f to Color.Transparent,
                        center = androidx.compose.ui.geometry.Offset(w * 0.94f, h * 0.88f),
                        radius = maxOf(w, h) * 0.82f,
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.TOP_BLOOM -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to light.appleTone(satScale = 1.0f, satCap = 0.80f, minL = 0.46f, maxL = 0.62f),
                        0.45f to top.appleTone(satScale = 0.98f, satCap = 0.76f, minL = 0.30f, maxL = 0.48f),
                        1f to bottom.appleTone(satScale = 0.90f, satCap = 0.68f, minL = 0.17f, maxL = 0.30f),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.BOTTOM_BLOOM -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to top.appleTone(satScale = 0.90f, satCap = 0.68f, minL = 0.18f, maxL = 0.32f),
                        0.55f to mid.appleTone(satScale = 0.96f, satCap = 0.76f, minL = 0.28f, maxL = 0.46f),
                        1f to bottom.appleTone(satScale = 1.04f, satCap = 0.82f, minL = 0.40f, maxL = 0.58f),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.SOFT_TRI_TONE -> {
                drawRect(
                    brush = Brush.linearGradient(
                        0f to top.appleTone(satScale = 0.96f, satCap = 0.74f, minL = 0.36f, maxL = 0.54f),
                        0.50f to dominant.appleTone(satScale = 1.0f, satCap = 0.78f, minL = 0.30f, maxL = 0.48f),
                        1f to secondary.appleTone(satScale = 0.96f, satCap = 0.74f, minL = 0.24f, maxL = 0.42f),
                        start = androidx.compose.ui.geometry.Offset(w * 0.2f, 0f),
                        end = androidx.compose.ui.geometry.Offset(w * 0.8f, h),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.HORIZON_SPLIT -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to top.appleTone(satScale = 1.0f, satCap = 0.80f, minL = 0.38f, maxL = 0.55f),
                        0.46f to top.appleTone(satScale = 0.98f, satCap = 0.78f, minL = 0.32f, maxL = 0.49f),
                        0.58f to bottom.appleTone(satScale = 0.98f, satCap = 0.76f, minL = 0.24f, maxL = 0.40f),
                        1f to bottom.appleTone(satScale = 0.92f, satCap = 0.70f, minL = 0.16f, maxL = 0.30f),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.VIBRANT_VIVID -> {
                drawRect(
                    brush = Brush.linearGradient(
                        0f to dominant.appleTone(satScale = 1.18f, satCap = 0.88f, minL = 0.40f, maxL = 0.58f),
                        0.48f to top.appleTone(satScale = 1.14f, satCap = 0.86f, minL = 0.35f, maxL = 0.54f),
                        1f to secondary.appleTone(satScale = 1.16f, satCap = 0.86f, minL = 0.28f, maxL = 0.48f),
                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                        end = androidx.compose.ui.geometry.Offset(w * 0.65f, h),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.WARM_SUNSET -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to light.shiftHue(hueDelta = -12f).appleTone(satScale = 1.06f, satCap = 0.80f, minL = 0.42f, maxL = 0.58f),
                        0.52f to dominant.shiftHue(hueDelta = -6f).appleTone(satScale = 1.02f, satCap = 0.78f, minL = 0.31f, maxL = 0.47f),
                        1f to bottom.appleTone(satScale = 0.92f, satCap = 0.70f, minL = 0.18f, maxL = 0.32f),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.COOL_DEEP_FADE -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to mid.shiftHue(hueDelta = 12f).appleTone(satScale = 0.88f, satCap = 0.64f, minL = 0.28f, maxL = 0.42f),
                        0.55f to dominant.shiftHue(hueDelta = 10f).appleTone(satScale = 0.82f, satCap = 0.58f, minL = 0.18f, maxL = 0.30f),
                        1f to bottom.appleTone(satScale = 0.68f, satCap = 0.46f, minL = 0.10f, maxL = 0.18f),
                    ),
                    alpha = overallAlpha,
                )
            }
            StyledBackdropMode.CINEMA_VIGNETTE -> {
                drawRect(
                    brush = Brush.radialGradient(
                        0f to mid.appleTone(satScale = 0.98f, satCap = 0.74f, minL = 0.36f, maxL = 0.50f),
                        0.58f to dominant.appleTone(satScale = 0.94f, satCap = 0.70f, minL = 0.22f, maxL = 0.36f),
                        1f to Color.Black.copy(alpha = 0.90f),
                        center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.42f),
                        radius = maxOf(w, h) * 0.92f,
                    ),
                    alpha = overallAlpha,
                )
            }
        }
    }
}

private fun extractThemeStops(meshImage: ImageBitmap?, palette: List<Color>): ThemeStops {
    val fallback = Color(0xFF4A6FA5)
    val dom = palette.getOrNull(0) ?: fallback
    val sec = palette.getOrNull(1) ?: dom
    var topColor = dom
    var midColor = dom
    var bottomColor = sec
    if (meshImage != null && meshImage.width > 0 && meshImage.height > 0) {
        val w = meshImage.width
        val h = meshImage.height
        val pixels = meshImage.argbPixels()
        fun avgRows(startY: Int, endY: Int): Color {
            var r = 0L
            var g = 0L
            var b = 0L
            var count = 0L
            for (y in startY.coerceIn(0, h - 1) until endY.coerceIn(1, h)) {
                val base = y * w
                for (x in 0 until w) {
                    val px = pixels[base + x]
                    r += (px shr 16) and 0xFF
                    g += (px shr 8) and 0xFF
                    b += px and 0xFF
                    count++
                }
            }
            if (count == 0L) return dom
            return Color(argb((r / count).toInt(), (g / count).toInt(), (b / count).toInt()))
        }
        // Note: mesh row 0 is the sleeve's bottom edge, row h-1 is its top edge.
        bottomColor = avgRows(0, h / 3)
        midColor = avgRows(0, h)
        topColor = avgRows((h * 2) / 3, h)
    }
    val light = listOf(dom, sec, topColor, midColor).maxByOrNull { c ->
        c.hslArray()[2]
    } ?: topColor
    return ThemeStops(
        top = topColor,
        mid = midColor,
        bottom = bottomColor,
        dominant = dom,
        secondary = sec,
        light = light,
    )
}

private fun Color.hslArray(): FloatArray = FloatArray(3).also {
    ColorUtils.colorToHSL(
        argb(
            (red * 255f).roundToInt().coerceIn(0, 255),
            (green * 255f).roundToInt().coerceIn(0, 255),
            (blue * 255f).roundToInt().coerceIn(0, 255),
        ),
        it,
    )
}

/**
 * Clean vibrant Apple Music tone mapping: keeps natural saturation (so B&W covers
 * stay pure neutral grey instead of turning coloured!) while ensuring bright,
 * pleasing luminance without muddy darkening or artificial processing.
 */
private fun Color.appleTone(satScale: Float, satCap: Float, minL: Float, maxL: Float): Color {
    val hsl = hslArray()
    if (hsl[1] >= 0.06f) {
        hsl[1] = (hsl[1] * satScale).coerceAtMost(satCap)
    }
    hsl[2] = hsl[2].coerceIn(minL, maxL)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun Color.shiftHue(hueDelta: Float): Color {
    val hsl = hslArray()
    if (hsl[1] >= 0.06f) {
        hsl[0] = (hsl[0] + hueDelta + 360f) % 360f
    }
    return Color(ColorUtils.HSLToColor(hsl))
}

/** Light, clean shade over the blurred cover without heavy darkening. */
private val FullArtworkScrim = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.14f),
    0.52f to Color.Black.copy(alpha = 0.24f),
    1f to Color.Black.copy(alpha = 0.36f),
)

/** Drawn only until an artwork has been read — never a colour anyone chose. */
private val FallbackBackdrop = Color(0xFF121212)

/** A screen cannot recover detail discarded here; small is the performance feature. */
private const val FULL_BLUR_SOURCE_PX = 128
private const val FULL_BLUR_PASSES = 3

/** Keep recent pre-blurred covers warm for instant track skips and reopen. */
internal fun cachedFullArtworkBlur(imageUrl: String?): ImageBitmap? = imageUrl?.let(fullBlurCache::get)

private val fullBlurCache = object : LinkedHashMap<String, ImageBitmap>(0, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<String, ImageBitmap>) = size > 32
}

/** Three small box passes approximate a broad Gaussian blur at thumbnail scale. */
private fun ImageBitmap.boxBlurred(passes: Int): ImageBitmap {
    val width = width
    val height = height
    if (width < 2 || height < 2) return this
    var source = argbPixels()
    var target = IntArray(source.size)
    val radius = (minOf(width, height) / 12).coerceAtLeast(2)

    repeat(passes) {
        boxBlurPass(source, target, width, height, radius, horizontal = true)
        boxBlurPass(target, source, width, height, radius, horizontal = false)
    }
    return imageBitmapOf(source, width, height)
}

private fun boxBlurPass(
    source: IntArray,
    target: IntArray,
    width: Int,
    height: Int,
    radius: Int,
    horizontal: Boolean,
) {
    val major = if (horizontal) width else height
    val minor = if (horizontal) height else width
    val window = radius * 2 + 1
    repeat(minor) { fixed ->
        var red = 0
        var green = 0
        var blue = 0
        fun pixel(at: Int): Int {
            val position = at.coerceIn(0, major - 1)
            return if (horizontal) source[fixed * width + position]
            else source[position * width + fixed]
        }
        for (offset in -radius..radius) {
            val color = pixel(offset)
            red += color shr 16 and 0xFF
            green += color shr 8 and 0xFF
            blue += color and 0xFF
        }
        repeat(major) { moving ->
            val index = if (horizontal) fixed * width + moving else moving * width + fixed
            target[index] = argb(
                (red + window / 2) / window,
                (green + window / 2) / window,
                (blue + window / 2) / window,
            )
            val leaving = pixel(moving - radius)
            val entering = pixel(moving + radius + 1)
            red += (entering shr 16 and 0xFF) - (leaving shr 16 and 0xFF)
            green += (entering shr 8 and 0xFF) - (leaving shr 8 and 0xFF)
            blue += (entering and 0xFF) - (leaving and 0xFF)
        }
    }
}

/**
 * Meshes already read, keyed by artwork URL — the artwork at a URL cannot
 * change, so reading it twice buys a decode and a downsample for the same
 * answer. Composition, [rememberArtworkMesh]'s effect and AutoMix prefetch
 * all access it on the main thread, so it needs no lock.
 *
 * Clip frames never land here: the next one for the same URL is a different
 * picture, and there would be a new entry several times a second.
 */
private val meshCache = object : LinkedHashMap<String, ArtworkMesh>(0, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<String, ArtworkMesh>) = size > MESH_CACHE_ENTRIES
}

private suspend fun cacheStillMesh(imageUrl: String, bitmap: ImageBitmap): ArtworkMesh? {
    val found = withContext(Dispatchers.Default) { meshOf(bitmap, imageUrl.hashCode()) }
    if (found != null) meshCache[imageUrl] = found
    return found
}

/** The mesh of the clip last on screen, kept for when the player comes back to it. */
private class ClipMesh(val key: Any, val mesh: ArtworkMesh)

/** One at a time: a clip's frames only matter for the clip that is playing. */
private var lastClipMesh: ClipMesh? = null

private fun clipMeshFor(key: Any?): ArtworkMesh? =
    lastClipMesh?.takeIf { it.key == key }?.mesh

/** A session's worth of covers, at four kilobytes of texture each. */
private const val MESH_CACHE_ENTRIES = 64

/**
 * What a still sleeve is decoded at before it is averaged down. A whole
 * multiple of [MESH_GRID], so every cell is an equal number of source pixels
 * and no column comes out weighted differently from its neighbour.
 */
private const val MESH_PX = 120

/**
 * How many goes the backdrop's read gets before it is given up on, and how long
 * it waits between them.
 *
 * Matched to the cover's own retry in [NowPlayingScreen] rather than chosen
 * separately: the two read the same URL out of the same cache, so a run of
 * attempts that gave up at a different point from the cover's would be a way for
 * the backdrop and the artwork on top of it to disagree about whether this track
 * has a picture.
 */
private const val MESH_ATTEMPTS = 4

/** @see MESH_ATTEMPTS */
private const val MESH_RETRY_DELAY_MS = 1_500L

/**
 * How many cells across the mesh is.
 *
 * Coarse deliberately — see [ArtworkMesh]. Enough that a cover's layout
 * survives (where the bright part was, how much of the frame it took) and few
 * enough that nothing recognisable does.
 */
private const val MESH_GRID = 6

/**
 * How far the grid is interpolated on the CPU before the GPU stretches it.
 *
 * Bilinear filtering straight off a 6x6 texture is smooth but not *soft*: it is
 * piecewise-linear, and the eye finds the crease at every cell boundary when
 * they are a hundred and eighty pixels apart. Resampling to this first, with a
 * curve that flattens at each control point, leaves creases too small to see
 * before they are magnified. It costs about a thousand lerps, off the main
 * thread, and the control points come through untouched, so the artwork's
 * proportions are exactly what they were.
 */
private const val MESH_TEX = 64

/**
 * The mesh's blur, baked in rather than left to a `RenderEffect`: a full-screen
 * one is paid again on every frame the backdrop changes, and keeps a layer the
 * size of the screen the rest of the time. Three box passes of this radius make
 * a Gaussian of about 1.4 texels, the same softness on a phone as the 32dp live
 * blur this replaces, for the same clamped edges and so the same opaque ones.
 */
private const val MESH_BLUR_RADIUS = 1
private const val MESH_BLUR_PASSES = 3

/**
 * How long the backdrop takes to change colour, whether that is a track skip or
 * the next frame of a clip playing over the sleeve.
 *
 * Long enough to read as the screen changing colour rather than cutting, and
 * comfortably inside the interval a clip's frames arrive on — see
 * `MESH_REFRESH_MS` in `NowPlayingScreen`. It has to finish before the next one
 * lands, or every fade is cut off partway and the backdrop never settles where
 * a frame actually put it.
 */
private const val MESH_FADE_MS = 900

/**
 * The most rows and columns of [source] that are actually looked at.
 *
 * A still sleeve is decoded at [MESH_PX] and falls well under this, but a clip
 * frame is whatever size the caller grabbed it at, and every pixel of it would
 * be read to produce thirty-six averages. Sampling on a stride instead bounds
 * the work at a fixed cost per frame however large the frame is, which is what
 * makes it safe to do this several times a second.
 */
private const val MESH_SAMPLE = 128

/**
 * Averages [source] into the mesh texture, flipped top to bottom and then
 * rotated sideways — see [rotatedBelowSeam] for why the flip alone isn't the
 * finish line.
 *
 * Row 0 of the grid is the sleeve's own bottom edge and later rows run back up
 * into it, which is the order [ArtworkMeshBackdrop] draws down the screen.
 *
 * A mean per cell, not a quantised swatch: what should sit under the artwork is
 * what a blur of the artwork would leave there, and a blur has no opinion about
 * which colour in the frame was the interesting one.
 */
private fun meshOf(source: ImageBitmap, seed: Int): ArtworkMesh? {
    val width = source.width
    val height = source.height
    if (width < 1 || height < 1) return null

    // A cell nothing lands in would come out black, so the grid never asks for
    // more cells than the artwork has pixels.
    val cols = MESH_GRID.coerceAtMost(width)
    val rows = MESH_GRID.coerceAtMost(height)
    val rowStep = (height / MESH_SAMPLE).coerceAtLeast(1)
    val colStep = (width / MESH_SAMPLE).coerceAtLeast(1)

    val cells = rows * cols
    val red = LongArray(cells)
    val green = LongArray(cells)
    val blue = LongArray(cells)
    val count = IntArray(cells)

    // One row at a time, so the scratch buffer is the width of the artwork
    // rather than the whole of it. A clip frame read whole is megabytes.
    val line = IntArray(width)
    var y = 0
    while (y < height) {
        source.readPixels(line, startX = 0, startY = y, width = width, height = 1)
        // Flipped as it is read — see the note above.
        val rowBase = ((height - 1 - y) * rows / height) * cols
        var x = 0
        while (x < width) {
            val cell = rowBase + x * cols / width
            val pixel = line[x]
            red[cell] += (pixel shr 16) and 0xFF
            green[cell] += (pixel shr 8) and 0xFF
            blue[cell] += pixel and 0xFF
            count[cell]++
            x += colStep
        }
        y += rowStep
    }

    val grid = IntArray(cells) { cell ->
        val n = count[cell].coerceAtLeast(1)
        argb((red[cell] / n).toInt(), (green[cell] / n).toInt(), (blue[cell] / n).toInt()).lifted()
    }
    val texels = grid.rotatedBelowSeam(cols, rows, seed).resampled(cols, rows, MESH_TEX)
    val scratch = IntArray(texels.size)
    repeat(MESH_BLUR_PASSES) {
        boxBlurPass(texels, scratch, MESH_TEX, MESH_TEX, MESH_BLUR_RADIUS, horizontal = true)
        boxBlurPass(scratch, texels, MESH_TEX, MESH_TEX, MESH_BLUR_RADIUS, horizontal = false)
    }
    return ArtworkMesh(imageBitmapOf(texels, MESH_TEX, MESH_TEX))
}

/**
 * Every row but row 0 — the seam row [meshOf] keeps literal, for the
 * no-visible-join reason [ArtworkMeshBackdrop] documents — rotated sideways
 * by the same random amount, and mirrored left-to-right half the time.
 *
 * The flip alone reads as a mirror on a cover with any real layout to it: a
 * face, a logo, a horizon line reappears upside down in the same columns it
 * left off in, and that symmetry is what makes the backdrop look like a
 * reflection rather than a colour field. An earlier version broke that by
 * shuffling every cell below the seam independently, which also broke the
 * *mesh*: a photo's neighbouring regions are usually close in colour, and a
 * random per-cell permutation puts wildly different cells next to each other
 * far more often than the photo itself ever did, so the smooth blend between
 * them read as a patchwork of small blended islands — a mosaic — rather than
 * the two or three broad blobs a real mesh gradient has.
 *
 * A cyclic shift doesn't have that problem: every cell keeps the exact
 * neighbours it started with, just carried around the row, so whatever
 * gradient existed between them survives untouched. What moves is *where on
 * screen* that gradient sits — which is exactly enough to stop the column
 * directly under the artwork's face or logo from being the same column that
 * face or logo was in above it, without inventing a single new boundary
 * between colours that weren't adjacent in the source.
 *
 * Seeded rather than re-rolled on every call: the same artwork should land in
 * the same arrangement each time it's read, or a canvas clip refreshing this
 * once a second (see `MESH_REFRESH_MS`) would show its layout visibly turning
 * underneath its own colours instead of just changing hue.
 */
private fun IntArray.rotatedBelowSeam(cols: Int, rows: Int, seed: Int): IntArray {
    if (rows <= 1) return this
    val random = Random(seed)
    val mirror = random.nextBoolean()
    val shift = random.nextInt(cols)
    val out = copyOf()
    for (row in 1 until rows) {
        val base = row * cols
        for (x in 0 until cols) {
            val src = if (mirror) cols - 1 - x else x
            out[base + x] = this[base + (src + shift) % cols]
        }
    }
    return out
}

/**
 * Smoothly resamples a [cols] x [rows] grid of control points up to a
 * [size] x [size] texture — see [MESH_TEX] for why this happens at all.
 */
private fun IntArray.resampled(cols: Int, rows: Int, size: Int): IntArray {
    val out = IntArray(size * size)
    for (ty in 0 until size) {
        val fy = (ty + 0.5f) / size * rows - 0.5f
        val y0 = floor(fy).toInt().coerceIn(0, rows - 1)
        val y1 = (y0 + 1).coerceAtMost(rows - 1)
        val wy = smoothstep(fy - y0)
        for (tx in 0 until size) {
            val fx = (tx + 0.5f) / size * cols - 0.5f
            val x0 = floor(fx).toInt().coerceIn(0, cols - 1)
            val x1 = (x0 + 1).coerceAtMost(cols - 1)
            val wx = smoothstep(fx - x0)
            val top = lerpArgb(this[y0 * cols + x0], this[y0 * cols + x1], wx)
            val bottom = lerpArgb(this[y1 * cols + x0], this[y1 * cols + x1], wx)
            out[ty * size + tx] = lerpArgb(top, bottom, wy)
        }
    }
    return out
}

/** Flat at both ends, so no cell boundary shows up as a crease once magnified. */
private fun smoothstep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun lerpArgb(from: Int, to: Int, t: Float): Int {
    if (t <= 0f) return from
    if (t >= 1f) return to
    fun channel(shift: Int): Int {
        val a = (from shr shift) and 0xFF
        val b = (to shr shift) and 0xFF
        return (a + ((b - a) * t)).roundToInt().coerceIn(0, 255)
    }
    return argb(channel(16), channel(8), channel(0))
}

private fun argb(red: Int, green: Int, blue: Int): Int =
    (0xFF shl 24) or (red shl 16) or (green shl 8) or blue

/**
 * The one liberty taken with the artwork's colours.
 *
 * Saturation is nudged because averaging a block of pixels greys it — the mean
 * of a red stripe and the black around it is a dull maroon, and this puts back
 * roughly what the averaging took, not more. Lightness is only floored, off
 * pure black, which is not so much a colour choice as somewhere for the blur to
 * find an edge. Neither touches the *proportions*, which is the whole point of
 * this backdrop: a sleeve that is mostly black stays mostly black.
 */
private fun Int.lifted(): Int {
    val hsl = FloatArray(3).also { ColorUtils.colorToHSL(this, it) }
    // Keep neutral/B&W sleeves pure grey; gently preserve natural cover vibrance.
    if (hsl[1] >= 0.06f) hsl[1] = hsl[1].coerceAtMost(0.84f)
    hsl[2] = hsl[2].coerceAtLeast(MESH_FLOOR)
    return ColorUtils.HSLToColor(hsl)
}

private const val MESH_FLOOR = 0.08f
