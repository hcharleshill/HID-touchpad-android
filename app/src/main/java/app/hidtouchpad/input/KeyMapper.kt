package app.hidtouchpad.input

/**
 * Maps Unicode characters and named keys onto USB HID keyboard usages
 * for a US QWERTY layout. Unmapped characters are skipped.
 */
data class HidStroke(
    val modifiers: Int,
    val usage: Int,
)

object KeyMapper {
    const val MOD_NONE = 0
    const val MOD_LEFT_CTRL = 0x01
    const val MOD_LEFT_SHIFT = 0x02
    const val MOD_LEFT_ALT = 0x04
    const val MOD_LEFT_GUI = 0x08

    const val KEY_A = 0x04
    const val KEY_ENTER = 0x28
    const val KEY_ESC = 0x29
    const val KEY_BACKSPACE = 0x2A
    const val KEY_TAB = 0x2B
    const val KEY_SPACE = 0x2C
    const val KEY_RIGHT = 0x4F
    const val KEY_LEFT = 0x50
    const val KEY_DOWN = 0x51
    const val KEY_UP = 0x52
    const val KEY_F5 = 0x3E
    const val KEY_PAGE_UP = 0x4B
    const val KEY_PAGE_DOWN = 0x4E
    const val KEY_B = KEY_A + ('b' - 'a')
    const val KEY_1 = 0x1E
    const val KEY_0 = 0x27
    const val KEY_PERIOD = 0x37
    const val KEY_COMMA = 0x36
    const val KEY_HOME = 0x4A
    const val KEY_END = 0x4D
    const val KEY_MINUS = 0x2D
    const val KEY_EQUALS = 0x2E
    const val KEY_SLASH = 0x38

    /** Top-row digit keys, independent of Num Lock. */
    fun topRowDigit(digit: Int): HidStroke {
        require(digit in 0..9) { "digit must be 0-9" }
        val usage = if (digit == 0) KEY_0 else KEY_1 + (digit - 1)
        return HidStroke(MOD_NONE, usage)
    }

    fun strokeFor(char: Char): HidStroke? = strokeForCodePoint(char.code)

    fun strokeForCodePoint(codePoint: Int): HidStroke? {
        if (codePoint == '\n'.code || codePoint == '\r'.code) {
            return HidStroke(MOD_NONE, KEY_ENTER)
        }
        if (codePoint == '\t'.code) {
            return HidStroke(MOD_NONE, KEY_TAB)
        }
        if (codePoint == ' '.code) {
            return HidStroke(MOD_NONE, KEY_SPACE)
        }
        if (codePoint in 'a'.code..'z'.code) {
            return HidStroke(MOD_NONE, KEY_A + (codePoint - 'a'.code))
        }
        if (codePoint in 'A'.code..'Z'.code) {
            return HidStroke(MOD_LEFT_SHIFT, KEY_A + (codePoint - 'A'.code))
        }
        if (codePoint in '1'.code..'9'.code) {
            return HidStroke(MOD_NONE, 0x1E + (codePoint - '1'.code))
        }
        if (codePoint == '0'.code) {
            return HidStroke(MOD_NONE, 0x27)
        }
        return SYMBOLS[codePoint]
    }

    fun strokesFor(text: String): List<HidStroke> {
        val strokes = ArrayList<HidStroke>(text.length)
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            strokeForCodePoint(cp)?.let(strokes::add)
            i += Character.charCount(cp)
        }
        return strokes
    }

    private val SYMBOLS: Map<Int, HidStroke> = mapOf(
        '-'.code to HidStroke(MOD_NONE, 0x2D),
        '='.code to HidStroke(MOD_NONE, 0x2E),
        '['.code to HidStroke(MOD_NONE, 0x2F),
        ']'.code to HidStroke(MOD_NONE, 0x30),
        '\\'.code to HidStroke(MOD_NONE, 0x31),
        ';'.code to HidStroke(MOD_NONE, 0x33),
        '\''.code to HidStroke(MOD_NONE, 0x34),
        '`'.code to HidStroke(MOD_NONE, 0x35),
        ','.code to HidStroke(MOD_NONE, 0x36),
        '.'.code to HidStroke(MOD_NONE, 0x37),
        '/'.code to HidStroke(MOD_NONE, 0x38),
        '!'.code to HidStroke(MOD_LEFT_SHIFT, 0x1E),
        '@'.code to HidStroke(MOD_LEFT_SHIFT, 0x1F),
        '#'.code to HidStroke(MOD_LEFT_SHIFT, 0x20),
        '$'.code to HidStroke(MOD_LEFT_SHIFT, 0x21),
        '%'.code to HidStroke(MOD_LEFT_SHIFT, 0x22),
        '^'.code to HidStroke(MOD_LEFT_SHIFT, 0x23),
        '&'.code to HidStroke(MOD_LEFT_SHIFT, 0x24),
        '*'.code to HidStroke(MOD_LEFT_SHIFT, 0x25),
        '('.code to HidStroke(MOD_LEFT_SHIFT, 0x26),
        ')'.code to HidStroke(MOD_LEFT_SHIFT, 0x27),
        '_'.code to HidStroke(MOD_LEFT_SHIFT, 0x2D),
        '+'.code to HidStroke(MOD_LEFT_SHIFT, 0x2E),
        '{'.code to HidStroke(MOD_LEFT_SHIFT, 0x2F),
        '}'.code to HidStroke(MOD_LEFT_SHIFT, 0x30),
        '|'.code to HidStroke(MOD_LEFT_SHIFT, 0x31),
        ':'.code to HidStroke(MOD_LEFT_SHIFT, 0x33),
        '"'.code to HidStroke(MOD_LEFT_SHIFT, 0x34),
        '~'.code to HidStroke(MOD_LEFT_SHIFT, 0x35),
        '<'.code to HidStroke(MOD_LEFT_SHIFT, 0x36),
        '>'.code to HidStroke(MOD_LEFT_SHIFT, 0x37),
        '?'.code to HidStroke(MOD_LEFT_SHIFT, 0x38),
    )
}
