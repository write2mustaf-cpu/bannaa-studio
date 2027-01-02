package ai.m3ecanvas

import ai.m3ecanvas.build.JarPackager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipFile

/** A jar is a manifest and the classes, and it says which class is the way in. */
class JarPackagerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun theJarCarriesTheManifestAndEveryClass() {
        val classes = File(tmp.root, "classes/com/example/tool").apply { mkdirs() }
        File(classes, "Greeter.class").writeText("CAFEBABE")
        File(classes, "Helper.class").writeText("CAFEBABE")
        val out = File(tmp.root, "tool.jar")

        val result = JarPackager.pack(File(tmp.root, "classes"), out, "com.example.tool.Greeter")
        assertTrue("packing failed: " + result.exceptionOrNull()?.message, result.isSuccess)

        ZipFile(out).use { zip ->
            val names = zip.entries().asSequence().map { it.name }.toList()
            assertTrue("no manifest: $names", names.contains("META-INF/MANIFEST.MF"))
            assertTrue("no Greeter: $names", names.contains("com/example/tool/Greeter.class"))
            assertTrue("no Helper: $names", names.contains("com/example/tool/Helper.class"))
            val manifest = zip.getInputStream(zip.getEntry("META-INF/MANIFEST.MF")).bufferedReader().readText()
            assertTrue("the entry point is not named: $manifest", manifest.contains("Main-Class: com.example.tool.Greeter"))
            assertTrue("the jar does not say who made it", manifest.contains("Bannaa Studio"))
        }
    }

    @Test
    fun anEmptyFolderIsRefusedRatherThanPacked() {
        val empty = File(tmp.root, "empty").apply { mkdirs() }
        val result = JarPackager.pack(empty, File(tmp.root, "empty.jar"))
        assertTrue("an empty jar must not be reported as success", result.isFailure)
        assertEquals(false, File(tmp.root, "empty.jar").exists())
    }
}
