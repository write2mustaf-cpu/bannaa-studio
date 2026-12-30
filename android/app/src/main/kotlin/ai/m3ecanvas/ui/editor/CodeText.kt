package ai.m3ecanvas.ui.editor

/** what a run of characters is, for colouring and for tests to name */
enum class TokenKind { Comment, String, Number, Keyword, Annotation, Tag }

data class Token(val start: Int, val end: Int, val kind: TokenKind) {
    fun textIn(source: String) = source.substring(start, end)
}

/**
 * A small, honest highlighter: it finds comments, strings, numbers, keywords, annotations and XML tag
 * names in one pass. It is not a parser and does not pretend to be one — it never changes the text, so
 * a wrong guess costs a colour, not a character.
 */
object CodeText {

    private val kotlinKeywords = setOf(
        "package", "import", "class", "object", "interface", "fun", "val", "var", "if", "else", "when",
        "for", "while", "do", "return", "break", "continue", "try", "catch", "finally", "throw", "is",
        "as", "in", "out", "null", "true", "false", "this", "super", "override", "private", "public",
        "internal", "protected", "data", "sealed", "enum", "companion", "suspend", "lateinit", "const",
        "typealias", "by", "where", "init", "constructor", "open", "abstract", "inline", "reified",
    )

    fun tokens(source: String, language: String): List<Token> = when (language) {
        "kotlin" -> code(source, kotlinKeywords)
        "json" -> json(source)
        "xml" -> xml(source)
        "markdown" -> markdown(source)
        "properties" -> properties(source)
        else -> emptyList()
    }

    /**
     * One thing that is certainly wrong with the text, found by scanning rather than by compiling:
     * an unbalanced bracket, a string that never closes, a comment that never ends. It reports what
     * it can prove and says nothing about the rest — a false "no problems" is honest, a false
     * "problem" is not.
     */
    data class Problem(val offset: Int, val line: Int, val message: String)

    private val closers = mapOf(')' to '(', ']' to '[', '}' to '{')

    fun languageOfPath(path: String): String = when (path.substringAfterLast('.', "").lowercase()) {
        "kt", "kts" -> "kotlin"
        "json" -> "json"
        "xml" -> "xml"
        else -> ""
    }

    fun diagnose(path: String, source: String): Problem? {
        if (languageOfPath(path).isEmpty()) return null
        val open = ArrayDeque<Pair<Char, Int>>()
        var i = 0
        var quote = ' '
        var inString = false
        var inLineComment = false
        var inBlockComment = false
        while (i < source.length) {
            val c = source[i]
            val next = if (i + 1 < source.length) source[i + 1] else ' '
            if (inLineComment) {
                if (c == '\n') inLineComment = false
                i++
                continue
            }
            if (inBlockComment) {
                if (c == '*' && next == '/') { inBlockComment = false; i += 2 } else i++
                continue
            }
            if (inString) {
                if (c == '\\') { i += 2; continue }
                if (c == quote) inString = false
                i++
                continue
            }
            if (c == '/' && next == '/') { inLineComment = true; i += 2; continue }
            if (c == '/' && next == '*') { inBlockComment = true; i += 2; continue }
            if (c == '"' || c == '\'') { inString = true; quote = c; i++; continue }
            if (c == '(' || c == '[' || c == '{') open.addLast(c to i)
            if (c in closers) {
                val last = open.removeLastOrNull()
                if (last == null || last.first != closers[c]) return at(source, i, "unexpected '$c'")
            }
            i++
        }
        if (inString) return at(source, source.length, "a string never closes")
        if (inBlockComment) return at(source, source.length, "a comment never ends")
        open.lastOrNull()?.let { return at(source, it.second, "'${it.first}' is never closed") }
        return null
    }

    private fun at(source: String, offset: Int, message: String): Problem {
        val safe = offset.coerceIn(0, source.length)
        var line = 1
        for (k in 0 until safe) if (source[k] == '\n') line++
        return Problem(safe, line, message)
    }

