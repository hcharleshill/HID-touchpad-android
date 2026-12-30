package app.hidtouchpad.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeyMapperTest {
    @Test
    fun mapsLowercaseLettersWithoutShift() {
        val stroke = KeyMapper.strokeFor('a')
        assertEquals(KeyMapper.MOD_NONE, stroke?.modifiers)
        assertEquals(KeyMapper.KEY_A, stroke?.usage)
    }

    @Test
    fun mapsUppercaseLettersWithShift() {
        val stroke = KeyMapper.strokeFor('A')
        assertEquals(KeyMapper.MOD_LEFT_SHIFT, stroke?.modifiers)
        assertEquals(KeyMapper.KEY_A, stroke?.usage)
    }

    @Test
    fun mapsPunctuationAndEnter() {
        assertEquals(KeyMapper.KEY_ENTER, KeyMapper.strokeFor('\n')?.usage)
        assertEquals(0x38, KeyMapper.strokeFor('/')?.usage)
        assertEquals(KeyMapper.MOD_LEFT_SHIFT, KeyMapper.strokeFor('?')?.modifiers)
    }

    @Test
    fun skipsUnmappedCharacters() {
        assertNull(KeyMapper.strokeForCodePoint(0x1F600))
        assertEquals(emptyList<HidStroke>(), KeyMapper.strokesFor("😀"))
    }

    @Test
    fun mapsPresentationKeys() {
        assertEquals(0x3E, KeyMapper.KEY_F5)
        assertEquals(0x4B, KeyMapper.KEY_PAGE_UP)
        assertEquals(0x4E, KeyMapper.KEY_PAGE_DOWN)
        assertEquals(0x05, KeyMapper.KEY_B)
        assertEquals(KeyMapper.KEY_B, KeyMapper.strokeFor('b')?.usage)
    }

    @Test
    fun topRowDigitsIgnoreNumLock() {
        assertEquals(0x1E, KeyMapper.topRowDigit(1).usage)
        assertEquals(0x26, KeyMapper.topRowDigit(9).usage)
        assertEquals(0x27, KeyMapper.topRowDigit(0).usage)
        assertEquals(KeyMapper.MOD_NONE, KeyMapper.topRowDigit(4).modifiers)
        assertEquals(KeyMapper.topRowDigit(7).usage, KeyMapper.strokeFor('7')?.usage)
        assertEquals(KeyMapper.KEY_PERIOD, KeyMapper.strokeFor('.')?.usage)
    }
}
