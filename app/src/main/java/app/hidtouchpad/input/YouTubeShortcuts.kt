package app.hidtouchpad.input

/**
 * YouTube desktop keyboard shortcuts, sent as ordinary HID keyboard reports.
 * The YouTube tab in the browser must be focused on the laptop.
 */
object YouTubeShortcuts {
    val playPause = letter('k')
    val back10Seconds = letter('j')
    val forward10Seconds = letter('l')
    val back5Seconds = HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_LEFT)
    val forward5Seconds = HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_RIGHT)
    val volumeUp = HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_UP)
    val volumeDown = HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_DOWN)
    val mute = letter('m')
    val fullscreen = letter('f')
    val theaterMode = letter('t')
    val captions = letter('c')
    val nextVideo = shifted('n')
    val previousVideo = shifted('p')
    val slower = HidStroke(KeyMapper.MOD_LEFT_SHIFT, KeyMapper.KEY_COMMA)
    val faster = HidStroke(KeyMapper.MOD_LEFT_SHIFT, KeyMapper.KEY_PERIOD)
    val restart = HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_0)

    private fun letter(char: Char): HidStroke {
        require(char in 'a'..'z')
        return HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_A + (char - 'a'))
    }

    private fun shifted(char: Char): HidStroke {
        require(char in 'a'..'z')
        return HidStroke(KeyMapper.MOD_LEFT_SHIFT, KeyMapper.KEY_A + (char - 'a'))
    }
}
