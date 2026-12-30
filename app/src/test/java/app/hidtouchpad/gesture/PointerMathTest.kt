package app.hidtouchpad.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PointerMathTest {
    @Test
    fun fasterMotionTravelsFartherThanSlowMotion() {
        val (slowX, _) = PointerMath.accelerate(2f, 0f, 1f)
        val (fastX, _) = PointerMath.accelerate(20f, 0f, 1f)
        assertTrue(abs(fastX) > abs(slowX) * 5)
    }

    @Test
    fun splitRelativeBreaksLargeDeltasIntoHidSteps() {
        val steps = PointerMath.splitRelative(200, -150)
        assertEquals(200, steps.sumOf { it.first })
        assertEquals(-150, steps.sumOf { it.second })
        assertTrue(steps.all { it.first in -127..127 && it.second in -127..127 })
    }

    @Test
    fun quantizerKeepsSubpixelRemainders() {
        val quantizer = MotionQuantizer()
        val first = quantizer.quantize(0.6f, 0f)
        val second = quantizer.quantize(0.6f, 0f)
        val third = quantizer.quantize(0.6f, 0f)
        assertEquals(1, first.first)
        assertEquals(0, second.first)
        assertEquals(1, third.first)
    }
}
