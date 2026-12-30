package com.music.ochord.data.settings

/**
 * Stream bitrate ceiling on the YouTube fallback path — MEDIUM, HIGH and
 * LOSSLESS all mean "whatever the best available Opus format is" there; what
 * actually tells them apart is which other sources are allowed to answer
 * *before* YouTube gets asked. That part is [permits], and the rungs read:
 *
 * - [LOSSLESS] — the user's own addons and JioSaavn both asked.
 * - [HIGH] — the addons skipped, JioSaavn asked.
 * - [MEDIUM] and [LOW] — both skipped; YouTube's own Opus ladder is all there
 *   is, capped at [maxKbps].
 *
 * [hourly] is what the ceiling costs in data over an hour of listening, which
 * is the only part of this a user actually cares about on a metered plan.
 */
enum class AudioQuality(
    val maxKbps: Int,
    val label: String,
    val detail: String,
    val hourly: String,
) {
    LOW(64, "Low", "~64 kbps · smallest download", "29 MB/hr"),
    MEDIUM(Int.MAX_VALUE, "Medium", "Best available · ~171 kbps Opus", "77 MB/hr"),
    HIGH(Int.MAX_VALUE, "High", "JioSaavn up to 320kbps, YouTube fallback", "144 MB/hr"),
    LOSSLESS(Int.MAX_VALUE, "Lossless", "Your addons + JioSaavn, CD quality where available", "300+ MB/hr"),
    HI_RES_LOSSLESS(Int.MAX_VALUE, "Hi-Res Lossless", "Up to 24-bit/192 kHz FLAC when available online or downloaded", "600+ MB/hr"),
    ;
}

/** Mini player cover artwork shape style. */
enum class MiniPlayerArtStyle(val label: String) {
    ROUNDED("Rounded"),
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    SHARP("Square"),
    SOFT_PILL("Capsule"),
}

/**
 * The 10 player backdrop themes:
 * - 3 kept from OCHORD v2.0: Cinematic, Powerful, Spectrum.
 * - 7 pulled from OCHORD v1.1: Artwork Mesh, Ambient Blobs, Blurred Cover,
 *   Apple Dynamic, Dominant Wash, Light Adaptive, Vibrant Vivid.
 */
enum class PlayerTheme(
    val title: String,
    val detail: String,
    val light: Float,
    val chroma: Float,
    val depth: Float,
    val blend: Float,
    val tilt: Float? = null,
) {
    DEFAULT("Artwork Mesh", "Classic smooth seam-anchored mesh from the cover art", .55f, 1f, .33f, .45f),
    LEGACY("Ambient Blobs", "Classic four soft drifting colour blobs behind the player", .55f, 1f, .33f, .45f),
    SIMPLE("Blurred Cover", "Classic blurred cover art with a clean dark scrim", .55f, 1f, .33f, .45f),
    APPLE_DYNAMIC("Apple Dynamic", "Clean multi-angle dynamic colour gradient matching the cover", .55f, 1f, .33f, .45f),
    DOMINANT_WASH("Dominant Wash", "Smooth plain-colour gradient from the cover's dominant colour", .55f, 1f, .33f, .45f),
    LIGHT_ADAPTIVE("Light Adaptive", "Soft luminous gradient adapted from the cover's lighter tones", .79f, .68f, .40f, .25f),
    VIBRANT_VIVID("Vibrant Vivid", "Richer, brighter smooth gradient keeping natural colour balance", .58f, 1.27f, .37f, .15f),
    CINEMA_VIGNETTE("Cinematic", "Wide tonal range fading into shadow", .50f, 1.12f, .13f, .70f),
    RADIAL_SPOTLIGHT("Powerful", "Strong contrast and rich midtones", .46f, 1.32f, .19f, .18f),
    SPECTRUM("Spectrum", "The most colourful parts against quieter shades", .71f, 2.1f, .32f, .6f, 0.31f);

    companion object {
        fun restore(name: String?) = entries.firstOrNull { it.name == name } ?: when (name) {
            "SOFT_TRI_TONE", "SKY", "DAWN" -> LIGHT_ADAPTIVE
            "DUAL_CORNER_GLOW", "TOP_BLOOM", "BOTTOM_BLOOM", "WARM_SUNSET" -> RADIAL_SPOTLIGHT
            "DARK_ADAPTIVE", "MONO", "COOL_DEEP_FADE" -> CINEMA_VIGNETTE
            "AURORA", "PRISM", "FLARE", "SUNBURST", "BLOOM", "HALO", "TIDE", "HORIZON_SPLIT" -> SPECTRUM
            else -> APPLE_DYNAMIC
        }
    }
}

/** The surface that was last open inside the expanded player. */
enum class LastPlayerScreen {
    MAIN,
    LYRICS,
    QUEUE,
}
