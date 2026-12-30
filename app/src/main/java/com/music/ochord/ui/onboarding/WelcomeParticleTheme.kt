package com.music.ochord.ui.onboarding

import androidx.compose.ui.graphics.Color

internal enum class WelcomeParticlePreset(
    val bgCenter: Color, val bgEdge: Color, val particles: IntArray,
    val labelCore: IntArray, val centerDisc: IntArray,
    val ctaTint: Color, val ctaEnd: Color, val ctaBorder: Color,
    val petals: Int, val lines: List<String>, val tagline: String,
) {
    CRIMSON_RESONANCE(Color(0xFF780A20).copy(.34f), Color.Black,
        rgb("FFFFFF FFC2CC FA2D48 E11D48 9F1239"), rgb("FDE8EC E11D48 881337"), rgb("6F122A 2A0712 D81B43"),
        Color(0xFFFA2D48).copy(.88f), Color(0xFFB91C3C).copy(.92f), Color(0xFFFFC2CC).copy(.48f),
        6, listOf("Pure sound.", "Crafted for you."), "lossless listening, refined in glass."),
    MOLTEN_SILVER(Color(0xFF788296).copy(.22f), Color.Black,
        rgb("FFFFFF E2E8F0 CBD5E1 94A3B8 64748B"), rgb("FFFFFF CBD5E1 475569"), rgb("2A3240 0E1117 94A3B8"),
        Color.White.copy(.22f), Color(0xFF94A3B8).copy(.16f), Color.White.copy(.48f),
        8, listOf("Your music,", "stripped to light."), "quiet precision for every record."),
    ADAPTIVE_SAPPHIRE(Color(0xFF1D4ED8).copy(.34f), Color(0xFF040A18),
        rgb("FFFFFF BAE6FD 60A5FA 2563EB 1D4ED8"), rgb("E0F2FE 60A5FA 1E40AF"), rgb("1A3F7A 08152B 3B82F6"),
        Color(0xFF3B82F6).copy(.78f), Color(0xFF1D4ED8).copy(.88f), Color(0xFFBAE6FD).copy(.48f),
        5, listOf("Every beat", "shapes the room."), "adaptive soundscapes built for your phone."),
    BURNISHED_AMBER(Color(0xFFB45309).copy(.28f), Color.Black,
        rgb("FFFBEB FDE68A F59E0B D97706 92400E"), rgb("FEF3C7 F59E0B 92400E"), rgb("6B3309 261205 D97706"),
        Color(0xFFF59E0B).copy(.90f), Color(0xFFB45309).copy(.92f), Color(0xFFFDE68A).copy(.52f),
        6, listOf("Your music should", "look as good as", "it sounds."), "a beautiful home for the music you love.")
}

private fun rgb(values: String) = values.split(' ').map { it.toInt(16) or -0x1000000 }.toIntArray()
internal val welcomePreset = WelcomeParticlePreset.CRIMSON_RESONANCE
