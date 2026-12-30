package com.music.ochord.ui.screens

import android.os.Build
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.*
import com.music.ochord.data.backup.await
import com.music.ochord.data.lyrics.LyricLine
import com.music.ochord.data.settings.AppSettings
import com.music.ochord.ui.player.Captions
import kotlinx.coroutines.*
import java.util.Locale

@Composable internal fun lyricCaptions(lines: List<LyricLine>): Captions {
    val translate by AppSettings.autoTranslateLyrics.collectAsStateWithLifecycle()
    val roman by AppSettings.autoRomanizeLyrics.collectAsStateWithLifecycle()
    val swap by AppSettings.swapTranslatedLyrics.collectAsStateWithLifecycle()
    val tag by AppSettings.lyricsTranslationLanguage.collectAsStateWithLifecycle()
    if (!translate && !roman) return Captions()
    val ai by Intelligence.settings.collectAsStateWithLifecycle()
    return key(lines, translate, roman, tag, ai) {
        var approved by remember { mutableStateOf(!ai.ask) }
        val captions by produceState(Captions(), approved) {
            val unique = lines.map { it.text }.filter { it.isNotBlank() }.distinct()
            if (roman && !(ai.enabled && ai.pronunciation)) {
                if (Build.VERSION.SDK_INT >= 29) {
                    val latin = withContext(Dispatchers.Default) {
                        runCatching {
                        val converter = android.icu.text.Transliterator.getInstance("Any-Latin")
                        unique.mapNotNull { text ->
                            converter.transliterate(text).takeUnless { it == text }?.let { text to it }
                        }.toMap()
                        }.getOrDefault(emptyMap())
                    }
                    value = Captions(pronunciation = latin)
                } else value = Captions(status = "Romanization requires Android 10 or newer.")
            }
            if (ai.enabled && unique.isNotEmpty() && (translate || (roman && ai.pronunciation))) {
                val target = tag.ifBlank { java.util.Locale.getDefault().toLanguageTag() }
                try {
                    var needsPermission = false
                    value = value.copy(status = "Checking saved translations…")
                    for (pronounce in listOf(false,true)) {
                        if (if (pronounce) !roman || !ai.pronunciation else !translate) continue
                        if (approved) value = value.copy(status = "Working with "+ai.provider.label+"…")
                        val output = Intelligence.captions(ai,unique,target,pronounce,approved)
                        if (output == null) needsPermission = true
                        else {
                            val map = unique.zip(output).toMap()
                            value = if (pronounce) value.copy(pronunciation=map) else value.copy(translation=map)
                        }
                    }
                    value = if (needsPermission) value.copy(
                        status = "Tap to send lyrics to "+ai.provider.label+" · API charges may apply",
                        approve = { approved = true }
                    ) else value.copy(status = ai.provider.label+" · "+ai.style)
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) {
                    value = value.copy(status = "AI unavailable · Hold either icon to check settings or select Standard")
                }
                return@produceState
            }
            if (!translate || unique.isEmpty()) return@produceState
            try {
                val target = TranslateLanguage.fromLanguageTag(tag.ifBlank { Locale.getDefault().language })
                if (target == null) {
                    value = value.copy(status = "Choose a supported translation language in Player settings.")
                    return@produceState
                }
                value = value.copy(status = "Detecting language…")
                val identifier = LanguageIdentification.getClient()
                val detected = try { identifier.identifyLanguage(unique.joinToString(" ").take(1000)).await() }
                    finally { identifier.close() }
                val source = TranslateLanguage.fromLanguageTag(detected)
                if (source == null || source == target) {
                    value = value.copy(status = if (source == null) "Couldn’t identify the language." else "Already in the selected language.")
                    return@produceState
                }
                val translator = Translation.getClient(TranslatorOptions.Builder()
                    .setSourceLanguage(source).setTargetLanguage(target).build())
                try {
                    value = value.copy(status = "Preparing translation · Wi-Fi needed for new models")
                    translator.downloadModelIfNeeded(DownloadConditions.Builder().requireWifi().build()).await()
                    val result = linkedMapOf<String, String>()
                    unique.forEachIndexed { index, text ->
                        currentCoroutineContext().ensureActive()
                        val line = translator.translate(text).await()
                        if (line.isNotBlank() && line != text) result[text] = line
                        if (index == 2 || index % 20 == 19) value = value.copy(translation = result.toMap(), status = "Translating…")
                    }
                    value = value.copy(translation = result, status = "Translated on device with Google")
                } finally { translator.close() }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { value = value.copy(status = "Translation unavailable · Check Wi-Fi or language settings.") }
        }
        captions.copy(swap = translate && swap)
    }
}
