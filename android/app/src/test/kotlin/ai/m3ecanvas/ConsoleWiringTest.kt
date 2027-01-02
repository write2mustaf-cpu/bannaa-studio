package ai.m3ecanvas

import ai.m3ecanvas.build.InlineD8
import ai.m3ecanvas.data.ProjectKind
import ai.m3ecanvas.ui.App as M3EApp
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import ai.m3ecanvas.ui.screens.packageOfEntry
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A console project can reach its terminal, and the terminal is the one that runs it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ConsoleWiringTest {

    @get:Rule
    val compose = createComposeRule()

    private fun model(): AppModel =
        AppModel(ApplicationProvider.getApplicationContext()).apply { finishWelcome() }

    @Test
    fun thePackageIsReadFromTheEntryFile() {
        assertEquals("com.example.pantry", packageOfEntry("src/main/java/com/example/pantry/Main.java"))
        assertEquals("com.example.app", packageOfEntry(null))
    }

    @Test
    fun aConsoleProjectHasATerminalWithRunStopInputAndSend() {
        val m = model()
        m.openCode()
        assertTrue(m.createCodeProject(ProjectKind.JavaConsole, "Echo", "com.example.echo", 29))
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        m.go(Route.Console)
        compose.waitForIdle()

        listOf("console-screen", "console-run", "console-lines", "console-input", "console-send")
            .forEach { tag ->
                assertTrue(
                    "the terminal has no $tag",
                    compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty(),
                )
            }
    }

    @Test
    fun theDexerIsEitherThereAsDexOrSaysItIsLite() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dexer = InlineD8(context)
        if (!dexer.available()) {
            /* this is the Lite flavour: the refusal must name the flavour, not a missing file */
            val said = runCatching { dexer.dex() }.exceptionOrNull()?.message.orEmpty()
            assertTrue("a Lite build must say so: " + said, said.contains("Lite"))
            return
        }
        val dex = dexer.dex()
        assertTrue("the dexer dex is missing", dex.isFile && dex.length() > 1_000_000L)
        val magic = dex.inputStream().use { input -> ByteArray(4).also { input.read(it) } }
        assertTrue("the dexer is not a dex: " + String(magic), String(magic, Charsets.US_ASCII).startsWith("dex"))
    }
}
