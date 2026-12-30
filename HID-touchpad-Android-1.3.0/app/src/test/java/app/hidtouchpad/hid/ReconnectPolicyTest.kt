package app.hidtouchpad.hid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReconnectPolicyTest {
    @Test
    fun delaysGrowThenCap() {
        val policy = ReconnectPolicy(initialDelayMs = 500, maxDelayMs = 4_000)
        assertEquals(500, policy.nextDelayMs())
        assertEquals(1_000, policy.nextDelayMs())
        assertEquals(2_000, policy.nextDelayMs())
        assertEquals(4_000, policy.nextDelayMs())
        assertEquals(4_000, policy.nextDelayMs())
    }

    @Test
    fun resetRestartsBackoff() {
        val policy = ReconnectPolicy()
        policy.nextDelayMs()
        policy.nextDelayMs()
        policy.reset()
        assertEquals(0, policy.attempt)
        assertTrue(policy.nextDelayMs() <= 500)
    }
}
