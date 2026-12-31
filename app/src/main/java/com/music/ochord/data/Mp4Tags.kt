package com.music.ochord.data

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

/** Reads and rewrites the iTunes-style tags of an M4A file. Same keys as [Id3]. */
object Mp4Tags {
    private class Box(val type: String, val start: Int, val body: Int, val end: Int)

    private val NAMES = mapOf(
        "TIT2" to "©nam", "TPE1" to "©ART", "TALB" to "©alb", "TPE2" to "aART",
        "TCON" to "©gen", "YEAR" to "©day", "TRCK" to "trkn", "TPUB" to "----",
    )

    private fun int(b: ByteArray, at: Int) = ByteBuffer.wrap(b, at, 4).int
    private fun four(n: Int) = ByteBuffer.allocate(4).putInt(n).array()
    private fun latin(s: String) = s.toByteArray(Charsets.ISO_8859_1)

    private fun join(vararg parts: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        parts.forEach { out.write(it) }
        return out.toByteArray()
    }

    private fun box(type: String, vararg parts: ByteArray): ByteArray {
        val body = join(*parts)
        return join(four(body.size + 8), latin(type), body)
    }

    private fun boxes(b: ByteArray, from: Int, to: Int): List<Box> {
        val found = mutableListOf<Box>()
        var at = from
        while (at + 8 <= to) {
            var size = int(b, at).toLong() and 0xFFFFFFFFL
            var head = 8
            if (size == 1L) {
                size = ByteBuffer.wrap(b, at + 8, 8).long
                head = 16
            } else if (size == 0L) {
                size = (to - at).toLong()
            }
            require(size >= head && at + size <= to) { "This file is damaged" }
            found += Box(String(b, at + 4, 4, Charsets.ISO_8859_1), at, at + head, (at + size).toInt())
            at += size.toInt()
        }
        return found
    }

    private fun Box.raw(b: ByteArray) = b.copyOfRange(start, end)

    private fun items(file: ByteArray): List<Box> {
        var level = boxes(file, 0, file.size)
        for (name in listOf("moov", "udta", "meta", "ilst")) {
            val next = level.firstOrNull { it.type == name } ?: return emptyList()
            // meta carries four bytes of version and flags before its children.
            level = boxes(file, next.body + if (name == "meta") 4 else 0, next.end)
        }
        return level
    }

    private fun isLabel(file: ByteArray, item: Box) =
        item.type == "----" && boxes(file, item.body, item.end).any {
            it.type == "name" && String(file, it.body + 4, it.end - it.body - 4) == "LABEL"
        }

    fun read(file: ByteArray): Map<String, String> {
        val found = mutableMapOf<String, String>()
        for (item in items(file)) {
            val key = NAMES.entries.firstOrNull { it.value == item.type }?.key ?: continue
            if (key == "TPUB" && !isLabel(file, item)) continue
            val data = boxes(file, item.body, item.end).firstOrNull { it.type == "data" } ?: continue
            found[key] = if (key == "TRCK") {
                (((file[data.body + 10].toInt() and 0xFF) shl 8) or (file[data.body + 11].toInt() and 0xFF)).toString()
            } else {
                String(file, data.body + 8, data.end - data.body - 8, Charsets.UTF_8)
            }
        }
        return found
    }

    private fun item(key: String, text: String, old: ByteArray?): ByteArray {
        if (key == "TRCK") {
            val number = text.substringBefore('/').trim().toIntOrNull() ?: return old ?: ByteArray(0)
            // Keep the album's track total that was already there.
            val total = if (old != null && old.size >= 30) old.copyOfRange(28, 30) else ByteArray(2)
            val value = byteArrayOf(0, 0, (number shr 8).toByte(), number.toByte())
            return box("trkn", box("data", four(0), four(0), value, total, ByteArray(2)))
        }
        val data = box("data", four(1), four(0), text.toByteArray(Charsets.UTF_8))
        if (key != "TPUB") return box(NAMES.getValue(key), data)
        return box("----", box("mean", four(0), latin("com.apple.iTunes")), box("name", four(0), latin("LABEL")), data)
    }

    /** A copy of [file] with [values] set; a blank value removes the field. */
    fun write(file: ByteArray, values: Map<String, String>): ByteArray {
        val top = boxes(file, 0, file.size)
        require(top.none { it.type == "moof" }) { "This kind of M4A can’t be edited safely" }
        val moov = requireNotNull(top.firstOrNull { it.type == "moov" }) { "This file is damaged" }

        val kept = mutableListOf<ByteArray>()
        val replaced = mutableMapOf<String, ByteArray>()
        for (old in items(file)) {
            val key = NAMES.entries.firstOrNull { it.value == old.type }?.key
                ?.takeIf { it != "TPUB" || isLabel(file, old) }
                ?: if (old.type == "gnre") "TCON" else null
            if (key != null && key in values) replaced[key] = old.raw(file) else kept += old.raw(file)
        }
        for ((key, text) in values) {
            if (text.isNotBlank()) kept += item(key, text.trim(), replaced[key])
        }
        val ilst = box("ilst", *kept.toTypedArray())

        val moovBoxes = boxes(file, moov.body, moov.end)
        val udta = moovBoxes.firstOrNull { it.type == "udta" }
        val udtaBoxes = udta?.let { boxes(file, it.body, it.end) }.orEmpty()
        val meta = udtaBoxes.firstOrNull { it.type == "meta" }
        val metaBoxes = meta?.let { boxes(file, it.body + 4, it.end) }.orEmpty()
        val handler = metaBoxes.firstOrNull { it.type == "hdlr" }?.raw(file)
            ?: box("hdlr", ByteArray(8), latin("mdirappl"), ByteArray(9))
        val newMeta = box(
            "meta", four(0), handler, ilst,
            *metaBoxes.filter { it.type != "hdlr" && it.type != "ilst" }.map { it.raw(file) }.toTypedArray(),
        )
        val newUdta = box("udta", newMeta, *udtaBoxes.filter { it.type != "meta" }.map { it.raw(file) }.toTypedArray())
        val newMoov = box("moov", *moovBoxes.filter { it.type != "udta" }.map { it.raw(file) }.toTypedArray(), newUdta)

        // The sample tables hold file positions, so shift the ones that sit after moov.
        shift(newMoov, 8, newMoov.size, moov.end.toLong(), (newMoov.size - (moov.end - moov.start)).toLong())
        return join(file.copyOfRange(0, moov.start), newMoov, file.copyOfRange(moov.end, file.size))
    }

    private fun shift(b: ByteArray, from: Int, to: Int, after: Long, by: Long) {
        for (x in boxes(b, from, to)) {
            when (x.type) {
                "trak", "mdia", "minf", "stbl" -> shift(b, x.body, x.end, after, by)
                "stco", "co64" -> {
                    val wide = x.type == "co64"
                    val view = ByteBuffer.wrap(b)
                    for (i in 0 until int(b, x.body + 4)) {
                        val at = x.body + 8 + i * if (wide) 8 else 4
                        val old = if (wide) view.getLong(at) else int(b, at).toLong() and 0xFFFFFFFFL
                        if (old >= after) {
                            if (wide) view.putLong(at, old + by) else view.putInt(at, (old + by).toInt())
                        }
                    }
                }
            }
        }
    }
}
