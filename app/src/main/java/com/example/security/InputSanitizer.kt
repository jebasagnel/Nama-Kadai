package com.example.security

/**
 * Sanitizes user-supplied text before persistence or URI/QR construction by removing
 * ASCII control characters and Unicode bidirectional formatting controls.
 */
object InputSanitizer {

    private fun isDangerousControlChar(ch: Char): Boolean {
        val code = ch.code
        return code in 0x0000..0x001F ||
            code == 0x007F ||
            code in 0x202A..0x202E ||
            code in 0x2066..0x2069 ||
            code == 0x200E ||
            code == 0x200F
    }

    fun sanitizeText(
        input: String,
        maxLength: Int,
        singleLine: Boolean = true
    ): String {
        if (maxLength <= 0 || input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (isDangerousControlChar(ch)) {
                if (!singleLine && ch == '\n') {
                    sb.append('\n')
                } else if (ch == '\t' || ch == '\n' || ch == '\r') {
                    sb.append(' ')
                }
            } else {
                sb.append(ch)
            }
        }
        val cleaned = if (singleLine) {
            sb.toString().replace(Regex("\\s+"), " ").trim()
        } else {
            sb.toString().trim()
        }
        return cleaned.take(maxLength)
    }

    fun isValidDocumentId(id: String): Boolean {
        if (id.isBlank() || id.length > 128) return false
        if (id == "." || id == "..") return false
        if (id.contains('/') || id.contains('\\')) return false
        return id.none { isDangerousControlChar(it) }
    }
}
