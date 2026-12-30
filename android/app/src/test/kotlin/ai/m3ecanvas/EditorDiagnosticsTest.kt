package ai.m3ecanvas

import ai.m3ecanvas.Integrity
import ai.m3ecanvas.ui.editor.CodeText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The scanner behind the editor's problem strip, and the verdict behind the tamper card. */
class EditorDiagnosticsTest {

    @Test
    fun aCleanFileHasNoProblem() {
        assertNull(CodeText.diagnose("design.json", """{"frames": [{"name": "Home"}]}"""))
        assertNull(CodeText.diagnose("Main.kt", "fun main() { println(\"hi\") }"))
        assertNull(CodeText.diagnose("res/layout.xml", "<a><b/></a>"))
    }

    @Test
    fun anUnclosedBracketIsFoundAtItsOwnLine() {
        /* the innermost unclosed bracket is the one worth pointing at */
        val problem = CodeText.diagnose("Main.kt", "fun main() {\n  if (true) {\n")
        assertNotNull(problem)
        assertEquals(2, problem!!.line)
        assertTrue(problem.message.contains("{"))
    }

    @Test
    fun aStringThatNeverClosesIsNotHiddenByTheBracketsAfterIt() {
        val problem = CodeText.diagnose("design.json", "{\n  \"title\": \"Pantry\n}")
        assertNotNull(problem)
        assertTrue("the string must be reported, got '${problem!!.message}'", problem.message.contains("string"))
    }

    @Test
    fun bracketsInsideStringsAndCommentsAreNotCounted() {
        assertNull(CodeText.diagnose("Main.kt", "val a = \"(((\"\n// )))\nval b = 1"))
        assertNull(CodeText.diagnose("Main.kt", "/* ) */ val a = \"(\""))
    }

    @Test
    fun aFileTypeItCannotJudgeIsNeverCalledBroken() {
        assertNull(CodeText.diagnose("notes.md", "# heading ((("))
        assertNull(CodeText.diagnose("gradle.properties", "a=b"))
    }

    @Test
    fun anUnknownExpectationIsNotAVerdict() {
        assertTrue("no expectation: stay quiet", Integrity.matches("abc", ""))
        assertTrue("no certificate read: stay quiet", Integrity.matches("", "abc"))
        assertTrue("the same certificate", Integrity.matches("ABCD", "abcd"))
        assertFalse("a different certificate is a different build", Integrity.matches("aa", "bb"))
    }
}
