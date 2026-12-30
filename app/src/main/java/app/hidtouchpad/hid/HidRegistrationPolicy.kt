package app.hidtouchpad.hid

/**
 * Retry rules for BluetoothHidDevice.registerApp. The platform allows one
 * registered HID app at a time and returns false when the command is refused.
 */
object HidRegistrationPolicy {
    const val STALE_CLEAR_DELAY_MS = 400L
    const val UNREGISTER_WAIT_MS = 1_200L
    const val REGISTER_TIMEOUT_MS = 4_000L
    const val MAX_REGISTER_ATTEMPTS = 5

    fun shouldStop(failedAttempts: Int): Boolean = failedAttempts >= MAX_REGISTER_ATTEMPTS

    /**
     * After a reject, clear this process's leftover HID registration before
     * trying again. The platform rejects a second registerApp while any UID
     * still holds the slot, including this app if unregister never ran.
     */
    fun shouldClearStaleRegistration(failedAttempts: Int): Boolean =
        failedAttempts in 1 until MAX_REGISTER_ATTEMPTS

    fun shouldShowRefusedHelp(failedAttempts: Int): Boolean = failedAttempts >= 1

    fun nextDelayMs(failedAttempts: Int): Long {
        val shift = (failedAttempts - 1).coerceIn(0, 5)
        return (400L shl shift).coerceAtMost(8_000L)
    }
}
