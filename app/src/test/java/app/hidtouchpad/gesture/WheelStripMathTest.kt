package app.hidtouchpad.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class WheelStripMathTest {
    @Test
    fun fasterDragTravelsFartherThanSlowDrag() {
        val slow = WheelStripMath.accelerate(8f, 40L)
        val fast = WheelStripMath.accelerate(8f, 8L)
        assertTrue(abs(fast) > abs(slow))
    }

    @Test
    fun zeroDragProducesNoScroll() {
        assertEquals(0f, WheelStripMath.accelerate(0f, 16L))
    }
}
