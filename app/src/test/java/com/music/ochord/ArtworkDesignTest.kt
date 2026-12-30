package com.music.ochord

import com.music.ochord.ui.screens.ArtOption
import org.junit.Assert.*
import org.junit.Test

class ArtworkDesignTest {
    @Test fun historyIsIndependentOfRetiredPageOptions() {
        assertEquals(setOf("Artist", "Saver", "Tablet"),
            ArtOption.entries.map { it.name }.toSet())
    }
}
