package app.hidtouchpad.input

import kotlin.math.roundToInt

/**
 * Maps a point on the YouTube jump ruler onto a 10% tick.
 * 0% restarts with digit 0, 10–90% send digits 1–9, and 100% sends End.
 */
object YouTubeJumpRuler {
    val ticks: List<Int> = (0..10).map { it * 10 }

    fun nearestPercent(fraction: Float): Int {
        val clamped = fraction.coerceIn(0f, 1f)
        return (clamped * 10f).roundToInt().coerceIn(0, 10) * 10
    }

    fun strokeForPercent(percent: Int): HidStroke {
        val tick = nearestPercent(percent / 100f)
        return when (tick) {
            100 -> YouTubeShortcuts.end
            else -> YouTubeShortcuts.jumpToTenth(tick / 10)
        }
    }

    fun isMajorTick(percent: Int): Boolean = percent == 0 || percent == 50 || percent == 100
}
