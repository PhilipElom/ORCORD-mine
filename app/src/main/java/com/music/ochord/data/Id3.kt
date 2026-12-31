package com.music.ochord.data

import java.io.ByteArrayOutputStream

/** Reads and rewrites the ID3v2.3/2.4 text tags at the start of an MP3. */
object Id3 {
    private class Frame(val id: String, val flags: ByteArray, val body: ByteArray)
    private class Tag(val version: Int, val frames: List<Frame>, val audioStart: Int)

    private fun number(b: ByteArray, at: Int, bits: Int): Int =
        (0 until 4).fold(0) { n, i -> (n shl bits) or (b[at + i].toInt() and 0xFF) }

    private fun bytes(n: Int, bits: Int) =
        ByteArray(4) { ((n shr (bits * (3 - it))) and ((1 shl bits) - 1)).toByte() }

    private fun parse(file: ByteArray): Tag {
        if (file.size < 10 || String(file, 0, 3, Charsets.ISO_8859_1) != "ID3") return Tag(3, emptyList(), 0)
        val version = file[3].toInt()
        val flags = file[5].toInt()
        require(version == 3 || version == 4) { "This file uses an old tag format that can’t be edited safely" }
        require(flags and 0x80 == 0) { "This file’s tag encoding can’t be edited safely" }
        val end = 10 + number(file, 6, 7)
        require(end <= file.size) { "This file’s tag is damaged" }
        var at = 10
        if (flags and 0x40 != 0) at += if (version == 4) number(file, at, 7) else number(file, at, 8) + 4
        val frames = mutableListOf<Frame>()
        while (at + 10 <= end && file[at] != 0.toByte()) {
            val size = number(file, at + 4, if (version == 4) 7 else 8)
            require(size >= 0 && at + 10 + size <= end) { "This file’s tag is damaged" }
            frames += Frame(
                String(file, at, 4, Charsets.ISO_8859_1),
                file.copyOfRange(at + 8, at + 10),
                file.copyOfRange(at + 10, at + 10 + size),
            )
            at += 10 + size
        }
        return Tag(version, frames, end + if (flags and 0x10 != 0) 10 else 0)
    }

    private fun yearId(version: Int) = if (version == 4) "TDRC" else "TYER"

    /** Frame ids used as keys by [read] and [write]; "YEAR" stands for either version's year. */
    fun read(file: ByteArray): Map<String, String> {
        val tag = parse(file)
        return tag.frames.filter { it.id.startsWith("T") && it.body.isNotEmpty() }.associate { frame ->
            val charset = when (frame.body[0].toInt()) {
                1 -> Charsets.UTF_16
                2 -> Charsets.UTF_16BE
                3 -> Charsets.UTF_8
                else -> Charsets.ISO_8859_1
            }
            val key = if (frame.id == yearId(tag.version)) "YEAR" else frame.id
            key to String(frame.body, 1, frame.body.size - 1, charset).trimEnd('\u0000')
        }
    }

    /** A copy of [file] with [values] set; a blank value removes the field. Other frames are kept. */
    fun write(file: ByteArray, values: Map<String, String>): ByteArray {
        val tag = parse(file)
        val changed = values.mapKeys { if (it.key == "YEAR") yearId(tag.version) else it.key }
        val frames = tag.frames.filter { it.id !in changed } + changed.filterValues { it.isNotBlank() }.map { (id, text) ->
            Frame(id, ByteArray(2), byteArrayOf(1) + text.trim().toByteArray(Charsets.UTF_16))
        }
        val body = ByteArrayOutputStream()
        for (f in frames) {
            body.write(f.id.toByteArray(Charsets.ISO_8859_1))
            body.write(bytes(f.body.size, if (tag.version == 4) 7 else 8))
            body.write(f.flags)
            body.write(f.body)
        }
        body.write(ByteArray(1024)) // room for later edits
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), tag.version.toByte(), 0, 0))
        out.write(bytes(body.size(), 7))
        body.writeTo(out)
        out.write(file, tag.audioStart, file.size - tag.audioStart)
        return out.toByteArray()
    }
}
