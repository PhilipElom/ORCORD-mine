package com.music.ochord.ui.components

internal object CoverStyles {
    val originals = listOf("Single", "Collage", "Sunset", "Midnight", "Dawn")
    val records = listOf("Vinyl", "Tint", "Split", "Orbit", "Sleeve")
    val colors = linkedMapOf(
        "Coral" to 0xFFFF635E, "Blush" to 0xFFFFACBB, "Cherry" to 0xFFDE1745,
        "Tangerine" to 0xFFFF892E, "Honey" to 0xFFFFBE32, "Lemon" to 0xFFFFEE65,
        "Pear" to 0xFFC1F846, "Mint" to 0xFF87E7C1, "Forest" to 0xFF19A479,
        "Lagoon" to 0xFF18BBC6, "Ice" to 0xFFA3E6FF, "Sky" to 0xFF49AAFF,
        "Cobalt" to 0xFF3961ED, "Iris" to 0xFF8057E8, "Lilac" to 0xFFC5A8FF,
        "Orchid" to 0xFFE652DE, "Rose" to 0xFFFF407B, "Silver" to 0xFFBCC5D2,
        "Ivory" to 0xFFFFF5DE,
    ).mapValues { it.value.toInt() }
}
