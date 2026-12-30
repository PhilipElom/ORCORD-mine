package com.music.ochord

import com.music.ochord.data.copyCover
import com.music.ochord.data.deleteUnusedCover
import java.io.ByteArrayOutputStream
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PlaylistCoverFileTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun cleanupSkipsLibraryFilesAndSharedCovers() {
        val dir = temp.newFolder("covers")
        val cover = File(dir, "art.jpg").apply { writeText("art") }
        val library = temp.newFile("library.jpg")
        assertFalse(deleteUnusedCover(dir, File(dir, "../library.jpg"), emptyList()))
        assertTrue(library.isFile)
        assertFalse(deleteUnusedCover(dir, cover, listOf(File(dir, "./art.jpg").path)))
        assertTrue(cover.isFile)
        assertTrue(deleteUnusedCover(dir, cover, emptyList()))
        assertFalse(cover.exists())
    }

    @Test fun boundedCopyAcceptsExactLimitAndRejectsOversizeOrEmptyCovers() {
        val bytes = ByteArray(9000) { it.toByte() }
        val result = ByteArrayOutputStream()
        copyCover(bytes.inputStream(), result, bytes.size)
        assertArrayEquals(bytes, result.toByteArray())
        for (bad in listOf(bytes, byteArrayOf())) {
            val rejected = ByteArrayOutputStream()
            assertTrue(runCatching { copyCover(bad.inputStream(), rejected, 8999) }.exceptionOrNull() is IllegalArgumentException)
            assertTrue(rejected.size() < 9000)
        }
    }
}
