package app.hidtouchpad.gesture

import kotlin.math.hypot
import kotlin.math.roundToInt

object PointerMath {
    /**
     * Apply pointer acceleration. Slow motion stays precise; faster swipes
     * travel farther. [sensitivity] is a user setting, typically 0.4–3.0.
     */
    fun accelerate(dx: Float, dy: Float, sensitivity: Float): Pair<Float, Float> {
        val distance = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (distance == 0f) return 0f to 0f
        val gain = sensitivity.coerceIn(0.2f, 4f) * (1f + 0.04f * distance)
        return dx * gain to dy * gain
    }

    fun splitRelative(dx: Int, dy: Int, limit: Int = 127): List<Pair<Int, Int>> {
        if (dx == 0 && dy == 0) return emptyList()
        val steps = ArrayList<Pair<Int, Int>>()
        var remainX = dx
        var remainY = dy
        while (remainX != 0 || remainY != 0) {
            val stepX = remainX.coerceIn(-limit, limit)
            val stepY = remainY.coerceIn(-limit, limit)
            steps += stepX to stepY
            remainX -= stepX
            remainY -= stepY
        }
        return steps
    }

    fun clampHid(value: Int, limit: Int = 127): Int = value.coerceIn(-limit, limit)
}

class MotionQuantizer {
    private var remainderX = 0f
    private var remainderY = 0f

    fun reset() {
        remainderX = 0f
        remainderY = 0f
    }

    fun quantize(dx: Float, dy: Float): Pair<Int, Int> {
        remainderX += dx
        remainderY += dy
        val ix = remainderX.roundToInt()
        val iy = remainderY.roundToInt()
        remainderX -= ix
        remainderY -= iy
        return ix to iy
    }
}

class ScrollAccumulator(
    private val pixelsPerTick: Float,
) {
    private var remainder = 0f

    fun reset() {
        remainder = 0f
    }

    fun add(deltaPx: Float): Int {
        remainder += deltaPx
        val ticks = (remainder / pixelsPerTick).toInt()
        remainder -= ticks * pixelsPerTick
        return ticks
    }
}
