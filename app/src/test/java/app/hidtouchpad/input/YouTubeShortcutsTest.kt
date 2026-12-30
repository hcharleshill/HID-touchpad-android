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

    private fun letterUsage(char: Char): Int = KeyMapper.KEY_A + (char - 'a')
}