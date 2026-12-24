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

/** What the phone's main player stands on, below the artwork. */
enum class PlayerTheme {
    /** Original seam-anchored artwork mesh, smooth bilinear blending. */
    DEFAULT,

    /** Original four soft drifting colour blobs behind the player. */
    LEGACY,

    /** Original gently blurred cover across the whole screen. */
    SIMPLE,

    /** Apple Music–style multi-angle smooth dynamic gradient adapting to the cover. */
    APPLE_DYNAMIC,

    /** Clean vertical gradient from the cover's dominant colour into a deeper shade. */
    DOMINANT_WASH,

    /** Deep dark backdrop subtly tinted by the cover's overall/dominant colour. */
    DARK_ADAPTIVE,

    /** Soft, airy light-toned plain gradient from the cover's lighter hue. */
    LIGHT_ADAPTIVE,

    /** Angled diagonal two-tone blend from primary dominant to secondary colour. */
    DUAL_ANGLE,
}

/** The surface that was last open inside the expanded player. */
enum class LastPlayerScreen {
    MAIN,
    LYRICS,
    QUEUE,
}
