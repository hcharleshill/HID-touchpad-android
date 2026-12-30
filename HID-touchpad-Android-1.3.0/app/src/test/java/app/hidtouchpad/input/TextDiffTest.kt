package app.hidtouchpad.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextDiffTest {
    @Test
    fun identicalTextIsNoOp() {
        val result = TextDiff.diff("hello", "hello")
        assertTrue(result.isNoOp)
    }

    @Test
    fun appendSendsOnlyNewCharacters() {
        val result = TextDiff.diff("hel", "hello")
        assertEquals(0, result.deleteCount)
        assertEquals("lo", result.insert)
    }

    @Test
    fun backspaceDeletesFromTheEnd() {
        val result = TextDiff.diff("hello", "hell")
        assertEquals(1, result.deleteCount)
        assertEquals("", result.insert)
    }

    @Test
    fun autocorrectReplacesTheChangedSpan() {
        val result = TextDiff.diff("teh", "the")
        assertEquals(2, result.deleteCount)
        assertEquals("he", result.insert)
    }

    @Test
    fun autocorrectKeepsSharedPrefixAndSuffix() {
        val result = TextDiff.diff("I teh cat", "I the cat")
        assertEquals(2, result.deleteCount)
        assertEquals("he", result.insert)
    }

    @Test
    fun composingReplacementRewritesTheWord() {
        val result = TextDiff.diff("nihao", "你好")
        assertEquals(5, result.deleteCount)
        assertEquals("你好", result.insert)
    }

    @Test
    fun countsUnicodeCodePointsRatherThanUtf16Units() {
        val result = TextDiff.diff("a😀", "a")
        assertEquals(1, result.deleteCount)
        assertEquals("", result.insert)
    }
}
