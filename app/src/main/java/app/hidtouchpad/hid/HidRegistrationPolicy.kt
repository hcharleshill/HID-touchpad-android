package app.hidtouchpad.hid

/**
 * Retry rules for BluetoothHidDevice.registerApp. The platform allows one
 * registered HID app at a time and returns false when the command is refused.
 */
object HidRegistrationPolicy {
    const val STALE_CLEAR_DELAY_MS = 300L
    const val REGISTER_TIMEOUT_MS = 4_000L

    fun shouldClearStaleRegistration(attempt: Int): Boolean = attempt >= 0

    fun shouldShowRefusedHelp(failedAttempts: Int): Boolean = failedAttempts >= 1

    fun nextDelayMs(failedAttempts: Int): Long {
        val shift = (failedAttempts - 1).coerceIn(0, 5)
        return (400L shl shift).coerceAtMost(8_000L)
    }
}
