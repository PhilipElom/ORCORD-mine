package com.music.ochord.data.backup

import org.junit.Assert.*
import org.junit.Test

class DriveProfileTest {
    private val link = DriveBackup.Settings(account = "backup@example.org")

    @Test fun legacyConnectionsStayScoped() {
        assertTrue(link.matchesProfile("BACKUP@example.org"))
        assertFalse(link.matchesProfile(""))
        assertFalse(link.matchesProfile("other@example.org"))
        assertFalse(DriveBackup.Settings().matchesProfile(""))
    }

    @Test fun localOnlyProfileIsDistinctFromSignedInProfiles() {
        val bound = link.copy(replayProfile = "")
        assertTrue(bound.matchesProfile(""))
        assertFalse(bound.matchesProfile("backup@example.org"))
        assertFalse(bound.matchesProfile("id:123"))
    }

    @Test fun selectedDriveIsIndependentOfListeningIdentity() {
        for (owner in listOf("id:123", "listener@example.org")) {
            val bound = link.copy(replayProfile = owner)
            assertTrue(bound.matchesProfile(owner))
            assertFalse(bound.matchesProfile(""))
            assertFalse(bound.matchesProfile("id:456"))
            assertFalse(bound.copy(account = null).matchesProfile(owner))
        }
    }
}
