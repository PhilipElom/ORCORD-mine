package com.music.ochord

import android.graphics.Rect
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.music.ochord.data.model.Song
import com.music.ochord.download.DownloadSession
import com.music.ochord.ui.components.DownloadingQueueSheet
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QueueControlsTest {
    @Test fun bulkActionsShareARowWhenRunningAndPaused() {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val id = "local-queue-layout-fixture"
        fun find(node: AccessibilityNodeInfo?, text: String): AccessibilityNodeInfo? {
            if (node == null) return null
            if (node.text?.toString() == text && node.isVisibleToUser) return node
            for (i in 0 until node.childCount) {
                find(node.getChild(i), text)?.let { return it }
            }
            return null
        }
        fun bounds(label: String): Rect {
            val deadline = SystemClock.elapsedRealtime() + 30000
            while (SystemClock.elapsedRealtime() < deadline) {
                val root = automation.rootInActiveWindow
                val button = find(root, label)
                if (button != null) {
                    var node: AccessibilityNodeInfo = button
                    while (!node.isClickable) node = node.parent ?: break
                    return Rect().also { node.getBoundsInScreen(it) }
                }
                SystemClock.sleep(150)
            }
            error("Missing action: $label")
        }
        fun checkRow(action: String) {
            val first = bounds(action)
            val second = bounds("Cancel All")
            assertEquals(first.centerY(), second.centerY())
            assertTrue(kotlin.math.abs(first.width() - second.width()) <= 1)
            assertFalse(Rect.intersects(first, second))
        }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            try {
                scenario.onActivity { activity ->
                    DownloadSession.queued(Song(videoId = id, title = "Queue preview", artist = "Test", thumbnailUrl = null))
                    activity.setContent { MaterialTheme { DownloadingQueueSheet(onDismiss = {}) } }
                }
                bounds("Pause All")
                SystemClock.sleep(800)
                checkRow("Pause All")
                DownloadSession.paused(id)
                checkRow("Resume All")
            } finally {
                DownloadSession.forget(id)
            }
        }
    }
}
