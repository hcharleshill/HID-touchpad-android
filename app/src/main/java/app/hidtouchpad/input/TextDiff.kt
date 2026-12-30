package app.hidtouchpad.input

/**
 * Diff two strings by Unicode code point so IME autocorrect and composing
 * updates become a minimal run of Backspaces plus newly typed characters.
 *
 * Common prefix and suffix are preserved, which keeps replacements such as
 * "teh" → "the" or "hello" → "hello!" cheap and stable.
 */
data class TextReplacement(
    val deleteCount: Int,
    val insert: String,
) {
    val isNoOp: Boolean get() = deleteCount == 0 && insert.isEmpty()
}

object TextDiff {
    fun diff(previous: String, next: String): TextReplacement {
        if (previous == next) return TextReplacement(0, "")

        val oldPoints = previous.codePoints().toArray()
        val newPoints = next.codePoints().toArray()

        var prefix = 0
        val maxPrefix = minOf(oldPoints.size, newPoints.size)
        while (prefix < maxPrefix && oldPoints[prefix] == newPoints[prefix]) {
            prefix++
        }

        var suffix = 0
        while (
            suffix < oldPoints.size - prefix &&
            suffix < newPoints.size - prefix &&
            oldPoints[oldPoints.size - 1 - suffix] == newPoints[newPoints.size - 1 - suffix]
        ) {
            suffix++
        }

        val deleteCount = oldPoints.size - prefix - suffix
        val insert = buildString {
            for (i in prefix until newPoints.size - suffix) {
                appendCodePoint(newPoints[i])
            }
        }
        return TextReplacement(deleteCount, insert)
    }
}
