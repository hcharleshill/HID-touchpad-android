package app.hidtouchpad.input

import org.junit.Assert.assertEquals
import org.junit.Test

class YouTubeShortcutsTest {
    @Test
    fun playbackAndSeekUseUnshiftedKeys() {
        assertEquals(letterUsage('k'), YouTubeShortcuts.playPause.usage)
        assertEquals(KeyMapper.MOD_NONE, YouTubeShortcuts.playPause.modifiers)
        assertEquals(letterUsage('j'), YouTubeShortcuts.back10Seconds.usage)
        assertEquals(letterUsage('l'), YouTubeShortcuts.forward10Seconds.usage)
        assertEquals(KeyMapper.KEY_LEFT, YouTubeShortcuts.back5Seconds.usage)
        assertEquals(KeyMapper.KEY_RIGHT, YouTubeShortcuts.forward5Seconds.usage)
    }

    @Test
    fun volumeMuteAndViewModes() {
        assertEquals(KeyMapper.KEY_UP, YouTubeShortcuts.volumeUp.usage)
        assertEquals(KeyMapper.KEY_DOWN, YouTubeShortcuts.volumeDown.usage)
        assertEquals(letterUsage('m'), YouTubeShortcuts.mute.usage)
        assertEquals(letterUsage('f'), YouTubeShortcuts.fullscreen.usage)
        assertEquals(letterUsage('t'), YouTubeShortcuts.theaterMode.usage)
        assertEquals(letterUsage('c'), YouTubeShortcuts.captions.usage)
        assertEquals(KeyMapper.MOD_NONE, YouTubeShortcuts.mute.modifiers)
    }

    @Test
    fun playlistAndSpeedUseShift() {
        assertEquals(letterUsage('n'), YouTubeShortcuts.nextVideo.usage)
        assertEquals(KeyMapper.MOD_LEFT_SHIFT, YouTubeShortcuts.nextVideo.modifiers)
        assertEquals(letterUsage('p'), YouTubeShortcuts.previousVideo.usage)
        assertEquals(KeyMapper.MOD_LEFT_SHIFT, YouTubeShortcuts.previousVideo.modifiers)
        assertEquals(KeyMapper.KEY_COMMA, YouTubeShortcuts.slower.usage)
        assertEquals(KeyMapper.MOD_LEFT_SHIFT, YouTubeShortcuts.slower.modifiers)
        assertEquals(KeyMapper.KEY_PERIOD, YouTubeShortcuts.faster.usage)
        assertEquals(KeyMapper.MOD_LEFT_SHIFT, YouTubeShortcuts.faster.modifiers)
    }

    @Test
    fun restartUsesTopRowZero() {
        assertEquals(KeyMapper.KEY_0, YouTubeShortcuts.restart.usage)
        assertEquals(KeyMapper.MOD_NONE, YouTubeShortcuts.restart.modifiers)
        assertEquals(KeyMapper.strokeFor('0')?.usage, YouTubeShortcuts.restart.usage)
    }

    @Test
    fun jumpButtonsUseTopRowDigits() {
        for (digit in 0..9) {
            val stroke = YouTubeShortcuts.jumpToTenth(digit)
            assertEquals(KeyMapper.topRowDigit(digit).usage, stroke.usage)
            assertEquals(KeyMapper.MOD_NONE, stroke.modifiers)
        }
        assertEquals(YouTubeShortcuts.restart, YouTubeShortcuts.jumpToTenth(0))
        assertEquals(KeyMapper.KEY_1, YouTubeShortcuts.jumpToTenth(1).usage)
        assertEquals(0x26, YouTubeShortcuts.jumpToTenth(9).usage)
    }

    @Test
    fun moreShortcutsMatchYouTubeDesktopKeys() {
        assertEquals(KeyMapper.KEY_HOME, YouTubeShortcuts.start.usage)
        assertEquals(KeyMapper.KEY_END, YouTubeShortcuts.end.usage)
        assertEquals(KeyMapper.KEY_COMMA, YouTubeShortcuts.frameBack.usage)
        assertEquals(KeyMapper.MOD_NONE, YouTubeShortcuts.frameBack.modifiers)
        assertEquals(KeyMapper.KEY_PERIOD, YouTubeShortcuts.frameForward.usage)
        assertEquals(KeyMapper.MOD_NONE, YouTubeShortcuts.frameForward.modifiers)
        assertEquals(KeyMapper.KEY_LEFT, YouTubeShortcuts.previousChapter.usage)
        assertEquals(KeyMapper.MOD_LEFT_CTRL, YouTubeShortcuts.previousChapter.modifiers)
        assertEquals(KeyMapper.KEY_RIGHT, YouTubeShortcuts.nextChapter.usage)
        assertEquals(KeyMapper.MOD_LEFT_CTRL, YouTubeShortcuts.nextChapter.modifiers)
        assertEquals(letterUsage('i'), YouTubeShortcuts.miniplayer.usage)
        assertEquals(KeyMapper.KEY_SLASH, YouTubeShortcuts.search.usage)
        assertEquals(KeyMapper.MOD_NONE, YouTubeShortcuts.search.modifiers)
        assertEquals(KeyMapper.KEY_ESC, YouTubeShortcuts.exitFullscreen.usage)
        assertEquals(KeyMapper.KEY_EQUALS, YouTubeShortcuts.captionBigger.usage)
        assertEquals(KeyMapper.MOD_LEFT_SHIFT, YouTubeShortcuts.captionBigger.modifiers)
        assertEquals(KeyMapper.KEY_MINUS, YouTubeShortcuts.captionSmaller.usage)
        assertEquals(KeyMapper.MOD_NONE, YouTubeShortcuts.captionSmaller.modifiers)
        assertEquals(KeyMapper.KEY_SLASH, YouTubeShortcuts.showShortcuts.usage)
        assertEquals(KeyMapper.MOD_LEFT_SHIFT, YouTubeShortcuts.showShortcuts.modifiers)
    }

    private fun letterUsage(char: Char): Int = KeyMapper.KEY_A + (char - 'a')
}