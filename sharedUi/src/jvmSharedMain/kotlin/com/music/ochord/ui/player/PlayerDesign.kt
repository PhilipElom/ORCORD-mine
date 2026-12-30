package com.music.ochord.ui.player

import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

val LocalPlayerPanel = staticCompositionLocalOf<@Composable (androidx.compose.ui.unit.Dp, androidx.compose.ui.graphics.Color) -> Modifier> {
    { radius, fill -> Modifier.then(Modifier.background(fill, androidx.compose.foundation.shape.RoundedCornerShape(radius))) }
}

data class PlayerDesign(
    val orbitActive: Boolean = false,
    val adjustableSplit: Boolean = false,
    val captions: (@Composable (List<com.music.ochord.data.lyrics.LyricLine>) -> Captions)? = null,
    val translation: LyricTranslation? = null,
    val hinge: Pair<Int,Int>? = null,
)

data class LyricTranslation(
    val enabled: Boolean,
    val pronounce: Boolean = false,
    val setPronounce: (Boolean) -> Unit = {},
    val onOptions: (() -> Unit)? = null,
    val setEnabled: (Boolean) -> Unit,
) {
    constructor(enabled: Boolean, pronounce: Boolean, pronunciation: (Boolean) -> Unit, translate: (Boolean) -> Unit) :
        this(enabled, pronounce, pronunciation, null, translate)
}

data class Captions(
    val translation: Map<String, String> = emptyMap(),
    val pronunciation: Map<String, String> = emptyMap(),
    val swap: Boolean = false, val status: String? = null,
    val approve: (() -> Unit)? = null
) {
    fun below(text: String): String? = listOfNotNull(
        if (swap && text in translation) text else translation[text], pronunciation[text]
    ).distinct().joinToString("\n").ifEmpty { null }
}
