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
    val restart = jumpToTenth(0)
    val start = HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_HOME)
    val end = HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_END)
    val frameBack = HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_COMMA)
    val frameForward = HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_PERIOD)
    val previousChapter = HidStroke(KeyMapper.MOD_LEFT_CTRL, KeyMapper.KEY_LEFT)
    val nextChapter = HidStroke(KeyMapper.MOD_LEFT_CTRL, KeyMapper.KEY_RIGHT)
    val miniplayer = letter('i')
    val search = HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_SLASH)
    val exitFullscreen = HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_ESC)
    val captionBigger = HidStroke(KeyMapper.MOD_LEFT_SHIFT, KeyMapper.KEY_EQUALS)
    val captionSmaller = HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_MINUS)
    val showShortcuts = HidStroke(KeyMapper.MOD_LEFT_SHIFT, KeyMapper.KEY_SLASH)

    /** Jump to 0%, 10%, … 90% with top-row digits 0–9. Digit 0 also restarts. */
    fun jumpToTenth(digit: Int): HidStroke = KeyMapper.topRowDigit(digit)

    private fun letter(char: Char): HidStroke {
        require(char in 'a'..'z')
        return HidStroke(KeyMapper.MOD_NONE, KeyMapper.KEY_A + (char - 'a'))
    }

    private fun shifted(char: Char): HidStroke {
        require(char in 'a'..'z')
        return HidStroke(KeyMapper.MOD_LEFT_SHIFT, KeyMapper.KEY_A + (char - 'a'))
    }
}
