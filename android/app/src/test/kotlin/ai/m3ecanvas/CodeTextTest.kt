package ai.m3ecanvas

import ai.m3ecanvas.ui.editor.CodeText
import ai.m3ecanvas.ui.editor.EditHistory
import ai.m3ecanvas.ui.editor.TokenKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** the highlighter, the search and the undo history, checked on text alone — no screen needed */
class CodeTextTest {

    private fun kinds(source: String, language: String) =
        CodeText.tokens(source, language).map { it.kind to it.textIn(source) }

    @Test
    fun kotlinCommentsStringsKeywordsAndAnnotationsAreFound() {
        val src = """
            package ai.m3e // the package
            @Composable
            fun Main() {
                val name = "hello"
                /* a block */
                println(42)
            }
        """.trimIndent()

        val found = kinds(src, "kotlin")

        assertTrue(found.any { it.first == TokenKind.Comment && it.second == "// the package" })
        assertTrue(found.any { it.first == TokenKind.Comment && it.second == "/* a block */" })
        assertTrue(found.any { it.first == TokenKind.String && it.second == "\"hello\"" })
        assertTrue(found.any { it.first == TokenKind.Keyword && it.second == "fun" })
        assertTrue(found.any { it.first == TokenKind.Keyword && it.second == "val" })
        assertTrue(found.any { it.first == TokenKind.Annotation && it.second == "@Composable" })
        assertTrue(found.any { it.first == TokenKind.Number && it.second == "42" })
    }

    @Test
    fun aStringThatHoldsACommentSignStaysOneString() {
        val src = """val url = "https://example.com" // real comment"""
        val found = kinds(src, "kotlin")
        assertTrue(found.any { it.first == TokenKind.String && it.second == "\"https://example.com\"" })
        assertTrue(found.any { it.first == TokenKind.Comment && it.second == "// real comment" })
    }

    @Test
    fun jsonTellsKeysFromValues() {
        val src = """{"title": "Pantry", "count": 3, "open": true}"""
        val found = kinds(src, "json")
        assertTrue("a key is coloured apart from its value", found.any { it.first == TokenKind.Annotation && it.second == "\"title\"" })
        assertTrue(found.any { it.first == TokenKind.String && it.second == "\"Pantry\"" })
        assertTrue(found.any { it.first == TokenKind.Number && it.second == "3" })
        assertTrue(found.any { it.first == TokenKind.Keyword && it.second == "true" })
    }

    @Test
    fun xmlTagsAndAttributesAreFound() {
        val src = """<LinearLayout android:orientation="vertical"><!-- note --></LinearLayout>"""
        val found = kinds(src, "xml")
        assertTrue(found.any { it.first == TokenKind.Tag && it.second == "<LinearLayout" })
        assertTrue(found.any { it.first == TokenKind.String && it.second == "\"vertical\"" })
        assertTrue(found.any { it.first == TokenKind.Comment && it.second == "<!-- note -->" })
    }

    @Test
    fun lineStartsAndCountMatchTheText() {
        assertEquals(listOf(0, 4, 8), CodeText.lineStarts("abc\ndef\nghi"))
        assertEquals(3, CodeText.lineCount("abc\ndef\nghi"))
        assertEquals(1, CodeText.lineCount("one line"))
        assertEquals(2, CodeText.lineCount("trailing\n"))
    }

    @Test
    fun searchIsCaseInsensitiveUnlessAskedOtherwise() {
        val src = "Pantry pantry PANTRY"
        assertEquals(3, CodeText.findMatches(src, "pantry").size)
        assertEquals(1, CodeText.findMatches(src, "Pantry", matchCase = true).size)
        assertEquals(0, CodeText.findMatches(src, "cellar").size)
        assertEquals(0, CodeText.findMatches(src, "").size)
    }

    @Test
    fun replaceAllKeepsEverythingElse() {
        val src = "val a = 1\nval b = 2\n"
        assertEquals("var a = 1\nvar b = 2\n", CodeText.replaceAll(src, "val", "var"))
        assertEquals("unchanged", CodeText.replaceAll("unchanged", "zzz", "y"))
    }

    @Test
    fun undoAndRedoWalkTheHistory() {
        val h = EditHistory()
        assertFalse(h.canUndo)
        h.record("a")
        h.record("ab")
        assertEquals("ab", h.undo("abc"))
        assertEquals("a", h.undo("ab"))
        assertNull(h.undo("a"))
        assertEquals("ab", h.redo("a"))
        assertEquals("abc", h.redo("ab"))
        assertFalse(h.canRedo)
    }

    @Test
    fun recordingTheSameStateTwiceDoesNotDuplicate() {
        val h = EditHistory()
        h.record("same")
        h.record("same")
        assertEquals("same", h.undo("changed"))
        assertNull(h.undo("same"))
    }

    @Test
    fun aNewEditDropsTheRedoPath() {
        val h = EditHistory()
        h.record("a")
        h.undo("ab")
        assertTrue(h.canRedo)
        h.record("x")
        assertFalse("a fresh edit cannot be redone over", h.canRedo)
    }
}
