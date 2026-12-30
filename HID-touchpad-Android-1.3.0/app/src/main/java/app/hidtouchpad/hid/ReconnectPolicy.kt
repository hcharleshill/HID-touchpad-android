package app.hidtouchpad.hid

/**
 * Exponential backoff for HID reconnect attempts. Caps so a sleeping laptop
 * is retried regularly without hammering the Bluetooth stack.
 */
class ReconnectPolicy(
    private val initialDelayMs: Long = 500L,
    private val maxDelayMs: Long = 15_000L,
) {
    var attempt: Int = 0
        private set

    fun reset() {
        attempt = 0
    }

    fun nextDelayMs(): Long {
        val shift = attempt.coerceAtMost(8)
        val delay = (initialDelayMs shl shift).coerceAtMost(maxDelayMs)
        attempt++
        return delay
    }
}
