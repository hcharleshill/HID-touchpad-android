package app.hidtouchpad.input

import org.junit.Assert.assertEquals
import org.junit.Test

class CodeSanitizerTest {
    @Test
    fun stripsSpacesAndDashesByDefaultStyle() {
        assertEquals("123456", CodeSanitizer.sanitize("123 456", true))
        assertEquals("123456", CodeSanitizer.sanitize("123-456", true))
        assertEquals("AB12CD", CodeSanitizer.sanitize(" AB-12 CD ", true))
    }

    @Test
    fun keepsSeparatorsWhenToggleIsOff() {
        assertEquals("123-456", CodeSanitizer.sanitize(" 123-456 ", false))
    }

    @Test
    fun stripsClipboardNewlinesAndTabs() {
        assertEquals("998877", CodeSanitizer.sanitize("998\n877\t", true))
    }

    @Test
    fun emptyAndBlankStayEmptyAfterTrim() {
        assertEquals("", CodeSanitizer.sanitize("   ", true))
        assertEquals("", CodeSanitizer.sanitize("", false))
    }
}
