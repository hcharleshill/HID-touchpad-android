package app.hidtouchpad.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeJumpRulerTest {
    @Test
    fun nearestTickSnapsToTenPercentSteps() {
        assertEquals(0, YouTubeJumpRuler.nearestPercent(0f))
        assertEquals(0, YouTubeJumpRuler.nearestPercent(0.04f))
        assertEquals(10, YouTubeJumpRuler.nearestPercent(0.06f))
        assertEquals(50, YouTubeJumpRuler.nearestPercent(0.5f))
        assertEquals(90, YouTubeJumpRuler.nearestPercent(0.94f))
        assertEquals(100, YouTubeJumpRuler.nearestPercent(0.96f))
        assertEquals(100, YouTubeJumpRuler.nearestPercent(1f))
    }

    @Test
    fun jumpKeysMatchYouTubeDigitsAndEnd() {
        assertEquals(YouTubeShortcuts.restart, YouTubeJumpRuler.strokeForPercent(0))
        assertEquals(KeyMapper.KEY_0, YouTubeJumpRuler.strokeForPercent(0).usage)
        assertEquals(KeyMapper.KEY_1, YouTubeJumpRuler.strokeForPercent(10).usage)
        assertEquals(KeyMapper.topRowDigit(5).usage, YouTubeJumpRuler.strokeForPercent(50).usage)
        assertEquals(0x26, YouTubeJumpRuler.strokeForPercent(90).usage)
        assertEquals(YouTubeShortcuts.end, YouTubeJumpRuler.strokeForPercent(100))
        assertEquals(KeyMapper.KEY_END, YouTubeJumpRuler.strokeForPercent(100).usage)
    }

    @Test
    fun labeledTicksAreZeroFiftyAndHundred() {
        assertTrue(YouTubeJumpRuler.isMajorTick(0))
        assertTrue(YouTubeJumpRuler.isMajorTick(50))
        assertTrue(YouTubeJumpRuler.isMajorTick(100))
        assertFalse(YouTubeJumpRuler.isMajorTick(10))
        assertFalse(YouTubeJumpRuler.isMajorTick(90))
        assertEquals(listOf(0, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100), YouTubeJumpRuler.ticks)
    }
}
