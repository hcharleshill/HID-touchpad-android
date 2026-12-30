package app.hidtouchpad.hid

object HidReports {
    const val BUTTON_LEFT = 0x01
    const val BUTTON_RIGHT = 0x02
    const val BUTTON_MIDDLE = 0x04

    fun keyboard(modifiers: Int, usage: Int = 0): ByteArray {
        return byteArrayOf(
            modifiers.toByte(),
            0,
            usage.toByte(),
            0,
            0,
            0,
            0,
            0,
        )
    }

    fun keyboardRelease(): ByteArray = keyboard(0, 0)

    fun mouse(
        buttons: Int,
        dx: Int,
        dy: Int,
        wheel: Int = 0,
        pan: Int = 0,
    ): ByteArray {
        return byteArrayOf(
            buttons.toByte(),
            dx.coerceIn(-127, 127).toByte(),
            dy.coerceIn(-127, 127).toByte(),
            wheel.coerceIn(-127, 127).toByte(),
            pan.coerceIn(-127, 127).toByte(),
        )
    }

    fun consumer(usage: Int): ByteArray {
        return byteArrayOf(
            (usage and 0xFF).toByte(),
            ((usage shr 8) and 0xFF).toByte(),
        )
    }

    fun consumerRelease(): ByteArray = consumer(0)
}