    fun lineStarts(source: String): List<Int> {
        val starts = mutableListOf(0)
        source.forEachIndexed { i, c -> if (c == '\n') starts += i + 1 }
        return starts
    }

    fun lineCount(source: String): Int = lineStarts(source).size

    /** every place [query] occurs, in order; empty when the query is blank */
    fun findMatches(source: String, query: String, matchCase: Boolean = false): List<IntRange> {
        if (query.isEmpty()) return emptyList()
        val hay = if (matchCase) source else source.lowercase()
        val needle = if (matchCase) query else query.lowercase()
        val out = mutableListOf<IntRange>()
        var i = hay.indexOf(needle)
        while (i >= 0) {
            out += i until (i + needle.length)
            i = hay.indexOf(needle, i + needle.length)
        }
        return out
    }

    fun replaceAll(source: String, query: String, replacement: String, matchCase: Boolean = false): String {
        val matches = findMatches(source, query, matchCase)
        if (matches.isEmpty()) return source
        val out = StringBuilder()
        var at = 0
        matches.forEach { r ->
            out.append(source, at, r.first).append(replacement)
            at = r.last + 1
        }
        out.append(source, at, source.length)
        return out.toString()
    }

    private fun code(source: String, keywords: Set<String>): List<Token> {
        val out = mutableListOf<Token>()
        var i = 0
        while (i < source.length) {
            val c = source[i]
            when {
                c == '/' && i + 1 < source.length && source[i + 1] == '/' -> {
                    val end = source.indexOf('\n', i).let { if (it < 0) source.length else it }
                    out += Token(i, end, TokenKind.Comment)
                    i = end
                }
                c == '/' && i + 1 < source.length && source[i + 1] == '*' -> {
                    val end = source.indexOf("*/", i + 2).let { if (it < 0) source.length else it + 2 }
                    out += Token(i, end, TokenKind.Comment)
                    i = end
                }
                source.startsWith("\"\"\"", i) -> {
                    val end = source.indexOf("\"\"\"", i + 3).let { if (it < 0) source.length else it + 3 }
                    out += Token(i, end, TokenKind.String)
                    i = end
                }
                c == '"' -> {
                    var j = i + 1
                    while (j < source.length && source[j] != '"') {
                        if (source[j] == '\\') j++
                        j++
                    }
                    val end = (j + 1).coerceAtMost(source.length)
                    out += Token(i, end, TokenKind.String)
                    i = end
                }
                c == '\'' -> {
                    var j = i + 1
                    while (j < source.length && source[j] != '\'') {
                        if (source[j] == '\\') j++
                        j++
                    }
                    val end = (j + 1).coerceAtMost(source.length)
                    out += Token(i, end, TokenKind.String)
                    i = end
                }
                c == '@' && i + 1 < source.length && source[i + 1].isLetter() -> {
                    var j = i + 1
                    while (j < source.length && (source[j].isLetterOrDigit() || source[j] == '_' || source[j] == ':')) j++
                    out += Token(i, j, TokenKind.Annotation)
                    i = j
                }
                c.isDigit() -> {
                    var j = i
                    while (j < source.length && (source[j].isLetterOrDigit() || source[j] == '.' || source[j] == '_')) j++
                    out += Token(i, j, TokenKind.Number)
                    i = j
                }
                c.isLetter() || c == '_' -> {
                    var j = i
                    while (j < source.length && (source[j].isLetterOrDigit() || source[j] == '_')) j++
                    if (source.substring(i, j) in keywords) out += Token(i, j, TokenKind.Keyword)
                    i = j
                }
                else -> i++
            }
        }
        return out
    }

