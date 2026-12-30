package com.music.ochord

import org.junit.Assert.*
import org.junit.Test

class NavigationAndDesignTest {
    @Test fun everyNavigationCombinationRespectsLimit() {
        for (mask in 0..31) {
            fun enabled(i: Int) = mask and (1 shl i) != 0
            val ids = visibleNavigation(listOf(5,4,2,1,0,3), enabled(0),enabled(1),enabled(2),enabled(3),enabled(4))
            assertTrue(ids.size in 1..5)
            assertEquals(ids.distinct(),ids)
            assertTrue(3 in ids)
            assertEquals(enabled(4) && mask and 15 != 15, 5 in ids)
            if (5 in ids) assertEquals(5,ids.first())
        }
    }
    @Test fun defaultTabsRemainUnchangedAndBadPreferencesRecover() {
        assertEquals(listOf(0,1,2,3,4),visibleNavigation(emptyList(),true,true,true,true,false))
        assertEquals(listOf(4,0,1,2,3),visibleNavigation(listOf(-1,4,4,11),true,true,true,true,true))
    }
    @Test fun settingsHighlightFollowsVisibleDestination() {
        val order = listOf(0, 1, 3, 5, 4)
        assertEquals(3, navigationIndex(order, 0, true))
        assertEquals(0, navigationIndex(order, 0, false))
        assertEquals(0, navigationIndex(order.reversed().drop(1), 3, true))
        assertEquals(2, navigationIndex(order - 5, 3, true))
    }
}
