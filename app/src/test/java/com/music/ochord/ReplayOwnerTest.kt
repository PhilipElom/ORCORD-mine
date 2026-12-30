package com.music.ochord

import com.music.ochord.data.stats.replayOwner
import org.junit.Assert.*
import org.junit.Test

class ReplayOwnerTest {
    @Test fun reinstallWithAnotherSession() {
        assertEquals(replayOwner(" Listener@Example.com ","old"), replayOwner("listener@example.com","new"))
    }
    @Test fun accountsHaveSeparateKeys() {
        assertNotEquals(replayOwner("one@example.com","a"), replayOwner("two@example.com","a"))
        assertNotEquals(replayOwner(null,"a"), replayOwner(null,"b"))
        assertNotEquals(replayOwner(null,"a"), replayOwner(null,null))
    }
    @Test fun signedOutIsLocal() {
        assertEquals("", replayOwner(null,null))
    }
}