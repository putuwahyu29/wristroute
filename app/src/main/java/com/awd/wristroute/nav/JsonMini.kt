package com.awd.wristroute.nav

/**
 * Minimal dependency-free JSON reader for the pure navigation core.
 *
 * The Android `org.json` classes are stubs in JVM unit tests, so the OSRM
 * parser cannot depend on them if it is to stay unit-testable. This reader
 * covers the JSON subset OSRM returns: objects, arrays, strings with
 * escapes, numbers, booleans and null. It is not a general JSON library.
 */
internal object JsonMini {

    fun parse(text: String): Any? {
        val cursor = Cursor(text)
        val value = cursor.readValue()
        cursor.skipWhitespace()
        require(cursor.atEnd()) { "Trailing characters after JSON value" }
        return value
    }

    private class Cursor(private val text: String) {
        private var pos = 0

        fun atEnd(): Boolean = pos >= text.length

        fun skipWhitespace() {
            while (pos < text.length && text[pos].isWhitespace()) pos++
        }

        fun readValue(): Any? {
            skipWhitespace()
            require(pos < text.length) { "Unexpected end of JSON" }
            return when (val ch = text[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> readLiteral("true", true)
                'f' -> readLiteral("false", false)
                'n' -> readLiteral("null", null)
                else -> {
                    require(ch == '-' || ch.isDigit()) { "Unexpected character '$ch' in JSON" }
                    readNumber()
                }
            }
        }

        private fun readObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < text.length && text[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                require(pos < text.length && text[pos] == ':') { "Expected ':' in JSON object" }
                pos++
                map[key] = readValue()
                skipWhitespace()
                require(pos < text.length) { "Unterminated JSON object" }
                when (text[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> error("Expected ',' or '}' in JSON object")
                }
            }
        }

        private fun readArray(): List<Any?> {
            pos++ // '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (pos < text.length && text[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(readValue())
                skipWhitespace()
                require(pos < text.length) { "Unterminated JSON array" }
                when (text[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> error("Expected ',' or ']' in JSON array")
                }
            }
        }

        private fun readString(): String {
            require(pos < text.length && text[pos] == '"') { "Expected JSON string" }
            pos++
            val sb = StringBuilder()
            while (pos < text.length) {
                when (val ch = text[pos++]) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        require(pos < text.length) { "Unterminated JSON escape" }
                        when (val esc = text[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                require(pos + 4 <= text.length) { "Bad \\u escape in JSON" }
                                sb.append(text.substring(pos, pos + 4).toInt(16).toChar())
                                pos += 4
                            }
                            else -> error("Unknown JSON escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("Unterminated JSON string")
        }

        private fun readNumber(): Double {
            val start = pos
            if (pos < text.length && text[pos] == '-') pos++
            while (pos < text.length && text[pos].isDigit()) pos++
            if (pos < text.length && text[pos] == '.') {
                pos++
                while (pos < text.length && text[pos].isDigit()) pos++
            }
            if (pos < text.length && (text[pos] == 'e' || text[pos] == 'E')) {
                pos++
                if (pos < text.length && (text[pos] == '+' || text[pos] == '-')) pos++
                while (pos < text.length && text[pos].isDigit()) pos++
            }
            return text.substring(start, pos).toDouble()
        }

        private fun readLiteral(word: String, value: Any?): Any? {
            require(text.regionMatches(pos, word, 0, word.length)) { "Bad JSON literal" }
            pos += word.length
            return value
        }
    }
}

internal fun Any?.asObject(): Map<String, Any?> =
    (this as? Map<*, *>)?.entries?.associate { it.key.toString() to it.value } ?: emptyMap()

internal fun Any?.asArray(): List<Any?> = this as? List<*> ?: emptyList()

internal fun Any?.asDouble(default: Double = 0.0): Double = (this as? Number)?.toDouble() ?: default

internal fun Any?.asIntOrNull(): Int? = (this as? Number)?.toInt()

internal fun Any?.asString(default: String = ""): String = this as? String ?: default
