package com.music.ochord

import android.graphics.*
import com.music.ochord.ui.components.hasStudioStamp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.music.ochord.ui.components.CoverStyles
import com.music.ochord.ui.components.renderCover
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CoverRenderTest {
    @Test fun legacyStampIsRecognizedAfterJpegCompression() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = renderCover(context, "Vinyl", Color.RED, emptyList())
        val file = java.io.File.createTempFile("legacy", ".jpg", context.cacheDir)
        try {
            fun save() = file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 94, it) }
            save()
            assertFalse(hasStudioStamp(file.path))
            Canvas(bitmap).drawText("OCHORD", 52f, 562f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.DEFAULT_BOLD
                color = Color.WHITE
                textSize = 24f
                letterSpacing = .18f
            })
            save()
            assertTrue(hasStudioStamp(file.path))
        } finally {
            bitmap.recycle()
            file.delete()
        }
    }

    @Test fun allGeneratedCoversAreDistinct() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val hashes = mutableSetOf<Int>()
        val pixels = IntArray(768 * 768)
        for (style in CoverStyles.records + CoverStyles.originals.drop(2)) {
            val colors = if (style in CoverStyles.records) CoverStyles.colors.values else listOf(0)
            for (color in colors) {
                val bitmap = renderCover(context, style, color, emptyList())
                bitmap.getPixels(pixels, 0, 768, 0, 0, 768, 768)
                bitmap.recycle()
                assertTrue("Duplicate $style $color", hashes.add(pixels.contentHashCode()))
            }
        }
        assertEquals(98, hashes.size)
    }
}
