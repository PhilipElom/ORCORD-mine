package com.music.ochord.ui.performance

import android.os.Handler
import android.os.HandlerThread
import android.view.FrameMetrics
import android.view.Window
import kotlinx.coroutines.flow.MutableStateFlow

/** Aggregate only timings. No traces or screen content leave the device. */
internal class FrameWatch(private val surface: String = "Pages") {
    private var worker: HandlerThread? = null
    private var listener: Window.OnFrameMetricsAvailableListener? = null
    fun start(window: Window) {
        if (worker != null) return
        val thread = HandlerThread("OCHORD-frame-monitor", android.os.Process.THREAD_PRIORITY_BACKGROUND)
        thread.start()
        worker = thread
        var samples = 0
        var slow = 0
        var healthy = 0
        val fallbackBudget = (1_000_000_000.0 / (window.decorView.display?.refreshRate ?: 60f).coerceAtLeast(30f)).toLong()
        val callback = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
            val ns = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
            if (android.os.Build.VERSION.SDK_INT >= 29 && android.os.Trace.isEnabled()) {
                android.os.Trace.setCounter("OCHORD " + surface + " frame us", ns / 1000)
            }
            if (ns > 0L && metrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 0L) {
                samples++
                val deadline = if (android.os.Build.VERSION.SDK_INT >= 31) metrics.getMetric(FrameMetrics.DEADLINE) else -1L
                if (ns > (if (deadline > 0L) deadline else fallbackBudget)) slow++
                if (samples == 120) {
                    if (slow >= 18) {
                        struggling.value = true
                        healthy = 0
                    } else if (slow <= 4) {
                        if (++healthy >= 3) struggling.value = false
                    } else healthy = 0
                    samples = 0
                    slow = 0
                }
            }
        }
        listener = callback
        window.addOnFrameMetricsAvailableListener(callback, Handler(thread.looper))
    }
    fun stop(window: Window) {
        listener?.let { window.removeOnFrameMetricsAvailableListener(it) }
        worker?.quitSafely()
        worker = null
        listener = null
    }
    companion object {
        val struggling = MutableStateFlow(false)
    }
}
