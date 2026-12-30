package com.music.ochord.data.canvas

import java.time.LocalDate
import java.util.Locale
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal enum class AlbumQuality { LOSSLESS, HI_RES }

internal data class AlbumEdition(
    val genre: String? = null,
    val year: String? = null,
    val date: LocalDate? = null,
    val rights: String? = null,
    val code: String? = null,
    val quality: AlbumQuality? = null,
)

private fun JsonObject.text(key: String) =
    (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty)

private fun JsonObject.strings(key: String) = (this[key] as? JsonArray).orEmpty().mapNotNull {
    (it as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty)
}

private val editionSuffix = Regex("""\s+[-–]\s+(single|ep)$""", RegexOption.IGNORE_CASE)
private val separators = Regex("""\s*(?:,|&|\s+and\s+)\s*""", RegexOption.IGNORE_CASE)
private fun titleKey(value: String) = value.trim().replace(editionSuffix, "").lowercase(Locale.ROOT)
private fun artistKey(value: String) = value.lowercase(Locale.ROOT).split(separators).map { it.trim() }.sorted()

// Artwork search allows fuzzy matches. Printed credits and product codes must refer
// to a single matching release, including edition, year and number of tracks.
internal fun matchEdition(
    records: List<JsonObject>, title: String, artist: String, year: String?, count: Int,
    explicit: Boolean? = null,
): JsonObject? {
    if (title.isBlank() || artist.isBlank() || count <= 0) return null
    val name = titleKey(title)
    val credit = artistKey(artist)
    val matches = records.filter { record ->
        val attr = record["attributes"] as? JsonObject ?: return@filter false
        titleKey(attr.text("name").orEmpty()) == name &&
            artistKey(attr.text("artistName").orEmpty()) == credit &&
            attr.text("trackCount")?.toIntOrNull() == count &&
            (year == null || attr.text("releaseDate")?.take(4) == year)
    }
    if (explicit == null) return matches.singleOrNull()
    val rating = if (explicit) "explicit" else "clean"
    val rated = matches.filter { (it["attributes"] as? JsonObject)?.text("contentRating") == rating }
    if (rated.isNotEmpty()) return rated.singleOrNull()
    return matches.singleOrNull()?.takeIf { (it["attributes"] as? JsonObject)?.text("contentRating") == null }
}

// The public album search can still provide a date, genre and label without a catalogue record.
// Reuse the same identity checks and never infer lossless audio or a barcode from the title.
internal fun searchEdition(
    records: List<JsonObject>, title: String, artist: String, year: String?, count: Int, explicit: Boolean?,
): AlbumEdition? {
    val albums = records.mapNotNull { item ->
        if (item.text("collectionType") != "Album") return@mapNotNull null
        val attributes = buildMap<String, kotlinx.serialization.json.JsonElement> {
            item["collectionName"]?.let { put("name", it) }
            item["artistName"]?.let { put("artistName", it) }
            item["trackCount"]?.let { put("trackCount", it) }
            item.text("releaseDate")?.let { put("releaseDate", JsonPrimitive(it.take(10))) }
            item.text("primaryGenreName")?.let { put("genreNames", JsonArray(listOf(JsonPrimitive(it)))) }
            item["copyright"]?.let { put("copyright", it) }
            when (item.text("collectionExplicitness")) {
                "explicit" -> put("contentRating", JsonPrimitive("explicit"))
                "cleaned" -> put("contentRating", JsonPrimitive("clean"))
                else -> Unit
            }
        }
        JsonObject(mapOf("attributes" to JsonObject(attributes)))
    }
    return matchEdition(albums, title, artist, year, count, explicit)?.edition()
}

internal fun JsonObject.edition(): AlbumEdition {
    val attr = this["attributes"] as? JsonObject ?: return AlbumEdition()
    val traits = attr.strings("audioTraits")
    val release = attr.text("releaseDate")
    return AlbumEdition(
        genre = attr.strings("genreNames").firstOrNull { !it.equals("Music", true) },
        year = release?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) },
        date = release?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        rights = attr.text("copyright") ?: attr.text("recordLabel"),
        code = attr.text("upc"),
        quality = when {
            "hi-res-lossless" in traits -> AlbumQuality.HI_RES
            "lossless" in traits -> AlbumQuality.LOSSLESS
            else -> null
        },
    )
}
