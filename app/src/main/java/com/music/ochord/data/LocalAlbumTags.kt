@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.music.ochord.data

import android.content.Context
import android.media.MediaMetadataRetriever
import androidx.core.net.toUri
import androidx.media3.common.Metadata
import androidx.media3.extractor.DefaultExtractorInput
import androidx.media3.extractor.FlacMetadataReader
import androidx.media3.extractor.metadata.id3.Id3Decoder
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.extractor.metadata.vorbis.VorbisComment
import com.music.ochord.data.canvas.AlbumEdition
import java.io.InputStream
import java.time.LocalDate
import java.util.Locale

private const val TAG_LIMIT = 2 * 1024 * 1024

/** Only inspect the first track's bounded metadata header. No remote lookups for device albums. */
internal fun localAlbumTags(context: Context, source: String): AlbumEdition {
    val uri = source.toUri()
    if (uri.scheme !in setOf("content", "file")) return AlbumEdition()
    val fields = mutableMapOf<String, String>()
    runCatching {
        val tag = context.contentResolver.openInputStream(uri)?.use(::embeddedMetadata) ?: return@runCatching
        for (i in 0 until tag.length()) {
            val (key, value) = when (val frame = tag[i]) {
                is VorbisComment -> frame.key to frame.value
                is TextInformationFrame -> {
                    val name = when (frame.id) {
                        "TXXX" -> frame.description
                        "TCOP" -> "COPYRIGHT"
                        "TPUB" -> "LABEL"
                        "TDRC", "TDRL" -> "DATE"
                        else -> null
                    } ?: continue
                    name to (frame.values.firstOrNull() ?: continue)
                }
                else -> continue
            }
            if (value.isNotBlank()) fields[key.uppercase(Locale.ROOT)] = value.trim().take(2048)
        }
    }
    // Android fills in the common fields for other containers and tags with large artwork.
    val reader = MediaMetadataRetriever()
    try {
        reader.setDataSource(context, uri)
        fun field(name: String, key: Int) {
            if (name !in fields) reader.extractMetadata(key)?.takeIf(String::isNotBlank)?.let { fields[name] = it }
        }
        field("DATE", MediaMetadataRetriever.METADATA_KEY_DATE)
        field("YEAR", MediaMetadataRetriever.METADATA_KEY_YEAR)
        field("GENRE", MediaMetadataRetriever.METADATA_KEY_GENRE)
    } catch (_: Exception) {
        // A decoder may not support the container even when we have valid credits.
    } finally {
        reader.release()
    }
    val release = fields["RELEASEDATE"] ?: fields["DATE"] ?: fields["YEAR"]
    val date = release?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
    return AlbumEdition(
        date = date,
        year = release?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) },
        genre = fields["GENRE"],
        rights = fields["COPYRIGHT"] ?: fields["LABEL"] ?: fields["PUBLISHER"],
        code = fields["BARCODE"] ?: fields["UPC"] ?: fields["EAN"],
    )
}

private fun embeddedMetadata(stream: InputStream): Metadata? {
    val input = DefaultExtractorInput({ buffer, offset, size -> stream.read(buffer, offset, size) }, 0, -1)
    val header = ByteArray(10)
    input.peekFully(header, 0, header.size)
    input.resetPeekPosition()
    if (String(header, 0, 3, Charsets.US_ASCII) == "ID3") {
        var length = 0
        for (i in 6..9) {
            if (header[i] < 0) return null
            length = (length shl 7) or header[i].toInt()
        }
        if (length !in 1..TAG_LIMIT) return null
        val bytes = ByteArray(length + header.size)
        input.readFully(bytes, 0, bytes.size)
        return Id3Decoder(Id3Decoder.NO_ARTWORK_PREDICATE).decode(bytes, bytes.size)
    }
    if (String(header, 0, 4, Charsets.US_ASCII) != "fLaC") return null
    FlacMetadataReader.readStreamMarker(input)
    val holder = FlacMetadataReader.FlacStreamMetadataHolder(null)
    repeat(32) {
        input.peekFully(header, 0, 4)
        input.resetPeekPosition()
        val kind = header[0].toInt() and 127
        val length = (1..3).fold(0) { n, i -> (n shl 8) or (header[i].toInt() and 255) }
        if (input.position + length + 4 > TAG_LIMIT) return null
        if (kind == 0 || kind == 4) {
            FlacMetadataReader.readMetadataBlock(input, holder, false)
            if (kind == 4) return holder.flacStreamMetadata?.getMetadataCopyWithAppendedEntriesFrom(null)
        } else {
            input.skipFully(length + 4)
        }
        if (header[0] < 0) return null
    }
    return null
}
