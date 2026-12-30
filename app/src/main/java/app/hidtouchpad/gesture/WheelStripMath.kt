package app.hidtouchpad.gesture

import kotlin.math.abs

/**
 * Converts drag distance on the on-screen scroll strip into HID wheel ticks.
 * Faster drags travel farther so a short flick still moves the page.
 */
object WheelStripMath {
    fun accelerate(dyPx: Float, dtMs: Long): Float {
        if (dyPx == 0f) return 0f
        val dt = dtMs.coerceAtLeast(1L).toFloat()
        val speed = abs(dyPx) / dt
        val gain = (1f + 0.14f * speed).coerceAtMost(3.5f)
        return dyPx * gain
    }
}
