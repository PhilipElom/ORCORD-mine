package com.music.ochord.ui.player

internal fun playerTextSize(text: String) = when {
    text.length > 32 -> 16
    text.length > 23 -> 17
    text.length > 16 -> 19
    else -> 20
}

private val feature = Regex("""(?i)^(.+?) +[(](?:feat[.]?|ft[.]?) +([^()]+)[)]$""")
internal fun playerCredits(title: String, artist: String, enabled: Boolean): Pair<String,String> {
    if (!enabled) return title to artist
    val match = feature.matchEntire(title) ?: return title to artist
    val guest = match.groupValues[2].trim()
    if (guest.isBlank() || artist.isBlank()) return title to artist
    return match.groupValues[1] to if (artist.contains(guest,true)) artist else "$artist · $guest"
}
