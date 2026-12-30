package app.hidtouchpad.input

/**
 * Alt+Tab cycling: each tap presses Alt+Tab together, then leaves Alt held.
 * Alt is released after [holdMs] with no further taps.
 */
class AltTabCycle(
    private val holdMs: Long = HOLD_MS,
) {
    data class Report(val modifiers: Int, val usage: Int)

    var holdingAlt: Boolean = false
        private set
    var releaseAtMs: Long = 0L
        private set

    fun onTap(nowMs: Long): List<Report> {
        holdingAlt = true
        releaseAtMs = nowMs + holdMs
        return listOf(
            Report(KeyMapper.MOD_LEFT_ALT, KeyMapper.KEY_TAB),
            Report(KeyMapper.MOD_LEFT_ALT, 0),
        )
    }

    fun onIdle(nowMs: Long): List<Report> {
        if (!holdingAlt || nowMs < releaseAtMs) return emptyList()
        return release()
    }

    fun cancel(): List<Report> {
        if (!holdingAlt) return emptyList()
        return release()
    }

    private fun release(): List<Report> {
        holdingAlt = false
        releaseAtMs = 0L
        return listOf(Report(0, 0))
    }

    companion object {
        const val HOLD_MS = 1000L
    }
}
