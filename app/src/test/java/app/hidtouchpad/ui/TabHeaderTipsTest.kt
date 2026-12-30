package app.hidtouchpad.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TabHeaderTipsTest {
    @Test
    fun headersStartExpandedOnEveryTab() {
        val tips = TabHeaderTips()
        TabHeaderId.entries.forEach { tab ->
            assertTrue(tips.isExpanded(tab))
        }
        assertEquals(emptySet<String>(), tips.stored())
    }

    @Test
    fun collapsingOneTabLeavesTheOthersExpanded() {
        val tips = TabHeaderTips().collapse(TabHeaderId.YOUTUBE)
        assertFalse(tips.isExpanded(TabHeaderId.YOUTUBE))
        assertTrue(tips.isExpanded(TabHeaderId.MEDIA))
        assertTrue(tips.isExpanded(TabHeaderId.PRESENTATION))
        assertTrue(tips.isExpanded(TabHeaderId.KEYPAD))
    }

    @Test
    fun expandingACollapsedTabShowsThatExplainerAgain() {
        val tips = TabHeaderTips()
            .collapse(TabHeaderId.MEDIA)
            .collapse(TabHeaderId.YOUTUBE)
            .expand(TabHeaderId.MEDIA)
        assertTrue(tips.isExpanded(TabHeaderId.MEDIA))
        assertFalse(tips.isExpanded(TabHeaderId.YOUTUBE))
        assertEquals(setOf("youtube"), tips.stored())
    }

    @Test
    fun storedCollapsedTabsSurviveAReloadAndIgnoreUnknownKeys() {
        val stored = TabHeaderTips()
            .collapse(TabHeaderId.MEDIA)
            .collapse(TabHeaderId.KEYPAD)
            .stored()
        val reloaded = TabHeaderTips.fromStored(stored + "touchpad" + "unknown")
        assertFalse(reloaded.isExpanded(TabHeaderId.MEDIA))
        assertFalse(reloaded.isExpanded(TabHeaderId.KEYPAD))
        assertTrue(reloaded.isExpanded(TabHeaderId.YOUTUBE))
        assertTrue(reloaded.isExpanded(TabHeaderId.PRESENTATION))
        assertEquals(setOf("media", "keypad"), reloaded.stored())
    }

    @Test
    fun missingStoredValueKeepsHeadersExpanded() {
        val tips = TabHeaderTips.fromStored(null)
        assertTrue(tips.isExpanded(TabHeaderId.YOUTUBE))
        assertEquals(emptySet<String>(), tips.stored())
    }
}
