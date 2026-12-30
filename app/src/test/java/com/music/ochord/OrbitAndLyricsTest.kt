package com.music.ochord

import com.music.ochord.playback.audio.*
import com.music.ochord.ui.screens.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class OrbitAndLyricsTest {
    private fun tone(frames: Int=12000,channels: Int=2) = AudioBlock(channels,frames).apply {
        reset(frames)
        for(i in samples.indices) samples[i]=.3f*sin((i/channels)*.08f)
    }

    @Test fun defaultAndRoutePolicy() {
        val defaults=OrbitSettings()
        assertEquals(OrbitPreset.SOFT,defaults.preset)
        assertFalse(defaults.allowed(true,false))
        val on=defaults.copy(enabled=true)
        assertTrue(on.allowed(true,false))
        assertFalse(on.allowed(false,false))
        assertTrue(on.copy(headphonesOnly=false).allowed(false,false))
        assertFalse(on.copy(headphonesOnly=false).allowed(true,true))
        for(choice in OrbitPreset.entries) assertTrue(on.select(choice).enabled)
    }

    @Test fun bypassAndFade() {
        val effect=OrbitProcessor()
        val config=OrbitSettings(enabled=true)
        effect.configure(48000,2)
        val dry=tone()
        val block=tone()
        assertFalse(effect.process(block,config,false))
        assertArrayEquals(dry.samples,block.samples,0f)
        assertTrue(effect.process(block,config,true))
        assertTrue(abs(block.samples[2]-dry.samples[2])<.0001f)
        assertFalse(dry.samples.contentEquals(block.samples))
        val end=tone()
        effect.process(end,config,false)
        assertTrue(end.samples.takeLast(1000)==dry.samples.takeLast(1000))
        assertFalse(effect.process(end,config,false))
        for(channels in listOf(1,6)) {
            effect.configure(48000,channels)
            val input=tone(64,channels)
            assertFalse(effect.process(input,config,true))
            assertArrayEquals(tone(64,channels).samples,input.samples,0f)
        }
    }

    @Test fun oppositeDirectionsMirrorStereo() {
        fun render(direction: OrbitDirection): FloatArray {
            val effect=OrbitProcessor()
            effect.configure(8000,2)
            val block=tone(6400)
            effect.process(block,OrbitSettings(enabled=true,speed=OrbitSpeed.CUSTOM,seconds=3f,
                intensity=100,direction=direction,reverb=0),true)
            return block.samples
        }
        val a=render(OrbitDirection.CLOCKWISE)
        val b=render(OrbitDirection.ANTICLOCKWISE)
        assertTrue(abs(a.last()-a[a.lastIndex-1])>.001f)
        for(i in a.indices step 2) assertEquals(a[i],b[i+1],.00001f)
    }

    @Test fun presetsAndRoomStayStable() {
        val effect=OrbitProcessor()
        for(rate in listOf(8000,44100,48000,192000)) {
            effect.configure(rate,2)
            for(preset in OrbitPreset.entries) {
                val block=tone()
                effect.process(block,OrbitSettings(enabled=true).select(preset).copy(reverb=100),true)
                assertTrue(block.samples.all { it.isFinite() && abs(it)<2f })
            }
            effect.flush()
            val silence=tone().apply { samples.fill(0f) }
            effect.process(silence,OrbitSettings(enabled=true),true)
            assertTrue(silence.samples.all { it==0f })
        }
    }

    @Test fun responseOrderAndValidation() {
        assertEquals(listOf("one","two"),matchCaptions(2,listOf(1 to "two",0 to "one")))
        for(rows in listOf(listOf(0 to "a"),listOf(0 to "a",0 to "b"),listOf(1 to "a",2 to "b"),
            listOf(0 to "a",1 to " "))) assertTrue(runCatching { matchCaptions(2,rows) }.isFailure)
    }

    @Test fun mockProviderResponse() {
        fun response(content: String): String {
            val text = kotlinx.serialization.json.JsonPrimitive(content).toString()
            return """{"choices":[{"message":{"content":$text}}]}"""
        }
        val reply = response("""{"lines":[{"id":1,"text":"Dos"},{"id":0,"text":"Uno"}]}""")
        assertEquals(listOf("Uno","Dos"),parseTranslationResponse(reply,2))
        for (bad in listOf("No result", """{"lines":[{"id":0,"text":null}]}""",
            """{"lines":[{"id":0,"text":"a"},{"id":0,"text":"b"}]}"""))
            assertTrue(runCatching { parseTranslationResponse(response(bad),1) }.isFailure)
    }

    @Test fun privateDefaultsAndHttps() {
        assertFalse(AiOptions().enabled)
        assertTrue(AiOptions().ask)
        for(provider in AiProvider.entries.dropLast(1))
            assertTrue(AiOptions(provider=provider).endpoint().startsWith("https://"))
        for(url in listOf("http://example.org","https://user@example.org","https://example.org?key=abc"))
            assertTrue(runCatching { AiOptions(provider=AiProvider.CUSTOM,custom=url).endpoint() }.isFailure)
    }
}
