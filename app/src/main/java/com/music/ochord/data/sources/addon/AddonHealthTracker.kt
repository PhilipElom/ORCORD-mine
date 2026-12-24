package com.music.ochord.data.sources.addon

import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight per-source EMA latency tracker and circuit-breaker cooldown so a
 * stalled or failing addon stops dragging every track resolution down.
 */
object AddonHealthTracker {

    private const val EMA_ALPHA = 0.35
    private const val FAILURE_THRESHOLD = 3
    private const val BASE_COOLDOWN_MS = 15_000L
    private const val MAX_COOLDOWN_MS = 60_000L

    data class Snapshot(
        val emaMs: Double,
        val consecutiveFailures: Int,
        val cooldownUntilMs: Long,
    )

    private val stats = ConcurrentHashMap<String, Snapshot>()
    private var clock: () -> Long = System::currentTimeMillis

    fun recordSuccess(configId: String, elapsedMs: Long) {
        if (configId.isBlank()) return
        val clamped = elapsedMs.coerceAtLeast(1L).toDouble()
        stats.compute(configId) { _, prev ->
            val nextEma = if (prev == null || prev.emaMs <= 0.0) {
                clamped
            } else {
                prev.emaMs * (1.0 - EMA_ALPHA) + clamped * EMA_ALPHA
            }
            Snapshot(emaMs = nextEma, consecutiveFailures = 0, cooldownUntilMs = 0L)
        }
    }

    fun recordFailure(configId: String, nowMs: Long = clock()) {
        if (configId.isBlank()) return
        stats.compute(configId) { _, prev ->
            val failures = (prev?.consecutiveFailures ?: 0) + 1
            val cooldown = if (failures >= FAILURE_THRESHOLD) {
                val step = (failures - FAILURE_THRESHOLD).coerceAtMost(2)
                nowMs + (BASE_COOLDOWN_MS shl step).coerceAtMost(MAX_COOLDOWN_MS)
            } else {
                prev?.cooldownUntilMs ?: 0L
            }
            Snapshot(emaMs = prev?.emaMs ?: 0.0, consecutiveFailures = failures, cooldownUntilMs = cooldown)
        }
    }

    fun isCoolingDown(configId: String, nowMs: Long = clock()): Boolean {
        val snap = stats[configId] ?: return false
        return snap.cooldownUntilMs > nowMs
    }

    fun remainingCooldownMs(configId: String, nowMs: Long = clock()): Long {
        val snap = stats[configId] ?: return 0L
        return (snap.cooldownUntilMs - nowMs).coerceAtLeast(0L)
    }

    fun emaMs(configId: String): Double = stats[configId]?.emaMs ?: 0.0

    fun reset(configId: String) {
        stats.remove(configId)
    }

    fun resetAll() {
        stats.clear()
    }

    internal fun setClockForTest(testClock: () -> Long) {
        clock = testClock
    }

    internal fun resetClockForTest() {
        clock = System::currentTimeMillis
    }
}
