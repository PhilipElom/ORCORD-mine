package com.music.ochord.data.canvas

import android.content.Context
import android.net.Uri
import com.music.ochord.data.Http
import com.music.ochord.data.model.Song
import com.music.ochord.data.settings.AppSettings
import java.io.File
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request

/** Independent of the evictable streaming cache. Store only complete clips. */
object OfflineMotion {
    private val lock = Mutex()
    val revision = kotlinx.coroutines.flow.MutableStateFlow(0)
    private lateinit var root: File
    private lateinit var prefs: android.content.SharedPreferences
    fun init(c: Context) {
        root = File(c.noBackupFilesDir, "offline-motion")
        prefs = c.getSharedPreferences("motionIndex", Context.MODE_PRIVATE)
    }
    fun lookup(id: String): CanvasArtwork? {
        if (!::prefs.isInitialized) return null
        val record = prefs.getString(id,null)?.split('|') ?: return null
        if (record.size != 3 || !record[0].matches(Regex("[a-f0-9-]{36}"))) return null
        val source = CanvasSource.entries.firstOrNull { it.name == record[1] } ?: return null
        if (source == CanvasSource.SPOTIFY && AppSettings.disableSpotifyCanvas.value) return null
        val file = File(File(root,record[0]),if(record[2]=="hls") "cover.m3u8" else "cover.mp4")
        if (!file.isFile) return null
        return CanvasArtwork(Uri.fromFile(file).toString(),source=source)
    }
    fun remove(id: String) {
        if (!::prefs.isInitialized) return
        synchronized(this) {
            val record = prefs.getString(id,null) ?: return
            prefs.edit().remove(id).apply()
            revision.value++
            val key = record.substringBefore('|')
            if (key.matches(Regex("[a-f0-9-]{36}")) && record !in prefs.all.values) File(root,key).deleteRecursively()
        }
    }
    suspend fun save(song: Song, track: Song) {
        if (!AppSettings.offlineMotion.value || !AppSettings.downloadsAllowedNow) return
        lock.withLock {
            if (lookup(song.videoId) != null || !AppSettings.downloadsAllowedNow) return
            val clip = CanvasRepository.canvasFor(track) ?: return
            for (url in listOfNotNull(clip.url,clip.fallbackUrl).distinct()) {
                if (!url.startsWith("https://")) continue
                val key = UUID.randomUUID().toString()
                val dir = File(root,key)
                var saved = false
                try {
                    check(dir.mkdirs() && dir.usableSpace > 96L * 1024 * 1024)
                    val type = withTimeout(60000) { store(url.toHttpUrl(),dir) }
                    synchronized(this) {
                        val editor = prefs.edit()
                        for (id in setOf(song.videoId, track.videoId)) {
                            if (id in com.music.ochord.download.Downloads.saved.value) {
                                editor.putString(id,"$key|${clip.source.name}|$type")
                                saved = true
                            }
                        }
                        editor.apply()
                        revision.value++
                    }
                    return
                } catch (e: Exception) {
                    currentCoroutineContext().ensureActive()
                } finally { if (!saved) dir.deleteRecursively() }
            }
        }
    }
    private suspend fun store(start: HttpUrl, dir: File): String {
        var remaining = 32L * 1024 * 1024
        suspend fun fetch(url: HttpUrl, file: File): HttpUrl {
            check(url.isHttps && AppSettings.downloadsAllowedNow && AppSettings.offlineMotion.value)
            return Http.client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                check(response.isSuccessful && response.request.url.isHttps)
                val input = response.body.byteStream()
                val bytes = ByteArray(32768)
                file.outputStream().use { out ->
                    while(true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(bytes)
                        if (count < 0) break
                        remaining -= count
                        check(remaining >= 0 && AppSettings.downloadsAllowedNow)
                        out.write(bytes,0,count)
                    }
                }
                check(file.length()>0)
                response.request.url
            }
        }
        return cacheClip(start, dir, ::fetch)
    }

    internal suspend fun cacheClip(start: HttpUrl, dir: File, fetch: suspend (HttpUrl, File) -> HttpUrl): String {
        val file = File(dir,"cover.mp4")
        var base = fetch(start,file)
        val head = file.inputStream().use { val header = ByteArray(12); java.io.DataInputStream(it).readFully(header); String(header, Charsets.ISO_8859_1) }
        if (head.contains("ftyp")) return "mp4"
        check(head.startsWith("#EXTM3U") && file.length()<524288)
        var lines = file.readLines()
        val variants = lines.mapIndexedNotNull { i,line ->
            if(!line.startsWith("#EXT-X-STREAM-INF:") || !line.contains("RESOLUTION=")) null
            else Regex("BANDWIDTH=([0-9]+)").find(line)?.groupValues?.get(1)?.toLongOrNull()?.let { it to lines[i+1] }
        }
        if(variants.isNotEmpty()) {
            base = fetch(requireNotNull(base.resolve(variants.minBy { it.first }.second)),file)
            check(file.length()<524288)
            lines = file.readLines()
        }
        check(lines.first().startsWith("#EXTM3U") && lines.contains("#EXT-X-ENDLIST"))
        val output = mutableListOf<String>()
        var n = 0
        for (line in lines) {
            check(n < 128)
            when {
                line.startsWith("#EXT-X-KEY") || line.startsWith("#EXT-X-BYTERANGE") -> error("Unsupported stream")
                line.startsWith("#EXT-X-MAP:") -> {
                    check(!line.contains("BYTERANGE"))
                    val init = line.substringAfter("URI=\"").substringBefore('"')
                    val name = "init${n++}.mp4"
                    fetch(requireNotNull(base.resolve(init)), File(dir,name))
                    output.add("#EXT-X-MAP:URI=\"$name\"")
                }
                line.contains("URI=") -> error("External reference")
                line.startsWith("#") || line.isBlank() -> output.add(line)
                else -> {
                    val name = "part${n++}." + if (line.substringBefore('?').endsWith(".ts")) "ts" else "m4s"
                    fetch(requireNotNull(base.resolve(line)),File(dir,name))
                    output.add(name)
                }
            }
        }
        check(n>0)
        File(dir,"cover.m3u8").writeText(output.joinToString("\n"))
        file.delete()
        return "hls"
    }
}
