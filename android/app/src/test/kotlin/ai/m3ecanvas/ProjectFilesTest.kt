package ai.m3ecanvas

import ai.m3ecanvas.core.Doc
import ai.m3ecanvas.core.DocJson
import ai.m3ecanvas.core.Lang
import ai.m3ecanvas.data.ProjectFiles
import java.io.File
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** the project's folder on disk: generated once, then the person's files, never rewritten behind them */
class ProjectFilesTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun doc() = PantryFixture.design(Lang.En)

    private fun workspace(name: String = "pantry"): ProjectFiles =
        ProjectFiles(File(tmp.newFolder(), name))

    @Test
    fun theFirstOpenWritesTheWholeProjectOnce() {
        val ws = workspace()
        assertFalse(ws.ready())

        ws.ensure(doc())

        assertTrue(ws.ready())
        val paths = ws.list().map { it.path }
        assertTrue("the design is a file in the tree", "design.json" in paths)
        assertTrue(paths.any { it.endsWith("MainActivity.kt") })
        assertTrue(paths.any { it.endsWith("DesignData.kt") })
        assertTrue(paths.any { it.endsWith("DesignTheme.kt") })
        assertTrue("app/src/main/AndroidManifest.xml" in paths)
        assertTrue("build.gradle.kts" in paths)
        assertTrue(paths.any { it == "DESIGN.md" })
        val design = ws.read(ProjectFiles.DESIGN)
        assertNotNull(design)
        assertEquals("Pantry", DocJson.decodeFromString(Doc.serializer(), design!!).title)
    }

    @Test
    fun anEditedFileIsNotRegeneratedOnTheNextOpen() {
        val ws = workspace()
        ws.ensure(doc())
        val target = ws.list().first { it.path.endsWith("MainActivity.kt") }.path
        assertTrue(ws.write(target, "// mine"))

        ws.ensure(doc())

        assertEquals("// mine", ws.read(target))
    }

    @Test
    fun readAndWriteRoundTripAndNewFoldersAreCreated() {
        val ws = workspace()
        ws.ensure(doc())

        assertTrue(ws.create("app/src/main/kotlin/ai/m3ecanvas/design/Extra.kt"))
        assertTrue(ws.write("app/src/main/kotlin/ai/m3ecanvas/design/Extra.kt", "fun extra() = 1"))
        assertEquals("fun extra() = 1", ws.read("app/src/main/kotlin/ai/m3ecanvas/design/Extra.kt"))
        assertTrue(ws.list().any { it.path.endsWith("Extra.kt") && it.language == "kotlin" })
        assertEquals(null, ws.read("nope.txt"))
    }

    @Test
    fun aPathThatClimbsOutOfTheFolderIsRefused() {
        val ws = workspace()
        ws.ensure(doc())
        assertFalse(ws.write("../escape.txt", "no"))
        assertFalse(File(ws.root.parentFile, "escape.txt").exists())
    }

    @Test
    fun regeneratingKeepsWhatWasThereInAZipFirst() {
        val ws = workspace()
        ws.ensure(doc())
        val target = ws.list().first { it.path.endsWith("MainActivity.kt") }.path
        ws.write(target, "// handwritten")

        val kept = ws.regenerate(doc())

        assertNotNull("the old files are saved before they are overwritten", kept)
        assertTrue(kept!!.isFile)
        val names = ZipInputStream(kept.inputStream()).use { z ->
            generateSequence { z.nextEntry }.map { it.name }.toList()
        }
        assertTrue(names.contains(target))
        assertFalse("regenerate rebuilds from the design", ws.read(target) == "// handwritten")
    }

    @Test
    fun theZipOfTheWorkspaceHoldsEveryFile() {
        val ws = workspace()
        ws.ensure(doc())
        val zip = ws.zip()
        val names = ZipInputStream(zip.inputStream()).use { z ->
            generateSequence { z.nextEntry }.map { it.name }.toList()
        }
        assertTrue(names.contains("design.json"))
        assertTrue(names.any { it.endsWith("MainActivity.kt") })
        assertEquals(ws.list().size, names.size)
    }
}
