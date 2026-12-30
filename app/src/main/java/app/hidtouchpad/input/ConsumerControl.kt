package app.hidtouchpad.input

/**
 * USB HID Consumer Page (0x0C) usages used by the media remote.
 */
object ConsumerControl {
    const val PLAY_PAUSE = 0xCD
    const val NEXT_TRACK = 0xB5
    const val PREVIOUS_TRACK = 0xB6
    const val STOP = 0xB7
    const val MUTE = 0xE2
    const val VOLUME_UP = 0xE9
    const val VOLUME_DOWN = 0xEA

    val MEDIA_USAGES: IntArray = intArrayOf(
        PLAY_PAUSE,
        NEXT_TRACK,
        PREVIOUS_TRACK,
        STOP,
        VOLUME_UP,
        VOLUME_DOWN,
        MUTE,
    )
}
