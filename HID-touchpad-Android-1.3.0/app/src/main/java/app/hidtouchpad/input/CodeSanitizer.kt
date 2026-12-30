package app.hidtouchpad.input

/**
 * Cleans pasted one-time codes before they are typed to the PC.
 * Clipboard contents are never logged or stored by this helper.
 */
object CodeSanitizer {
    fun sanitize(raw: String, stripSpacesAndDashes: Boolean): String {
        val trimmed = raw.trim()
        if (!stripSpacesAndDashes) return trimmed
        return buildString(trimmed.length) {
            for (ch in trimmed) {
                if (ch == ' ' || ch == '-' || ch == '\u00A0' || ch == '\n' || ch == '\r' || ch == '\t') {
                    continue
                }
                append(ch)
            }
        }
    }
}
