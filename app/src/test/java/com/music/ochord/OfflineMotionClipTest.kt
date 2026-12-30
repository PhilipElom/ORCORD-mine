package com.music.ochord

import com.music.ochord.data.canvas.OfflineMotion
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OfflineMotionClipTest {
    @get:Rule val tmp = TemporaryFolder()
    private fun cache(body: String, parts: Map<String,String> = emptyMap()) = runBlocking {
        OfflineMotion.cacheClip("https://fixture.invalid/clip".toHttpUrl(), tmp.root) { url, out ->
            out.writeText(if (url.encodedPath == "/clip") body else parts.getValue(url.encodedPath))
            url
        }
    }
    @Test fun mp4() {
        assertEquals("mp4", cache("0000ftypisom"))
        assertEquals("0000ftypisom", tmp.root.resolve("cover.mp4").readText())
    }
    @Test fun finiteStream() {
        val variant = "#EXTM3U\n#EXT-X-MAP:URI=\"init.mp4\"\n#EXTINF:3,\npart.m4s?token=abc\n#EXT-X-ENDLIST"
        assertEquals("hls", cache("#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=123,RESOLUTION=12x12\nv/index",
            mapOf("/v/index" to variant, "/v/init.mp4" to "start", "/v/part.m4s" to "clip")))
        val local = tmp.root.resolve("cover.m3u8").readText()
        assertFalse(local.contains("token"))
        assertTrue(local.contains("init0.mp4"))
        assertEquals("clip", tmp.root.resolve("part1.m4s").readText())
        assertFalse(tmp.root.resolve("cover.mp4").exists())
    }
    @Test fun rejectLive() { assertTrue(runCatching { cache("#EXTM3U\n#EXTINF:3,\na.ts") }.exceptionOrNull() is IllegalStateException) }
    @Test fun rejectEncrypted() { assertTrue(runCatching { cache("#EXTM3U\n#EXT-X-KEY:METHOD=AES-128\na.ts\n#EXT-X-ENDLIST") }.exceptionOrNull() is IllegalStateException) }
}