package app.hidtouchpad.gesture

import kotlin.math.abs
import kotlin.math.hypot

/**
 * Pure Kotlin multi-touch interpreter for the laptop touchpad.
 *
 * Feed it pointer snapshots; it emits cursor, click, drag-lock, and scroll
 * events. Android view code is intentionally kept out so the rules can be
 * unit-tested on the JVM.
 */
class GestureEngine(
    private val config: Config = Config(),
) {
    data class Config(
        val tapSlopPx: Float = 40f,
        val multiTapSlopPx: Float = 48f,
        val longPressMs: Long = 450L,
        val tapMaxMs: Long = 500L,
    )

    data class Pointer(val id: Int, val x: Float, val y: Float)

    enum class Action { DOWN, POINTER_DOWN, MOVE, POINTER_UP, UP, CANCEL }

    data class TouchEvent(
        val action: Action,
        val pointers: List<Pointer>,
        val timeMs: Long,
    )

    sealed interface Output {
        data class Move(val dx: Float, val dy: Float) : Output
        data object LeftClick : Output
        data object RightClick : Output
        data object MiddleClick : Output
        data object DragLockEngaged : Output
        data object DragLockReleased : Output
        data class Scroll(val dx: Float, val dy: Float) : Output
    }

    var isDragLocked: Boolean = false
        private set

    private var active = false
    private var downTime = 0L
    private var maxPointers = 0
    private var moved = false
    private var scrolling = false
    private var longPressFired = false
    private var startX = 0f
    private var startY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var totalDx = 0f
    private var totalDy = 0f
    private var scrollAxis: Axis? = null

    private enum class Axis { VERTICAL, HORIZONTAL }

    fun onTouch(event: TouchEvent): List<Output> = when (event.action) {
        Action.DOWN, Action.POINTER_DOWN -> onDown(event)
        Action.MOVE -> onMove(event)
        // Android ACTION_UP still reports the lifted finger. Treat UP as a
        // complete release so a one-finger tap can emit LeftClick immediately.
        Action.UP -> onUp(event.copy(pointers = emptyList()))
        Action.POINTER_UP -> onUp(event)
        Action.CANCEL -> onCancel()
    }

    fun onTick(timeMs: Long): List<Output> {
        if (!active || moved || scrolling || longPressFired) return emptyList()
        if (maxPointers != 1) return emptyList()
        if (timeMs - downTime < config.longPressMs) return emptyList()
        return fireLongPress()
    }

    fun releaseDragLock(): List<Output> {
        if (!isDragLocked) return emptyList()
        isDragLocked = false
        return listOf(Output.DragLockReleased)
    }

    private fun onDown(event: TouchEvent): List<Output> {
        val (cx, cy) = centroid(event.pointers)
        if (!active || event.action == Action.DOWN) {
            active = true
            downTime = event.timeMs
            maxPointers = event.pointers.size.coerceAtLeast(1)
            moved = false
            scrolling = false
            longPressFired = false
            scrollAxis = null
            totalDx = 0f
            totalDy = 0f
            startX = cx
            startY = cy
        } else {
            maxPointers = maxOf(maxPointers, event.pointers.size)
            startX = cx
            startY = cy
            totalDx = 0f
            totalDy = 0f
            scrollAxis = null
        }
        lastX = cx
        lastY = cy
        return emptyList()
    }

    private fun onMove(event: TouchEvent): List<Output> {
        if (!active || event.pointers.isEmpty()) return emptyList()
        maxPointers = maxOf(maxPointers, event.pointers.size)
        val (cx, cy) = centroid(event.pointers)
        val dx = cx - lastX
        val dy = cy - lastY
        lastX = cx
        lastY = cy
        totalDx += dx
        totalDy += dy
        val distFromStart = hypot((cx - startX).toDouble(), (cy - startY).toDouble()).toFloat()

        val multi = event.pointers.size >= 2 || maxPointers >= 2
        if (multi) {
            if (!scrolling && distFromStart > config.multiTapSlopPx) {
                scrolling = true
                moved = true
            }
            if (!scrolling) return emptyList()
            if (scrollAxis == null && hypot(totalDx.toDouble(), totalDy.toDouble()) > config.multiTapSlopPx) {
                scrollAxis = if (abs(totalDy) >= abs(totalDx)) Axis.VERTICAL else Axis.HORIZONTAL
            }
            val outDx = if (scrollAxis == Axis.VERTICAL) 0f else dx
            val outDy = if (scrollAxis == Axis.HORIZONTAL) 0f else dy
            return if (outDx != 0f || outDy != 0f) listOf(Output.Scroll(outDx, outDy)) else emptyList()
        }

        if (!moved && distFromStart > config.tapSlopPx) {
            moved = true
        }
        if (moved || isDragLocked) {
            return if (dx != 0f || dy != 0f) listOf(Output.Move(dx, dy)) else emptyList()
        }
        return onTick(event.timeMs)
    }

    private fun onUp(event: TouchEvent): List<Output> {
        if (!active) return emptyList()
        if (event.pointers.isNotEmpty()) {
            val (cx, cy) = centroid(event.pointers)
            lastX = cx
            lastY = cy
            startX = cx
            startY = cy
            maxPointers = maxOf(maxPointers, event.pointers.size + 1)
            return emptyList()
        }

        val duration = event.timeMs - downTime
        val outputs = ArrayList<Output>(2)
        active = false

        if (scrolling || moved) {
            return outputs
        }

        if (longPressFired || duration >= config.longPressMs) {
            if (!longPressFired) {
                outputs += fireLongPress()
            }
            return outputs
        }

        if (duration > config.tapMaxMs) {
            return outputs
        }
        // A completed tap is a click now. Double-tap is two taps, with no wait.

        if (isDragLocked) {
            isDragLocked = false
            outputs += Output.DragLockReleased
            return outputs
        }

        when {
            maxPointers >= 3 -> outputs += Output.MiddleClick
            maxPointers == 2 -> outputs += Output.RightClick
            else -> outputs += Output.LeftClick
        }
        return outputs
    }

    private fun onCancel(): List<Output> {
        active = false
        scrolling = false
        moved = false
        longPressFired = false
        return emptyList()
    }

    private fun fireLongPress(): List<Output> {
        longPressFired = true
        return if (isDragLocked) {
            isDragLocked = false
            listOf(Output.DragLockReleased)
        } else {
            isDragLocked = true
            listOf(Output.DragLockEngaged)
        }
    }

    private fun centroid(pointers: List<Pointer>): Pair<Float, Float> {
        if (pointers.isEmpty()) return lastX to lastY
        var sx = 0f
        var sy = 0f
        for (pointer in pointers) {
            sx += pointer.x
            sy += pointer.y
        }
        val n = pointers.size.toFloat()
        return sx / n to sy / n
    }
}
