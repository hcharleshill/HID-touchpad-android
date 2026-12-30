package app.hidtouchpad.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AltTabCycleTest {
    @Test
    fun firstTapPressesAltAndTabTogetherThenKeepsAltHeld() {
        val cycle = AltTabCycle()
        val reports = cycle.onTap(1_000L)
        assertEquals(2, reports.size)
        assertEquals(KeyMapper.MOD_LEFT_ALT, reports[0].modifiers)
        assertEquals(KeyMapper.KEY_TAB, reports[0].usage)
        assertEquals(KeyMapper.MOD_LEFT_ALT, reports[1].modifiers)
        assertEquals(0, reports[1].usage)
        assertTrue(cycle.holdingAlt)
        assertEquals(2_000L, cycle.releaseAtMs)
    }

    @Test
    fun laterTapBeforeTimeoutCyclesAgainAndExtendsTheHold() {
        val cycle = AltTabCycle()
        cycle.onTap(1_000L)
        val reports = cycle.onTap(1_400L)
        assertEquals(KeyMapper.MOD_LEFT_ALT, reports[0].modifiers)
        assertEquals(KeyMapper.KEY_TAB, reports[0].usage)
        assertTrue(cycle.holdingAlt)
        assertEquals(2_400L, cycle.releaseAtMs)
        assertTrue(cycle.onIdle(2_399L).isEmpty())
    }

    @Test
    fun altReleasesAfterOneSecondWithNoTaps() {
        val cycle = AltTabCycle()
        cycle.onTap(5_000L)
        val released = cycle.onIdle(6_000L)
        assertEquals(1, released.size)
        assertEquals(0, released[0].modifiers)
        assertEquals(0, released[0].usage)
        assertFalse(cycle.holdingAlt)
    }

    @Test
    fun cancelReleasesAltImmediately() {
        val cycle = AltTabCycle()
        cycle.onTap(10L)
        val released = cycle.cancel()
        assertEquals(0, released.single().modifiers)
        assertFalse(cycle.holdingAlt)
        assertTrue(cycle.cancel().isEmpty())
    }
}
