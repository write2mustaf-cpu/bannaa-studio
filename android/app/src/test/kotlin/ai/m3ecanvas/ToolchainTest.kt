package ai.m3ecanvas

import ai.m3ecanvas.data.ProjectKind
import ai.m3ecanvas.data.Tool
import ai.m3ecanvas.data.Toolchain
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** The tools are named, weighed, licensed, and absent until they are actually there. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ToolchainTest {

    private val root: File =
        ApplicationProvider.getApplicationContext<android.content.Context>().filesDir

    @Test
    fun everyToolSaysWhereItComesFromWhatItWeighsAndItsLicence() {
        val all = listOf(
            Toolchain.ECJ, Toolchain.KOTLINC, Toolchain.KOTLIN_STDLIB,
            Toolchain.R8, Toolchain.AAPT2, Toolchain.ANDROID_JAR, Toolchain.APKSIG,
        )
        all.forEach { tool ->
            assertTrue("${tool.key} has no url", tool.url.startsWith("https://"))
            assertTrue("${tool.key} has no licence", tool.licence.isNotBlank())
            assertTrue("${tool.key} has no size", tool.bytes > 0)
            assertTrue("${tool.key} has no title", tool.title.isNotBlank())
        }
    }

    @Test
    fun eachKindNamesTheToolsItWouldNeed() {
        assertTrue(Toolchain.forKind(ProjectKind.JavaConsole).contains(Toolchain.ECJ))
        assertTrue(Toolchain.forKind(ProjectKind.JavaLib).contains(Toolchain.ECJ))
        val android = Toolchain.forKind(ProjectKind.AndroidXml)
        listOf(Toolchain.ECJ, Toolchain.R8, Toolchain.AAPT2, Toolchain.ANDROID_JAR, Toolchain.APKSIG)
            .forEach { assertTrue("${it.key} is missing for an Android app", android.contains(it)) }
        val compose = Toolchain.forKind(ProjectKind.Compose)
        assertTrue(compose.contains(Toolchain.KOTLINC))
        assertTrue(compose.contains(Toolchain.KOTLIN_STDLIB))
    }

    @Test
    fun aToolIsAbsentUntilItsFileIsThere() {
        val fake = Tool("probe", "Probe", "", "https://example.invalid/x.jar", 10, "none")
        assertFalse(Toolchain.present(root, fake))
        Toolchain.file(root, fake).writeText("x")
        assertTrue(Toolchain.present(root, fake))
        Toolchain.file(root, fake).delete()
    }

    @Test
    fun aWrongHashLeavesNothingBehind() {
        /* an unroutable host fails fast and honestly: the file must not be left half written */
        val broken = Tool("broken", "Broken", "", "http://127.0.0.1:1/x.jar", 10, "none", "deadbeef")
        val result = runBlocking { Toolchain.download(root, broken) { _, _ -> } }
        assertTrue("a failed download must not report success", result.isFailure)
        assertFalse(Toolchain.file(root, broken).exists())
    }

    @Test
    fun theSizeIsSaidInMegabytes() {
        assertTrue(Toolchain.KOTLINC.megabytes.endsWith("MB"))
        assertTrue(Toolchain.totalOf(Toolchain.forKind(ProjectKind.Compose)).endsWith("MB"))
    }
}
