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
}
