package app.hidtouchpad.hid

/**
 * Keeps each status line on screen for [minHoldMs] so a reconnect loop cannot
 * flicker the label. Newer states replace the pending one; the latest pending
 * state is shown after the hold.
 */
class StatusHold(
    private val minHoldMs: Long = 1_500L,
) {
    data class Frame(
        val status: HidController.Status,
        val error: String?,
    )

    private var shown: Frame? = null
    private var shownAtMs: Long = 0L
    private var pending: Frame? = null

    fun submit(nowMs: Long, frame: Frame): Frame {
        val current = shown
        if (current == null || nowMs - shownAtMs >= minHoldMs) {
            shown = frame
            shownAtMs = nowMs
            pending = null
            return frame
        }
        if (frame != current) {
            pending = frame
        }
        return current
    }

    fun flush(nowMs: Long): Frame? {
        val next = pending ?: return shown
        if (nowMs - shownAtMs >= minHoldMs) {
            shown = next
            shownAtMs = nowMs
            pending = null
        }
        return shown
    }

    fun millisUntilFlush(nowMs: Long): Long {
        if (pending == null) return 0L
        return (minHoldMs - (nowMs - shownAtMs)).coerceAtLeast(0L)
    }
}
