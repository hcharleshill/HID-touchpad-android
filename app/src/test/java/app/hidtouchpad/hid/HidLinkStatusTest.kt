package app.hidtouchpad.hid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HidLinkStatusTest {
    @Test
    fun greenRequiresRegisteredAndHostConnected() {
        assertEquals(
            HidController.Status.CONNECTED,
            HidLinkStatus.displayStatus(registered = true, hostConnected = true, hostConnecting = false),
        )
        assertEquals(
            HidController.Status.CONNECTING,
            HidLinkStatus.displayStatus(registered = false, hostConnected = true, hostConnecting = false),
        )
        assertFalse(HidLinkStatus.canSendReports(registered = false, hostConnected = true))
        assertTrue(HidLinkStatus.canSendReports(registered = true, hostConnected = true))
    }
}