    private fun json(source: String): List<Token> {
        val out = mutableListOf<Token>()
        var i = 0
        while (i < source.length) {
            val c = source[i]
            when {
                c == '"' -> {
                    var j = i + 1
                    while (j < source.length && source[j] != '"') {
                        if (source[j] == '\\') j++
                        j++
                    }
                    val end = (j + 1).coerceAtMost(source.length)
                    val rest = source.substring(end).trimStart()
                    out += Token(i, end, if (rest.startsWith(":")) TokenKind.Annotation else TokenKind.String)
                    i = end
                }
                c.isDigit() || (c == '-' && i + 1 < source.length && source[i + 1].isDigit()) -> {
                    var j = i + 1
                    while (j < source.length && (source[j].isDigit() || source[j] in ".eE+-")) j++
                    out += Token(i, j, TokenKind.Number)
                    i = j
                }
                c.isLetter() -> {
                    var j = i
                    while (j < source.length && source[j].isLetter()) j++
                    if (source.substring(i, j) in setOf("true", "false", "null")) out += Token(i, j, TokenKind.Keyword)
                    i = j
                }
                else -> i++
            }
        }
        return out
    }

    private fun xml(source: String): List<Token> {
        val out = mutableListOf<Token>()
        var i = 0
        while (i < source.length) {
            when {
                source.startsWith("<!--", i) -> {
                    val end = source.indexOf("-->", i + 4).let { if (it < 0) source.length else it + 3 }
                    out += Token(i, end, TokenKind.Comment)
                    i = end
                }
                source[i] == '<' -> {
                    var j = i + 1
                    while (j < source.length && (source[j].isLetterOrDigit() || source[j] in "_:-/")) j++
                    out += Token(i, j, TokenKind.Tag)
                    i = j
                }
                source[i] == '"' -> {
                    val end = source.indexOf('"', i + 1).let { if (it < 0) source.length else it + 1 }
                    out += Token(i, end, TokenKind.String)
                    i = end
                }
                else -> i++
            }
        }
        return out
    }

    private fun markdown(source: String): List<Token> {
        val out = mutableListOf<Token>()
        var i = 0
        var lineStart = true
        while (i < source.length) {
            val c = source[i]
            when {
                source.startsWith("```", i) -> {
                    val end = source.indexOf("```", i + 3).let { if (it < 0) source.length else it + 3 }
                    out += Token(i, end, TokenKind.String)
                    i = end
                    lineStart = false
                }
                c == '\n' -> {
                    lineStart = true
                    i++
                }
                lineStart && c == '#' -> {
                    val end = source.indexOf('\n', i).let { if (it < 0) source.length else it }
                    out += Token(i, end, TokenKind.Keyword)
                    i = end
                }
                lineStart && c == '-' -> {
                    out += Token(i, i + 1, TokenKind.Keyword)
                    i++
                }
                else -> {
                    if (!c.isWhitespace()) lineStart = false
                    i++
                }
            }
        }
        return out
    }

    private fun properties(source: String): List<Token> {
        val out = mutableListOf<Token>()
        var i = 0
        while (i < source.length) {
            val lineEnd = source.indexOf('\n', i).let { if (it < 0) source.length else it }
            val line = source.substring(i, lineEnd)
            val trimmed = line.trimStart()
            when {
                trimmed.startsWith("#") -> out += Token(i + line.indexOf('#'), lineEnd, TokenKind.Comment)
                trimmed.contains('=') -> {
                    val eq = i + line.indexOf('=')
                    out += Token(i + line.indexOf(trimmed), eq, TokenKind.Annotation)
                }
            }
            i = lineEnd + 1
        }
        return out
    }
}

/** undo and redo over whole snapshots of a file: small, predictable, and easy to reason about */
class EditHistory(private val limit: Int = 200) {
    private val past = ArrayDeque<String>()
    private val future = ArrayDeque<String>()

    val canUndo get() = past.isNotEmpty()
    val canRedo get() = future.isNotEmpty()

    fun reset() {
        past.clear()
        future.clear()
    }

    /** record the state before a change */
    fun record(before: String) {
        if (past.lastOrNull() == before) return
        past.addLast(before)
        if (past.size > limit) past.removeFirst()
        future.clear()
    }

    fun undo(current: String): String? {
        val previous = past.removeLastOrNull() ?: return null
        future.addLast(current)
        return previous
    }

    fun redo(current: String): String? {
        val next = future.removeLastOrNull() ?: return null
        past.addLast(current)
        return next
    }
}
