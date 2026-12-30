package app.hidtouchpad.hid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatusHoldTest {
    @Test
    fun holdsEachStatusForAtLeastOnePointFiveSeconds() {
        val hold = StatusHold()
        val first = StatusHold.Frame(HidController.Status.DISCONNECTED, "proxy")
        val second = StatusHold.Frame(HidController.Status.DISCONNECTED, "rejected")
        assertEquals(first, hold.submit(0L, first))
        assertEquals(first, hold.submit(400L, second))
        assertEquals(first, hold.flush(1_499L))
        assertEquals(second, hold.flush(1_500L))
    }

    @Test
    fun coalescesToTheLatestPendingState() {
        val hold = StatusHold()
        val first = StatusHold.Frame(HidController.Status.DISCONNECTED, "proxy")
        val middle = StatusHold.Frame(HidController.Status.CONNECTING, "register")
        val latest = StatusHold.Frame(HidController.Status.CONNECTED, null)
        hold.submit(0L, first)
        hold.submit(200L, middle)
        hold.submit(800L, latest)
        assertEquals(latest, hold.flush(1_500L))
    }

    @Test
    fun noPendingStateDoesNotWait() {
        val hold = StatusHold()
        hold.submit(0L, StatusHold.Frame(HidController.Status.CONNECTED, null))
        assertEquals(0L, hold.millisUntilFlush(100L))
        assertNull(hold.flush(100L)?.error)
    }
}
