package app.hidtouchpad.hid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HidRegistrationPolicyTest {
    @Test
    fun retryDelayGrowsThenCaps() {
        assertEquals(400L, HidRegistrationPolicy.nextDelayMs(1))
        assertEquals(800L, HidRegistrationPolicy.nextDelayMs(2))
        assertEquals(1_600L, HidRegistrationPolicy.nextDelayMs(3))
        assertEquals(8_000L, HidRegistrationPolicy.nextDelayMs(8))
    }

    @Test
    fun refusedRegistrationNamesRegisterAppFalse() {
        assertEquals("REGISTRATION_REFUSED", HidFailure.REGISTRATION_REFUSED.code)
        assertTrue(HidFailure.REGISTRATION_REFUSED.message.contains("registerApp returned false"))
    }

    @Test
    fun permissionAndProxyFailuresHaveSpecificMessages() {
        assertTrue(HidFailure.PERMISSION_MISSING.message.contains("Bluetooth permission missing"))
        assertTrue(HidFailure.PROXY_UNAVAILABLE.message.contains("HID Device profile is unavailable"))
        assertTrue(HidFailure.PROXY_NOT_CONNECTED.message.contains("not connected yet"))
        assertTrue(!HidRegistrationPolicy.shouldClearStaleRegistration(0))
        assertTrue(HidRegistrationPolicy.shouldClearStaleRegistration(1))
        assertTrue(HidRegistrationPolicy.shouldShowRefusedHelp(1))
    }

    @Test
    fun registrationStopsAfterFiveRejects() {
        assertTrue(!HidRegistrationPolicy.shouldStop(4))
        assertTrue(HidRegistrationPolicy.shouldStop(5))
        assertEquals("REGISTRATION_STOPPED", HidFailure.REGISTRATION_STOPPED.code)
        assertTrue(HidFailure.REGISTRATION_STOPPED.message.contains("restart the phone"))
    }
}
