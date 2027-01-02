package ai.m3ecanvas

import ai.m3ecanvas.data.ProjectCapabilities
import ai.m3ecanvas.data.ProjectKind
import ai.m3ecanvas.data.ProjectKinds
import ai.m3ecanvas.ui.App as M3EApp
import ai.m3ecanvas.ui.AppModel
import ai.m3ecanvas.ui.Route
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The picker is reachable, shows six kinds, and the button writes the files and opens the editor. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProjectKindScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private fun model(): AppModel = AppModel(ApplicationProvider.getApplicationContext()).apply { finishWelcome() }

    @Test
    fun theCodeEditorDoorLeadsToTheSixKinds() {
        val m = model()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        m.openCode()
        compose.waitForIdle()

        assertEquals(Route.ProjectKind, m.route)
        ProjectKind.entries.forEach { kind ->
            compose.onAllNodesWithTag("kind-list")[0].performScrollToNode(hasTestTag("kind-${kind.key}"))
            assertTrue(
                "the card for ${kind.title} is missing",
                compose.onAllNodesWithTag("kind-${kind.key}").fetchSemanticsNodes().isNotEmpty(),
            )
        }
    }

    @Test
    fun creatingAProjectWritesItsFilesAndOpensTheEntryFile() {
        val m = model()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        m.openCode()
        compose.waitForIdle()

        compose.onAllNodesWithTag("kind-list")[0].performScrollToNode(hasTestTag("kind-libraryAar"))
        compose.onAllNodesWithTag("kind-libraryAar")[0].performClick()
        compose.onAllNodesWithTag("kind-list")[0].performScrollToNode(hasTestTag("kind-name"))
        compose.onAllNodesWithTag("kind-name")[0].performTextReplacement("Pantry")
        compose.onAllNodesWithTag("kind-package")[0].performTextReplacement("com.example.pantry")
        compose.waitForIdle()
        compose.onAllNodesWithTag("kind-list")[0].performScrollToNode(hasTestTag("kind-create"))
        compose.onAllNodesWithTag("kind-create")[0].performClick()
        compose.waitForIdle()

        assertEquals("the editor did not open", Route.Code, m.route)
        assertEquals(ProjectKind.LibraryAar, m.codeKind)
        val files = m.workspace()!!.list().map { it.path }
        assertTrue("the manifest is missing: $files", files.contains("src/main/AndroidManifest.xml"))
        assertTrue("the library class is missing: $files", files.contains("src/main/java/com/example/pantry/Greeter.kt"))
        assertTrue("the kind was not written with the project", files.contains(ProjectKinds.KIND_FILE))
        assertTrue(
            "the entry file the kind promises was not written",
            files.contains(ProjectKinds.entry(ProjectKind.LibraryAar, "com.example.pantry")),
        )
    }

    @Test
    fun aBadPackageStopsTheButtonInsteadOfWritingNonsense() {
        val m = model()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        m.openCode()
        compose.waitForIdle()

        compose.onAllNodesWithTag("kind-list")[0].performScrollToNode(hasTestTag("kind-name"))
        compose.onAllNodesWithTag("kind-name")[0].performTextReplacement("Pantry")
        compose.onAllNodesWithTag("kind-list")[0].performScrollToNode(hasTestTag("kind-package"))
        compose.onAllNodesWithTag("kind-package")[0].performTextReplacement("com.1bad")
        compose.waitForIdle()
        compose.onAllNodesWithTag("kind-list")[0].performScrollToNode(hasTestTag("kind-create"))
        compose.onAllNodesWithTag("kind-create")[0].performClick()
        compose.waitForIdle()

        assertEquals("a bad package must not create a project", Route.ProjectKind, m.route)
    }

    @Test
    fun everyKindSaysWhatThisDeviceCanDo() {
        ProjectKind.entries.forEach { kind ->
            val cap = ProjectCapabilities.of(kind)
            assertTrue("$kind has no short answer", cap.short.isNotBlank())
            assertTrue("$kind has no reason", cap.why.length > 40)
            assertTrue("$kind claims it builds on this phone", !cap.buildHere)
        }
        assertTrue(
            "the console reason must name the runtime Android has",
            ProjectCapabilities.of(ProjectKind.JavaConsole).why.contains("ART"),
        )
    }

    @Test
    fun theCapabilityExplainsItselfWhenTapped() {
        val m = model()
        compose.setContent { M3EApp(m) }
        compose.waitForIdle()
        m.openCode()
        compose.waitForIdle()

        compose.onAllNodesWithTag("kind-list")[0].performScrollToNode(hasTestTag("cap-compose"))
        compose.onAllNodesWithTag("cap-compose")[0].performClick()
        compose.waitForIdle()

        assertTrue(
            "the explanation did not open",
            compose.onAllNodesWithTag("cap-dialog").fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun exportingWritesAZipWithTheProjectInside() {
        val m = model()
        m.openCode()
        assertTrue(m.createCodeProject(ProjectKind.JavaLib, "Tool", "com.example.tool", 24))

        val zip = m.exportCodeProject()
        assertNotNull("no zip was written", zip)
        java.util.zip.ZipFile(zip!!).use { z ->
            val names = z.entries().asSequence().map { it.name }.toList()
            assertTrue("the class is missing from the zip: $names", names.contains("src/main/java/com/example/tool/Greeter.java"))
            assertTrue("the build script is missing from the zip: $names", names.contains("build.gradle.kts"))
        }
    }
}
