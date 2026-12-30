package app.hidtouchpad.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureEngineTest {
    private fun engine() = GestureEngine(
        GestureEngine.Config(
            tapSlopPx = 20f,
            multiTapSlopPx = 24f,
            longPressMs = 400L,
            tapMaxMs = 500L,
        ),
    )

    private fun pointer(id: Int, x: Float, y: Float) = GestureEngine.Pointer(id, x, y)

    private fun event(
        action: GestureEngine.Action,
        time: Long,
        vararg pointers: GestureEngine.Pointer,
    ) = GestureEngine.TouchEvent(action, pointers.toList(), time)

    @Test
    fun oneFingerTapIsLeftClick() {
        val gesture = engine()
        gesture.onTouch(event(GestureEngine.Action.DOWN, 0, pointer(0, 10f, 10f)))
        val outputs = gesture.onTouch(event(GestureEngine.Action.UP, 80))
        assertEquals(listOf(GestureEngine.Output.LeftClick), outputs)
    }

    @Test
    fun oneFingerTapStillClicksWhenUpReportsTheLiftedFinger() {
        val gesture = engine()
        gesture.onTouch(event(GestureEngine.Action.DOWN, 0, pointer(0, 10f, 10f)))
        val outputs = gesture.onTouch(event(GestureEngine.Action.UP, 90, pointer(0, 11f, 10f)))
        assertEquals(listOf(GestureEngine.Output.LeftClick), outputs)
    }

    @Test
    fun smallJitterWithinTapSlopStillLeftClicks() {
        val gesture = engine()
        gesture.onTouch(event(GestureEngine.Action.DOWN, 0, pointer(0, 10f, 10f)))
        val move = gesture.onTouch(event(GestureEngine.Action.MOVE, 30, pointer(0, 18f, 14f)))
        val outputs = gesture.onTouch(event(GestureEngine.Action.UP, 80, pointer(0, 18f, 14f)))
        assertTrue(move.none { it is GestureEngine.Output.Move })
        assertEquals(listOf(GestureEngine.Output.LeftClick), outputs)
    }

    @Test
    fun quickTapClicksImmediatelyWithoutWaitingForDoubleTap() {
        val gesture = engine()
        gesture.onTouch(event(GestureEngine.Action.DOWN, 0, pointer(0, 10f, 10f)))
        val first = gesture.onTouch(event(GestureEngine.Action.UP, 70, pointer(0, 10f, 10f)))
        assertEquals(listOf(GestureEngine.Output.LeftClick), first)
    }

    @Test
    fun oneFingerMoveDoesNotClick() {
        val gesture = engine()
        gesture.onTouch(event(GestureEngine.Action.DOWN, 0, pointer(0, 10f, 10f)))
        val move = gesture.onTouch(event(GestureEngine.Action.MOVE, 20, pointer(0, 50f, 12f)))
        val up = gesture.onTouch(event(GestureEngine.Action.UP, 40))
        assertTrue(move.any { it is GestureEngine.Output.Move })
        assertTrue(up.isEmpty())
    }

    @Test
    fun twoFingerTapIsRightClick() {
        val gesture = engine()
        gesture.onTouch(event(GestureEngine.Action.DOWN, 0, pointer(0, 10f, 10f)))
        gesture.onTouch(event(GestureEngine.Action.POINTER_DOWN, 20, pointer(0, 10f, 10f), pointer(1, 40f, 12f)))
        gesture.onTouch(event(GestureEngine.Action.POINTER_UP, 70, pointer(0, 10f, 10f)))
        val outputs = gesture.onTouch(event(GestureEngine.Action.UP, 90))
        assertEquals(listOf(GestureEngine.Output.RightClick), outputs)
    }

    @Test
    fun threeFingerTapIsMiddleClick() {
        val gesture = engine()
        gesture.onTouch(event(GestureEngine.Action.DOWN, 0, pointer(0, 10f, 10f)))
        gesture.onTouch(
            event(
                GestureEngine.Action.POINTER_DOWN,
                15,
                pointer(0, 10f, 10f),
                pointer(1, 30f, 10f),
            ),
        )
        gesture.onTouch(
            event(
                GestureEngine.Action.POINTER_DOWN,
                25,
                pointer(0, 10f, 10f),
                pointer(1, 30f, 10f),
                pointer(2, 50f, 10f),
            ),
        )
        gesture.onTouch(
            event(
                GestureEngine.Action.POINTER_UP,
                60,
                pointer(0, 10f, 10f),
                pointer(1, 30f, 10f),
            ),
        )
        gesture.onTouch(event(GestureEngine.Action.POINTER_UP, 70, pointer(0, 10f, 10f)))
        val outputs = gesture.onTouch(event(GestureEngine.Action.UP, 80))
        assertEquals(listOf(GestureEngine.Output.MiddleClick), outputs)
    }

    @Test
    fun longPressEngagesDragLock() {
        val gesture = engine()
        gesture.onTouch(event(GestureEngine.Action.DOWN, 0, pointer(0, 10f, 10f)))
        val outputs = gesture.onTick(420)
        assertEquals(listOf(GestureEngine.Output.DragLockEngaged), outputs)
        assertTrue(gesture.isDragLocked)
        val up = gesture.onTouch(event(GestureEngine.Action.UP, 500))
        assertTrue(up.isEmpty())
        assertTrue(gesture.isDragLocked)
    }

    @Test
    fun tapReleasesDragLock() {
        val gesture = engine()
        gesture.onTouch(event(GestureEngine.Action.DOWN, 0, pointer(0, 10f, 10f)))
        gesture.onTick(420)
        gesture.onTouch(event(GestureEngine.Action.UP, 500))
        gesture.onTouch(event(GestureEngine.Action.DOWN, 600, pointer(0, 12f, 12f)))
        val outputs = gesture.onTouch(event(GestureEngine.Action.UP, 680))
        assertEquals(listOf(GestureEngine.Output.DragLockReleased), outputs)
        assertFalse(gesture.isDragLocked)
    }

    @Test
    fun twoFingerVerticalMoveScrolls() {
        val gesture = engine()
        gesture.onTouch(event(GestureEngine.Action.DOWN, 0, pointer(0, 20f, 80f)))
        gesture.onTouch(event(GestureEngine.Action.POINTER_DOWN, 10, pointer(0, 20f, 80f), pointer(1, 50f, 82f)))
        val outputs = gesture.onTouch(
            event(GestureEngine.Action.MOVE, 40, pointer(0, 20f, 40f), pointer(1, 50f, 42f)),
        )
        assertTrue(outputs.any { it is GestureEngine.Output.Scroll && it.dy != 0f && it.dx == 0f })
    }

    @Test
    fun twoFingerHorizontalMovePans() {
        val gesture = engine()
        gesture.onTouch(event(GestureEngine.Action.DOWN, 0, pointer(0, 20f, 80f)))
        gesture.onTouch(event(GestureEngine.Action.POINTER_DOWN, 10, pointer(0, 20f, 80f), pointer(1, 50f, 82f)))
        val outputs = gesture.onTouch(
            event(GestureEngine.Action.MOVE, 40, pointer(0, 70f, 80f), pointer(1, 100f, 82f)),
        )
        assertTrue(outputs.any { it is GestureEngine.Output.Scroll && it.dx != 0f && it.dy == 0f })
    }

    @Test
    fun doubleTapProducesTwoLeftClicks() {
        val gesture = engine()
        gesture.onTouch(event(GestureEngine.Action.DOWN, 0, pointer(0, 10f, 10f)))
        val first = gesture.onTouch(event(GestureEngine.Action.UP, 70))
        gesture.onTouch(event(GestureEngine.Action.DOWN, 160, pointer(0, 11f, 10f)))
        val second = gesture.onTouch(event(GestureEngine.Action.UP, 220))
        assertEquals(listOf(GestureEngine.Output.LeftClick), first)
        assertEquals(listOf(GestureEngine.Output.LeftClick), second)
    }
}
